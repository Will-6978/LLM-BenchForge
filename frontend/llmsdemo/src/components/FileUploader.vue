<template>
  <div>
    <el-upload
      :before-upload="handleBeforeUpload"
      :show-file-list="false"
      :on-change="handleChange"
    >
      <el-button>上传文件 (RAG)</el-button>
    </el-upload>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'

function handleBeforeUpload(file) {
  // prevent auto upload; we'll handle file content in client
  return false
}

function handleChange(file) {
  ElMessage.success('已选择: ' + file.name)
}
</script>
