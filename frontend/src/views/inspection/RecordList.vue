<template>
  <div class="page-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>巡检记录查询与统计</span>
        </div>
      </template>
      
      <el-form :inline="true" :model="queryParams" class="search-form">
        <el-form-item label="道路">
          <el-select v-model="queryParams.roadId" placeholder="全部" clearable style="width: 150px" @change="handleRoadChange">
            <el-option v-for="road in roadList" :key="road.id" :label="road.roadName" :value="road.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="路段">
          <el-select v-model="queryParams.sectionId" placeholder="全部" clearable style="width: 150px">
            <el-option v-for="section in sectionList" :key="section.id" :label="section.sectionName" :value="section.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="病害等级">
          <el-select v-model="queryParams.damageLevel" placeholder="全部" clearable style="width: 120px">
            <el-option label="轻微" value="轻微" />
            <el-option label="中等" value="中等" />
            <el-option label="严重" value="严重" />
          </el-select>
        </el-form-item>
        <el-form-item label="巡检日期">
          <el-date-picker v-model="queryParams.dateRange" type="daterange" range-separator="-" start-placeholder="开始" end-placeholder="结束" style="width: 220px" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadRecords">
            <el-icon><Search /></el-icon>
            查询
          </el-button>
          <el-button @click="resetQuery">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
    
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-item">
            <div class="stat-value">{{ summaryStats.totalRecords }}</div>
            <div class="stat-label">巡检记录数</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-item">
            <div class="stat-value">{{ summaryStats.totalDamages }}</div>
            <div class="stat-label">检测病害数</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-item">
            <div class="stat-value">{{ summaryStats.severeRecords }}</div>
            <div class="stat-label">严重病害记录</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-item">
            <div class="stat-value">{{ summaryStats.roadsInspected }}</div>
            <div class="stat-label">巡检道路数</div>
          </div>
        </el-card>
      </el-col>
    </el-row>
    
    <el-card style="margin-top: 20px">
      <el-table :data="recordList" v-loading="loading" border stripe>
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="roadName" label="道路名称" width="120">
          <template #default="{ row }">
            {{ getRoadName(row.roadId) }}
          </template>
        </el-table-column>
        <el-table-column prop="sectionName" label="路段" width="100">
          <template #default="{ row }">
            {{ getSectionName(row.sectionId) }}
          </template>
        </el-table-column>
        <el-table-column prop="damageCount" label="病害数量" width="90">
          <template #default="{ row }">
            <el-tag type="danger">{{ row.damageCount || 0 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="damageLevel" label="病害等级" width="90">
          <template #default="{ row }">
            <el-tag :type="getLevelType(row.damageLevel)" size="small">{{ row.damageLevel || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="inspectionTime" label="巡检时间" width="160" />
        <el-table-column label="图片" width="80">
          <template #default="{ row }">
            <el-button v-if="row.imagePath" type="primary" link size="small" @click="showImage(row.imagePath)">查看</el-button>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="结果图" width="80">
          <template #default="{ row }">
            <el-button v-if="row.resultImagePath" type="success" link size="small" @click="showImage(row.resultImagePath)">查看</el-button>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="showDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-pagination
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadRecords"
        @current-change="loadRecords"
        class="pagination"
      />
    </el-card>
    
    <el-dialog v-model="detailVisible" title="巡检记录详情" width="700px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="道路">{{ getRoadName(currentRecord?.roadId) }}</el-descriptions-item>
        <el-descriptions-item label="路段">{{ getSectionName(currentRecord?.sectionId) }}</el-descriptions-item>
        <el-descriptions-item label="病害数量">{{ currentRecord?.damageCount }}</el-descriptions-item>
        <el-descriptions-item label="病害等级">
          <el-tag :type="getLevelType(currentRecord?.damageLevel)">{{ currentRecord?.damageLevel }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="巡检时间" :span="2">{{ currentRecord?.inspectionTime }}</el-descriptions-item>
      </el-descriptions>
      
      <div v-if="currentRecord?.damageCount > 0" style="margin-top: 20px">
        <h4>病害列表</h4>
        <el-table :data="damageList" border size="small">
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="damageType" label="病害类型" width="100" />
          <el-table-column prop="damageLevel" label="等级" width="80">
            <template #default="{ row }">
              <el-tag :type="getLevelType(row.damageLevel)" size="small">{{ row.damageLevel }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="confidence" label="置信度" width="80">
            <template #default="{ row }">
              {{ row.confidence ? (row.confidence * 100).toFixed(1) + '%' : '-' }}
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>
    
    <el-dialog v-model="imageVisible" title="图片预览" width="800px">
      <el-image :src="currentImage" fit="contain" style="width: 100%" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const recordList = ref([])
const total = ref(0)
const detailVisible = ref(false)
const imageVisible = ref(false)
const currentRecord = ref(null)
const currentImage = ref('')
const damageList = ref([])

const roadList = ref([])
const sectionList = ref([])

const queryParams = reactive({
  page: 1,
  size: 10,
  roadId: null,
  sectionId: null,
  damageLevel: null,
  dateRange: null
})

const summaryStats = computed(() => {
  const records = recordList.value
  const uniqueRoads = new Set(records.map(r => r.roadId).filter(Boolean))
  const severeRecords = records.filter(r => r.damageLevel === '严重').length
  const totalDamages = records.reduce((sum, r) => sum + (r.damageCount || 0), 0)
  
  return {
    totalRecords: total.value,
    totalDamages,
    severeRecords,
    roadsInspected: uniqueRoads.size
  }
})

const levelMap = {
  '轻微': 'success',
  '中等': 'warning',
  '严重': 'danger'
}

const getLevelType = (level) => levelMap[level] || 'info'

const loadRoadList = async () => {
  try {
    const res = await request.get('/road/list', { params: { size: 100 } })
    roadList.value = res.data?.records || []
  } catch (error) {
    console.error(error)
  }
}

const handleRoadChange = async (roadId) => {
  queryParams.sectionId = null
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

const getRoadName = (roadId) => {
  const road = roadList.value.find(r => r.id === roadId)
  return road?.roadName || '-'
}

const getSectionName = (sectionId) => {
  const section = sectionList.value.find(s => s.id === sectionId)
  return section?.sectionName || '-'
}

const loadRecords = async () => {
  loading.value = true
  try {
    const params = { ...queryParams }
    if (params.dateRange && params.dateRange.length === 2) {
      params.startDate = params.dateRange[0]
      params.endDate = params.dateRange[1]
    }
    delete params.dateRange
    
    const res = await request.get('/inspection/record/list', { params })
    recordList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    console.error(error)
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

const resetQuery = () => {
  queryParams.roadId = null
  queryParams.sectionId = null
  queryParams.damageLevel = null
  queryParams.dateRange = null
  sectionList.value = []
  loadRecords()
}

const showDetail = async (row) => {
  currentRecord.value = row
  
  if (row.damageCount > 0) {
    try {
      const res = await request.get(`/damage/record/${row.id}/damages`)
      damageList.value = res.data || []
    } catch (error) {
      damageList.value = []
    }
  } else {
    damageList.value = []
  }
  
  detailVisible.value = true
}

const showImage = (path) => {
  if (path) {
    currentImage.value = `/ai-api/api/v1/detection/result/${path.split(/[/\\]/).pop()}`
    imageVisible.value = true
  }
}

onMounted(() => {
  loadRoadList()
  loadRecords()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-form {
  margin-bottom: 0;
}

.stat-card {
  border-radius: 12px;
}

.stat-item {
  text-align: center;
  padding: 15px;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #409eff;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 5px;
}

.pagination {
  margin-top: 15px;
  justify-content: flex-end;
}
</style>
