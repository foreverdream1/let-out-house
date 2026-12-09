package com.lethouse.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lethouse.agent.dto.KnowledgeBaseResponse;
import com.lethouse.agent.dto.KnowledgeBaseSaveRequest;
import com.lethouse.agent.entity.KnowledgeBase;
import com.lethouse.agent.mapper.KnowledgeBaseMapper;
import com.lethouse.agent.service.KnowledgeBaseService;
import com.lethouse.common.context.TenantContext;
import com.lethouse.common.exception.BusinessException;
import com.lethouse.common.result.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
/**
 * KnowledgeBaseServiceImpl 的业务实现。
 */
public class KnowledgeBaseServiceImpl implements KnowledgeBaseService {

    private static final String DEFAULT_EMBEDDING_MODEL="BAAI/bge-m3";

    private static final Pattern KB_CODE=Pattern.compile("^[a-z][a-z0-9_]{1,63}$");

    private final KnowledgeBaseMapper knowledgeBaseMapper;

    @Override
    public Long create(KnowledgeBaseSaveRequest req) {
        if(!KB_CODE.matcher(req.getKbCode()).matches()){
            throw new BusinessException(400,"知识库编码不合法");
        }
        Long exists  =  knowledgeBaseMapper.selectCount(new LambdaQueryWrapper<KnowledgeBase>()
                .eq(KnowledgeBase::getKbCode, req.getKbCode()));
        if (exists!=null&&exists>0) {
            throw new BusinessException(400,"知识库编码已存在："+req.getKbCode());
        }
        KnowledgeBase kb  =  toBase(req);
        String history  =  knowledgeBaseMapper.selectCollectionNameHistory(
                TenantContext.getTenantId(), req.getKbCode()
        );
        if(StringUtils.hasText(history)){
            kb.setCollectionName(history);
            log.info("复用历史集合名：code={}，collection={}",req.getKbCode(),history);
        }
        try {
            knowledgeBaseMapper.insert(kb);
        }catch (DuplicateKeyException e){
            log.warn("知识库创建唯一键冲突：code={},collection={}",req.getKbCode(),kb.getCollectionName());
            throw new BusinessException(400,"知识库编码或集合名已存在，请更换编码后重试");
        }
        log.info("知识库创建成功：id={},code={},collection={}",kb.getId(),kb.getKbCode(),kb.getCollectionName());
        return kb.getId();
    }

    @Override
    public PageResult<KnowledgeBaseResponse> list(int pageNum, int pageSize, String keyword) {
        pageSize  =  Math.min(pageSize, 100);
        LambdaQueryWrapper<KnowledgeBase> qw  =  new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w->w.like(KnowledgeBase::getKbName,escapeLike(keyword))
                    .or()
                    .like(KnowledgeBase::getKbCode,escapeLike(keyword)));
        }
        qw.orderByDesc(KnowledgeBase::getId);
        Page<KnowledgeBase> page  =  new Page<>(pageNum, pageSize);
        Page<KnowledgeBase> result  =  knowledgeBaseMapper.selectPage(page, qw);
        return PageResult.of(result.convert(this::toResponse));
    }



    @Override
    public KnowledgeBaseResponse detail(Long kbId) {
        return toResponse(getOrThrow(kbId));
    }

    @Override
    public void update(Long kbId, KnowledgeBaseSaveRequest req) {
        KnowledgeBase kb  =  getOrThrow(kbId);
        knowledgeBaseMapper.update(null,new LambdaUpdateWrapper<KnowledgeBase>()
                .eq(KnowledgeBase::getId,kbId)
                .set(KnowledgeBase::getKbName,req.getKbName())
                .set(KnowledgeBase::getDescription,req.getDescription())
                .set(req.getStatus()!=null,KnowledgeBase::getStatus,req.getStatus()));
        if (!kb.getKbCode().equals(req.getKbCode())) {
            log.debug("忽略kbCode修改请求：kbId={}，原值={}，请求值={}",kbId,kb.getKbCode(),req.getKbCode());
        }
    }

    @Override
    public void delete(Long kbId) {
        KnowledgeBase kb  =  getOrThrow(kbId);
        if (kb.getDocCount()!=null&&kb.getDocCount()>0) {
            throw new BusinessException(400,"该知识库下还有"+kb.getDocCount()+"个文档，请先删除文档");
        }
        knowledgeBaseMapper.deleteById(kbId);
        log.info("知识库已删除：id={}，code={}",kbId,kb.getKbCode());
    }

    private KnowledgeBase toBase(KnowledgeBaseSaveRequest req){
        KnowledgeBase kb  =  new KnowledgeBase();
        kb.setKbCode(req.getKbCode());
        kb.setKbName(req.getKbName());
        kb.setDescription(req.getDescription());
        kb.setEmbeddingModel(StringUtils.hasText(req.getEmbeddingModel())? req.getEmbeddingModel() : DEFAULT_EMBEDDING_MODEL);
        kb.setCollectionName("kb_"+ TenantContext.getTenantId()+"_"+req.getKbCode());
        kb.setDocCount(0);
        kb.setStatus(req.getStatus()==null?1: req.getStatus());
        return kb;
    }

    private KnowledgeBase getOrThrow(Long kbId){
        KnowledgeBase kb  =  knowledgeBaseMapper.selectById(kbId);
        if (kb==null) {
            throw new BusinessException(404,"知识库不存在");
        }
        return kb;
    }

    private KnowledgeBaseResponse toResponse(KnowledgeBase e) {
        KnowledgeBaseResponse r  =  new KnowledgeBaseResponse();
        r.setId(e.getId());
        r.setKbCode(e.getKbCode());
        r.setKbName(e.getKbName());
        r.setDescription(e.getDescription());
        r.setEmbeddingModel(e.getEmbeddingModel());
        r.setCollectionName(e.getCollectionName());
        r.setDocCount(e.getDocCount());
        r.setStatus(e.getStatus());
        r.setCreatedAt(e.getCreatedAt());
        return r;
    }

    private static String escapeLike(String kw){
        if(kw==null){
            return null;
        }
        return kw.replace("\\","\\\\")
                .replace("%","\\%")
                .replace("_","\\_");
    }
}
