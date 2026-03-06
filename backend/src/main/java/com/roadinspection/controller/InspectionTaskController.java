package com.roadinspection.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.roadinspection.common.Result;
import com.roadinspection.entity.InspectionTask;
import com.roadinspection.mapper.InspectionTaskMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "巡检任务管理")
@RestController
@RequestMapping("/inspection/task")
@RequiredArgsConstructor
public class InspectionTaskController {

    private final InspectionTaskMapper inspectionTaskMapper;

    @Operation(summary = "分页查询任务列表")
    @GetMapping("/list")
    public Result<Page<InspectionTask>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long roadId,
            @RequestParam(required = false) LocalDate planDate) {
        
        Page<InspectionTask> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<InspectionTask> wrapper = new LambdaQueryWrapper<>();
        
        if (status != null && !status.isEmpty()) {
            wrapper.eq(InspectionTask::getStatus, status);
        }
        if (roadId != null) {
            wrapper.eq(InspectionTask::getRoadId, roadId);
        }
        if (planDate != null) {
            wrapper.eq(InspectionTask::getPlanDate, planDate);
        }
        wrapper.eq(InspectionTask::getDeleted, 0);
        wrapper.orderByDesc(InspectionTask::getCreateTime);
        
        return Result.success(inspectionTaskMapper.selectPage(pageParam, wrapper));
    }

    @Operation(summary = "获取任务详情")
    @GetMapping("/{id}")
    public Result<InspectionTask> getById(@PathVariable Long id) {
        return Result.success(inspectionTaskMapper.selectById(id));
    }

    @Operation(summary = "新增任务")
    @PostMapping
    public Result<Void> save(@RequestBody InspectionTask task) {
        task.setStatus("pending");
        inspectionTaskMapper.insert(task);
        return Result.success();
    }

    @Operation(summary = "更新任务")
    @PutMapping
    public Result<Void> update(@RequestBody InspectionTask task) {
        inspectionTaskMapper.updateById(task);
        return Result.success();
    }

    @Operation(summary = "删除任务")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        inspectionTaskMapper.deleteById(id);
        return Result.success();
    }

    @Operation(summary = "开始任务")
    @PutMapping("/{id}/start")
    public Result<Void> startTask(@PathVariable Long id) {
        InspectionTask task = inspectionTaskMapper.selectById(id);
        if (task != null) {
            task.setStatus("in_progress");
            inspectionTaskMapper.updateById(task);
        }
        return Result.success();
    }

    @Operation(summary = "完成任务")
    @PutMapping("/{id}/complete")
    public Result<Void> completeTask(@PathVariable Long id) {
        InspectionTask task = inspectionTaskMapper.selectById(id);
        if (task != null) {
            task.setStatus("completed");
            inspectionTaskMapper.updateById(task);
        }
        return Result.success();
    }

    @Operation(summary = "获取待执行任务列表")
    @GetMapping("/pending")
    public Result<List<InspectionTask>> getPendingTasks() {
        LambdaQueryWrapper<InspectionTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(InspectionTask::getStatus, "pending");
        wrapper.eq(InspectionTask::getDeleted, 0);
        wrapper.orderByAsc(InspectionTask::getPlanDate);
        return Result.success(inspectionTaskMapper.selectList(wrapper));
    }
}
