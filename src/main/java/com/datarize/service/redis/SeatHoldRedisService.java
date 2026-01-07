package com.datarize.service.redis;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

@Service
public class SeatHoldRedisService {

    private static final int HOLD_TTL_SECONDS = 300;

    private final RedisTemplate<String, Object> redisTemplate;
    private final DefaultRedisScript<Long> holdSeatsScript;
    private final DefaultRedisScript<Long> releaseUserHoldsScript;
    private final DefaultRedisScript<Long> releaseSeatsScript;

    public SeatHoldRedisService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.holdSeatsScript = loadScript("redis/hold_seats.lua");
        this.releaseUserHoldsScript = loadScript("redis/release_user_holds.lua");
        this.releaseSeatsScript = loadScript("redis/release_seats.lua");
    }

    // 홀딩 시도
    public boolean holdSeats(Long scheduleId, Long userId, List<Long> seatIds) {
        List<String> keys = Collections.singletonList(String.valueOf(scheduleId));

        List<String> args = new ArrayList<>();
        args.add(String.valueOf(userId));
        args.add(String.valueOf(HOLD_TTL_SECONDS));
        seatIds.forEach(seatId -> args.add(String.valueOf(seatId)));

        Long result = redisTemplate.execute(holdSeatsScript, keys, args.toArray());
        return result != null && result == 1L;
    }

    // 예약 취소해서 지우는 경우
    public long releaseUserHolds(Long scheduleId, Long userId) {
        List<String> keys = Collections.singletonList(String.valueOf(scheduleId));
        List<String> args = Collections.singletonList(String.valueOf(userId));

        Long result = redisTemplate.execute(releaseUserHoldsScript, keys, args.toArray());
        return result != null ? result : 0L;
    }

    // 예약 확정해서 지우는 경우
    public long releaseSeats(Long scheduleId, List<Long> seatIds) {
        List<String> keys = Collections.singletonList(String.valueOf(scheduleId));
        List<String> args = seatIds.stream()
                .map(String::valueOf)
                .toList();

        Long result = redisTemplate.execute(releaseSeatsScript, keys, args.toArray());
        return result != null ? result : 0L;
    }

    // 루아스크립트 default redis script 변환
    private DefaultRedisScript<Long> loadScript(String scriptPath) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setResultType(Long.class);

        try {
            ClassPathResource resource = new ClassPathResource(scriptPath);
            String scriptContent = StreamUtils.copyToString(
                    resource.getInputStream(),
                    StandardCharsets.UTF_8
            );
            script.setScriptText(scriptContent);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load Lua script: " + scriptPath, e);
        }

        return script;
    }
}
