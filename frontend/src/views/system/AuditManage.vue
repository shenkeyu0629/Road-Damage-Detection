<template>
  <div class="page-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>审核流程配置</span>
        </div>
      </template>
      
      <el-form :model="config" label-width="120px" class="config-form">
        <el-form-item label="强制审核">
          <el-switch v-model="config.enabled" />
          <span class="form-tip">开启后，所有检测结果必须经过审核才能入库</span>
        </el-form-item>
        
        <el-form-item label="审核级别">
          <el-radio-group v-model="config.level" :disabled="!config.enabled">
            <el-radio value="single">单级审核</el-radio>
            <el-radio value="double">双级审核</el-radio>
          </el-radio-group>
          <div class="form-tip">
            单级：仅审核员审核；双级：审核员初审 + 高级工程师复审
          </div>
        </el-form-item>
        
        <el-form-item label="置信度阈值">
          <el-slider v-model="config.confidenceThreshold" :min="0" :max="100" :step="5" show-input style="width: 300px" />
          <div class="form-tip">置信度低于此阈值的检测结果将强制进入审核流程</div>
        </el-form-item>
        
        <el-form-item label="强制审核类型">
          <el-checkbox-group v-model="config.forceReviewTypes">
            <el-checkbox label="坑槽" value="pothole" />
            <el-checkbox label="龟裂" value="alligator_crack" />
            <el-checkbox label="横向裂缝" value="transverse_crack" />
            <el-checkbox label="纵向裂缝" value="longitudinal_crack" />
          </el-checkbox-group>
          <div class="form-tip">选中的病害类型无论置信度高低，都必须审核</div>
        </el-form-item>
        
        <el-form-item label="审核人指定">
          <el-select v-model="config.reviewerAssignment" style="width: 200px">
            <el-option label="按角色自动分配" value="role" />
            <el-option label="指定审核人" value="specific" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="指定审核人" v-if="config.reviewerAssignment === 'specific'">
          <el-select v-model="config.specificReviewers" multiple placeholder="请选择审核人" style="width: 300px">
            <el-option v-for="user in reviewerList" :key="user.id" :label="user.realName" :value="user.id" />
          </el-select>
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="saveConfig" :loading="saving">保存配置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    
    <el-card style="margin-top: 20px">
      <template #header>
        <div class="card-header">
          <span>待审核任务</span>
          <el-tag type="warning">{{ pendingTasks.length }} 条待处理</el-tag>
        </div>
      </template>
      
      <el-table :data="pendingTasks" v-loading="loading" border stripe>
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="roadName" label="道路" width="120" />
        <el-table-column prop="sectionName" label="路段" width="100" />
        <el-table-column label="病害数量" width="90">
          <template #default="{ row }">
            <el-tag type="danger">{{ row.damageCount }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="病害类型">
          <template #default="{ row }">
            <el-tag v-for="type in row.damageTypes" :key="type" size="small" style="margin-right: 3px">{{ type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="confidence" label="最低置信度" width="100">
          <template #default="{ row }">
            {{ (row.minConfidence * 100).toFixed(1) }}%
          </template>
        </el-table-column>
        <el-table-column prop="uploadTime" label="上传时间" width="160" />
        <el-table-column prop="uploaderName" label="上传人" width="100" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="reviewTask(row)">审核</el-button>
            <el-button type="success" size="small" @click="quickPass(row)">快速通过</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
    
    <el-dialog v-model="reviewDialogVisible" title="病害审核" width="900px">
      <el-row :gutter="20">
        <el-col :span="14">
          <div class="review-image">
            <el-image :src="currentTask?.imageUrl" fit="contain" style="width: 100%; max-height: 400px" />
          </div>
        </el-col>
        <el-col :span="10">
          <el-form :model="reviewForm" label-width="80px">
            <el-form-item label="道路">
              {{ currentTask?.roadName }}
            </el-form-item>
            <el-form-item label="路段">
              {{ currentTask?.sectionName }}
            </el-form-item>
            <el-form-item label="病害列表">
              <div class="damage-list">
                <div v-for="(damage, index) in currentTask?.damages" :key="index" class="damage-item">
                  <el-checkbox v-model="damage.checked" />
                  <span class="damage-type">{{ damage.type }}</span>
                  <el-tag :type="getLevelType(damage.level)" size="small">{{ damage.level }}</el-tag>
                  <span class="damage-conf">{{ (damage.confidence * 100).toFixed(1) }}%</span>
                </div>
              </div>
            </el-form-item>
            <el-form-item label="审核意见">
              <el-input v-model="reviewForm.comment" type="textarea" rows="3" placeholder="请输入审核意见" />
            </el-form-item>
            <el-form-item label="养护建议">
              <el-select v-model="reviewForm.suggestion" placeholder="请选择" style="width: 100%">
                <el-option label="立即维修" value="immediate" />
                <el-option label="计划维修" value="planned" />
                <el-option label="持续观察" value="observe" />
                <el-option label="无需处理" value="none" />
              </el-select>
            </el-form-item>
          </el-form>
        </el-col>
      </el-row>
      <template #footer>
        <el-button @click="reviewDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="rejectTask">驳回</el-button>
        <el-button type="success" @click="approveTask" :loading="submitting">通过</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const saving = ref(false)
const submitting = ref(false)
const reviewDialogVisible = ref(false)

const config = reactive({
  enabled: true,
  level: 'single',
  confidenceThreshold: 70,
  forceReviewTypes: ['pothole'],
  reviewerAssignment: 'role',
  specificReviewers: []
})

const reviewerList = ref([])
const pendingTasks = ref([])
const currentTask = ref(null)

const reviewForm = reactive({
  comment: '',
  suggestion: ''
})

const levelMap = {
  '轻微': 'success',
  '中等': 'warning',
  '严重': 'danger'
}

const getLevelType = (level) => levelMap[level] || 'info'

const saveConfig = async () => {
  saving.value = true
  try {
    await request.put('/audit/config', config)
    ElMessage.success('配置保存成功')
  } catch (error) {
    console.error(error)
  } finally {
    saving.value = false
  }
}

const loadConfig = async () => {
  try {
    const res = await request.get('/audit/config')
    if (res.data) {
      Object.assign(config, res.data)
    }
  } catch (error) {
    console.error(error)
  }
}

const loadReviewers = async () => {
  try {
    const res = await request.get('/user/list', { params: { role: 'reviewer', size: 100 } })
    reviewerList.value = res.data?.records || []
  } catch (error) {
    console.error(error)
  }
}

const loadPendingTasks = async () => {
  loading.value = true
  try {
    const res = await request.get('/audit/pending')
    pendingTasks.value = res.data || []
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const reviewTask = (task) => {
  currentTask.value = task
  reviewForm.comment = ''
  reviewForm.suggestion = ''
  reviewDialogVisible.value = true
}

const quickPass = async (task) => {
  try {
    await ElMessageBox.confirm('确定快速通过该检测记录？', '提示')
    await request.put(`/audit/task/${task.id}/approve`, { comment: '快速通过' })
    ElMessage.success('已通过')
    loadPendingTasks()
  } catch (error) {
    if (error !== 'cancel') {
      console.error(error)
    }
  }
}

const approveTask = async () => {
  submitting.value = true
  try {
    await request.put(`/audit/task/${currentTask.value.id}/approve`, {
      comment: reviewForm.comment,
      suggestion: reviewForm.suggestion,
      approvedDamages: currentTask.value.damages?.filter(d => d.checked).map(d => d.id)
    })
    ElMessage.success('审核通过')
    reviewDialogVisible.value = false
    loadPendingTasks()
  } catch (error) {
    console.error(error)
  } finally {
    submitting.value = false
  }
}

const rejectTask = async () => {
  if (!reviewForm.comment) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  
  submitting.value = true
  try {
    await request.put(`/audit/task/${currentTask.value.id}/reject`, {
      comment: reviewForm.comment
    })
    ElMessage.success('已驳回')
    reviewDialogVisible.value = false
    loadPendingTasks()
  } catch (error) {
    console.error(error)
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadConfig()
  loadReviewers()
  loadPendingTasks()
})
</script>

<style scoped>
.config-form {
  max-width: 800px;
}

.form-tip {
  color: #909399;
  font-size: 12px;
  margin-top: 5px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.review-image {
  background: #f5f7fa;
  border-radius: 8px;
  padding: 10px;
}

.damage-list {
  max-height: 200px;
  overflow-y: auto;
}

.damage-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px;
  border-bottom: 1px solid #ebeef5;
}

.damage-type {
  flex: 1;
}

.damage-conf {
  color: #909399;
  font-size: 12px;
}
</style>
