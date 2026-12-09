package com.lethouse.common.quota;

import com.lethouse.common.dto.QuotaVO;
import com.lethouse.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@RequiredArgsConstructor
/**
 * 配额守卫：token 与上传次数校验；配置存库、用量存 Redis，超额抛 429。
 */
public class QuotaGuard {


    private static final String PREFIX="loh:quota:";
    private static final DateTimeFormatter DAY=DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter HOUR=DateTimeFormatter.ofPattern("yyyyMMddHH");

    private final StringRedisTemplate redis;
    private final TenantQuotaMapper tenantQuotaMapper;

    // ---------------- 对话 token 配额 ----------------

    /** 对话入口校验：超额抛 429（SSE 接口会返回 JSON，前端已能识别） */

    public void assertTokenQuota(Long tenantId){
        TenantQuota cfg  =  tenantQuotaMapper.selectByTenant(tenantId);
        if (cfg==null||cfg.getDailyTokenQuota()==null||cfg.getDailyTokenQuota()<=0) {
            return ;
        }
        long used  =  currentToken(tenantId);
        if (used>=cfg.getDailyTokenQuota()) {
            throw new BusinessException(429,"今日对话额度已用尽（已使用"+used+"/上限"+cfg.getDailyTokenQuota()+"）,明日00:00重置");
        }
    }

    /**对话结束后累加（失败不影响主链路）*/
    public void addTokens(Long tenantId,Integer tokens){
        if (tokens==null||tokens<=0) {
            return ;
        }
        try{
            String key  =  tokenKey(tenantId);
            redis.opsForValue().increment(key,tokens);
            redis.expire(key,ttlUntilTomorrow());
        }catch (Exception e){
            log.warn("token配额累加失败（不影响对话）：tenantId={}，tokens={}",tenantId,tokens,e);
        }
    }

    public void resetTokens(Long tenanId,long user){
        String key  =  tokenKey(tenanId);
        redis.opsForValue().set(key,String.valueOf(user),ttlUntilTomorrow());
    }

    public long currentToken(Long tenantId){
        return parseLong(redis.opsForValue().get(tokenKey(tenantId)));
    }

    public void assertUploadAllowed(Long tenantId,long fileSize){
        TenantQuota cfg  =  tenantQuotaMapper.selectByTenant(tenantId);
        if (cfg==null) {
            return ;
        }
        int maxMb  =  cfg.getSingleFileMaxMb() == null ? 20 : cfg.getSingleFileMaxMb();
        if (fileSize>(long) maxMb*1024*1024) {
            throw new BusinessException(400,"文件不能超过"+maxMb+"MB");
        }
        int hourly  =  cfg.getHourlyUploadLimit() == null ? 0 : cfg.getHourlyUploadLimit();
        if (hourly>0&&parseLong(redis.opsForValue().get(uploadHourKey(tenantId)))>=hourly) {
            throw new BusinessException(429,"本小时上传已达上限（"+hourly+"个），请稍后重试");
        }
        int daily  =  cfg.getDailyUploadLimit() == null ? 0 : cfg.getDailyUploadLimit();
        if (daily>0&&parseLong(redis.opsForValue().get(uploadDayKey(tenantId)))>=daily) {
            throw new BusinessException(429,"今日上传已达上限("+daily+"个),请明日重试");
        }
    }

    /** 上传成功后计数（失败只记日志，不影响已成功的上传） */
    public void addUpload(Long tenantId){
        try {
            String hk  =  uploadHourKey(tenantId);
            redis.opsForValue().increment(hk);
            redis.expire(hk,Duration.ofHours(2));

            String dk  =  uploadDayKey(tenantId);
            redis.opsForValue().increment(dk);
            redis.expire(dk,ttlUntilTomorrow());
        }catch (Exception e){
            log.warn("上传配额计费失败（不影响上传）：tenantId={}",tenantId,e);
        }
    }

    public QuotaVO current(Long tenantId,long usedFromDb){
        TenantQuota cfg  =  tenantQuotaMapper.selectByTenant(tenantId);
        QuotaVO vo  =  new QuotaVO();
        long quota  =  cfg == null || cfg.getDailyTokenQuota() == null ? 0 : cfg.getDailyTokenQuota();
        vo.setDailyTokenQuota(quota);
        vo.setUsedTokens(usedFromDb);
        vo.setRemainTokens(quota<=0?-1:Math.max(0,quota-usedFromDb));
        vo.setResetAt(LocalDate.now().plusDays(1).atStartOfDay());
        vo.setHourlyUploadLimit(cfg==null?0:cfg.getHourlyUploadLimit());
        vo.setDailyUploadLimit(cfg==null?0: cfg.getDailyUploadLimit());
        vo.setSingleFileMaxMb(cfg==null?0: cfg.getSingleFileMaxMb());
        return vo;
    }

    private String tokenKey(Long tenantId) {
        return PREFIX + "token:" + tenantId + ":" + LocalDate.now().format(DAY);
    }

    private String uploadHourKey(Long tenantId) {
        return PREFIX + "upload:h:" + tenantId + ":" + LocalDateTime.now().format(HOUR);
    }

    private String uploadDayKey(Long tenantId) {
        return PREFIX + "upload:d:" + tenantId + ":" + LocalDate.now().format(DAY);
    }

    /** TTL：到次日 00:00 再留 2 小时缓冲，避免跨零点在途请求打到即将过期的 key 上 */

    private Duration ttlUntilTomorrow(){
        LocalDateTime expireAt  =  LocalDate.now().plusDays(1).atStartOfDay().plusHours(2);
        return Duration.ofSeconds(Math.max(60,Duration.between(LocalDateTime.now(),expireAt).getSeconds()));
    }

    private long parseLong(String v){
        if (v==null||v.isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(v);
        }catch (NumberFormatException e){
            return 0L;
        }
    }
}
