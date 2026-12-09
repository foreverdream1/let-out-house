package com.lethouse.agent.service;

import com.lethouse.agent.dto.KnowledgeBaseResponse;
import com.lethouse.agent.dto.KnowledgeBaseSaveRequest;
import com.lethouse.common.result.PageResult;

import java.util.List;

/**
 * KnowledgeBaseService 的业务接口。
 */
public interface KnowledgeBaseService {

    Long create(KnowledgeBaseSaveRequest req);

    PageResult<KnowledgeBaseResponse> list(int pageNum,int pageSize,String keyword);

    KnowledgeBaseResponse detail(Long kbId);

    void update(Long kbId,KnowledgeBaseSaveRequest req);

    void delete(Long kbId);
}
