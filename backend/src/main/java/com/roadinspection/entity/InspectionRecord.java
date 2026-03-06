package com.roadinspection.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.roadinspection.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("inspection_record")
public class InspectionRecord extends BaseEntity {
    private Long taskId;
    private Long roadId;
    private Long sectionId;
    private Long inspectorId;
    private String inspectorName;
    private LocalDateTime inspectionTime;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String stakeNumber;
    private String direction;
    private String imagePath;
    private String resultImagePath;
    private String videoPath;
    private String resultVideoPath;
    private Integer damageCount;
    private String damageLevel;
    private Integer alarmNeeded;
    private String detectionResult;
    private String remark;
    
    @TableField(exist = false)
    private List<DamageInfo> damages;
}
