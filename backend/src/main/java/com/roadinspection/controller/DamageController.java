package com.roadinspection.controller;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.roadinspection.common.Result;
import com.roadinspection.dto.DetectionRequestDTO;
import com.roadinspection.dto.DetectionResultDTO;
import com.roadinspection.entity.AlarmInfo;
import com.roadinspection.entity.DamageInfo;
import com.roadinspection.entity.InspectionRecord;
import com.roadinspection.mapper.AlarmInfoMapper;
import com.roadinspection.mapper.DamageInfoMapper;
import com.roadinspection.mapper.InspectionRecordMapper;
import com.roadinspection.service.DetectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Tag(name = "病害检测")
@RestController
@RequestMapping("/damage")
@RequiredArgsConstructor
public class DamageController {

    private final DetectionService detectionService;
    private final InspectionRecordMapper inspectionRecordMapper;
    private final DamageInfoMapper damageInfoMapper;
    private final AlarmInfoMapper alarmInfoMapper;

    @Operation(summary = "执行病害检测")
    @PostMapping("/detect")
    public Result<DetectionResultDTO> detect(@RequestBody DetectionRequestDTO request) {
        DetectionResultDTO result = detectionService.detectImage(request);
        return Result.success(result);
    }

    @Operation(summary = "检测并保存记录")
    @PostMapping("/detect-and-save")
    public Result<InspectionRecord> detectAndSave(@RequestBody DetectionRequestDTO request) {
        DetectionResultDTO result = detectionService.detectImage(request);
        InspectionRecord record = detectionService.createInspectionRecord(result, request);
        return Result.success(record);
    }

    @Operation(summary = "分页查询巡检记录")
    @GetMapping("/record/list")
    public Result<Page<InspectionRecord>> recordList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long roadId,
            @RequestParam(required = false) Long taskId,
            @RequestParam(required = false) String damageLevel) {
        
        Page<InspectionRecord> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<InspectionRecord> wrapper = new LambdaQueryWrapper<>();
        
        if (roadId != null) {
            wrapper.eq(InspectionRecord::getRoadId, roadId);
        }
        if (taskId != null) {
            wrapper.eq(InspectionRecord::getTaskId, taskId);
        }
        if (damageLevel != null && !damageLevel.isEmpty()) {
            wrapper.eq(InspectionRecord::getDamageLevel, damageLevel);
        }
        wrapper.eq(InspectionRecord::getDeleted, 0);
        wrapper.orderByDesc(InspectionRecord::getInspectionTime);
        
        return Result.success(inspectionRecordMapper.selectPage(pageParam, wrapper));
    }

    @Operation(summary = "获取巡检记录详情")
    @GetMapping("/record/{id}")
    public Result<InspectionRecord> getRecordById(@PathVariable Long id) {
        return Result.success(inspectionRecordMapper.selectById(id));
    }

    @Operation(summary = "分页查询病害列表")
    @GetMapping("/list")
    public Result<Page<DamageInfo>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long roadId,
            @RequestParam(required = false) String damageType,
            @RequestParam(required = false) String damageLevel,
            @RequestParam(required = false) String status) {
        
        Page<DamageInfo> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<DamageInfo> wrapper = new LambdaQueryWrapper<>();
        
        if (roadId != null) {
            wrapper.eq(DamageInfo::getRoadId, roadId);
        }
        if (damageType != null && !damageType.isEmpty()) {
            wrapper.eq(DamageInfo::getDamageType, damageType);
        }
        if (damageLevel != null && !damageLevel.isEmpty()) {
            wrapper.eq(DamageInfo::getDamageLevel, damageLevel);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(DamageInfo::getStatus, status);
        }
        wrapper.eq(DamageInfo::getDeleted, 0);
        wrapper.orderByDesc(DamageInfo::getCreateTime);
        
        return Result.success(damageInfoMapper.selectPage(pageParam, wrapper));
    }

    @Operation(summary = "获取病害详情")
    @GetMapping("/{id}")
    public Result<DamageInfo> getById(@PathVariable Long id) {
        return Result.success(damageInfoMapper.selectById(id));
    }

    @Operation(summary = "更新病害状态")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        DamageInfo damage = damageInfoMapper.selectById(id);
        if (damage != null) {
            damage.setStatus(status);
            damageInfoMapper.updateById(damage);
        }
        return Result.success();
    }

    @Operation(summary = "获取记录下的病害列表")
    @GetMapping("/record/{recordId}/damages")
    public Result<List<DamageInfo>> getDamagesByRecord(@PathVariable Long recordId) {
        LambdaQueryWrapper<DamageInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DamageInfo::getRecordId, recordId);
        return Result.success(damageInfoMapper.selectList(wrapper));
    }

    @Operation(summary = "保存检测结果")
    @PostMapping("/save-result")
    public Result<InspectionRecord> saveDetectionResult(@RequestBody Map<String, Object> data) {
        Long taskId = data.get("taskId") != null ? Long.valueOf(data.get("taskId").toString()) : null;
        Long roadId = data.get("roadId") != null ? Long.valueOf(data.get("roadId").toString()) : null;
        Long sectionId = data.get("sectionId") != null ? Long.valueOf(data.get("sectionId").toString()) : null;
        String imagePath = (String) data.get("imagePath");
        String resultImagePath = (String) data.get("resultImagePath");
        List<Map<String, Object>> detections = (List<Map<String, Object>>) data.get("detections");
        Map<String, Object> summary = (Map<String, Object>) data.get("summary");
        
        InspectionRecord record = new InspectionRecord();
        record.setTaskId(taskId);
        record.setRoadId(roadId);
        record.setSectionId(sectionId);
        record.setImagePath(imagePath);
        record.setResultImagePath(resultImagePath);
        record.setInspectionTime(LocalDateTime.now());
        
        int totalCount = detections != null ? detections.size() : 0;
        int severeCount = 0;
        int moderateCount = 0;
        int minorCount = 0;
        
        if (detections != null) {
            for (Map<String, Object> det : detections) {
                String level = (String) det.get("level");
                if ("severe".equals(level)) severeCount++;
                else if ("moderate".equals(level)) moderateCount++;
                else minorCount++;
            }
        }
        
        record.setDamageCount(totalCount);
        record.setDamageLevel(severeCount > 0 ? "严重" : (moderateCount > 0 ? "中等" : "轻微"));
        inspectionRecordMapper.insert(record);
        
        if (detections != null) {
            for (int i = 0; i < detections.size(); i++) {
                Map<String, Object> det = detections.get(i);
                DamageInfo damage = new DamageInfo();
                damage.setRecordId(record.getId());
                damage.setTaskId(taskId);
                damage.setRoadId(roadId);
                damage.setSectionId(sectionId);
                damage.setDamageType((String) det.get("class_name"));
                damage.setDamageLevel("severe".equals(det.get("level")) ? "严重" : 
                    ("moderate".equals(det.get("level")) ? "中等" : "轻微"));
                damage.setConfidence(Double.valueOf(det.get("confidence").toString()));
                damage.setImagePath(imagePath);
                damage.setResultImagePath(resultImagePath);
                
                Map<String, Object> bbox = (Map<String, Object>) det.get("bbox");
                if (bbox != null) {
                    damage.setPositionX(Double.valueOf(bbox.get("x1").toString()).intValue());
                    damage.setPositionY(Double.valueOf(bbox.get("y1").toString()).intValue());
                    damage.setWidth(Double.valueOf(bbox.get("x2").toString()).intValue() - damage.getPositionX());
                    damage.setHeight(Double.valueOf(bbox.get("y2").toString()).intValue() - damage.getPositionY());
                }
                
                damage.setStatus("pending");
                damageInfoMapper.insert(damage);
            }
        }
        
        if (severeCount > 0) {
            AlarmInfo alarm = new AlarmInfo();
            alarm.setAlarmCode("ALM" + IdUtil.getSnowflakeNextIdStr());
            alarm.setTaskId(taskId);
            alarm.setRoadId(roadId);
            alarm.setSectionId(sectionId);
            alarm.setAlarmType("damage_detected");
            alarm.setAlarmLevel("severe");
            alarm.setAlarmReason(String.format("检测到%d处严重病害，%d处中等病害，%d处轻微病害", severeCount, moderateCount, minorCount));
            alarm.setImagePath(imagePath);
            alarm.setResultImagePath(resultImagePath);
            alarm.setStatus("pending");
            alarmInfoMapper.insert(alarm);
        }
        
        return Result.success(record);
    }
}
