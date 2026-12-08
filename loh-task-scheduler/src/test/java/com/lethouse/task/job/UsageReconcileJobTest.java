package com.lethouse.task.job;

import com.lethouse.task.mapper.UsageReconcileMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("计费对账补偿任务")
@ExtendWith(MockitoExtension.class)
class UsageReconcileJobTest {

    @Mock
    UsageReconcileMapper mapper;
    @Mock
    StringRedisTemplate redis;
    @Mock
    ValueOperations<String, String> valueOps;
    @InjectMocks
    UsageReconcileJob job;

    @Test
    void 拿不到锁时直接跳过() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);

        job.run();

        verifyNoInteractions(mapper);
        verify(redis, never()).delete(anyString());   // 不是自己拿的锁，不能删
    }

    @Test
    void 一批没补满就停止并释放锁() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(mapper.backfill(anyInt(), anyInt())).thenReturn(120);

        job.run();

        verify(mapper, times(1)).backfill(anyInt(), anyInt());
        verify(redis, atLeastOnce()).delete(anyString());
    }

    @Test
    void 补满一批时继续下一批() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(mapper.backfill(anyInt(), anyInt())).thenReturn(500, 37);

        job.run();

        verify(mapper, times(2)).backfill(anyInt(), anyInt());
    }

    @Test
    void 最多跑10轮防止打满数据库() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(mapper.backfill(anyInt(), anyInt())).thenReturn(500);   // 永远补满

        job.run();

        verify(mapper, times(10)).backfill(anyInt(), anyInt());
    }
}
