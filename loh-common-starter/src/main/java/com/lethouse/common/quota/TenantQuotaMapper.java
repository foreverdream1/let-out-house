package com.lethouse.common.quota;


import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 租户配额的数据访问层（绕过租户拦截器，供定时任务与内部调用）。
 */
public interface TenantQuotaMapper extends BaseMapper<TenantQuota> {

    /**
     * 按租户查配额。参数显式传入、绕过租户拦截器：
     * 定时任务/内部调用没有 TenantContext，靠拦截器会抛 TenantMissingException。
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM tenant_quota WHERE tenant_id = #{tenantId} AND status = 1 LIMIT 1")
    TenantQuota selectByTenant(@Param("tenantId") Long tenantId);
}
