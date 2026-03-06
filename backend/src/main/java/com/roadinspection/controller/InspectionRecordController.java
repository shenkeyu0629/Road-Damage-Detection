package com.roadinspection.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.roadinspection.common.Result;
import com.roadinspection.entity.InspectionRecord;
import com.roadinspection.mapper.InspectionRecordMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "巡检记录管理")
@RestController
@RequestMapping("/inspection/record")
@RequiredArgsConstructor
public class InspectionRecordController {

    private final InspectionRecordMapper inspectionRecordMapper;

    @Operation(summary = "分页查询巡检记录列表")
    @GetMapping("/list")
    public Result<Page<InspectionRecord>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long taskId,
            @RequestParam(required = false) Long roadId,
            @RequestParam(required = false) String damageLevel) {
        
        Page<InspectionRecord> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<InspectionRecord> wrapper = new LambdaQueryWrapper<>();
        
        if (taskId != null) {
            wrapper.eq(InspectionRecord::getTaskId, taskId);
        }
        if (roadId != null) {
            wrapper.eq(InspectionRecord::getRoadId, roadId);
        }
        if (damageLevel != null && !damageLevel.isEmpty()) {
            wrapper.eq(InspectionRecord::getDamageLevel, damageLevel);
        }
        wrapper.eq(InspectionRecord::getDeleted, 0);
        wrapper.orderByDesc(InspectionRecord::getInspectionTime);
        
        return Result.success(inspectionRecordMapper.selectPage(pageParam, wrapper));
    }

    @Operation(summary = "获取巡检记录详情")
    @GetMapping("/{id}")
    public Result<InspectionRecord> getById(@PathVariable Long id) {
        return Result.success(inspectionRecordMapper.selectById(id));
    }

    @Operation(summary = "新增巡检记录")
    @PostMapping
    public Result<Void> save(@RequestBody InspectionRecord record) {
        inspectionRecordMapper.insert(record);
        return Result.success();
    }

    @Operation(summary = "更新巡检记录")
    @PutMapping
    public Result<Void> update(@RequestBody InspectionRecord record) {
        inspectionRecordMapper.updateById(record);
        return Result.success();
    }

    @Operation(summary = "删除巡检记录")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        inspectionRecordMapper.deleteById(id);
        return Result.success();
    }
}
