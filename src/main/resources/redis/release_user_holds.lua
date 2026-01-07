-- 사용자의 이전 HOLD 해제
-- KEYS[1]: scheduleId
-- ARGV[1]: userId

local scheduleId = KEYS[1]
local userId = ARGV[1]

-- 패턴 매칭으로 해당 스케줄의 모든 좌석 키 찾기
local pattern = "seat:hold:" .. scheduleId .. ":*"
local keys = redis.call('KEYS', pattern)

local releasedCount = 0

-- 각 키를 확인하고 userId가 일치하면 삭제
for _, key in ipairs(keys) do
    local existingUserId = redis.call('GET', key)
    if existingUserId == userId then
        redis.call('DEL', key)
        releasedCount = releasedCount + 1
    end
end

-- 해제된 좌석 개수 반환
return releasedCount
