package com.lethouse.common.quota;

import com.lethouse.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("租户配额守卫")
@ExtendWith(MockitoExtension.class)
class QuotaGuardTest {

    @Mock
    StringRedisTemplate redis;
    @Mock
    ValueOperations<String, String> valueOps;
    @Mock
    TenantQuotaMapper quotaMapper;

    QuotaGuard guard;

    @BeforeEach
    void setUp() {
        guard  =  new QuotaGuard(redis, quotaMapper);
    }

    @Test
    void 未配置配额时放行() {
        when(quotaMapper.selectByTenant(1L)).thenReturn(null);

        assertThatCode(() -> guard.assertTokenQuota(1L)).doesNotThrowAnyException();
    }

    @Test
    void 配额为0表示不限() {
        when(quotaMapper.selectByTenant(1L)).thenReturn(cfg(0L, 20, 100, 20));

        assertThatCode(() -> guard.assertTokenQuota(1L)).doesNotThrowAnyException();
    }

    @Test
    void 已用超上限时抛429() {
        when(quotaMapper.selectByTenant(1L)).thenReturn(cfg(100L, 20, 100, 20));
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.get(anyString())).thenReturn("150");

        assertThatThrownBy(() -> guard.assertTokenQuota(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("额度已用尽")
                .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(429));
    }

    @Test
    void token累加失败不影响主链路() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.increment(anyString(), anyLong())).thenThrow(new RuntimeException("redis down"));

        assertThatCode(() -> guard.addTokens(1L, 100)).doesNotThrowAnyException();
    }

    @Test
    void 单文件超限抛400() {
        when(quotaMapper.selectByTenant(1L)).thenReturn(cfg(200000L, 20, 100, 1));

        assertThatThrownBy(() -> guard.assertUploadAllowed(1L, 2L * 1024 * 1024))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("不能超过")
                .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(400));
    }

    @Test
    void 小时上传超限抛429() {
        when(quotaMapper.selectByTenant(1L)).thenReturn(cfg(200000L, 1, 100, 20));
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.get(anyString())).thenReturn("1");

        assertThatThrownBy(() -> guard.assertUploadAllowed(1L, 1024L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("本小时上传已达上限")
                .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(429));
    }

    @Test
    void 纠偏写入DB真值() {
        when(redis.opsForValue()).thenReturn(valueOps);

        guard.resetTokens(1L, 634L);

        verify(valueOps).set(anyString(), eq("634"), any(Duration.class));
    }

    private static TenantQuota cfg(Long tokenQuota, int hourly, int daily, int maxMb) {
        TenantQuota q  =  new TenantQuota();
        q.setTenantId(1L);
        q.setDailyTokenQuota(tokenQuota);
        q.setHourlyUploadLimit(hourly);
        q.setDailyUploadLimit(daily);
        q.setSingleFileMaxMb(maxMb);
        q.setStatus(1);
        return q;
    }
}
