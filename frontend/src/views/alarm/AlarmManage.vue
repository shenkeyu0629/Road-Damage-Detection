<template>
  <div class="page-container">
    <el-card>
      <template #header>
        <span>病害告警管理</span>
      </template>
      
      <el-form :inline="true" :model="queryParams" class="search-form">
        <el-form-item label="告警状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="待处理" value="pending" />
            <el-option label="已处理" value="resolved" />
            <el-option label="已忽略" value="ignored" />
          </el-select>
        </el-form-item>
        <el-form-item label="告警级别">
          <el-select v-model="queryParams.alarmLevel" placeholder="全部" clearable style="width: 120px">
            <el-option label="轻微" value="minor" />
            <el-option label="中等" value="moderate" />
            <el-option label="严重" value="severe" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadAlarms">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
      
      <el-table :data="alarmList" v-loading="loading" border stripe>
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="alarmCode" label="告警编号" width="150" />
        <el-table-column label="所属道路" width="120">
          <template #default="{ row }">
            {{ getRoadName(row.roadId) }}
          </template>
        </el-table-column>
        <el-table-column label="所属路段" width="100">
          <template #default="{ row }">
            {{ getSectionName(row.sectionId) }}
          </template>
        </el-table-column>
        <el-table-column prop="alarmLevel" label="告警级别" width="90">
          <template #default="{ row }">
            <el-tag :type="getLevelType(row.alarmLevel)" size="small">{{ getLevelText(row.alarmLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="告警原因" min-width="250">
          <template #default="{ row }">
            {{ formatAlarmReason(row.alarmReason) }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">{{ getStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="160" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'pending'" type="primary" size="small" @click="openHandleDialog(row)">处理</el-button>
            <el-button v-if="row.status === 'pending'" type="warning" size="small" @click="ignoreAlarm(row)">忽略</el-button>
            <el-button type="info" size="small" @click="showDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-pagination
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadAlarms"
        @current-change="loadAlarms"
        class="pagination"
      />
    </el-card>
    
    <el-dialog v-model="handleDialogVisible" title="处理告警" width="500px">
      <el-form :model="handleForm" label-width="100px">
        <el-form-item label="告警编号">
          <span>{{ currentAlarm?.alarmCode }}</span>
        </el-form-item>
        <el-form-item label="告警级别">
          <el-tag :type="getLevelType(currentAlarm?.alarmLevel)">{{ getLevelText(currentAlarm?.alarmLevel) }}</el-tag>
        </el-form-item>
        <el-form-item label="处理方式" required>
          <el-input v-model="handleForm.disposalMethod" placeholder="请输入处理方式，如：填缝、补坑、重铺路面" />
        </el-form-item>
        <el-form-item label="处理说明">
          <el-input v-model="handleForm.remark" type="textarea" rows="3" placeholder="请输入详细处理说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitHandle" :loading="submitting">确认处理</el-button>
      </template>
    </el-dialog>
    
    <el-dialog v-model="detailDialogVisible" title="告警详情" width="700px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="告警编号">{{ currentAlarm?.alarmCode }}</el-descriptions-item>
        <el-descriptions-item label="告警级别">
          <el-tag :type="getLevelType(currentAlarm?.alarmLevel)">{{ getLevelText(currentAlarm?.alarmLevel) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="所属道路">{{ getRoadName(currentAlarm?.roadId) }}</el-descriptions-item>
        <el-descriptions-item label="所属路段">{{ getSectionName(currentAlarm?.sectionId) }}</el-descriptions-item>
        <el-descriptions-item label="告警原因" :span="2">{{ formatAlarmReason(currentAlarm?.alarmReason) }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="getStatusType(currentAlarm?.status)">{{ getStatusText(currentAlarm?.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ currentAlarm?.createTime }}</el-descriptions-item>
        <el-descriptions-item label="处理人">{{ currentAlarm?.handlerName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="处理时间">{{ currentAlarm?.handleTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="处理方式">{{ currentAlarm?.handleResult || '-' }}</el-descriptions-item>
        <el-descriptions-item label="处理说明">{{ currentAlarm?.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
      
      <div v-if="currentAlarm?.imagePath" style="margin-top: 20px">
        <h4>病害图片</h4>
        <el-image 
          :src="getImageUrl(currentAlarm.imagePath)" 
          :preview-src-list="[getImageUrl(currentAlarm.imagePath)]"
          fit="contain"
          style="max-width: 100%; max-height: 300px"
        />
      </div>
    </el-dialog>
    
    <el-card style="margin-top: 20px">
      <template #header>
        <span>处置记录</span>
      </template>
      
      <el-table :data="disposalList" v-loading="disposalLoading" border stripe>
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="alarmCode" label="关联告警" width="150" />
        <el-table-column label="道路" width="120">
          <template #default="{ row }">
            {{ getRoadName(row.roadId) }}
          </template>
        </el-table-column>
        <el-table-column prop="disposalMethod" label="处置方式" width="120" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="getDisposalStatusType(row.status)" size="small">{{ getDisposalStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="handlerName" label="处置人" width="100" />
        <el-table-column prop="createTime" label="创建时间" width="160" />
        <el-table-column prop="completeTime" label="完成时间" width="160" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status !== 'completed'" type="primary" size="small" @click="updateDisposalStatus(row)">更新状态</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-pagination
        v-model:current-page="disposalQuery.page"
        v-model:page-size="disposalQuery.size"
        :total="disposalTotal"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadDisposals"
        @current-change="loadDisposals"
        class="pagination"
      />
    </el-card>
    
    <el-dialog v-model="disposalDialogVisible" title="更新处置状态" width="400px">
      <el-form :model="disposalForm" label-width="80px">
        <el-form-item label="处置状态">
          <el-select v-model="disposalForm.status" style="width: 100%">
            <el-option label="待维修" value="pending" />
            <el-option label="维修中" value="repairing" />
            <el-option label="已完成" value="completed" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="disposalDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitDisposal" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const disposalLoading = ref(false)
const submitting = ref(false)
const handleDialogVisible = ref(false)
const detailDialogVisible = ref(false)
const disposalDialogVisible = ref(false)
const currentAlarm = ref(null)

const alarmList = ref([])
const total = ref(0)
const disposalList = ref([])
const disposalTotal = ref(0)

const roadList = ref([])
const sectionList = ref([])

const queryParams = reactive({
  page: 1,
  size: 10,
  status: null,
  alarmLevel: null
})

const disposalQuery = reactive({
  page: 1,
  size: 10
})

const handleForm = reactive({
  disposalMethod: '',
  remark: ''
})

const disposalForm = reactive({
  id: null,
  status: ''
})

const levelMap = {
  minor: { text: '轻微', type: 'success' },
  moderate: { text: '中等', type: 'warning' },
  severe: { text: '严重', type: 'danger' }
}

const statusMap = {
  pending: { text: '待处理', type: 'danger' },
  resolved: { text: '已处理', type: 'success' },
  ignored: { text: '已忽略', type: 'info' }
}

const disposalStatusMap = {
  pending: { text: '待维修', type: 'danger' },
  repairing: { text: '维修中', type: 'warning' },
  completed: { text: '已完成', type: 'success' }
}

const getLevelType = (level) => levelMap[level]?.type || 'info'
const getLevelText = (level) => levelMap[level]?.text || level
const getStatusType = (status) => statusMap[status]?.type || 'info'
const getStatusText = (status) => statusMap[status]?.text || status
const getDisposalStatusType = (status) => disposalStatusMap[status]?.type || 'info'
const getDisposalStatusText = (status) => disposalStatusMap[status]?.text || status

const loadRoadList = async () => {
  try {
    const res = await request.get('/road/list', { params: { size: 100 } })
    roadList.value = res.data?.records || []
  } catch (error) {
    console.error(error)
  }
}

const loadSections = async () => {
  try {
    const res = await request.get('/road/section/list', { params: { size: 500 } })
    sectionList.value = res.data?.records || []
  } catch (error) {
    console.error(error)
  }
}

const getRoadName = (roadId) => {
  if (!roadId) return '-'
  const road = roadList.value.find(r => r.id === roadId)
  return road?.roadName || '-'
}

const getSectionName = (sectionId) => {
  if (!sectionId) return '-'
  const section = sectionList.value.find(s => s.id === sectionId)
  return section?.sectionName || '-'
}

const formatAlarmReason = (reason) => {
  if (!reason) return '-'
  if (reason.includes('检测到')) {
    return reason
  }
  
  try {
    const data = JSON.parse(reason)
    if (Array.isArray(data)) {
      const count = data.length
      const types = [...new Set(data.map(d => d.class_name))].join('、')
      return `检测到${count}处病害，类型包括：${types}`
    }
    if (data.summary) {
      return `检测到${data.summary.total || 0}处病害`
    }
  } catch (e) {}
  
  return reason
}

const getImageUrl = (path) => {
  if (!path) return ''
  if (path.startsWith('http')) return path
  const fileName = path.split(/[/\\]/).pop()
  return `/ai-api/api/v1/detection/result/${fileName}`
}

const loadAlarms = async () => {
  loading.value = true
  try {
    const res = await request.get('/alarm/list', { params: queryParams })
    alarmList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const loadDisposals = async () => {
  disposalLoading.value = true
  try {
    const res = await request.get('/alarm/disposal/list', { params: disposalQuery })
    disposalList.value = res.data?.records || []
    disposalTotal.value = res.data?.total || 0
  } catch (error) {
    console.error(error)
  } finally {
    disposalLoading.value = false
  }
}

const resetQuery = () => {
  queryParams.status = null
  queryParams.alarmLevel = null
  loadAlarms()
}

const openHandleDialog = (row) => {
  currentAlarm.value = row
  handleForm.disposalMethod = ''
  handleForm.remark = ''
  handleDialogVisible.value = true
}

const submitHandle = async () => {
  if (!handleForm.disposalMethod) {
    ElMessage.warning('请输入处理方式')
    return
  }
  
  submitting.value = true
  try {
    await request.put(`/alarm/${currentAlarm.value.id}/handle`, {
      handleResult: handleForm.disposalMethod,
      remark: handleForm.remark,
      createDisposal: true
    })
    
    ElMessage.success('处理成功，已创建处置记录')
    handleDialogVisible.value = false
    loadAlarms()
    loadDisposals()
  } catch (error) {
    ElMessage.error('处理失败')
  } finally {
    submitting.value = false
  }
}

const ignoreAlarm = async (row) => {
  try {
    await ElMessageBox.confirm('确定忽略该告警?', '提示')
    await request.put(`/alarm/${row.id}/handle`, { 
      handleResult: '已忽略',
      remark: '不需要处理'
    })
    ElMessage.success('已忽略')
    loadAlarms()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('操作失败')
    }
  }
}

const showDetail = (row) => {
  currentAlarm.value = row
  detailDialogVisible.value = true
}

const updateDisposalStatus = (row) => {
  disposalForm.id = row.id
  disposalForm.status = row.status
  disposalDialogVisible.value = true
}

const submitDisposal = async () => {
  submitting.value = true
  try {
    await request.put(`/alarm/disposal/${disposalForm.id}/status`, {
      status: disposalForm.status
    })
    ElMessage.success('更新成功')
    disposalDialogVisible.value = false
    loadDisposals()
  } catch (error) {
    ElMessage.error('更新失败')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadRoadList()
  loadSections()
  loadAlarms()
  loadDisposals()
})
</script>

<style scoped>
.search-form {
  margin-bottom: 15px;
}

.pagination {
  margin-top: 15px;
  justify-content: flex-end;
}
</style>
