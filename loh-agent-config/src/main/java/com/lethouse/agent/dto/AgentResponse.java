package com.lethouse.agent.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class AgentResponse {

    private Long agentId;
    private String agentName;
    private String description;
    private String systemPrompt;
    private String modelName;
    /** 自定义 Base URL（原文可回显） */
    private String baseUrl;
    /** 已配置的 Key 掩码，如 sk-a****wxyz；未配置为 null */
    private String apiKeyMask;
    /** 是否已单独配置 Key（前端用于占位提示） */
    private Boolean hasApiKey;
    private Boolean ragEnable;
    private Integer maxToken;
    private BigDecimal temperature;
    private Integer topK;
    private Integer Status;
    private List<Long> knowledgeBaseIds;
    private LocalDateTime createdAt;
}
