package houduan;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private final RedisTemplate<String, Object> redisTemplate;

    private static final String RATE_LIMIT_KEY_PREFIX = "rate:limit:";
    private static final String SLIDING_WINDOW_KEY_PREFIX = "rate:window:";

    /**
     * 令牌桶限流算法
     * @param key 限流key
     * @param capacity 桶容量
     * @param tokensPerSecond 每秒添加的令牌数
     * @return 是否允许通过
     */
    public boolean tryAcquire(String key, int capacity, double tokensPerSecond) {
        String redisKey = RATE_LIMIT_KEY_PREFIX + key;

        String luaScript = """
            local key = KEYS[1]
            local capacity = tonumber(ARGV[1])
            local tokensPerSecond = tonumber(ARGV[2])
            local now = tonumber(ARGV[3])
            
            local bucket = redis.call('hmget', key, 'tokens', 'lastRefillTime')
            local tokens = tonumber(bucket[1])
            local lastRefillTime = tonumber(bucket[2])
            
            if tokens == nil then
                tokens = capacity
                lastRefillTime = now
            else
                local timePassed = now - lastRefillTime
                local refill = math.floor(timePassed * tokensPerSecond)
                if refill > 0 then
                    tokens = math.min(capacity, tokens + refill)
                    lastRefillTime = now
                end
            end
            
            if tokens >= 1 then
                tokens = tokens - 1
                redis.call('hmset', key, 'tokens', tokens, 'lastRefillTime', lastRefillTime)
                redis.call('expire', key, math.ceil(capacity / tokensPerSecond) * 2)
                return 1
            else
                return 0
            end
            """;

        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(luaScript);
        script.setResultType(Long.class);

        List<String> keys = Collections.singletonList(redisKey);
        long now = System.currentTimeMillis() / 1000;

        Long result = redisTemplate.execute(script, keys,
                String.valueOf(capacity),
                String.valueOf(tokensPerSecond),
                String.valueOf(now));

        return result != null && result == 1;
    }

    /**
     * 滑动窗口限流
     */
    public boolean slidingWindowLimit(String key, int windowSize, int maxRequests) {
        String redisKey = SLIDING_WINDOW_KEY_PREFIX + key;
        long now = System.currentTimeMillis();
        long windowStart = now - windowSize * 1000L;

        // 移除窗口外的记录
        redisTemplate.opsForZSet().removeRangeByScore(redisKey, 0, windowStart);

        // 获取当前窗口内的请求数
        Long count = redisTemplate.opsForZSet().zCard(redisKey);

        if (count != null && count >= maxRequests) {
            return false;
        }

        // 添加当前请求
        redisTemplate.opsForZSet().add(redisKey, String.valueOf(now), now);
        redisTemplate.expire(redisKey, windowSize + 1, TimeUnit.SECONDS);

        return true;
    }

    /**
     * 漏桶算法限流
     */
    public boolean leakyBucketLimit(String key, int capacity, int leakRate) {
        String luaScript = """
            local key = KEYS[1]
            local capacity = tonumber(ARGV[1])
            local leakRate = tonumber(ARGV[2])
            local now = tonumber(ARGV[3])
            
            local bucket = redis.call('hmget', key, 'water', 'lastLeakTime')
            local water = tonumber(bucket[1]) or 0
            local lastLeakTime = tonumber(bucket[2]) or now
            
            -- 计算漏水
            local timePassed = now - lastLeakTime
            local leaked = math.floor(timePassed * leakRate)
            water = math.max(0, water - leaked)
            lastLeakTime = now
            
            if water < capacity then
                water = water + 1
                redis.call('hmset', key, 'water', water, 'lastLeakTime', lastLeakTime)
                redis.call('expire', key, math.ceil(capacity / leakRate) * 2)
                return 1
            else
                redis.call('hmset', key, 'water', water, 'lastLeakTime', lastLeakTime)
                return 0
            end
            """;

        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(luaScript);
        script.setResultType(Long.class);

        List<String> keys = Collections.singletonList(RATE_LIMIT_KEY_PREFIX + key);
        long now = System.currentTimeMillis() / 1000;

        Long result = redisTemplate.execute(script, keys,
                String.valueOf(capacity),
                String.valueOf(leakRate),
                String.valueOf(now));

        return result != null && result == 1;
    }

    /**
     * 用户级别限流
     */
    public boolean userRateLimit(Long userId, String action, int maxRequests, int windowSeconds) {
        String key = "user:" + userId + ":" + action;
        return slidingWindowLimit(key, windowSeconds, maxRequests);
    }

    /**
     * IP级别限流
     */
    public boolean ipRateLimit(String ip, String action, int maxRequests, int windowSeconds) {
        String key = "ip:" + ip + ":" + action;
        return slidingWindowLimit(key, windowSeconds, maxRequests);
    }
}
