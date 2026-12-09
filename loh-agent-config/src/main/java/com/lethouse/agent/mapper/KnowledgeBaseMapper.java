package com.lethouse.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lethouse.agent.entity.KnowledgeBase;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * KnowledgeBaseMapper 的数据访问层（MyBatis-Plus）。
 */
public interface KnowledgeBaseMapper extends BaseMapper<KnowledgeBase> {
    @Select("SELECT collection_name FROM knowledge_base WHERE tenant_id =#{tenantId} AND kb_code=#{kbCode} ORDER BY id DESC LIMIT 1")
    String selectCollectionNameHistory(@Param("tenantId") Long tenantId,@Param("kbCode") String kbCode);
}
