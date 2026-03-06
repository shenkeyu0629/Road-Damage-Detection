<template>
  <div class="page-container">
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card>
          <template #header>
            <span>筛选条件</span>
          </template>
          <el-form :model="searchForm" label-width="80px">
            <el-form-item label="开始日期">
              <el-date-picker v-model="searchForm.startDate" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
            <el-form-item label="结束日期">
              <el-date-picker v-model="searchForm.endDate" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
            <el-form-item label="所属道路">
              <el-select v-model="searchForm.roadId" placeholder="请选择道路" clearable style="width: 100%">
                <el-option v-for="road in roadList" :key="road.id" :label="road.roadName" :value="road.id" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="loadStatistics">查询</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
      
      <el-col :span="18">
        <el-row :gutter="20">
          <el-col :span="6">
            <el-card class="stat-card">
              <div class="stat-content">
                <div class="stat-icon" style="background-color: #409EFF">
                  <el-icon><Warning /></el-icon>
                </div>
                <div class="stat-info">
                  <div class="stat-value">{{ stats.total || 0 }}</div>
                  <div class="stat-label">病害总数</div>
                </div>
              </div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card class="stat-card">
              <div class="stat-content">
                <div class="stat-icon" style="background-color: #67C23A">
                  <el-icon><CircleCheck /></el-icon>
                </div>
                <div class="stat-info">
                  <div class="stat-value">{{ stats.minor || 0 }}</div>
                  <div class="stat-label">轻微病害</div>
                </div>
              </div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card class="stat-card">
              <div class="stat-content">
                <div class="stat-icon" style="background-color: #E6A23C">
                  <el-icon><WarningFilled /></el-icon>
                </div>
                <div class="stat-info">
                  <div class="stat-value">{{ stats.moderate || 0 }}</div>
                  <div class="stat-label">中等病害</div>
                </div>
              </div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card class="stat-card">
              <div class="stat-content">
                <div class="stat-icon" style="background-color: #F56C6C">
                  <el-icon><CircleClose /></el-icon>
                </div>
                <div class="stat-info">
                  <div class="stat-value">{{ stats.severe || 0 }}</div>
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
              <div ref="pieChartRef" style="height: 350px"></div>
            </el-card>
          </el-col>
          <el-col :span="12">
            <el-card>
              <template #header>
                <span>病害等级分布</span>
              </template>
              <div ref="barChartRef" style="height: 350px"></div>
            </el-card>
          </el-col>
        </el-row>
        
        <el-row :gutter="20" style="margin-top: 20px">
          <el-col :span="24">
            <el-card>
              <template #header>
                <span>病害趋势</span>
              </template>
              <div ref="lineChartRef" style="height: 350px"></div>
            </el-card>
          </el-col>
        </el-row>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import * as echarts from 'echarts'
import { getDamageStatistics, getDamageTrend, getDamageDistribution } from '@/api/statistics'
import { getRoadList } from '@/api/road'

const pieChartRef = ref()
const barChartRef = ref()
const lineChartRef = ref()
const roadList = ref([])

const stats = ref({})

const searchForm = reactive({
  startDate: '',
  endDate: '',
  roadId: null
})

const loadRoadList = async () => {
  const res = await getRoadList({ page: 1, size: 100 })
  roadList.value = res.data?.records || []
}

const loadStatistics = async () => {
  const res = await getDamageStatistics(searchForm)
  stats.value = res.data || {}
  
  await initPieChart()
  await initBarChart()
  await initLineChart()
}

const initPieChart = async () => {
  const chart = echarts.init(pieChartRef.value)
  
  const res = await getDamageDistribution(searchForm)
  const byType = res.data?.byType || {}
  
  const data = Object.entries(byType).map(([name, value]) => ({ name, value }))
  
  const option = {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { orient: 'vertical', left: 'left' },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      data: data,
      emphasis: {
        itemStyle: {
          shadowBlur: 10,
          shadowOffsetX: 0,
          shadowColor: 'rgba(0, 0, 0, 0.5)'
        }
      },
      label: {
        show: true,
        formatter: '{b}: {c}'
      }
    }]
  }
  
  chart.setOption(option)
}

const initBarChart = async () => {
  const chart = echarts.init(barChartRef.value)
  
  const res = await getDamageDistribution(searchForm)
  const byLevel = res.data?.byLevel || {}
  
  const option = {
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: ['轻微', '中等', '严重'] },
    yAxis: { type: 'value' },
    series: [{
      data: [
        { value: byLevel.minor || 0, itemStyle: { color: '#67C23A' } },
        { value: byLevel.moderate || 0, itemStyle: { color: '#E6A23C' } },
        { value: byLevel.severe || 0, itemStyle: { color: '#F56C6C' } }
      ],
      type: 'bar',
      barWidth: '40%'
    }]
  }
  
  chart.setOption(option)
}

const initLineChart = async () => {
  const chart = echarts.init(lineChartRef.value)
  
  const res = await getDamageTrend(searchForm)
  const data = res.data || []
  
  const option = {
    tooltip: { trigger: 'axis' },
    legend: { data: ['病害总数', '轻微', '中等', '严重'] },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: data.map(d => d.date)
    },
    yAxis: { type: 'value' },
    series: [
      { name: '病害总数', type: 'line', data: data.map(d => d.total), smooth: true, lineStyle: { width: 3 } },
      { name: '轻微', type: 'line', data: data.map(d => d.minor), smooth: true },
      { name: '中等', type: 'line', data: data.map(d => d.moderate), smooth: true },
      { name: '严重', type: 'line', data: data.map(d => d.severe), smooth: true }
    ]
  }
  
  chart.setOption(option)
}

onMounted(async () => {
  await loadRoadList()
  await loadStatistics()
})
</script>
