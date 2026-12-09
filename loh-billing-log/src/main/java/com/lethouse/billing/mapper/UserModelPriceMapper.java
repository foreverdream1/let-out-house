package com.lethouse.billing.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

@Mapper
/**
 * 私有模型单价查询，供计费在价目表缺失时兜底。
 */
public interface UserModelPriceMapper {
    /** 私有模型单价兜底：model_price 里没有该模型时用它（租户由拦截器追加） */
    @Select("SELECT input_price AS inputPrice, output_price AS outputPrice FROM user_model " +
            "WHERE user_id=#{userId} AND model_name=#{modelName} AND status=1 AND deleted=0 LIMIT 1")
    Map<String, Object> selectByUserAndModel(@Param("userId") Long userId,
                                             @Param("modelName") String modelName);
}
