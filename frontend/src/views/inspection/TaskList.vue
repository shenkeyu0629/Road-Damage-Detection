<template>
  <div class="page-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>巡检任务管理</span>
          <el-button type="primary" @click="handleAdd">
            <el-icon><Plus /></el-icon>
            新建任务
          </el-button>
        </div>
      </template>
      
      <el-form :inline="true" :model="queryParams" class="search-form">
        <el-form-item label="任务名称">
          <el-input v-model="queryParams.taskName" placeholder="请输入任务名称" clearable />
        </el-form-item>
        <el-form-item label="任务状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="待执行" value="pending" />
            <el-option label="进行中" value="in_progress" />
            <el-option label="已完成" value="completed" />
            <el-option label="已取消" value="cancelled" />
          </el-select>
        </el-form-item>
        <el-form-item label="巡检日期">
          <el-date-picker v-model="queryParams.dateRange" type="daterange" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 220px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchTaskList">
            <el-icon><Search /></el-icon>
            查询
          </el-button>
          <el-button @click="resetQuery">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
        </el-form-item>
      </el-form>
      
      <el-table :data="taskList" v-loading="loading" border stripe>
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="taskName" label="任务名称" min-width="150" />
        <el-table-column prop="taskCode" label="任务编号" width="140" />
        <el-table-column prop="roadName" label="所属道路" width="120" />
        <el-table-column prop="sectionName" label="路段" width="100" />
        <el-table-column prop="inspectorName" label="巡检人员" width="90" />
        <el-table-column prop="planDate" label="计划日期" width="110" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">{{ getStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'pending'" type="success" size="small" @click="handleStart(row)">开始</el-button>
            <el-button v-if="row.status === 'in_progress'" type="primary" size="small" @click="handleInspect(row)">巡检</el-button>
            <el-button v-if="row.status === 'in_progress'" type="warning" size="small" @click="handleComplete(row)">完成</el-button>
            <el-button type="info" size="small" @click="handleDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-pagination
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="fetchTaskList"
        @current-change="fetchTaskList"
        class="pagination"
      />
    </el-card>
    
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="任务名称" prop="taskName">
          <el-input v-model="form.taskName" placeholder="请输入任务名称" />
        </el-form-item>
        <el-form-item label="所属道路" prop="roadId">
          <el-select v-model="form.roadId" placeholder="请选择道路" style="width: 100%" @change="handleRoadChange">
            <el-option v-for="road in roadList" :key="road.id" :label="road.roadName" :value="road.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属路段" prop="sectionId">
          <el-select v-model="form.sectionId" placeholder="请选择路段" style="width: 100%">
            <el-option v-for="section in sectionList" :key="section.id" :label="section.sectionName" :value="section.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="任务类型" prop="taskType">
          <el-select v-model="form.taskType" placeholder="请选择任务类型" style="width: 100%">
            <el-option label="日常巡检" value="daily" />
            <el-option label="专项巡检" value="special" />
            <el-option label="应急巡检" value="emergency" />
          </el-select>
        </el-form-item>
        <el-form-item label="巡检人员" prop="inspectorId">
          <el-select v-model="form.inspectorId" placeholder="请选择巡检人员" style="width: 100%">
            <el-option v-for="user in userList" :key="user.id" :label="user.realName || user.username" :value="user.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划日期" prop="planDate">
          <el-date-picker v-model="form.planDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="天气情况">
          <el-input v-model="form.weather" placeholder="如：晴、多云、雨" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" rows="2" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
    
    <el-dialog v-model="detailVisible" title="任务详情" width="700px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="任务名称">{{ currentTask?.taskName }}</el-descriptions-item>
        <el-descriptions-item label="任务编号">{{ currentTask?.taskCode }}</el-descriptions-item>
        <el-descriptions-item label="所属道路">{{ currentTask?.roadName }}</el-descriptions-item>
        <el-descriptions-item label="所属路段">{{ currentTask?.sectionName }}</el-descriptions-item>
        <el-descriptions-item label="任务类型">{{ getTaskTypeText(currentTask?.taskType) }}</el-descriptions-item>
        <el-descriptions-item label="巡检人员">{{ currentTask?.inspectorName }}</el-descriptions-item>
        <el-descriptions-item label="计划日期">{{ currentTask?.planDate }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="getStatusType(currentTask?.status)">{{ getStatusText(currentTask?.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="开始时间">{{ currentTask?.startTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="完成时间">{{ currentTask?.endTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="天气情况">{{ currentTask?.weather || '-' }}</el-descriptions-item>
        <el-descriptions-item label="温度">{{ currentTask?.temperature ? currentTask.temperature + '℃' : '-' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ currentTask?.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
      
      <div v-if="currentTask?.status === 'completed'" class="inspection-results">
        <h4>巡检结果</h4>
        <el-table :data="inspectionRecords" border size="small">
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="damageType" label="病害类型" width="100" />
          <el-table-column prop="damageLevel" label="等级" width="80">
            <template #default="{ row }">
              <el-tag :type="getLevelType(row.damageLevel)" size="small">{{ row.damageLevel }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="description" label="描述" />
          <el-table-column prop="createTime" label="记录时间" width="160" />
        </el-table>
      </div>
    </el-dialog>
    
    <el-dialog v-model="inspectVisible" title="执行巡检" width="800px">
      <el-alert type="info" :closable="false" style="margin-bottom: 15px">
        <template #title>
          当前任务: {{ currentTask?.taskName }} | 道路: {{ currentTask?.roadName }}
        </template>
      </el-alert>
      
      <el-tabs v-model="inspectTab">
        <el-tab-pane label="病害检测" name="detect">
          <div class="inspect-upload">
            <el-upload
              ref="inspectUploadRef"
              :auto-upload="false"
              :show-file-list="true"
              :on-change="handleInspectFileChange"
              accept="image/*"
              drag
              :limit="1"
            >
              <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
              <div class="el-upload__text">拖拽或点击上传路面图片</div>
            </el-upload>
            
            <div v-if="inspectResult" class="inspect-result">
              <el-alert :type="inspectResult.detections?.length ? 'warning' : 'success'" :closable="false">
                检测到 {{ inspectResult.detections?.length || 0 }} 处病害
              </el-alert>
              <el-button type="primary" @click="saveInspectionResult" :loading="savingResult" style="margin-top: 10px">
                保存检测结果
              </el-button>
            </div>
          </div>
        </el-tab-pane>
        
        <el-tab-pane label="手动记录" name="manual">
          <el-form :model="manualForm" label-width="100px">
            <el-form-item label="病害类型">
              <el-select v-model="manualForm.damageType" placeholder="请选择" style="width: 200px">
                <el-option label="纵向裂缝" value="纵向裂缝" />
                <el-option label="横向裂缝" value="横向裂缝" />
                <el-option label="龟裂" value="龟裂" />
                <el-option label="坑槽" value="坑槽" />
                <el-option label="其他损坏" value="其他损坏" />
              </el-select>
            </el-form-item>
            <el-form-item label="病害等级">
              <el-select v-model="manualForm.damageLevel" placeholder="请选择" style="width: 200px">
                <el-option label="轻微" value="轻微" />
                <el-option label="中等" value="中等" />
                <el-option label="严重" value="严重" />
              </el-select>
            </el-form-item>
            <el-form-item label="桩号位置">
              <el-input v-model="manualForm.stakeNumber" placeholder="如: K10+500" style="width: 200px" />
            </el-form-item>
            <el-form-item label="描述">
              <el-input v-model="manualForm.description" type="textarea" rows="2" style="width: 400px" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="saveManualRecord" :loading="savingResult">保存记录</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import axios from 'axios'

const loading = ref(false)
const taskList = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const dialogTitle = ref('新建任务')
const detailVisible = ref(false)
const inspectVisible = ref(false)
const submitting = ref(false)
const savingResult = ref(false)
const formRef = ref()
const currentTask = ref(null)
const inspectionRecords = ref([])
const inspectTab = ref('detect')
const inspectResult = ref(null)
const inspectFile = ref(null)

const roadList = ref([])
const sectionList = ref([])
const userList = ref([])

const queryParams = reactive({
  page: 1,
  size: 10,
  taskName: '',
  status: '',
  dateRange: null
})

const form = reactive({
  id: null,
  taskName: '',
  roadId: null,
  sectionId: null,
  taskType: 'daily',
  inspectorId: null,
  planDate: '',
  weather: '',
  remark: ''
})

const manualForm = reactive({
  damageType: '',
  damageLevel: '轻微',
  stakeNumber: '',
  description: ''
})

const rules = {
  taskName: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  roadId: [{ required: true, message: '请选择道路', trigger: 'change' }],
  planDate: [{ required: true, message: '请选择计划日期', trigger: 'change' }]
}

const statusMap = {
  pending: { text: '待执行', type: 'info' },
  in_progress: { text: '进行中', type: 'primary' },
  completed: { text: '已完成', type: 'success' },
  cancelled: { text: '已取消', type: 'danger' }
}

const getStatusType = (status) => statusMap[status]?.type || 'info'
const getStatusText = (status) => statusMap[status]?.text || status

const taskTypeMap = {
  daily: '日常巡检',
  special: '专项巡检',
  emergency: '应急巡检'
}

const getTaskTypeText = (type) => taskTypeMap[type] || type

const levelMap = {
  minor: '轻微',
  moderate: '中等',
  severe: '严重'
}

const getLevelType = (level) => {
  const types = { '轻微': 'success', '中等': 'warning', '严重': 'danger' }
  return types[level] || 'info'
}

const fetchTaskList = async () => {
  loading.value = true
  try {
    const params = { ...queryParams }
    if (params.dateRange && params.dateRange.length === 2) {
      params.startDate = params.dateRange[0]
      params.endDate = params.dateRange[1]
    }
    delete params.dateRange
    
    const res = await request.get('/inspection/task/list', { params })
    taskList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const fetchRoadList = async () => {
  try {
    const res = await request.get('/road/list', { params: { size: 100 } })
    roadList.value = res.data?.records || []
  } catch (error) {
    console.error(error)
  }
}

const fetchUserList = async () => {
  try {
    const res = await request.get('/user/list', { params: { size: 100 } })
    userList.value = res.data?.records || []
  } catch (error) {
    console.error(error)
  }
}

const handleRoadChange = async (roadId) => {
  form.sectionId = null
  if (roadId) {
    try {
      const res = await request.get(`/road/${roadId}/sections`)
      sectionList.value = res.data || []
    } catch (error) {
      sectionList.value = []
    }
  } else {
    sectionList.value = []
  }
}

const resetQuery = () => {
  queryParams.taskName = ''
  queryParams.status = ''
  queryParams.dateRange = null
  fetchTaskList()
}

const handleAdd = () => {
  dialogTitle.value = '新建任务'
  Object.assign(form, { id: null, taskName: '', roadId: null, sectionId: null, taskType: 'daily', inspectorId: null, planDate: '', weather: '', remark: '' })
  sectionList.value = []
  dialogVisible.value = true
}

const handleSubmit = async () => {
  await formRef.value.validate()
  submitting.value = true
  try {
    if (form.id) {
      await request.put('/inspection/task', form)
      ElMessage.success('更新成功')
    } else {
      await request.post('/inspection/task', form)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchTaskList()
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

const handleStart = async (row) => {
  try {
    await request.put(`/inspection/task/${row.id}/start`)
    ElMessage.success('任务已开始')
    fetchTaskList()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const handleComplete = async (row) => {
  try {
    await ElMessageBox.confirm('确认完成该巡检任务?', '提示')
    await request.put(`/inspection/task/${row.id}/complete`)
    ElMessage.success('任务已完成')
    fetchTaskList()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('操作失败')
    }
  }
}

const handleDetail = async (row) => {
  currentTask.value = row
  if (row.status === 'completed') {
    try {
      const res = await request.get('/inspection/record/list', { params: { taskId: row.id } })
      inspectionRecords.value = res.data?.records || []
    } catch (error) {
      inspectionRecords.value = []
    }
  }
  detailVisible.value = true
}

const handleInspect = (row) => {
  currentTask.value = row
  inspectResult.value = null
  inspectFile.value = null
  inspectTab.value = 'detect'
  inspectVisible.value = true
}

const handleInspectFileChange = (file) => {
  inspectFile.value = file.raw
}

const saveInspectionResult = async () => {
  if (!inspectFile.value) {
    ElMessage.warning('请先上传图片')
    return
  }
  
  savingResult.value = true
  try {
    const formData = new FormData()
    formData.append('file', inspectFile.value)
    
    const uploadRes = await request.post('/upload/image', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    
    const detectRes = await axios.post('/ai-api/api/v1/detection/detect', {
      image_path: uploadRes.filePath,
      conf_threshold: 0.25,
      draw_result: true
    })
    
    await request.post('/damage/save-result', {
      taskId: currentTask.value.id,
      roadId: currentTask.value.roadId,
      sectionId: currentTask.value.sectionId,
      imagePath: uploadRes.filePath,
      resultImagePath: detectRes.data.result_image_path,
      detections: detectRes.data.detections,
      summary: detectRes.data.damage_summary
    })
    
    ElMessage.success('检测结果已保存')
    inspectVisible.value = false
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    savingResult.value = false
  }
}

const saveManualRecord = async () => {
  if (!manualForm.damageType) {
    ElMessage.warning('请选择病害类型')
    return
  }
  
  savingResult.value = true
  try {
    await request.post('/inspection/record', {
      taskId: currentTask.value.id,
      roadId: currentTask.value.roadId,
      sectionId: currentTask.value.sectionId,
      damageType: manualForm.damageType,
      damageLevel: manualForm.damageLevel,
      stakeNumber: manualForm.stakeNumber,
      description: manualForm.description
    })
    
    ElMessage.success('记录已保存')
    Object.assign(manualForm, { damageType: '', damageLevel: '轻微', stakeNumber: '', description: '' })
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    savingResult.value = false
  }
}

onMounted(() => {
  fetchTaskList()
  fetchRoadList()
  fetchUserList()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-form {
  margin-bottom: 15px;
}

.pagination {
  margin-top: 15px;
  justify-content: flex-end;
}

.inspection-results {
  margin-top: 20px;
}

.inspection-results h4 {
  margin-bottom: 10px;
  color: #303133;
}

.inspect-upload {
  padding: 20px;
}

.inspect-result {
  margin-top: 20px;
  text-align: center;
}
</style>
