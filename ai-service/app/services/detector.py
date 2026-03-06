from __future__ import annotations

import os
import cv2
import numpy as np
from pathlib import Path
from typing import Any
from datetime import datetime
import json
import torch
from ultralytics import YOLO

from app.core.config import (
    MODEL_PATH, DAMAGE_CLASSES, DAMAGE_LEVELS, ALARM_THRESHOLDS,
    UPLOAD_DIR, RESULT_DIR
)


class DamageDetector:
    _instance = None
    _model = None
    
    def __new__(cls):
        if cls._instance is None:
            cls._instance = super().__new__(cls)
        return cls._instance
    
    def __init__(self):
        if self._model is None:
            self.load_model()
    
    def load_model(self, model_path: str = None):
        model_path = model_path or MODEL_PATH
        if os.path.exists(model_path):
            self._model = YOLO(model_path)
            print(f"Model loaded from {model_path}")
        else:
            self._model = YOLO("yolov8n.pt")
            print(f"Pre-trained model loaded (yolov8n.pt)")
    
    @property
    def model(self):
        return self._model
    
    def detect(self, image_path: str, conf_threshold: float = 0.25) -> Dict[str, Any]:
        if self._model is None:
            raise RuntimeError("Model not loaded")
        
        results = self._model(image_path, conf=conf_threshold, verbose=False)
        
        image = cv2.imread(image_path)
        if image is None:
            raise ValueError(f"Cannot read image: {image_path}")
        
        image_height, image_width = image.shape[:2]
        total_image_area = image_width * image_height
        
        detections = []
        damage_summary = {
            "total_count": 0,
            "total_area": 0,
            "by_class": {},
            "by_level": {"minor": 0, "moderate": 0, "severe": 0, "none": 0},
        }
        
        for result in results:
            boxes = result.boxes
            if boxes is None:
                continue
            
            for i, box in enumerate(boxes):
                x1, y1, x2, y2 = box.xyxy[0].cpu().numpy()
                confidence = float(box.conf[0])
                class_id = int(box.cls[0])
                
                class_info = DAMAGE_CLASSES.get(class_id, {
                    "name": f"未知类型{class_id}",
                    "name_en": f"Unknown{class_id}",
                    "level": "minor"
                })
                
                area = int((x2 - x1) * (y2 - y1))
                area_ratio = area / total_image_area
                
                detection = {
                    "id": i,
                    "class_id": class_id,
                    "class_name": class_info["name"],
                    "class_name_en": class_info["name_en"],
                    "level": class_info["level"],
                    "level_info": DAMAGE_LEVELS.get(class_info["level"], DAMAGE_LEVELS["minor"]),
                    "confidence": round(confidence, 4),
                    "bbox": {
                        "x1": int(x1),
                        "y1": int(y1),
                        "x2": int(x2),
                        "y2": int(y2),
                    },
                    "area": area,
                    "area_ratio": round(area_ratio, 6),
                }
                detections.append(detection)
                
                damage_summary["total_count"] += 1
                damage_summary["total_area"] += area
                
                class_key = str(class_id)
                if class_key not in damage_summary["by_class"]:
                    damage_summary["by_class"][class_key] = {
                        "name": class_info["name"],
                        "count": 0,
                        "total_area": 0,
                    }
                damage_summary["by_class"][class_key]["count"] += 1
                damage_summary["by_class"][class_key]["total_area"] += area
                damage_summary["by_level"][class_info["level"]] += 1
        
        damage_summary["total_area_ratio"] = round(
            damage_summary["total_area"] / total_image_area, 6
        ) if total_image_area > 0 else 0
        
        overall_level, alarm_needed, alarm_info = self._evaluate_damage_level(
            damage_summary
        )
        
        return {
            "image_path": image_path,
            "image_width": image_width,
            "image_height": image_height,
            "detections": detections,
            "damage_summary": damage_summary,
            "overall_level": overall_level,
            "alarm_needed": alarm_needed,
            "alarm_info": alarm_info,
            "detection_time": datetime.now().isoformat(),
        }
    
    def _evaluate_damage_level(self, summary: dict) -> tuple:
        overall_score = 0
        alarm_reasons = []
        
        if summary["by_level"]["severe"] >= ALARM_THRESHOLDS["severe_count"]:
            overall_score = 3
            alarm_reasons.append(f"发现{summary['by_level']['severe']}处严重病害")
        
        if summary["by_level"]["moderate"] >= ALARM_THRESHOLDS["moderate_count"]:
            if overall_score < 2:
                overall_score = 2
            alarm_reasons.append(f"发现{summary['by_level']['moderate']}处中等病害")
        
        if summary["total_area_ratio"] >= ALARM_THRESHOLDS["total_damage_area_ratio"]:
            if overall_score < 2:
                overall_score = 2
            alarm_reasons.append(f"病害总面积占比{summary['total_area_ratio']*100:.2f}%")
        
        if overall_score == 0 and summary["total_count"] > 0:
            overall_score = 1
        elif summary["total_count"] == 0:
            overall_score = 0
        
        level_names = {0: "none", 1: "minor", 2: "moderate", 3: "severe"}
        overall_level = level_names.get(overall_score, "minor")
        
        alarm_needed = len(alarm_reasons) > 0
        alarm_info = {
            "reasons": alarm_reasons,
            "recommendation": DAMAGE_LEVELS[overall_level]["description"] if overall_level != "none" else "路况良好"
        }
        
        return overall_level, alarm_needed, alarm_info
    
    def draw_detections(
        self, 
        image_path: str, 
        detections: list[dict], 
        output_path: str | None = None
    ) -> str:
        image = cv2.imread(image_path)
        if image is None:
            raise ValueError(f"Cannot read image: {image_path}")
        
        for det in detections:
            bbox = det["bbox"]
            level_info = det["level_info"]
            
            color = self._hex_to_bgr(level_info["color"])
            
            x1, y1, x2, y2 = bbox["x1"], bbox["y1"], bbox["x2"], bbox["y2"]
            cv2.rectangle(image, (x1, y1), (x2, y2), color, 2)
            
            label = f"{det['class_name']} {det['confidence']:.2f}"
            
            font = cv2.FONT_HERSHEY_SIMPLEX
            font_scale = 0.6
            thickness = 2
            
            (text_width, text_height), baseline = cv2.getTextSize(
                label, font, font_scale, thickness
            )
            
            cv2.rectangle(
                image, 
                (x1, y1 - text_height - 10), 
                (x1 + text_width + 10, y1), 
                color, 
                -1
            )
            
            cv2.putText(
                image, label, (x1 + 5, y1 - 5),
                font, font_scale, (255, 255, 255), thickness
            )
            
            area_text = f"面积: {det['area']}px"
            cv2.putText(
                image, area_text, (x1, y2 + 20),
                font, 0.5, color, 1
            )
        
        if output_path is None:
            filename = Path(image_path).stem
            output_path = str(RESULT_DIR / f"{filename}_result.jpg")
        
        cv2.imwrite(output_path, image)
        return output_path
    
    def _hex_to_bgr(self, hex_color: str) -> tuple:
        hex_color = hex_color.lstrip('#')
        r, g, b = tuple(int(hex_color[i:i+2], 16) for i in (0, 2, 4))
        return (b, g, r)
    
    def detect_video(
        self, 
        video_path: str, 
        output_path: str | None = None,
        conf_threshold: float = 0.25,
        frame_interval: int = 30
    ) -> dict[str, Any]:
        cap = cv2.VideoCapture(video_path)
        if not cap.isOpened():
            raise ValueError(f"Cannot open video: {video_path}")
        
        fps = int(cap.get(cv2.CAP_PROP_FPS))
        total_frames = int(cap.get(cv2.CAP_PROP_FRAME_COUNT))
        width = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH))
        height = int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT))
        
        if output_path is None:
            filename = Path(video_path).stem
            output_path = str(RESULT_DIR / f"{filename}_result.mp4")
        
        fourcc = cv2.VideoWriter_fourcc(*'mp4v')
        out = cv2.VideoWriter(output_path, fourcc, fps, (width, height))
        
        all_detections = []
        frame_count = 0
        processed_frames = 0
        
        while True:
            ret, frame = cap.read()
            if not ret:
                break
            
            if frame_count % frame_interval == 0:
                temp_path = str(UPLOAD_DIR / f"temp_frame_{frame_count}.jpg")
                cv2.imwrite(temp_path, frame)
                
                result = self.detect(temp_path, conf_threshold)
                
                if result["detections"]:
                    all_detections.append({
                        "frame": frame_count,
                        "time": frame_count / fps,
                        "detections": result["detections"],
                        "overall_level": result["overall_level"],
                    })
                
                annotated_frame = self._draw_on_frame(frame, result["detections"])
                out.write(annotated_frame)
                processed_frames += 1
                
                os.remove(temp_path)
            else:
                out.write(frame)
            
            frame_count += 1
        
        cap.release()
        out.release()
        
        summary = self._summarize_video_detections(all_detections)
        
        return {
            "video_path": video_path,
            "output_path": output_path,
            "total_frames": total_frames,
            "processed_frames": processed_frames,
            "fps": fps,
            "duration": total_frames / fps,
            "all_detections": all_detections,
            "summary": summary,
            "detection_time": datetime.now().isoformat(),
        }
    
    def _draw_on_frame(self, frame: np.ndarray, detections: list[dict]) -> np.ndarray:
        for det in detections:
            bbox = det["bbox"]
            level_info = det["level_info"]
            color = self._hex_to_bgr(level_info["color"])
            
            x1, y1, x2, y2 = bbox["x1"], bbox["y1"], bbox["x2"], bbox["y2"]
            cv2.rectangle(frame, (x1, y1), (x2, y2), color, 2)
            
            label = f"{det['class_name']}"
            cv2.putText(
                frame, label, (x1, y1 - 5),
                cv2.FONT_HERSHEY_SIMPLEX, 0.5, color, 1
            )
        
        return frame
    
    def _summarize_video_detections(self, all_detections: list[dict]) -> dict:
        summary = {
            "total_detections": 0,
            "frames_with_damage": len(all_detections),
            "by_class": {},
            "by_level": {"minor": 0, "moderate": 0, "severe": 0},
            "max_severity": "none",
        }
        
        for frame_det in all_detections:
            for det in frame_det["detections"]:
                summary["total_detections"] += 1
                
                class_id = det["class_id"]
                if class_id not in summary["by_class"]:
                    summary["by_class"][class_id] = {
                        "name": det["class_name"],
                        "count": 0,
                    }
                summary["by_class"][class_id]["count"] += 1
                summary["by_level"][det["level"]] += 1
        
        if summary["by_level"]["severe"] > 0:
            summary["max_severity"] = "severe"
        elif summary["by_level"]["moderate"] > 0:
            summary["max_severity"] = "moderate"
        elif summary["by_level"]["minor"] > 0:
            summary["max_severity"] = "minor"
        
        return summary


detector = DamageDetector()
