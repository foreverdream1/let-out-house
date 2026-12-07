package com.lethouse.agent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class KnowledgeBaseSaveRequest {
    @NotBlank(message = "知识库编码不能为空")
    @Pattern(regexp = "^[a-z][a-z0-9_]{1,63}$",message = "编码只能是小写字母开头，含小写字母/数字/下划线，2~64位")
    private String kbCode;

    @NotBlank(message = "知识库名称不能为空")
    @Size(max = 128,message = "名称不能超过128字")
    private String kbName;

    @Size(max = 512,message = "描述不超过512字")
    private String description;

    private String embeddingModel;

    private Integer status;
}
