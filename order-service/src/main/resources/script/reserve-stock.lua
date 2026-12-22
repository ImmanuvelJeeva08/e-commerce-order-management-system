-- KEYS[1] = inventory:stock:{productId}
-- KEYS[2] = inventory:reservation:{productId}:reservationId
-- KEYS[3] = inventory:epoch:{productId}
-- ARGV[1] = requested quantity
-- ARGV[2] = current MySQL stock
-- ARGV[3] = a new epoch token (used only when Redis stock/epoch is missing)

local quantity = tonumber(ARGV[1])
local initialStock = nil

if ARGV[2] ~= '' then
    initialStock = tonumber(ARGV[2])
end

if not quantity or quantity <= 0 or quantity ~= math.floor(quantity) then
    return -3
end

if ARGV[2] ~= ''
        and (not initialStock or initialStock < 0 or initialStock ~= math.floor(initialStock)) then
    return -5
end

-- A missing stock or epoch key means the Redis counter needs to be rebuilt.
-- Old reservations retain their previous epoch and will not increment this
-- rebuilt counter during a later release.
local stock = redis.call('GET', KEYS[1])
local currentEpoch = redis.call('GET', KEYS[3])

if not stock or not currentEpoch then
    -- Ask the caller to load MySQL only on a cold/missing counter.
    if not initialStock then
        return -1
    end

    redis.call('SET', KEYS[1], initialStock)
    redis.call('SET', KEYS[3], ARGV[3])
    stock = tostring(initialStock)
    currentEpoch = ARGV[3]
end

local existingStatus = redis.call('HGET', KEYS[2], 'status')

if existingStatus then
    local existingQuantity = tonumber(redis.call('HGET', KEYS[2], 'quantity'))

    if existingQuantity ~= quantity then
        return -2
    end

    if existingStatus == 'COMMITTED' then
        return -4
    end

    if existingStatus == 'RESERVED' then
        local reservationEpoch = redis.call('HGET', KEYS[2], 'epoch')

        if reservationEpoch == currentEpoch then
            return 2
        end
        -- The counter was rebuilt after the original reservation. Re-reserve
        -- in the new epoch; MySQL still validates the durable stock.
    elseif existingStatus ~= 'RELEASED' then
        return -5
    end
end

stock = tonumber(stock)

if not stock then
    return -5
end

if stock < quantity then
    return 0
end

redis.call('DECRBY', KEYS[1], quantity)

redis.call(
    'HSET',
    KEYS[2],
    'status', 'RESERVED',
    'quantity', quantity,
    'epoch', currentEpoch
)

return 1
