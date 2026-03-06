package com.roadinspection.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.roadinspection.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("inspection_task")
public class InspectionTask extends BaseEntity {
    private String taskName;
    private String taskCode;
    private Long roadId;
    private Long sectionId;
    private String taskType;
    private Long inspectorId;
    private String inspectorName;
    private LocalDate planDate;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private String weather;
    private BigDecimal temperature;
    private String remark;
}
