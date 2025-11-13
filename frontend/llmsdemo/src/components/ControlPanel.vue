<template>
  <div class="control-panel">
    <h3>LLM BenchForge</h3>
    
    <div class="form-group">
      <label>Model</label>
      <select v-model="form.model">
        <option value="deepseek-v2">DeepSeek V2</option>
      </select>
    </div>

    <div class="form-group">
      <label>Template</label>
      <select v-model="selectedTemplateKey" @change="onTemplateChange">
        <option 
          v-for="template in store.availableTemplates" 
          :key="template.key" 
          :value="template.key"
        >
          {{ template.name }}
        </option>
      </select>
    </div>

    <div v-if="currentTemplate" class="dynamic-params">
      <div v-for="param in currentTemplate.params" :key="param" class="form-group">
        <label>{{ param }}</label>
        <input type="text" v-model="form.parameters[param]" />
      </div>
    </div>

    <div class="form-group">
      <label>Count</label>
      <input type="number" v-model.number="form.count" min="1" />
    </div>

    <FileUploader v-if="selectedTemplateKey === 'RAG_PROBE'" />

    <button @click="handleSubmit" :disabled="store.isLoading" class="submit-btn">
      {{ store.isLoading ? '生成中...' : '开始锻造' }}
    </button>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useBenchmarkStore } from '../store/benchmark'
import FileUploader from './FileUploader.vue'

const store = useBenchmarkStore()
const selectedTemplateKey = ref(store.availableTemplates[0].key)
const form = ref({
  model: 'deepseek-v2',
  promptTemplateKey: selectedTemplateKey.value,
  count: 5,
  parameters: {}
})

const currentTemplate = computed(() => 
  store.availableTemplates.find(t => t.key === selectedTemplateKey.value)
)

const onTemplateChange = () => {
  form.value.promptTemplateKey = selectedTemplateKey.value
  // 重置参数
  form.value.parameters = {}
}

const handleSubmit = () => {
  store.generate(form.value)
}
</script>

<style scoped>
.control-panel {
  padding: 16px;
  background: #f5f7fa;
  border-radius: 4px;
}

.control-panel h3 {
  margin-top: 0;
  color: #333;
}

.form-group {
  margin-bottom: 12px;
}

.form-group label {
  display: block;
  margin-bottom: 4px;
  font-weight: 500;
}

.form-group input,
.form-group select {
  width: 100%;
  padding: 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
}

.dynamic-params {
  padding: 12px;
  background: #fff;
  border-radius: 4px;
  margin-bottom: 12px;
}

.submit-btn {
  width: 100%;
  padding: 10px;
  background: #409eff;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-weight: 500;
}

.submit-btn:disabled {
  background: #ccc;
  cursor: not-allowed;
}
</style>
