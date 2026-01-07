-- 좌석 선점
-- KEYS[1]: scheduleId
-- ARGV[1]: userId
-- ARGV[2]: TTL (초 단위, 예: 300)
-- ARGV[3~]: seatIds (여러 개)

local scheduleId = KEYS[1]
local userId = ARGV[1]
local ttl = tonumber(ARGV[2])

-- 좌석 ID 목록 추출 (ARGV[3]부터 끝까지)
local seatIds = {}
for i = 3, #ARGV do
    table.insert(seatIds, ARGV[i])
end

-- 1단계: 모든 좌석이 사용 가능한지 확인
for _, seatId in ipairs(seatIds) do
    local key = "seat:hold:" .. scheduleId .. ":" .. seatId
    local existingUserId = redis.call('GET', key)

    if existingUserId then
        -- 좌석이 이미 선점되어 있음
        return 0
    end
end

-- 2단계: 모든 좌석 선점 처리 (원자적 실행)
for _, seatId in ipairs(seatIds) do
    local key = "seat:hold:" .. scheduleId .. ":" .. seatId
    redis.call('SET', key, userId, 'EX', ttl)
end

-- 성공
return 1
