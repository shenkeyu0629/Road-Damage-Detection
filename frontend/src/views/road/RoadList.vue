<template>
  <div class="page-container">
    <div class="search-form">
      <el-form :inline="true" :model="searchForm">
        <el-form-item label="道路名称">
          <el-input v-model="searchForm.roadName" placeholder="请输入道路名称" clearable />
        </el-form-item>
        <el-form-item label="所属区域">
          <el-input v-model="searchForm.region" placeholder="请输入区域" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>
    
    <div class="table-operations">
      <el-button type="primary" @click="handleAdd">新增道路</el-button>
    </div>
    
    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column prop="roadName" label="道路名称" />
      <el-table-column prop="roadCode" label="道路编码" width="120" />
      <el-table-column prop="roadLevel" label="道路等级" width="100">
        <template #default="{ row }">
          <el-tag>{{ getLevelName(row.roadLevel) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="totalLength" label="总长度(km)" width="100" />
      <el-table-column prop="region" label="所属区域" width="120" />
      <el-table-column prop="manageUnit" label="管理单位" />
      <el-table-column prop="status" label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
          <el-button type="primary" link @click="handleViewSections(row)">路段</el-button>
          <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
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
    
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="道路名称" prop="roadName">
          <el-input v-model="form.roadName" placeholder="请输入道路名称" />
        </el-form-item>
        <el-form-item label="道路编码" prop="roadCode">
          <el-input v-model="form.roadCode" placeholder="请输入道路编码" />
        </el-form-item>
        <el-form-item label="道路等级" prop="roadLevel">
          <el-select v-model="form.roadLevel" placeholder="请选择道路等级">
            <el-option label="高速公路" value="highway" />
            <el-option label="国道" value="national" />
            <el-option label="省道" value="provincial" />
            <el-option label="县道" value="county" />
            <el-option label="城市道路" value="city" />
          </el-select>
        </el-form-item>
        <el-form-item label="起点" prop="startPoint">
          <el-input v-model="form.startPoint" placeholder="请输入起点" />
        </el-form-item>
        <el-form-item label="终点" prop="endPoint">
          <el-input v-model="form.endPoint" placeholder="请输入终点" />
        </el-form-item>
        <el-form-item label="总长度(km)" prop="totalLength">
          <el-input-number v-model="form.totalLength" :min="0" :precision="2" />
        </el-form-item>
        <el-form-item label="所属区域" prop="region">
          <el-input v-model="form.region" placeholder="请输入所属区域" />
        </el-form-item>
        <el-form-item label="管理单位" prop="manageUnit">
          <el-input v-model="form.manageUnit" placeholder="请输入管理单位" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" type="textarea" rows="3" placeholder="请输入描述" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getRoadList, createRoad, updateRoad, deleteRoad } from '@/api/road'

const router = useRouter()
const loading = ref(false)
const tableData = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('新增道路')
const formRef = ref()

const searchForm = reactive({
  roadName: '',
  region: ''
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const form = reactive({
  id: null,
  roadName: '',
  roadCode: '',
  roadLevel: '',
  startPoint: '',
  endPoint: '',
  totalLength: 0,
  region: '',
  manageUnit: '',
  status: 1,
  description: ''
})

const rules = {
  roadName: [{ required: true, message: '请输入道路名称', trigger: 'blur' }],
  roadCode: [{ required: true, message: '请输入道路编码', trigger: 'blur' }],
  roadLevel: [{ required: true, message: '请选择道路等级', trigger: 'change' }]
}

const levelMap = {
  highway: '高速公路',
  national: '国道',
  provincial: '省道',
  county: '县道',
  city: '城市道路'
}

const getLevelName = (level) => levelMap[level] || level

const loadData = async () => {
  loading.value = true
  try {
    const res = await getRoadList({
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
  searchForm.roadName = ''
  searchForm.region = ''
  handleSearch()
}

const handleAdd = () => {
  dialogTitle.value = '新增道路'
  Object.assign(form, {
    id: null,
    roadName: '',
    roadCode: '',
    roadLevel: '',
    startPoint: '',
    endPoint: '',
    totalLength: 0,
    region: '',
    manageUnit: '',
    status: 1,
    description: ''
  })
  dialogVisible.value = true
}

const handleEdit = (row) => {
  dialogTitle.value = '编辑道路'
  Object.assign(form, row)
  dialogVisible.value = true
}

const handleDelete = async (row) => {
  await ElMessageBox.confirm('确定要删除该道路吗？', '提示', { type: 'warning' })
  await deleteRoad(row.id)
  ElMessage.success('删除成功')
  loadData()
}

const handleViewSections = (row) => {
  router.push({ path: '/road/section', query: { roadId: row.id } })
}

const handleSubmit = async () => {
  await formRef.value.validate()
  
  if (form.id) {
    await updateRoad(form)
    ElMessage.success('更新成功')
  } else {
    await createRoad(form)
    ElMessage.success('创建成功')
  }
  
  dialogVisible.value = false
  loadData()
}

onMounted(() => {
  loadData()
})
</script>
