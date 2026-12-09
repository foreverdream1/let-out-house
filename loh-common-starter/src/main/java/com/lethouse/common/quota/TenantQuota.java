package com.lethouse.common.quota;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("tenant_quota")
public class TenantQuota {
    @TableId(type  =  IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long dailyTokenQuota;
    private Integer hourlyUploadLimit;
    private Integer dailyUploadLimit;
    private Integer singleFileMaxMb;
    private Integer status;
}
