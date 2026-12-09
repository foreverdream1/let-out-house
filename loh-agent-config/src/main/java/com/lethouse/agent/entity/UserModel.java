package com.lethouse.agent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("user_model")
public class UserModel {
    @TableId(type  =  IdType.AUTO)
    private Long id;
    private Long userId;
    private String modelName;
    private String label;
    private String baseUrl;
    private String apiKey;
    private java.math.BigDecimal inputPrice;
    private java.math.BigDecimal outputPrice;
    private Integer status;
    private Long deleted;
}
