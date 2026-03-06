<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :inline="true" :model="searchForm">
        <el-form-item label="告警状态">
          <el-select v-model="searchForm.status" placeholder="请选择状态" clearable>
            <el-option label="待处理" value="pending" />
            <el-option label="处理中" value="processing" />
            <el-option label="已解决" value="resolved" />
            <el-option label="已忽略" value="ignored" />
          </el-select>
        </el-form-item>
        <el-form-item label="告警级别">
          <el-select v-model="searchForm.alarmLevel" placeholder="请选择级别" clearable>
            <el-option label="轻微" value="minor" />
            <el-option label="中等" value="moderate" />
            <el-option label="严重" value="severe" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>
    
    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column prop="alarmCode" label="告警编码" width="180" />
      <el-table-column prop="alarmType" label="告警类型" width="120" />
      <el-table-column prop="alarmLevel" label="告警级别" width="100">
        <template #default="{ row }">
          <el-tag :type="getLevelType(row.alarmLevel)">{{ getLevelText(row.alarmLevel) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="alarmReason" label="告警原因" show-overflow-tooltip />
      <el-table-column prop="stakeNumber" label="桩号" width="100" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)">{{ getStatusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="handlerName" label="处理人" width="100" />
      <el-table-column prop="createTime" label="创建时间" width="180" />
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleView(row)">查看</el-button>
          <el-button type="success" link @click="handleProcess(row)" v-if="row.status === 'pending'">处理</el-button>
          <el-button type="warning" link @click="handleIgnore(row)" v-if="row.status === 'pending'">忽略</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <div class="pagination-container">
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="loadData"
        @current-change="loadData"
      />
    </div>
    
    <el-dialog v-model="processDialogVisible" title="处理告警" width="500px">
      <el-form :model="processForm" label-width="100px">
        <el-form-item label="处理状态">
          <el-select v-model="processForm.status" style="width: 100%">
            <el-option label="处理中" value="processing" />
            <el-option label="已解决" value="resolved" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理结果">
          <el-input v-model="processForm.handleResult" type="textarea" rows="3" placeholder="请输入处理结果" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="processDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitProcess">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAlarmList, handleAlarm } from '@/api/alarm'

const loading = ref(false)
const tableData = ref([])
const processDialogVisible = ref(false)
const currentAlarm = ref(null)

const searchForm = reactive({
  status: '',
  alarmLevel: ''
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const processForm = reactive({
  status: 'processing',
  handleResult: ''
})

const levelMap = {
  minor: { text: '轻微', type: 'success' },
  moderate: { text: '中等', type: 'warning' },
  severe: { text: '严重', type: 'danger' }
}

const statusMap = {
  pending: { text: '待处理', type: 'danger' },
  processing: { text: '处理中', type: 'warning' },
  resolved: { text: '已解决', type: 'success' },
  ignored: { text: '已忽略', type: 'info' }
}

const getLevelType = (level) => levelMap[level]?.type || 'info'
const getLevelText = (level) => levelMap[level]?.text || level
const getStatusType = (status) => statusMap[status]?.type || 'info'
const getStatusText = (status) => statusMap[status]?.text || status

const loadData = async () => {
  loading.value = true
  try {
    const res = await getAlarmList({
      page: pagination.page,
      size: pagination.size,
      ...searchForm
    })
    tableData.value = res.data?.records || []
    pagination.total = res.data?.total || 0
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  loadData()
}

const handleReset = () => {
  searchForm.status = ''
  searchForm.alarmLevel = ''
  handleSearch()
}

const handleView = (row) => {
  ElMessage.info('查看告警详情: ' + row.alarmCode)
}

const handleProcess = (row) => {
  currentAlarm.value = row
  processForm.status = 'processing'
  processForm.handleResult = ''
  processDialogVisible.value = true
}

const submitProcess = async () => {
  await handleAlarm(currentAlarm.value.id, processForm)
  ElMessage.success('处理成功')
  processDialogVisible.value = false
  loadData()
}

const handleIgnore = async (row) => {
  await ElMessageBox.confirm('确定要忽略该告警吗？', '提示', { type: 'warning' })
  await handleAlarm(row.id, { status: 'ignored', handleResult: '已忽略' })
  ElMessage.success('已忽略')
  loadData()
}

onMounted(() => {
  loadData()
})
</script>
