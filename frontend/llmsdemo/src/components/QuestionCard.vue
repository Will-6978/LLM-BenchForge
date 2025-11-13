<template>
  <div class="card">
    <small class="meta">{{ question.category }} | {{ question.modelUsed }}</small>
    <p class="question">{{ question.question }}</p>
    
    <button @click="showAnswer = !showAnswer" class="toggle-btn">
      {{ showAnswer ? '隐藏' : '显示' }}答案/分析
    </button>
    
    <div v-if="showAnswer" class="answer-panel">
      <strong>标准答案:</strong>
      <p>{{ question.groundTruthAnswer }}</p>
      <strong>陷阱分析:</strong>
      <p>{{ question.analysis }}</p>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

defineProps({
  question: { type: Object, required: true } // QuestionDTO
})

const showAnswer = ref(false)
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
</style>
