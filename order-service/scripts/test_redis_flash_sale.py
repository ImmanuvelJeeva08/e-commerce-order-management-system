"""Concurrent Redis Lua inventory reservation test.

This exercises the exact reserve/commit/release Lua scripts shipped with the
Order Service. It tests Redis atomicity directly; it does not call the Order or
Payment HTTP endpoints.

Requirements:
    py -m pip install redis

Run from the order-service directory:
    py .\\scripts\\test_redis_flash_sale.py

Optional environment variables:
    REDIS_HOST (default localhost)
    REDIS_PORT (default 6379)
    REDIS_DB (default 0)
    REDIS_PASSWORD (default unset)
"""

from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
import os
import uuid

import redis


ROOT = Path(__file__).resolve().parents[1]
SCRIPT_DIR = ROOT / "src" / "main" / "resources" / "script"


def main() -> None:
    client = redis.Redis(
        host=os.getenv("REDIS_HOST", "localhost"),
        port=int(os.getenv("REDIS_PORT", "6379")),
        db=int(os.getenv("REDIS_DB", "0")),
        password=os.getenv("REDIS_PASSWORD") or None,
        decode_responses=True,
        max_connections=120,
        socket_connect_timeout=5,
        socket_timeout=10,
    )

    client.ping()

    reserve_source = (SCRIPT_DIR / "reserve-stock.lua").read_text(encoding="utf-8")
    commit_source = (SCRIPT_DIR / "commit-stock.lua").read_text(encoding="utf-8")
    release_source = (SCRIPT_DIR / "release-stock.lua").read_text(encoding="utf-8")

    reserve_script = client.register_script(reserve_source)
    commit_script = client.register_script(commit_source)
    release_script = client.register_script(release_source)

    # Use a unique test product so this test never changes real product stock.
    product_id = f"FLASH-SALE-TEST-{uuid.uuid4().hex}"
    stock_key = f"inventory:stock:{{{product_id}}}"
    epoch_key = f"inventory:epoch:{{{product_id}}}"
    epoch = str(uuid.uuid4())

    initial_stock = 10
    request_count = 100
    reservation_ids = [uuid.uuid4().hex for _ in range(request_count)]

    # Seed both keys so all 100 calls exercise the hot-key fast path.
    client.set(stock_key, initial_stock)
    client.set(epoch_key, epoch)

    def reserve_one(reservation_id: str) -> tuple[str, int]:
        reservation_key = (
            f"inventory:reservation:{{{product_id}}}:{reservation_id}"
        )
        result = reserve_script(
            keys=[stock_key, reservation_key, epoch_key],
            args=["1", "", epoch],
        )
        return reservation_id, int(result)

    with ThreadPoolExecutor(max_workers=request_count) as executor:
        results = list(executor.map(reserve_one, reservation_ids))

    accepted = [reservation_id for reservation_id, result in results if result == 1]
    rejected = [result for _, result in results if result == 0]
    unexpected = [(reservation_id, result) for reservation_id, result in results
                  if result not in (0, 1)]

    final_stock = int(client.get(stock_key))
    reservation_count = sum(
        1 for _ in client.scan_iter(match=f"inventory:reservation:{{{product_id}}}:*")
    )

    assert len(accepted) == initial_stock, (
        f"Expected {initial_stock} successful reservations, got {len(accepted)}"
    )
    assert len(rejected) == request_count - initial_stock, (
        f"Expected {request_count - initial_stock} sold-out responses, got {len(rejected)}"
    )
    assert not unexpected, f"Unexpected Lua results: {unexpected}"
    assert final_stock == 0, f"Expected stock 0, got {final_stock}"
    assert reservation_count == initial_stock, (
        f"Expected {initial_stock} reservation records, got {reservation_count}"
    )

    # Same reservation ID and quantity must be idempotent: no second decrement.
    duplicate_id = accepted[0]
    duplicate_key = f"inventory:reservation:{{{product_id}}}:{duplicate_id}"
    duplicate_result = int(reserve_script(
        keys=[stock_key, duplicate_key, epoch_key],
        args=["1", "", epoch],
    ))
    assert duplicate_result == 2, f"Expected duplicate result 2, got {duplicate_result}"
    assert int(client.get(stock_key)) == 0, "Duplicate request decremented stock again"

    # Releasing the same reservation twice must restore stock only once.
    release_result_1 = int(release_script(
        keys=[stock_key, duplicate_key, epoch_key],
        args=["1"],
    ))
    stock_after_first_release = int(client.get(stock_key))
    release_result_2 = int(release_script(
        keys=[stock_key, duplicate_key, epoch_key],
        args=["1"],
    ))
    stock_after_second_release = int(client.get(stock_key))

    assert release_result_1 == 1, f"Expected first release result 1, got {release_result_1}"
    assert release_result_2 == 2, f"Expected duplicate release result 2, got {release_result_2}"
    assert stock_after_first_release == 1, (
        f"Expected stock 1 after release, got {stock_after_first_release}"
    )
    assert stock_after_second_release == 1, (
        f"Duplicate release changed stock to {stock_after_second_release}"
    )

    # A committed reservation must not be released.
    committed_id = accepted[1]
    committed_key = f"inventory:reservation:{{{product_id}}}:{committed_id}"
    commit_result = int(commit_script(keys=[committed_key], args=["1"]))
    release_committed_result = int(release_script(
        keys=[stock_key, committed_key, epoch_key],
        args=["1"],
    ))
    assert commit_result == 1, f"Expected commit result 1, got {commit_result}"
    assert release_committed_result == -2, (
        f"Expected committed reservation release result -2, got {release_committed_result}"
    )
    assert int(client.get(stock_key)) == 1, "Committed reservation was incorrectly released"

    print("PASS: Redis Lua flash-sale concurrency test")
    print(f"Product test key: {product_id}")
    print(f"Concurrent requests: {request_count}")
    print(f"Initial stock: {initial_stock}")
    print(f"Successful reservations: {len(accepted)}")
    print(f"Rejected as sold out: {len(rejected)}")
    print(f"Stock after 100 concurrent attempts: {final_stock}")
    print(f"Duplicate reservation result: {duplicate_result} (2 = already reserved)")
    print(
        "Duplicate release results: "
        f"{release_result_1}, {release_result_2}; stock={stock_after_second_release}"
    )
    print(
        "Commit then release result: "
        f"{commit_result}, {release_committed_result} (-2 = committed; cannot release)"
    )
    print("Test keys are intentionally left in Redis for inspection.")

    client.close()


if __name__ == "__main__":
    main()
