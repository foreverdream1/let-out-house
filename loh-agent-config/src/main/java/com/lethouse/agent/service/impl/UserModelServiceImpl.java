package com.lethouse.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lethouse.agent.dto.UserModelResponse;
import com.lethouse.agent.dto.UserModelSaveRequest;
import com.lethouse.agent.entity.UserModel;
import com.lethouse.agent.mapper.UserModelMapper;
import com.lethouse.agent.service.UserModelService;
import com.lethouse.common.context.TenantContext;
import com.lethouse.common.exception.BusinessException;
import com.lethouse.common.security.SecretCipher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
/**
 * 私有模型实现：Key 用 AES-GCM 加密入库、响应只回掩码；按 (租户, 用户) 隔离。
 */
public class UserModelServiceImpl implements UserModelService {

    private final UserModelMapper userModelMapper;
    private final SecretCipher secretCipher;

    @Override
    public List<UserModelResponse> list() {
        // tenant 由拦截器追加；user_id 显式过滤，保证"他人不可见"
        List<UserModel> rows  =  userModelMapper.selectList(new LambdaQueryWrapper<UserModel>()
                .eq(UserModel::getUserId, TenantContext.getUserId())
                .orderByDesc(UserModel::getId));
        return rows.stream().map(this::toResponse).toList();
    }

    @Override
    public Long create(UserModelSaveRequest req) {
        if (!StringUtils.hasText(req.getApiKey())) {
            throw new BusinessException(400, "新建模型必须填写 API Key");
        }
        Long exists  =  userModelMapper.selectCount(new LambdaQueryWrapper<UserModel>()
                .eq(UserModel::getUserId, TenantContext.getUserId())
                .eq(UserModel::getModelName, req.getModelName()));
        if (exists != null && exists > 0) {
            throw new BusinessException(400, "模型标识已存在：" + req.getModelName());
        }

        UserModel m  =  new UserModel();
        m.setUserId(TenantContext.getUserId());
        m.setModelName(req.getModelName().trim());
        m.setLabel(req.getLabel());
        m.setBaseUrl(req.getBaseUrl().trim());
        m.setApiKey(secretCipher.encrypt(req.getApiKey().trim()));
        m.setInputPrice(req.getInputPrice() == null ? java.math.BigDecimal.ZERO : req.getInputPrice());
        m.setOutputPrice(req.getOutputPrice() == null ? java.math.BigDecimal.ZERO : req.getOutputPrice());
        m.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        try {
            userModelMapper.insert(m);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(400, "模型标识已存在：" + req.getModelName());
        }
        log.info("私有模型创建：userId={}, model={}", m.getUserId(), m.getModelName());
        return m.getId();
    }

    @Override
    public void update(Long id, UserModelSaveRequest req) {
        UserModel m  =  getOwnedOrThrow(id);
        if (!m.getModelName().equals(req.getModelName())) {
            throw new BusinessException(400, "模型标识创建后不可修改");
        }
        LambdaUpdateWrapper<UserModel> uw  =  new LambdaUpdateWrapper<UserModel>()
                .eq(UserModel::getId, id)
                .set(UserModel::getLabel, req.getLabel())
                .set(UserModel::getBaseUrl, req.getBaseUrl().trim())
                .set(req.getStatus() != null, UserModel::getStatus, req.getStatus())
                .set(UserModel::getInputPrice, req.getInputPrice() == null ? java.math.BigDecimal.ZERO : req.getInputPrice())
                .set(UserModel::getOutputPrice, req.getOutputPrice() == null ? java.math.BigDecimal.ZERO : req.getOutputPrice());
        // key 留空 = 不修改；有值 = 覆盖
        if (StringUtils.hasText(req.getApiKey())) {
            uw.set(UserModel::getApiKey, secretCipher.encrypt(req.getApiKey().trim()));
        }
        userModelMapper.update(null, uw);
    }

    @Override
    public void delete(Long id) {
        getOwnedOrThrow(id);
        userModelMapper.deleteById(id);   // 逻辑删除，deleted=id
    }

    /** 只能操作自己的模型：id 命中但 userId 不符时按"不存在"处理，不泄露他人数据 */
    private UserModel getOwnedOrThrow(Long id) {
        UserModel m  =  userModelMapper.selectById(id);
        if (m == null || !TenantContext.getUserId().equals(m.getUserId())) {
            throw new BusinessException(404, "模型不存在");
        }
        return m;
    }

    private UserModelResponse toResponse(UserModel m) {
        UserModelResponse r  =  new UserModelResponse();
        r.setId(m.getId());
        r.setModelName(m.getModelName());
        r.setLabel(m.getLabel());
        r.setBaseUrl(m.getBaseUrl());
        r.setApiKeyMask(secretCipher.mask(m.getApiKey()));
        r.setInputPrice(m.getInputPrice());
        r.setOutputPrice(m.getOutputPrice());
        r.setStatus(m.getStatus());
        return r;
    }
}
