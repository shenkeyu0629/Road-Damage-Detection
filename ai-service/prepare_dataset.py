from __future__ import annotations

import os
import sys
import requests
import json
from pathlib import Path

DATASET_URLS = [
    {
        "name": "RDD2022",
        "url": "https://data.mendeley.com/public-files/datasets/5ty2wb6gvg/files/b9b9a7b0-8c1a-4b0f-8c5a-5b9b9b9b9b9b",
        "description": "Road Damage Detection Dataset 2022"
    }
]

DAMAGE_CLASSES = [
    "longitudinal_crack",
    "transverse_crack", 
    "alligator_crack",
    "pothole",
    "rutting",
    "patch",
    "settlement",
    "raveling"
]

def download_file(url: str, dest_path: str):
    print(f"Downloading {url}...")
    response = requests.get(url, stream=True)
    with open(dest_path, 'wb') as f:
        for chunk in response.iter_content(chunk_size=8192):
            f.write(chunk)
    print(f"Downloaded to {dest_path}")

def create_dataset_yaml(output_path: str, train_path: str, val_path: str, class_names: list[str]):
    content = f"""path: {Path(train_path).parent}
train: {train_path}
val: {val_path}

names:
"""
    for i, name in enumerate(class_names):
        content += f"  {i}: {name}\n"
    
    with open(output_path, 'w', encoding='utf-8') as f:
        f.write(content)
    
    print(f"Dataset YAML created: {output_path}")

def prepare_sample_dataset():
    base_dir = Path(__file__).parent / "datasets" / "road_damage"
    train_images = base_dir / "images" / "train"
    train_labels = base_dir / "labels" / "train"
    val_images = base_dir / "images" / "val"
    val_labels = base_dir / "labels" / "val"
    
    for dir_path in [train_images, train_labels, val_images, val_labels]:
        dir_path.mkdir(parents=True, exist_ok=True)
    
    yaml_path = base_dir / "dataset.yaml"
    create_dataset_yaml(
        str(yaml_path),
        str(train_images),
        str(val_images),
        DAMAGE_CLASSES
    )
    
    print("\nDataset structure created:")
    print(f"  - Train images: {train_images}")
    print(f"  - Train labels: {train_labels}")
    print(f"  - Val images: {val_images}")
    print(f"  - Val labels: {val_labels}")
    print(f"  - Dataset YAML: {yaml_path}")
    print("\nPlease place your images and labels in the corresponding directories.")
    print("Labels should be in YOLO format (class_id x_center y_center width height)")

if __name__ == "__main__":
    prepare_sample_dataset()
