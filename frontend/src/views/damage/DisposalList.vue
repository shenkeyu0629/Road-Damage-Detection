<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :inline="true" :model="searchForm">
        <el-form-item label="处置状态">
          <el-select v-model="searchForm.status" placeholder="请选择状态" clearable>
            <el-option label="待处理" value="pending" />
            <el-option label="进行中" value="in_progress" />
            <el-option label="已完成" value="completed" />
            <el-option label="已验收" value="verified" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>
    
    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column type="index" label="序号" width="60" />
      <el-table-column prop="disposalType" label="处置类型" width="100">
        <template #default="{ row }">
          {{ getDisposalType(row.disposalType) }}
        </template>
      </el-table-column>
      <el-table-column prop="disposalMethod" label="处置方式" width="120" />
      <el-table-column prop="disposalDesc" label="处置描述" show-overflow-tooltip />
      <el-table-column prop="cost" label="费用(元)" width="100" />
      <el-table-column prop="executorName" label="执行人" width="100" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)">{{ getStatusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="180" />
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleView(row)">查看</el-button>
          <el-button type="success" link @click="handleVerify(row)" v-if="row.status === 'completed'">验收</el-button>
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
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getDisposalList, updateDisposalStatus } from '@/api/alarm'

const loading = ref(false)
const tableData = ref([])

const searchForm = reactive({
  status: ''
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const disposalTypeMap = {
  repair: '维修',
  monitor: '监控',
  ignore: '忽略'
}

const statusMap = {
  pending: { text: '待处理', type: 'info' },
  in_progress: { text: '进行中', type: 'warning' },
  completed: { text: '已完成', type: 'primary' },
  verified: { text: '已验收', type: 'success' }
}

const getDisposalType = (type) => disposalTypeMap[type] || type
const getStatusType = (status) => statusMap[status]?.type || 'info'
const getStatusText = (status) => statusMap[status]?.text || status

const loadData = async () => {
  loading.value = true
  try {
    const res = await getDisposalList({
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
  handleSearch()
}

const handleView = (row) => {
  ElMessage.info('查看处置详情: ' + row.id)
}

const handleVerify = async (row) => {
  const { value } = await ElMessageBox.prompt('请输入验收结果', '验收', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPattern: /\S+/,
    inputErrorMessage: '请输入验收结果'
  })
  
  await updateDisposalStatus(row.id, 'verified', value)
  ElMessage.success('验收成功')
  loadData()
}

onMounted(() => {
  loadData()
})
</script>
