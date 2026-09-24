package com.coldchain.food.controller;

import com.coldchain.common.PageResult;
import com.coldchain.common.Result;
import com.coldchain.food.entity.LogisticsNode;
import com.coldchain.food.service.NodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 物流节点管理
 */
@RestController
@RequestMapping("/api/food/node")
@RequiredArgsConstructor
public class NodeController {

    private final NodeService nodeService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('food:node:list')")
    public Result<PageResult<LogisticsNode>> page(@RequestParam(defaultValue = "1") int current,
                                                  @RequestParam(defaultValue = "10") int size,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) Integer status) {
        return Result.success(nodeService.page(current, size, keyword, status));
    }

    @GetMapping("/chain")
    @PreAuthorize("hasAuthority('food:node:list')")
    public Result<List<LogisticsNode>> chain() {
        return Result.success(nodeService.chain());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('food:node:add')")
    public Result<Void> create(@RequestBody LogisticsNode node) {
        nodeService.create(node);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('food:node:edit')")
    public Result<Void> update(@RequestBody LogisticsNode node) {
        nodeService.update(node);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('food:node:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        nodeService.delete(id);
        return Result.success();
    }
}
