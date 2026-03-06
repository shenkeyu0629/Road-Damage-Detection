package com.roadinspection.controller;

import com.roadinspection.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Tag(name = "角色管理")
@RestController
@RequestMapping("/role")
@RequiredArgsConstructor
public class RoleController {

    @Operation(summary = "获取角色列表")
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list() {
        List<Map<String, Object>> roles = new ArrayList<>();
        
        Map<String, Object> adminRole = new HashMap<>();
        adminRole.put("code", "admin");
        adminRole.put("name", "管理员");
        adminRole.put("description", "拥有系统最高管理权限，负责用户账户的创建与禁用、角色权限的分配、审核流程的配置以及操作日志的审计。");
        adminRole.put("permissions", Arrays.asList("user:manage", "role:manage", "audit:manage", "log:manage", "detect:manage", "alarm:manage", "statistics:view", "record:manage"));
        adminRole.put("userCount", 1);
        roles.add(adminRole);
        
        Map<String, Object> reviewerRole = new HashMap<>();
        reviewerRole.put("code", "reviewer");
        reviewerRole.put("name", "审核员");
        reviewerRole.put("description", "承担病害标注的审核工作，对自动识别结果进行确认、修正或驳回，并根据审核后的数据提出养护策略建议。");
        reviewerRole.put("permissions", Arrays.asList("detect:view", "audit:execute", "alarm:manage", "statistics:view", "record:view"));
        reviewerRole.put("userCount", 0);
        roles.add(reviewerRole);
        
        Map<String, Object> inspectorRole = new HashMap<>();
        inspectorRole.put("code", "inspector");
        inspectorRole.put("name", "巡检员");
        inspectorRole.put("description", "主要负责道路图像的采集与上传，可以查看由系统自动检测的病害结果，但无权对检测数据进行修改或审核。");
        inspectorRole.put("permissions", Arrays.asList("detect:upload", "detect:view", "statistics:view"));
        inspectorRole.put("userCount", 0);
        roles.add(inspectorRole);
        
        return Result.success(roles);
    }

    @Operation(summary = "获取角色详情")
    @GetMapping("/{code}")
    public Result<Map<String, Object>> getByCode(@PathVariable String code) {
        Map<String, Object> role = new HashMap<>();
        
        switch (code) {
            case "admin":
                role.put("code", "admin");
                role.put("name", "管理员");
                role.put("description", "拥有系统最高管理权限，负责用户账户的创建与禁用、角色权限的分配、审核流程的配置以及操作日志的审计。");
                role.put("permissions", Arrays.asList("user:manage", "role:manage", "audit:manage", "log:manage", "detect:manage", "alarm:manage", "statistics:view", "record:manage"));
                break;
            case "reviewer":
                role.put("code", "reviewer");
                role.put("name", "审核员");
                role.put("description", "承担病害标注的审核工作，对自动识别结果进行确认、修正或驳回，并根据审核后的数据提出养护策略建议。");
                role.put("permissions", Arrays.asList("detect:view", "audit:execute", "alarm:manage", "statistics:view", "record:view"));
                break;
            case "inspector":
                role.put("code", "inspector");
                role.put("name", "巡检员");
                role.put("description", "主要负责道路图像的采集与上传，可以查看由系统自动检测的病害结果，但无权对检测数据进行修改或审核。");
                role.put("permissions", Arrays.asList("detect:upload", "detect:view", "statistics:view"));
                break;
            default:
                return Result.error(404, "角色不存在");
        }
        
        return Result.success(role);
    }

    @Operation(summary = "更新角色")
    @PutMapping("/{code}")
    public Result<Void> update(@PathVariable String code, @RequestBody Map<String, Object> data) {
        return Result.success();
    }
}
