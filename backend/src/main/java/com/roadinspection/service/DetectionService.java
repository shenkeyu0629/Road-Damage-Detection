package com.roadinspection.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.roadinspection.dto.DetectionRequestDTO;
import com.roadinspection.dto.DetectionResultDTO;
import com.roadinspection.entity.DamageInfo;
import com.roadinspection.entity.InspectionRecord;

import java.util.List;
import java.util.Map;

public interface DetectionService {
    DetectionResultDTO detectImage(DetectionRequestDTO requestDTO);
    List<DamageInfo> saveDetectionResults(Long recordId, List<Map<String, Object>> detections);
    InspectionRecord createInspectionRecord(DetectionResultDTO result, DetectionRequestDTO request);
}
