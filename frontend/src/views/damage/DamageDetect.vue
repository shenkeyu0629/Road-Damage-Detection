<template>
  <div class="page-container">
    <el-card class="main-card">
      <el-row :gutter="24">
        <el-col :span="6">
          <div class="control-panel">
            <h3>病害检测</h3>
            <p class="subtitle">选择道路路段并上传路面图像</p>
            
            <div class="road-select-section">
              <el-form :model="roadForm" label-width="70px" size="small">
                <el-form-item label="所属道路" required>
                  <el-select v-model="roadForm.roadId" placeholder="请选择道路" style="width: 100%" @change="handleRoadChange">
                    <el-option v-for="road in roadList" :key="road.id" :label="road.roadName" :value="road.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="所属路段" required>
                  <el-select v-model="roadForm.sectionId" placeholder="请选择路段" style="width: 100%">
                    <el-option v-for="section in sectionList" :key="section.id" :label="section.sectionName" :value="section.id" />
                  </el-select>
                </el-form-item>
              </el-form>
            </div>
            
            <el-divider />
            
            <el-upload
              ref="uploadRef"
              :auto-upload="false"
              :show-file-list="false"
              :on-change="handleFileChange"
              accept="image/*"
              drag
              class="upload-area"
            >
              <el-icon class="upload-icon"><UploadFilled /></el-icon>
              <div class="upload-text">拖拽或点击上传图片</div>
            </el-upload>
            
            <div v-if="selectedFile" class="file-info">
              <el-icon><Document /></el-icon>
              <span>{{ selectedFile.name }}</span>
              <el-button type="danger" size="small" circle @click="handleFileRemove">
                <el-icon><Close /></el-icon>
              </el-button>
            </div>
            
            <div class="param-section">
              <div class="param-label">
                <span>置信度阈值</span>
                <span class="param-value">{{ confThreshold }}</span>
              </div>
              <el-slider v-model="confThreshold" :min="0.1" :max="0.9" :step="0.05" />
            </div>
            
            <el-button 
              type="primary" 
              :loading="detecting" 
              @click="handleDetect" 
              :disabled="!selectedFile || !roadForm.roadId" 
              class="detect-btn"
              size="large"
            >
              <el-icon><VideoPlay /></el-icon>
              {{ detecting ? '检测中...' : '开始检测' }}
            </el-button>
            
            <div v-if="detectionResult" class="result-summary">
              <div class="summary-header">
                <span>检测结果</span>
                <el-tag :type="getLevelType(detectionResult.overall_level)" size="small">
                  {{ getLevelText(detectionResult.overall_level) }}
                </el-tag>
              </div>
              <div class="summary-stats">
                <div class="stat-item">
                  <span class="stat-num">{{ detectionResult.detections?.length || 0 }}</span>
                  <span class="stat-label">病害数量</span>
                </div>
                <div class="stat-item">
                  <span class="stat-num minor">{{ detectionResult.damage_summary?.by_level?.minor || 0 }}</span>
                  <span class="stat-label">轻微</span>
                </div>
                <div class="stat-item">
                  <span class="stat-num moderate">{{ detectionResult.damage_summary?.by_level?.moderate || 0 }}</span>
                  <span class="stat-label">中等</span>
                </div>
                <div class="stat-item">
                  <span class="stat-num severe">{{ detectionResult.damage_summary?.by_level?.severe || 0 }}</span>
                  <span class="stat-label">严重</span>
                </div>
              </div>
              <el-button 
                type="success" 
                size="small" 
                @click="saveRecord" 
                :loading="saving"
                class="save-btn"
              >
                保存巡检记录
              </el-button>
            </div>
          </div>
        </el-col>
        
        <el-col :span="18">
          <div class="preview-section">
            <div class="preview-header">
              <span>图像预览</span>
              <span v-if="detectionResult?.detections?.length" class="detection-badge">
                检测到 {{ detectionResult.detections.length }} 处病害
              </span>
            </div>
            <div class="preview-container">
              <canvas ref="canvasRef" class="preview-canvas" v-show="previewUrl"></canvas>
              <div v-if="!previewUrl" class="empty-state">
                <el-icon class="empty-icon"><Picture /></el-icon>
                <span>请选择道路路段并上传路面图像</span>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
    </el-card>
    
    <el-card v-if="detectionResult?.detections?.length" class="table-card">
      <template #header>
        <span>病害详情列表</span>
      </template>
      <el-table :data="detectionResult.detections" border stripe size="small">
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="class_name" label="病害类型" width="120">
          <template #default="{ row }">
            <el-tag size="small">{{ row.class_name }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="level" label="等级" width="80">
          <template #default="{ row }">
            <el-tag :type="getLevelType(row.level)" size="small">{{ getLevelText(row.level) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="confidence" label="置信度" width="80">
          <template #default="{ row }">
            {{ (row.confidence * 100).toFixed(1) }}%
          </template>
        </el-table-column>
        <el-table-column prop="area" label="面积(px²)" width="100" />
        <el-table-column label="位置">
          <template #default="{ row }">
            ({{ row.bbox?.x1 }}, {{ row.bbox?.y1 }}) - ({{ row.bbox?.x2 }}, {{ row.bbox?.y2 }})
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, nextTick, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import axios from 'axios'

const canvasRef = ref()
const selectedFile = ref(null)
const previewUrl = ref('')
const originalImage = ref(null)
const detecting = ref(false)
const saving = ref(false)
const detectionResult = ref(null)
const confThreshold = ref(0.25)

const roadList = ref([])
const sectionList = ref([])

const roadForm = reactive({
  roadId: null,
  sectionId: null
})

const levelMap = {
  minor: { text: '轻微', type: 'success', color: '#67c23a' },
  moderate: { text: '中等', type: 'warning', color: '#e6a23c' },
  severe: { text: '严重', type: 'danger', color: '#f56c6c' },
  none: { text: '无', type: 'info', color: '#909399' }
}

const getLevelType = (level) => levelMap[level]?.type || 'info'
const getLevelText = (level) => levelMap[level]?.text || level
const getLevelColor = (level) => levelMap[level]?.color || '#f56c6c'

const loadRoadList = async () => {
  try {
    const res = await request.get('/road/list', { params: { size: 100 } })
    roadList.value = res.data?.records || []
  } catch (error) {
    console.error(error)
  }
}

const handleRoadChange = async (roadId) => {
  roadForm.sectionId = null
  sectionList.value = []
  if (roadId) {
    try {
      const res = await request.get(`/road/${roadId}/sections`)
      sectionList.value = res.data || []
    } catch (error) {
      console.error(error)
    }
  }
}

const drawImageWithDetections = () => {
  if (!canvasRef.value || !originalImage.value) return
  
  const canvas = canvasRef.value
  const ctx = canvas.getContext('2d')
  
  const containerWidth = canvas.parentElement.clientWidth - 20
  const containerHeight = 500
  
  const imgRatio = originalImage.value.width / originalImage.value.height
  const containerRatio = containerWidth / containerHeight
  
  let canvasWidth, canvasHeight
  if (imgRatio > containerRatio) {
    canvasWidth = containerWidth
    canvasHeight = containerWidth / imgRatio
  } else {
    canvasHeight = containerHeight
    canvasWidth = containerHeight * imgRatio
  }
  
  canvas.width = canvasWidth
  canvas.height = canvasHeight
  
  ctx.drawImage(originalImage.value, 0, 0, canvasWidth, canvasHeight)
  
  if (detectionResult.value?.detections?.length) {
    const scaleX = canvasWidth / originalImage.value.width
    const scaleY = canvasHeight / originalImage.value.height
    
    detectionResult.value.detections.forEach((det, index) => {
      const bbox = det.bbox
      const x1 = bbox.x1 * scaleX
      const y1 = bbox.y1 * scaleY
      const x2 = bbox.x2 * scaleX
      const y2 = bbox.y2 * scaleY
      const width = x2 - x1
      const height = y2 - y1
      
      const color = getLevelColor(det.level)
      
      ctx.strokeStyle = color
      ctx.lineWidth = 3
      ctx.strokeRect(x1, y1, width, height)
      
      const label = `${det.class_name} ${(det.confidence * 100).toFixed(0)}%`
      ctx.font = 'bold 14px Arial'
      const textWidth = ctx.measureText(label).width
      
      ctx.fillStyle = color
      ctx.fillRect(x1, y1 - 22, textWidth + 10, 22)
      
      ctx.fillStyle = '#ffffff'
      ctx.fillText(label, x1 + 5, y1 - 6)
      
      ctx.fillStyle = 'rgba(255, 255, 255, 0.8)'
      ctx.font = 'bold 12px Arial'
      ctx.fillText(`#${index + 1}`, x1 + 5, y1 + 18)
    })
  }
}

const handleFileChange = (file) => {
  selectedFile.value = file.raw
  previewUrl.value = URL.createObjectURL(file.raw)
  detectionResult.value = null
  
  const img = new Image()
  img.onload = () => {
    originalImage.value = img
    nextTick(() => drawImageWithDetections())
  }
  img.src = previewUrl.value
}

const handleFileRemove = () => {
  selectedFile.value = null
  previewUrl.value = ''
  originalImage.value = null
  detectionResult.value = null
}

const handleDetect = async () => {
  if (!selectedFile.value) {
    ElMessage.warning('请先上传图片')
    return
  }
  if (!roadForm.roadId) {
    ElMessage.warning('请选择道路')
    return
  }
  
  detecting.value = true
  try {
    const formData = new FormData()
    formData.append('file', selectedFile.value)
    
    const uploadRes = await request.post('/upload/image', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    
    if (!uploadRes || !uploadRes.data || !uploadRes.data.filePath) {
      throw new Error('上传响应格式错误')
    }
    
    const imagePath = uploadRes.data.filePath
    
    const detectRes = await axios.post('/ai-api/api/v1/detection/detect', {
      image_path: imagePath,
      conf_threshold: confThreshold.value,
      draw_result: true
    })
    
    detectionResult.value = detectRes.data
    detectionResult.value.image_path = imagePath
    detectionResult.value.road_id = roadForm.roadId
    detectionResult.value.section_id = roadForm.sectionId
    
    nextTick(() => drawImageWithDetections())
    
    ElMessage.success('检测完成')
  } catch (error) {
    console.error('检测错误:', error)
    ElMessage.error('检测失败: ' + (error.response?.data?.message || error.message))
  } finally {
    detecting.value = false
  }
}

const saveRecord = async () => {
  if (!detectionResult.value) {
    ElMessage.warning('请先进行检测')
    return
  }
  
  saving.value = true
  try {
    await request.post('/damage/save-result', {
      roadId: roadForm.roadId,
      sectionId: roadForm.sectionId,
      imagePath: detectionResult.value.image_path,
      resultImagePath: detectionResult.value.result_image_path,
      detections: detectionResult.value.detections,
      summary: detectionResult.value.damage_summary
    })
    
    ElMessage.success('巡检记录已保存')
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadRoadList()
})
</script>

<style scoped>
.main-card {
  border-radius: 12px;
}

.control-panel {
  padding: 20px;
}

.control-panel h3 {
  margin: 0 0 5px 0;
  color: #303133;
  font-size: 20px;
}

.subtitle {
  color: #909399;
  font-size: 13px;
  margin-bottom: 15px;
}

.road-select-section {
  background: #f5f7fa;
  border-radius: 8px;
  padding: 10px;
  margin-bottom: 15px;
}

.upload-area {
  width: 100%;
  margin-bottom: 15px;
}

.upload-area :deep(.el-upload-dragger) {
  border: 2px dashed #dcdfe6;
  border-radius: 8px;
  background: #fafafa;
  transition: all 0.3s;
}

.upload-area :deep(.el-upload-dragger:hover) {
  border-color: #409eff;
  background: #f5f7fa;
}

.upload-icon {
  font-size: 36px;
  color: #c0c4cc;
  margin-bottom: 8px;
}

.upload-text {
  color: #606266;
  font-size: 14px;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  background: #f5f7fa;
  border-radius: 6px;
  margin-bottom: 15px;
  font-size: 13px;
}

.file-info span {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.param-section {
  margin-bottom: 20px;
}

.param-label {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 13px;
  color: #606266;
}

.param-value {
  font-weight: 500;
  color: #409eff;
}

.detect-btn {
  width: 100%;
  height: 44px;
  font-size: 15px;
  border-radius: 8px;
}

.result-summary {
  margin-top: 20px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 8px;
}

.summary-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-weight: 500;
}

.summary-stats {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
}

.stat-item {
  flex: 1;
  text-align: center;
  padding: 8px;
  background: #fff;
  border-radius: 6px;
}

.stat-num {
  display: block;
  font-size: 20px;
  font-weight: bold;
  color: #303133;
}

.stat-num.minor { color: #67c23a; }
.stat-num.moderate { color: #e6a23c; }
.stat-num.severe { color: #f56c6c; }

.stat-label {
  font-size: 12px;
  color: #909399;
}

.save-btn {
  width: 100%;
}

.preview-section {
  padding: 20px;
  height: 100%;
}

.preview-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 15px;
  font-size: 16px;
  font-weight: 500;
  color: #303133;
}

.detection-badge {
  background: #fef0f0;
  color: #f56c6c;
  padding: 4px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: normal;
}

.preview-container {
  width: 100%;
  height: 500px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  border-radius: 12px;
  overflow: hidden;
}

.preview-canvas {
  max-width: 100%;
  max-height: 100%;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  color: #c0c4cc;
}

.empty-icon {
  font-size: 48px;
}

.table-card {
  margin-top: 20px;
  border-radius: 12px;
}
</style>
