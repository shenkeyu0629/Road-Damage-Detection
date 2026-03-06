<template>
  <div class="page-container">
    <el-row :gutter="20">
      <el-col :span="24">
        <el-card class="filter-card">
          <el-form :inline="true" :model="queryParams">
            <el-form-item label="选择道路">
              <el-select v-model="queryParams.roadId" placeholder="全部道路" clearable style="width: 180px" @change="handleRoadChange">
                <el-option v-for="road in roadList" :key="road.id" :label="road.roadName" :value="road.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="选择路段">
              <el-select v-model="queryParams.sectionId" placeholder="全部路段" clearable style="width: 180px">
                <el-option v-for="section in sectionList" :key="section.id" :label="section.sectionName" :value="section.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="时间范围">
              <el-date-picker v-model="queryParams.dateRange" type="daterange" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 240px" value-format="YYYY-MM-DD" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="loadStatistics">
                <el-icon><Search /></el-icon>
                查询
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>
    
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <el-icon class="stat-icon" style="color: #409eff"><Warning /></el-icon>
            <div class="stat-info">
              <div class="stat-value">{{ statistics.totalDamages || 0 }}</div>
              <div class="stat-label">病害总数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <el-icon class="stat-icon" style="color: #67c23a"><CircleCheck /></el-icon>
            <div class="stat-info">
              <div class="stat-value minor">{{ statistics.minorCount || 0 }}</div>
              <div class="stat-label">轻微病害</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <el-icon class="stat-icon" style="color: #e6a23c"><Remove /></el-icon>
            <div class="stat-info">
              <div class="stat-value moderate">{{ statistics.moderateCount || 0 }}</div>
              <div class="stat-label">中等病害</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <el-icon class="stat-icon" style="color: #f56c6c"><CircleClose /></el-icon>
            <div class="stat-info">
              <div class="stat-value severe">{{ statistics.severeCount || 0 }}</div>
              <div class="stat-label">严重病害</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
    
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="12">
        <el-card>
          <template #header>
            <span>病害类型分布</span>
          </template>
          <div ref="typeChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>
            <span>病害等级分布</span>
          </template>
          <div ref="levelChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>
    
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="24">
        <el-card>
          <template #header>
            <span>病害趋势分析</span>
          </template>
          <div ref="trendChartRef" class="chart-container-lg"></div>
        </el-card>
      </el-col>
    </el-row>
    
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="24">
        <el-card>
          <template #header>
            <span>各道路病害统计</span>
          </template>
          <el-table :data="roadStatistics" border stripe>
            <el-table-column prop="roadName" label="道路名称" />
            <el-table-column prop="totalDamages" label="病害总数" width="100">
              <template #default="{ row }">
                <el-tag type="danger">{{ row.totalDamages }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="minorCount" label="轻微" width="80">
              <template #default="{ row }">
                <span class="minor-text">{{ row.minorCount }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="moderateCount" label="中等" width="80">
              <template #default="{ row }">
                <span class="moderate-text">{{ row.moderateCount }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="severeCount" label="严重" width="80">
              <template #default="{ row }">
                <span class="severe-text">{{ row.severeCount }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="inspectionCount" label="巡检次数" width="100" />
            <el-table-column label="健康指数" width="150">
              <template #default="{ row }">
                <el-progress :percentage="row.healthIndex || 100" :color="getHealthColor(row.healthIndex)" :stroke-width="10" />
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick } from 'vue'
import request from '@/utils/request'
import * as echarts from 'echarts'

const typeChartRef = ref()
const levelChartRef = ref()
const trendChartRef = ref()
let typeChart = null
let levelChart = null
let trendChart = null

const roadList = ref([])
const sectionList = ref([])

const queryParams = reactive({
  roadId: null,
  sectionId: null,
  dateRange: null
})

const statistics = reactive({
  totalDamages: 0,
  minorCount: 0,
  moderateCount: 0,
  severeCount: 0
})

const roadStatistics = ref([])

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

const loadStatistics = async () => {
  try {
    const params = { ...queryParams }
    if (params.dateRange && params.dateRange.length === 2) {
      params.startDate = params.dateRange[0]
      params.endDate = params.dateRange[1]
    }
    delete params.dateRange
    
    const res = await request.get('/statistics/damage', { params })
    const data = res.data || {}
    
    statistics.totalDamages = data.totalCount || 0
    statistics.minorCount = data.byLevel?.minor || 0
    statistics.moderateCount = data.byLevel?.moderate || 0
    statistics.severeCount = data.byLevel?.severe || 0
    
    roadStatistics.value = data.byRoad || []
    
    nextTick(() => {
      renderTypeChart(data.byType || {})
      renderLevelChart(data.byLevel || {})
      renderTrendChart(data.trend || [])
    })
  } catch (error) {
    console.error(error)
  }
}

const renderTypeChart = (data) => {
  if (!typeChartRef.value) return
  if (!typeChart) {
    typeChart = echarts.init(typeChartRef.value)
  }
  
  const chartData = Object.entries(data).map(([name, value]) => ({ name, value }))
  
  typeChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { orient: 'vertical', left: 'left' },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      avoidLabelOverlap: false,
      itemStyle: { borderRadius: 10, borderColor: '#fff', borderWidth: 2 },
      label: { show: false },
      emphasis: { label: { show: true, fontSize: 14, fontWeight: 'bold' } },
      labelLine: { show: false },
      data: chartData
    }]
  })
}

const renderLevelChart = (data) => {
  if (!levelChartRef.value) return
  if (!levelChart) {
    levelChart = echarts.init(levelChartRef.value)
  }
  
  levelChart.setOption({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: ['轻微', '中等', '严重'] },
    yAxis: { type: 'value' },
    series: [{
      type: 'bar',
      data: [
        { value: data.minor || 0, itemStyle: { color: '#67c23a' } },
        { value: data.moderate || 0, itemStyle: { color: '#e6a23c' } },
        { value: data.severe || 0, itemStyle: { color: '#f56c6c' } }
      ],
      barWidth: '50%',
      label: { show: true, position: 'top' }
    }]
  })
}

const renderTrendChart = (data) => {
  if (!trendChartRef.value) return
  if (!trendChart) {
    trendChart = echarts.init(trendChartRef.value)
  }
  
  const dates = data.map(item => item.date)
  const counts = data.map(item => item.count)
  
  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', boundaryGap: false, data: dates },
    yAxis: { type: 'value' },
    series: [{
      type: 'line',
      data: counts,
      smooth: true,
      areaStyle: { color: 'rgba(64, 158, 255, 0.2)' },
      lineStyle: { color: '#409eff', width: 2 },
      itemStyle: { color: '#409eff' }
    }]
  })
}

const getHealthColor = (index) => {
  if (index >= 80) return '#67c23a'
  if (index >= 60) return '#e6a23c'
  return '#f56c6c'
}

const handleResize = () => {
  typeChart?.resize()
  levelChart?.resize()
  trendChart?.resize()
}

onMounted(() => {
  loadRoadList()
  loadStatistics()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  typeChart?.dispose()
  levelChart?.dispose()
  trendChart?.dispose()
})
</script>

<style scoped>
.filter-card {
  margin-bottom: 0;
}

.stat-card {
  border-radius: 12px;
}

.stat-content {
  display: flex;
  align-items: center;
  padding: 10px;
}

.stat-icon {
  font-size: 48px;
  margin-right: 15px;
}

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #303133;
}

.stat-value.minor { color: #67c23a; }
.stat-value.moderate { color: #e6a23c; }
.stat-value.severe { color: #f56c6c; }

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 5px;
}

.chart-container {
  height: 300px;
}

.chart-container-lg {
  height: 350px;
}

.minor-text { color: #67c23a; font-weight: bold; }
.moderate-text { color: #e6a23c; font-weight: bold; }
.severe-text { color: #f56c6c; font-weight: bold; }
</style>
