package com.lethouse.agent.controller;

import com.lethouse.agent.dto.UserModelResponse;
import com.lethouse.agent.dto.UserModelSaveRequest;
import com.lethouse.agent.service.UserModelService;
import com.lethouse.common.result.R;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/model")
/**
 * 用户私有模型接口：模型名 + Base URL + API Key，仅对归属用户可见可用。
 */
public class UserModelController {

    private final UserModelService userModelService;

    @GetMapping("/list")
    public R<List<UserModelResponse>> list() {
        return R.ok(userModelService.list());
    }

    @PostMapping
    public R<Long> create(@RequestBody @Valid UserModelSaveRequest req) {
        return R.ok(userModelService.create(req));
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody @Valid UserModelSaveRequest req) {
        userModelService.update(id, req);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        userModelService.delete(id);
        return R.ok();
    }
}
