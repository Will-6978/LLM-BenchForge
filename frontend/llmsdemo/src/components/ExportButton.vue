<template>
  <el-button @click="exportJson" type="primary">导出 JSON</el-button>
</template>

<script setup>
import { useBenchmarkStore } from '../store/benchmark'

const store = useBenchmarkStore()

function exportJson() {
  const dataStr = JSON.stringify(store.results, null, 2)
  const blob = new Blob([dataStr], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = 'questions.json'
  a.click()
  URL.revokeObjectURL(url)
}
</script>
