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
      <label>任务模板</label>
      <select v-model="selectedTemplateKey" :disabled="store.templatesLoading || !store.availableTemplates.length">
        <option disabled value="">请选择模板</option>
        <option
          v-for="template in store.availableTemplates"
          :key="template.key"
          :value="template.key"
        >
          {{ template.displayName }}
        </option>
      </select>
      <p v-if="store.templatesLoading" class="helper">模板加载中...</p>
    </div>

    <div v-if="currentTemplate" class="template-description">
      <p>{{ currentTemplate.description }}</p>
    </div>

    <div v-if="currentTemplate?.parameters?.length" class="dynamic-params">
      <div v-for="param in currentTemplate.parameters" :key="param.name" class="form-group">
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

    <FileUploader v-if="selectedTemplateKey === 'RAG_PROBE'" />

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
const selectedTemplateKey = ref('')
const form = reactive({
  model: 'deepseek-chat',
  promptTemplateKey: '',
  count: 5,
  parameters: {},
})

const currentTemplate = computed(() =>
  store.availableTemplates.find((t) => t.key === selectedTemplateKey.value)
)

const isSubmitDisabled = computed(() => {
  if (store.isLoading || !form.promptTemplateKey) {
    return true
  }
  if (form.promptTemplateKey === 'RAG_PROBE' && !store.hasRagFile) {
    return true
  }
  return false
})

// 初始化模板
onMounted(async () => {
  await store.fetchTemplates()
  if (store.availableTemplates.length) {
    selectedTemplateKey.value = store.availableTemplates[0].key
  }
})

watch(
  () => store.availableTemplates,
  (templates) => {
    if (!templates.length) {
      selectedTemplateKey.value = ''
      return
    }
    if (!templates.some((tpl) => tpl.key === selectedTemplateKey.value)) {
      selectedTemplateKey.value = templates[0].key
    }
  }
)

watch(selectedTemplateKey, (key) => {
  form.promptTemplateKey = key
  resetParameters()
})

function resetParameters() {
  form.parameters = {}
  if (!currentTemplate.value?.parameters) {
    return
  }
  currentTemplate.value.parameters.forEach((param) => {
    form.parameters[param.name] = param.defaultValue ?? ''
  })
}

function handleSubmit() {
  if (isSubmitDisabled.value) {
    return
  }
  if (currentTemplate.value?.parameters?.length) {
    const missing = currentTemplate.value.parameters.find((param) => {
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
    promptTemplateKey: form.promptTemplateKey,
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
