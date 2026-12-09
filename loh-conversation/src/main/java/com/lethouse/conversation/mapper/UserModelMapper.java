package com.lethouse.conversation.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

@Mapper
/**
 * UserModelMapper 的数据访问层（MyBatis-Plus）。
 */
public interface UserModelMapper {

    /**
     * 查当前用户的私有模型端点（租户由拦截器追加）。
     * 只查自己的：user_id 由调用方从 JWT 上下文传入。
     */
    @Select("SELECT base_url AS baseUrl, api_key AS apiKey FROM user_model " +
            "WHERE user_id = #{userId} AND model_name = #{modelName} " +
            "AND status = 1 AND deleted = 0 LIMIT 1")
    Map<String, Object> selectEndpoint(@Param("userId") Long userId,
                                       @Param("modelName") String modelName);
}
