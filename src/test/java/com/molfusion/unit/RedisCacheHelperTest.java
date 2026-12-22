package com.molfusion.unit;

import com.molfusion.common.redis.RedisCacheHelper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedisCacheHelperTest {
    @Mock RedisTemplate<String, Object> redis;
    @Mock ValueOperations<String, Object> values;
    @InjectMocks RedisCacheHelper cache;

    @Test
    void noKeysMeansNoRedisCall() {
        assertTrue(cache.multiGet(null).isEmpty());
        assertTrue(cache.multiGet(List.of()).isEmpty());
        cache.multiSetWithExpire(null, Duration.ZERO);
        cache.multiSetWithExpire(Map.of(), Duration.ZERO);
        verifyNoInteractions(redis);
    }

    @Test
    void unavailableCacheFallsBackWithoutDroppingBatchPositions() {
        when(redis.opsForValue()).thenThrow(new RedisConnectionFailureException("offline"));
        assertNull(cache.get("k"));
        assertEquals(Collections.nCopies(3, null), cache.multiGet(List.of("a", "b", "a")));
        assertDoesNotThrow(() -> cache.set("k", "value", 1, TimeUnit.MINUTES));
        assertDoesNotThrow(() -> cache.multiSetWithExpire(Map.of("k", "value"), Duration.ofMinutes(1)));
    }

    @Test
    void nullMultiGetResponsePreservesRequestedSize() {
        var keys = List.of("a", "b");
        when(redis.opsForValue()).thenReturn(values);
        when(values.multiGet(keys)).thenReturn(null);
        assertEquals(Collections.nCopies(2, null), cache.multiGet(keys));
    }
}
