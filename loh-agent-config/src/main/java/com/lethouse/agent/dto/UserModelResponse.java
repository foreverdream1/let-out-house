package com.lethouse.agent.dto;

import lombok.Data;

@Data
public class UserModelResponse {
    private Long id;
    private String modelName;
    private String label;
    private String baseUrl;
    /** 掩码，如 sk-a****wxyz */
    private String apiKeyMask;
    private java.math.BigDecimal inputPrice;
    private java.math.BigDecimal outputPrice;
    private Integer status;
}
