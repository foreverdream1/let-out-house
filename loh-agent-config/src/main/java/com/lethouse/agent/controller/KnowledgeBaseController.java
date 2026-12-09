package com.lethouse.agent.controller;

import com.lethouse.agent.dto.KnowledgeBaseResponse;
import com.lethouse.agent.dto.KnowledgeBaseSaveRequest;
import com.lethouse.agent.service.KnowledgeBaseService;
import com.lethouse.common.result.PageResult;
import com.lethouse.common.result.R;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
/**
 * 知识库接口：CRUD 与编码唯一性校验。
 */
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    @PostMapping
    public R<Long> create(@RequestBody @Valid KnowledgeBaseSaveRequest req){
        return R.ok(knowledgeBaseService.create(req));
    }

    @GetMapping("/list")
    public R<PageResult<KnowledgeBaseResponse>> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required  =  false) String keyword
    ){
        return R.ok(knowledgeBaseService.list(pageNum,pageSize,keyword));
    }

    @GetMapping("/{kbId}")
    public R<KnowledgeBaseResponse> detail(@PathVariable Long kbId){
        return R.ok(knowledgeBaseService.detail(kbId));
    }

    @PutMapping("/{kbId}")
    public R<Void> update(@PathVariable Long kbId,@RequestBody @Valid KnowledgeBaseSaveRequest req){
        knowledgeBaseService.update(kbId,req);
        return R.ok();
    }

    @DeleteMapping("/{kbId}")
    public R<Void> delete(@PathVariable Long kbId){
        knowledgeBaseService.delete(kbId);
        return R.ok();
    }
}
