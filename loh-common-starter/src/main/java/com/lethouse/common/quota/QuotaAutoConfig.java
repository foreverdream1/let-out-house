package com.lethouse.common.quota;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * 配额守卫的自动装配。
 *
 * 只保留 @ConditionalOnClass：没引入 redis 的服务（如 billing）类加载不到，整段跳过。
 *
 * 这里**不能**加 @ConditionalOnBean(StringRedisTemplate.class)：
 * 被组件扫描的普通 @Configuration 在容器初始化早期就会评估条件，
 * 那时 RedisAutoConfiguration 还没注册 StringRedisTemplate，条件恒为 false，
 * 导致 QuotaGuard 装配不出来、启动直接失败。
 * 依赖是否就绪交给 @Bean 方法参数在实例化时解析即可。
 */
@Configuration
@ConditionalOnClass(StringRedisTemplate.class)
public class QuotaAutoConfig {
    @Bean
    @ConditionalOnMissingBean
    public QuotaGuard quotaGuard(StringRedisTemplate redis,TenantQuotaMapper tenantQuotaMapper){
        return new QuotaGuard(redis,tenantQuotaMapper);
    }
}
