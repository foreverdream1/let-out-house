package com.lethouse.task.job;

import com.lethouse.common.quota.QuotaGuard;
import com.lethouse.task.mapper.QuotaSyncMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
/**
 * QuotaSyncJob 定时任务，按 cron 触发。
 */
public class QuotaSyncJob {

    private static final String LOCK_KEY="loh:job:quota-sync";

    private final QuotaSyncMapper quotaSyncMapper;
    private final QuotaGuard quotaGuard;
    private final StringRedisTemplate redis;

    /** 每 5 分钟把 DB 真值覆盖回 Redis，纠正重启/丢计数造成的偏差 */
    @Scheduled(cron = "0 2/5 * * * ?")
    public void run(){
        Boolean got = redis.opsForValue().setIfAbsent(LOCK_KEY, "1", Duration.ofMinutes(5));
        if (!Boolean.TRUE.equals(got)) {
            return ;
        }
        try {
            List<Map<String, Object>> rows  =  quotaSyncMapper.sumTodayByTenant();
            for (Map<String, Object> row : rows) {
                Long tenantId = ((Number) row.get("tenantId")).longValue();
                long used = ((Number) row.get("used")).longValue();
                quotaGuard.resetTokens(tenantId,used);
            }
            log.debug("配额纠偏完成：同步{}个租户",rows.size());
        }catch (Exception e){
            log.error("配额纠偏失败",e);
        }finally {
            redis.delete(LOCK_KEY);
        }
    }
}
