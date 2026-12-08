package com.lethouse.common.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class QuotaVO {
    private Long dailyTokenQuota;
    private Long usedTokens;
    private Long remainTokens;
    private LocalDateTime resetAt;
    private Integer hourlyUploadLimit;
    private Integer dailyUploadLimit;
    private Integer singleFileMaxMb;

}

