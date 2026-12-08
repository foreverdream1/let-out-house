package com.lethouse.agent.service;

import com.lethouse.agent.dto.UserModelResponse;
import com.lethouse.agent.dto.UserModelSaveRequest;

import java.util.List;

/** 用户私有模型：所有方法只作用于当前登录用户 */
public interface UserModelService {
    List<UserModelResponse> list();

    Long create(UserModelSaveRequest req);

    void update(Long id, UserModelSaveRequest req);

    void delete(Long id);
}
