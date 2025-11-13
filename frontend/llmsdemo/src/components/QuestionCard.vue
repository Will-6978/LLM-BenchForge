<template>
  <div class="card">
    <small class="meta">
      {{ question.category || '未知分类' }} · {{ question.format || '开放问答' }} | {{ question.modelUsed }}
    </small>
    <p class="question">{{ question.question }}</p>

    <div v-if="question.options?.length" class="options">
      <div
        v-for="(option, index) in question.options"
        :key="index"
        class="option-item"
        :class="{ correct: index === question.correctOptionIndex }"
      >
        <span class="label">{{ String.fromCharCode(65 + index) }}.</span>
        <span class="content">{{ option }}</span>
        <span v-if="index === question.correctOptionIndex" class="badge">正确</span>
      </div>
    </div>
    
    <button @click="showAnswer = !showAnswer" class="toggle-btn">
      {{ showAnswer ? '隐藏' : '显示' }}答案/分析
    </button>
    
    <div v-if="showAnswer" class="answer-panel">
      <strong>标准答案:</strong>
      <p>{{ question.groundTruthAnswer }}</p>
      <strong>陷阱分析:</strong>
      <p>{{ question.analysis }}</p>
      <template v-if="question.extra">
        <strong>附加信息:</strong>
        <pre class="extra">{{ stringifyExtra(question.extra) }}</pre>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

defineProps({
  question: { type: Object, required: true } // QuestionDTO
})

const showAnswer = ref(false)

function stringifyExtra(extra) {
  try {
    return JSON.stringify(extra, null, 2)
  } catch (error) {
    return String(extra)
  }
}
</script>

<style scoped>
.card {
  padding: 12px;
  background: white;
  border: 1px solid #ddd;
  border-radius: 4px;
  margin-bottom: 12px;
}

.meta {
  display: block;
  color: #999;
  margin-bottom: 8px;
}

.question {
  margin: 8px 0;
  font-size: 14px;
  line-height: 1.6;
}

.options {
  margin-bottom: 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.option-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #f9fafc;
  font-size: 13px;
}

.option-item.correct {
  border-color: #67c23a;
  background: #f0f9eb;
}

.label {
  font-weight: 600;
  color: #606266;
}

.badge {
  margin-left: auto;
  font-size: 12px;
  color: #67c23a;
  font-weight: 600;
}

.toggle-btn {
  padding: 6px 12px;
  background: #409eff;
  color: white;
  border: none;
  border-radius: 3px;
  cursor: pointer;
  font-size: 12px;
}

.toggle-btn:hover {
  background: #66b1ff;
}

.answer-panel {
  margin-top: 12px;
  padding: 12px;
  background: #f5f7fa;
  border-left: 3px solid #409eff;
  border-radius: 3px;
}

.answer-panel strong {
  display: block;
  margin-top: 8px;
  margin-bottom: 4px;
}

.answer-panel p {
  margin: 4px 0;
  font-size: 13px;
  line-height: 1.5;
}

.extra {
  margin: 4px 0 0;
  padding: 8px;
  background: #fff;
  border-radius: 4px;
  border: 1px dashed #dcdfe6;
  font-size: 12px;
  color: #606266;
  overflow-x: auto;
}
</style>
