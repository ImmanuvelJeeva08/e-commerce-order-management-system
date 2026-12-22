-- KEYS[1] = inventory:reservation:{productId}:reservationId
-- ARGV[1] = quantity

local quantity = tonumber(ARGV[1])
local status = redis.call('HGET', KEYS[1], 'status')

if status == 'COMMITTED' then
    return 2
end

if status == 'RELEASED' then
    return -2
end

if status == 'RESERVED' then
    local reservedQuantity = tonumber(redis.call('HGET', KEYS[1], 'quantity'))

    if reservedQuantity ~= quantity then
        return -3
    end

    redis.call('HSET', KEYS[1], 'status', 'COMMITTED')
    return 1
end

-- Redis may have restarted and lost reservation metadata. MySQL remains the
-- durable inventory authority, so recreate only the terminal marker; do not
-- change the stock counter.
redis.call(
    'HSET',
    KEYS[1],
    'status', 'COMMITTED',
    'quantity', quantity
)

return 3
