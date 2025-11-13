<template>
  <div class="control-panel">
    <h3>LLM BenchForge</h3>

    <div class="form-group">
      <label>模型</label>
      <select v-model="form.model">
        <option value="deepseek-chat">DeepSeek Chat</option>
      </select>
    </div>

    <div class="form-group">
      <label>陷阱类型</label>
      <select v-model="selectedTrapType" :disabled="store.templatesLoading || !trapOptions.length">
        <option disabled value="">请选择陷阱类型</option>
        <option v-for="option in trapOptions" :key="option.value" :value="option.value">
          {{ option.label }}
        </option>
      </select>
      <p v-if="store.templatesLoading" class="helper">模板加载中...</p>
    </div>

    <div class="form-group">
      <label>题目格式</label>
      <select
        v-model="selectedFormat"
        :disabled="formatOptions.length === 0"
      >
        <option disabled value="">请选择题目格式</option>
        <option v-for="option in formatOptions" :key="option.value" :value="option.value">
          {{ option.label }}
        </option>
      </select>
    </div>

    <div v-if="currentMeta" class="template-description">
      <p>{{ currentMeta.description }}</p>
    </div>

    <div v-if="currentMeta?.parameters?.length" class="dynamic-params">
      <div v-for="param in currentMeta.parameters" :key="param.name" class="form-group">
        <label>
          {{ param.label || param.name }}
          <span v-if="param.required" class="required">*</span>
        </label>
        <input
          type="text"
          v-model="form.parameters[param.name]"
          :placeholder="param.placeholder || ''"
        />
      </div>
    </div>

    <div class="form-group">
      <label>生成数量</label>
      <input type="number" v-model.number="form.count" min="1" />
    </div>

    <FileUploader v-if="selectedTrapType === 'RAG_PROBE'" />

    <button @click="handleSubmit" :disabled="isSubmitDisabled" class="submit-btn">
      {{ store.isLoading ? '生成中...' : '开始锻造' }}
    </button>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useBenchmarkStore } from '../store/benchmark'
import FileUploader from './FileUploader.vue'

const store = useBenchmarkStore()
const trapLabelMap = {
  LOGIC_TRAP: '逻辑陷阱',
  FACTUAL_TRAP: '事实陷阱',
  RAG_PROBE: 'RAG 探针',
}
const formatLabelMap = {
  OPEN_ENDED: '开放问答',
  MULTIPLE_CHOICE: '选择题',
}

const selectedTrapType = ref('')
const selectedFormat = ref('')
const form = reactive({
  model: 'deepseek-chat',
  trapType: '',
  questionFormat: '',
  count: 5,
  parameters: {},
})

const trapOptions = computed(() =>
  store.trapTypes.map((trap) => ({
    value: trap,
    label: trapLabelMap[trap] || trap,
  }))
)

const formatOptions = computed(() => {
  if (!selectedTrapType.value) return []
  return store.formatsByTrap(selectedTrapType.value).map((format) => ({
    value: format,
    label: formatLabelMap[format] || format,
  }))
})

const currentMeta = computed(() =>
  store.templateByCombination(form.trapType, form.questionFormat)
)

const isSubmitDisabled = computed(() => {
  if (store.isLoading || !form.trapType || !form.questionFormat) {
    return true
  }
  if (form.trapType === 'RAG_PROBE' && !store.hasRagFile) {
    return true
  }
  return false
})

// 初始化模板
onMounted(async () => {
  await store.fetchTemplates()
  if (trapOptions.value.length) {
    selectedTrapType.value = trapOptions.value[0].value
  }
})

watch(
  () => store.templateMatrix,
  (matrix) => {
    const traps = Object.keys(matrix || {})
    if (!traps.length) {
      selectedTrapType.value = ''
      selectedFormat.value = ''
      return
    }
    if (!traps.includes(selectedTrapType.value)) {
      selectedTrapType.value = traps[0]
    }
  }
)

watch(selectedTrapType, (trap) => {
  form.trapType = trap
  const formats = store.formatsByTrap(trap)
  if (!formats.length) {
    selectedFormat.value = ''
    form.questionFormat = ''
    form.parameters = {}
    return
  }
  if (!formats.includes(selectedFormat.value)) {
    selectedFormat.value = formats[0]
  }
})

watch(selectedFormat, (format) => {
  form.questionFormat = format
  resetParameters()
})

function resetParameters() {
  form.parameters = {}
  if (!currentMeta.value?.parameters) {
    return
  }
  currentMeta.value.parameters.forEach((param) => {
    form.parameters[param.name] = param.defaultValue ?? ''
  })
}

function handleSubmit() {
  if (isSubmitDisabled.value) {
    return
  }
  if (currentMeta.value?.parameters?.length) {
    const missing = currentMeta.value.parameters.find((param) => {
      if (!param.required) return false
      const value = form.parameters[param.name]
      return value === undefined || value === null || String(value).trim() === ''
    })
    if (missing) {
      ElMessage.error(`请填写必填参数：${missing.label || missing.name}`)
      return
    }
  }
  const payload = {
    model: form.model,
    trapType: form.trapType,
    questionFormat: form.questionFormat,
    count: form.count,
    parameters: { ...form.parameters },
  }
  store.generate(payload)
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

.helper {
  margin: 4px 0 0;
  font-size: 12px;
  color: #909399;
}

.template-description {
  padding: 10px;
  margin-bottom: 12px;
  background: #fff;
  border-radius: 4px;
  border-left: 3px solid #409eff;
  color: #606266;
  font-size: 13px;
}

.dynamic-params {
  padding: 12px;
  background: #fff;
  border-radius: 4px;
  margin-bottom: 12px;
  border: 1px solid #ebeef5;
}

.required {
  color: #f56c6c;
  margin-left: 4px;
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
