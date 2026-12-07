package com.lethouse.agent.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KnowledgeBaseResponse {
    private Long id;
    private String kbCode;
    private String kbName;
    private String description;
    private String embeddingModel;
    private String collectionName;
    private Integer docCount;
    private Integer status;
    private LocalDateTime createdAt;
}
