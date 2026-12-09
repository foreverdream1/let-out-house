package com.lethouse.agent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserModelSaveRequest {
    @NotBlank(message = "模型标识不能为空")
    @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9._-]{0,127}$", message = "模型标识只能含字母数字点横线下划线")
    private String modelName;

    @Size(max  =  128)
    private String label;

    @NotBlank(message = "Base URL 不能为空")
    @Pattern(regexp = "^https?://.+", message = "Base URL 必须以 http(s):// 开头")
    private String baseUrl;

    /** 新建必填；编辑时留空表示不修改 */
    private String apiKey;

    /** 输入单价（元/百万 token），选填，默认 0 */
    private java.math.BigDecimal inputPrice;
    /** 输出单价（元/百万 token），选填，默认 0 */
    private java.math.BigDecimal outputPrice;

    private Integer status;
}
