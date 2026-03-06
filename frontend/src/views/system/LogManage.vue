<template>
  <div class="page-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>操作日志</span>
          <div>
            <el-button type="primary" @click="handleAdd" v-if="isAdmin">
              <el-icon><Plus /></el-icon>
              新增日志
            </el-button>
            <el-button type="success" @click="exportLogs">
              <el-icon><Download /></el-icon>
              导出
            </el-button>
            <el-button type="danger" @click="batchDelete" v-if="isAdmin">
              <el-icon><Delete /></el-icon>
              批量清理
            </el-button>
          </div>
        </div>
      </template>
      
      <el-form :inline="true" :model="queryParams" class="search-form">
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="queryParams.dateRange"
            type="daterange"
            range-separator="-"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 240px"
            value-format="YYYY-MM-DD"
          />
        </el-form-item>
        <el-form-item label="操作用户">
          <el-input v-model="queryParams.username" placeholder="请输入用户名" clearable style="width: 150px" />
        </el-form-item>
        <el-form-item label="操作类型">
          <el-select v-model="queryParams.operationType" placeholder="全部" clearable style="width: 140px">
            <el-option label="登录" value="login" />
            <el-option label="登出" value="logout" />
            <el-option label="上传" value="upload" />
            <el-option label="检测" value="detect" />
            <el-option label="审核" value="audit" />
            <el-option label="删除" value="delete" />
            <el-option label="导出" value="export" />
            <el-option label="用户管理" value="user_manage" />
            <el-option label="系统配置" value="system_config" />
          </el-select>
        </el-form-item>
        <el-form-item label="操作状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 100px">
            <el-option label="成功" :value="1" />
            <el-option label="失败" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadLogs">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
      
      <el-table :data="logList" v-loading="loading" border stripe>
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="username" label="操作用户" width="100" />
        <el-table-column prop="operationType" label="操作类型" width="100">
          <template #default="{ row }">
            <el-tag :type="getOperationTagType(row.operationType)" size="small">
              {{ getOperationName(row.operationType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operationDesc" label="操作描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="requestUrl" label="请求地址" width="180" show-overflow-tooltip />
        <el-table-column prop="requestMethod" label="请求方式" width="80">
          <template #default="{ row }">
            <el-tag :type="getMethodTagType(row.requestMethod)" size="small">
              {{ row.requestMethod }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="ip" label="IP地址" width="130" />
        <el-table-column prop="location" label="位置" width="100" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="executionTime" label="耗时(ms)" width="90" />
        <el-table-column prop="createTime" label="操作时间" width="160" />
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="viewDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-pagination
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadLogs"
        @current-change="loadLogs"
        class="pagination"
      />
    </el-card>
    
    <el-dialog v-model="detailVisible" title="日志详情" width="700px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="日志ID">{{ currentLog?.id }}</el-descriptions-item>
        <el-descriptions-item label="操作用户">{{ currentLog?.username }}</el-descriptions-item>
        <el-descriptions-item label="操作类型">
          <el-tag :type="getOperationTagType(currentLog?.operationType)" size="small">
            {{ getOperationName(currentLog?.operationType) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="操作状态">
          <el-tag :type="currentLog?.status === 1 ? 'success' : 'danger'" size="small">
            {{ currentLog?.status === 1 ? '成功' : '失败' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="操作描述" :span="2">{{ currentLog?.operationDesc }}</el-descriptions-item>
        <el-descriptions-item label="请求地址" :span="2">{{ currentLog?.requestUrl }}</el-descriptions-item>
        <el-descriptions-item label="请求方式">
          <el-tag :type="getMethodTagType(currentLog?.requestMethod)" size="small">
            {{ currentLog?.requestMethod }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="执行耗时">{{ currentLog?.executionTime }} ms</el-descriptions-item>
        <el-descriptions-item label="IP地址">{{ currentLog?.ip }}</el-descriptions-item>
        <el-descriptions-item label="位置">{{ currentLog?.location || '-' }}</el-descriptions-item>
        <el-descriptions-item label="操作时间" :span="2">{{ currentLog?.createTime }}</el-descriptions-item>
        <el-descriptions-item label="请求参数" :span="2">
          <el-input :model-value="formatJson(currentLog?.requestParams)" type="textarea" rows="4" readonly />
        </el-descriptions-item>
        <el-descriptions-item label="响应结果" :span="2">
          <el-input :model-value="formatJson(currentLog?.responseResult)" type="textarea" rows="4" readonly />
        </el-descriptions-item>
        <el-descriptions-item label="错误信息" :span="2" v-if="currentLog?.errorMsg">
          <el-input :model-value="currentLog?.errorMsg" type="textarea" rows="3" readonly />
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
    
    <el-dialog v-model="addDialogVisible" title="新增日志" width="500px">
      <el-form :model="addForm" :rules="addRules" ref="addFormRef" label-width="80px">
        <el-form-item label="日志类型" prop="operationType">
          <el-select v-model="addForm.operationType" placeholder="请选择" style="width: 100%">
            <el-option label="系统备注" value="system_note" />
            <el-option label="人工记录" value="manual_record" />
            <el-option label="运维记录" value="operation_record" />
          </el-select>
        </el-form-item>
        <el-form-item label="日志内容" prop="operationDesc">
          <el-input v-model="addForm.operationDesc" type="textarea" rows="4" placeholder="请输入日志内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAdd" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
    
    <el-dialog v-model="deleteDialogVisible" title="批量清理日志" width="450px">
      <el-form :model="deleteForm" label-width="100px">
        <el-form-item label="清理方式">
          <el-radio-group v-model="deleteForm.type">
            <el-radio value="before">指定时间之前</el-radio>
            <el-radio value="range">指定时间范围</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="截止时间" v-if="deleteForm.type === 'before'">
          <el-date-picker v-model="deleteForm.beforeDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="时间范围" v-else>
          <el-date-picker v-model="deleteForm.dateRange" type="daterange" style="width: 100%" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item>
          <el-alert type="warning" :closable="false" show-icon>
            <template #title>
              <span>清理操作将永久删除日志，且此操作会被记录</span>
            </template>
          </el-alert>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deleteDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="confirmDelete" :loading="deleting">确认清理</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const submitting = ref(false)
const deleting = ref(false)
const detailVisible = ref(false)
const addDialogVisible = ref(false)
const deleteDialogVisible = ref(false)
const addFormRef = ref()

const logList = ref([])
const total = ref(0)
const currentLog = ref(null)

const isAdmin = computed(() => {
  const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
  return userInfo.roles?.includes('admin')
})

const queryParams = reactive({
  page: 1,
  size: 20,
  dateRange: null,
  username: '',
  operationType: '',
  status: null
})

const addForm = reactive({
  operationType: 'system_note',
  operationDesc: ''
})

const deleteForm = reactive({
  type: 'before',
  beforeDate: '',
  dateRange: null
})

const addRules = {
  operationType: [{ required: true, message: '请选择日志类型', trigger: 'change' }],
  operationDesc: [{ required: true, message: '请输入日志内容', trigger: 'blur' }]
}

const operationTypeMap = {
  login: { name: '登录', type: 'primary' },
  logout: { name: '登出', type: 'info' },
  upload: { name: '上传', type: 'success' },
  detect: { name: '检测', type: 'warning' },
  audit: { name: '审核', type: 'warning' },
  delete: { name: '删除', type: 'danger' },
  export: { name: '导出', type: 'success' },
  user_manage: { name: '用户管理', type: 'danger' },
  system_config: { name: '系统配置', type: 'danger' },
  system_note: { name: '系统备注', type: 'info' },
  manual_record: { name: '人工记录', type: 'info' },
  operation_record: { name: '运维记录', type: 'warning' }
}

const getOperationName = (type) => operationTypeMap[type]?.name || type
const getOperationTagType = (type) => operationTypeMap[type]?.type || 'info'

const getMethodTagType = (method) => {
  const map = {
    GET: 'success',
    POST: 'primary',
    PUT: 'warning',
    DELETE: 'danger'
  }
  return map[method] || 'info'
}

const formatJson = (str) => {
  if (!str) return '-'
  try {
    const obj = JSON.parse(str)
    return JSON.stringify(obj, null, 2)
  } catch {
    return str
  }
}

const loadLogs = async () => {
  loading.value = true
  try {
    const params = { ...queryParams }
    if (params.dateRange && params.dateRange.length === 2) {
      params.startDate = params.dateRange[0]
      params.endDate = params.dateRange[1]
    }
    delete params.dateRange
    
    const res = await request.get('/log/list', { params })
    logList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const resetQuery = () => {
  queryParams.dateRange = null
  queryParams.username = ''
  queryParams.operationType = ''
  queryParams.status = null
  loadLogs()
}

const viewDetail = (row) => {
  currentLog.value = row
  detailVisible.value = true
}

const handleAdd = () => {
  addForm.operationType = 'system_note'
  addForm.operationDesc = ''
  addDialogVisible.value = true
}

const submitAdd = async () => {
  if (!addFormRef.value) return
  
  await addFormRef.value.validate(async (valid) => {
    if (!valid) return
    
    submitting.value = true
    try {
      await request.post('/log', addForm)
      ElMessage.success('添加成功')
      addDialogVisible.value = false
      loadLogs()
    } catch (error) {
      console.error(error)
    } finally {
      submitting.value = false
    }
  })
}

const exportLogs = async () => {
  try {
    const params = { ...queryParams }
    if (params.dateRange && params.dateRange.length === 2) {
      params.startDate = params.dateRange[0]
      params.endDate = params.dateRange[1]
    }
    delete params.dateRange
    delete params.page
    delete params.size
    
    const res = await request.get('/log/export', { params, responseType: 'blob' })
    const blob = new Blob([res], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', `操作日志_${new Date().toISOString().slice(0, 10)}.xlsx`)
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch (error) {
    console.error(error)
    ElMessage.error('导出失败')
  }
}

const batchDelete = () => {
  deleteForm.type = 'before'
  deleteForm.beforeDate = ''
  deleteForm.dateRange = null
  deleteDialogVisible.value = true
}

const confirmDelete = async () => {
  if (deleteForm.type === 'before' && !deleteForm.beforeDate) {
    ElMessage.warning('请选择截止时间')
    return
  }
  if (deleteForm.type === 'range' && (!deleteForm.dateRange || deleteForm.dateRange.length !== 2)) {
    ElMessage.warning('请选择时间范围')
    return
  }
  
  try {
    await ElMessageBox.confirm('确定要清理日志吗？此操作不可恢复！', '警告', { type: 'warning' })
    
    deleting.value = true
    const params = {}
    if (deleteForm.type === 'before') {
      params.beforeDate = deleteForm.beforeDate
    } else if (deleteForm.dateRange) {
      params.startDate = deleteForm.dateRange[0]
      params.endDate = deleteForm.dateRange[1]
    }
    
    await request.delete('/log/clean', { params })
    ElMessage.success('清理完成')
    deleteDialogVisible.value = false
    loadLogs()
  } catch (error) {
    if (error !== 'cancel') {
      console.error(error)
    }
  } finally {
    deleting.value = false
  }
}

onMounted(() => {
  loadLogs()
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
</style>
