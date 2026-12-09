package com.lethouse.task.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
/**
 * QuotaSyncMapper 的数据访问层（MyBatis-Plus）。
 */
public interface QuotaSyncMapper {

    /** 跨租户聚合当日用量：必须绕过租户拦截器 */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT tenant_id AS tenantId, COALESCE(SUM(input_tokens + output_tokens),0) AS used " +
            "FROM token_usage_log WHERE created_at >= CURDATE() GROUP BY tenant_id")
    List<Map<String, Object>> sumTodayByTenant();

}
