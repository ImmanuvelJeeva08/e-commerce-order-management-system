-- KEYS[1] = inventory:stock:{productId}
-- KEYS[2] = inventory:reservation:{productId}:reservationId
-- KEYS[3] = inventory:epoch:{productId}
-- ARGV[1] = quantity

local quantity = tonumber(ARGV[1])
local status = redis.call('HGET', KEYS[2], 'status')

if not quantity or quantity <= 0 or quantity ~= math.floor(quantity) then
    return -3
end

if status == 'RELEASED' then
    return 2
end

if status == 'COMMITTED' then
    return -2
end

if status == 'RESERVED' then
    local reservedQuantity = tonumber(redis.call('HGET', KEYS[2], 'quantity'))

    if reservedQuantity ~= quantity then
        return -3
    end

    local reservationEpoch = redis.call('HGET', KEYS[2], 'epoch')
    local currentEpoch = redis.call('GET', KEYS[3])

    if reservationEpoch
            and currentEpoch
            and reservationEpoch == currentEpoch
            and redis.call('EXISTS', KEYS[1]) == 1 then
        redis.call('INCRBY', KEYS[1], quantity)
    else
        -- The counter was lost or rebuilt from MySQL after this reservation.
        -- Invalidate it instead of incrementing a counter that may already
        -- include the restored MySQL stock.
        redis.call('DEL', KEYS[1])
        redis.call('DEL', KEYS[3])
    end

    redis.call('HSET', KEYS[2], 'status', 'RELEASED')
    return 1
end

-- Missing reservation metadata: force a lazy rebuild from MySQL.
redis.call('DEL', KEYS[1])
redis.call('DEL', KEYS[3])
redis.call(
    'HSET',
    KEYS[2],
    'status', 'RELEASED',
    'quantity', quantity
)

return 3
