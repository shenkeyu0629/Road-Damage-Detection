<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :inline="true" :model="searchForm">
        <el-form-item label="所属道路">
          <el-select v-model="searchForm.roadId" placeholder="请选择道路" clearable>
            <el-option v-for="road in roadList" :key="road.id" :label="road.roadName" :value="road.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="病害类型">
          <el-select v-model="searchForm.damageType" placeholder="请选择类型" clearable>
            <el-option label="纵向裂缝" value="纵向裂缝" />
            <el-option label="横向裂缝" value="横向裂缝" />
            <el-option label="龟裂" value="龟裂" />
            <el-option label="坑槽" value="坑槽" />
            <el-option label="车辙" value="车辙" />
            <el-option label="沉陷" value="沉陷" />
            <el-option label="剥落" value="剥落" />
          </el-select>
        </el-form-item>
        <el-form-item label="病害等级">
          <el-select v-model="searchForm.damageLevel" placeholder="请选择等级" clearable>
            <el-option label="轻微" value="minor" />
            <el-option label="中等" value="moderate" />
            <el-option label="严重" value="severe" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select v-model="searchForm.status" placeholder="请选择状态" clearable>
            <el-option label="已检测" value="detected" />
            <el-option label="已确认" value="confirmed" />
            <el-option label="处理中" value="processing" />
            <el-option label="已修复" value="repaired" />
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
      <el-table-column prop="damageType" label="病害类型" width="100" />
      <el-table-column prop="damageLevel" label="病害等级" width="100">
        <template #default="{ row }">
          <el-tag :type="getLevelType(row.damageLevel)">{{ getLevelText(row.damageLevel) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="confidence" label="置信度" width="100">
        <template #default="{ row }">
          {{ (row.confidence * 100).toFixed(1) }}%
        </template>
      </el-table-column>
      <el-table-column prop="area" label="面积(px²)" width="100" />
      <el-table-column prop="stakeNumber" label="桩号" width="100" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)">{{ getStatusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="检测时间" width="180" />
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleView(row)">查看</el-button>
          <el-button type="success" link @click="handleConfirm(row)" v-if="row.status === 'detected'">确认</el-button>
          <el-button type="warning" link @click="handleRepair(row)" v-if="row.status === 'confirmed'">修复</el-button>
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
import { ElMessage } from 'element-plus'
import { getDamageList, updateDamageStatus } from '@/api/damage'
import { getRoadList } from '@/api/road'

const loading = ref(false)
const tableData = ref([])
const roadList = ref([])

const searchForm = reactive({
  roadId: null,
  damageType: '',
  damageLevel: '',
  status: ''
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const levelMap = {
  minor: { text: '轻微', type: 'success' },
  moderate: { text: '中等', type: 'warning' },
  severe: { text: '严重', type: 'danger' }
}

const statusMap = {
  detected: { text: '已检测', type: 'info' },
  confirmed: { text: '已确认', type: 'primary' },
  processing: { text: '处理中', type: 'warning' },
  repaired: { text: '已修复', type: 'success' }
}

const getLevelType = (level) => levelMap[level]?.type || 'info'
const getLevelText = (level) => levelMap[level]?.text || level
const getStatusType = (status) => statusMap[status]?.type || 'info'
const getStatusText = (status) => statusMap[status]?.text || status

const loadRoadList = async () => {
  const res = await getRoadList({ page: 1, size: 100 })
  roadList.value = res.data?.records || []
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getDamageList({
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
  Object.assign(searchForm, { roadId: null, damageType: '', damageLevel: '', status: '' })
  handleSearch()
}

const handleView = (row) => {
  ElMessage.info('查看病害详情: ' + row.id)
}

const handleConfirm = async (row) => {
  await updateDamageStatus(row.id, 'confirmed')
  ElMessage.success('已确认')
  loadData()
}

const handleRepair = async (row) => {
  await updateDamageStatus(row.id, 'repaired')
  ElMessage.success('已标记为修复')
  loadData()
}

onMounted(async () => {
  await loadRoadList()
  loadData()
})
</script>
