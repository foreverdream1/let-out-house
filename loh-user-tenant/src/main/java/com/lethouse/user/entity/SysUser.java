package com.lethouse.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser implements Serializable {
    @TableId(type  =  IdType.AUTO)
    private Long id;
    private String username;
    private String passwordHash;
    private String realName;
    private String email;
    private String phone;
    private Integer status;
    private Long deleted;
    private LocalDateTime lastLoginAt;
}
