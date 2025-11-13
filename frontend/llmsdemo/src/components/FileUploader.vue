<template>
  <div class="uploader">
    <el-upload
      class="upload-trigger"
      :before-upload="handleBeforeUpload"
      :show-file-list="false"
      :on-change="handleChange"
      accept=".txt,.pdf,.md,.json"
    >
      <el-button type="primary" plain>选择 RAG 上下文文件</el-button>
    </el-upload>
    <div v-if="store.ragFileName" class="file-chip">
      <span class="name">{{ store.ragFileName }}</span>
      <el-button type="text" @click="handleClear">移除</el-button>
    </div>
    <p class="hint">支持文本、Markdown、PDF 等格式，大小以后端限制为准。</p>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { useBenchmarkStore } from '../store/benchmark'

const store = useBenchmarkStore()

function handleBeforeUpload() {
  // 阻止自动上传，由前端表单统一提交
  return false
}

function handleChange(uploadFile) {
  const rawFile = uploadFile?.raw
  if (!rawFile) {
    return
  }
  store.setRagFile(rawFile)
  ElMessage.success(`已选择：${rawFile.name}`)
}

function handleClear() {
  store.clearRagFile()
  ElMessage.info('已移除上传文件')
}
</script>

<style scoped>
.uploader {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.file-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  background: #f5f7fa;
  border-radius: 16px;
  border: 1px solid #dcdfe6;
}

.name {
  font-size: 13px;
  color: #606266;
}

.hint {
  margin: 0;
  font-size: 12px;
  color: #909399;
}
</style>
