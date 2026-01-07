-- 예약 확정 시 좌석 HOLD 해제
-- KEYS[1]: scheduleId
-- ARGV[1~]: seatIds (여러 개)

local scheduleId = KEYS[1]

local seatIds = {}
for i = 1, #ARGV do
    table.insert(seatIds, ARGV[i])
end

local releasedCount = 0

-- 각 좌석의 HOLD 해제
for _, seatId in ipairs(seatIds) do
    local key = "seat:hold:" .. scheduleId .. ":" .. seatId
    local deleted = redis.call('DEL', key)
    releasedCount = releasedCount + deleted
end

-- 해제된 좌석 개수 반환
return releasedCount
