package com.lethouse.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    /** 当前版本注册落在指定租户（前端默认 platform） */
    @NotBlank(message = "租户编码不能为空")
    private String tenantCode;

    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_]{2,31}$",
            message = "用户名需字母开头，可含字母/数字/下划线，3~32 位")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 64, message = "密码长度 8~64 位")
    private String password;

    @Size(max = 64, message = "昵称不超过 64 字")
    private String realName;

    @Email(message = "邮箱格式不正确")
    @Size(max  =  128)
    private String email;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
}
