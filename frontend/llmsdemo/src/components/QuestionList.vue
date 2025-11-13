<template>
  <div class="question-list">
    <div v-if="store.isLoading">运行中，请稍候…</div>
    <div v-if="store.errorMessage" class="error">{{ store.errorMessage }}</div>
    <QuestionCard
      v-for="q in store.generatedQuestions"
      :key="q.id"
      :question="q"
    />
    <div v-if="!store.isLoading && store.generatedQuestions.length === 0" class="empty">暂无结果</div>
  </div>
</template>

<script setup>
import { useBenchmarkStore } from '../store/benchmark'
import QuestionCard from './QuestionCard.vue'

const store = useBenchmarkStore()
</script>

<style scoped>
.error { color: red }
.empty { color: #666; padding: 12px }
</style>
