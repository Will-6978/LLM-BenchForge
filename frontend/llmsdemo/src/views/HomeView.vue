<template>
  <div class="home-container">
    <header class="app-header">
      <h1>🧠 智能出题系统</h1>
      <p class="subtitle">基于 Vue + Spring Boot 的 AI 辅助教学工具</p>
    </header>

    <main class="main-content">
      <section class="form-section">
        <el-form label-width="100px" class="generate-form">
          <el-form-item label="� 导入 PDF 背景">
            <div style="display:flex;gap:8px;align-items:center;">
              <input type="file" accept="application/pdf" @change="onFileChange" />
              <el-button size="small" @click="importPdf" :loading="importing" :disabled="!pdfFile">导入</el-button>
              <el-button size="small" type="text" @click="clearPdf">清除</el-button>
            </div>
            <div v-if="extractedText" style="margin-top:8px;">
              <el-input type="textarea" :rows="4" v-model="extractedText" placeholder="导入后会在此显示提取的文本，您可以编辑后作为题目主题" />
            </div>
          </el-form-item>
          <el-form-item label="�📚 主题">
            <el-input 
              v-model="form.topic" 
              placeholder="例如：Python 列表操作"
              class="form-input"
              clearable
            />
          </el-form-item>

          <el-form-item label="📝 题型">
            <el-radio-group v-model="form.type" class="type-group">
              <el-radio label="multiple_choice" class="type-radio">选择题</el-radio>
              <el-radio label="true_false" class="type-radio">判断题</el-radio>
              <el-radio label="fill_in_blank" class="type-radio">填空题</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="🔢 数量">
            <div class="slider-container">
              <el-slider 
                v-model="form.num" 
                :min="1" 
                :max="10" 
                show-stops 
                class="num-slider"
              />
              <span class="slider-value">{{ form.num }} 题</span>
            </div>
          </el-form-item>

          <el-form-item>
            <el-button 
              type="primary" 
              @click="generate" 
              :loading="loading"
              class="generate-btn"
              :icon="loading ? 'el-icon-loading' : 'el-icon-document-add'"
            >
              🚀 生成题目
            </el-button>
          </el-form-item>
        </el-form>
      </section>

      <section v-if="result" class="result-section">
        <div class="result-header">
          <h2>🎯 生成结果</h2>
          <div style="display:flex;gap:8px;align-items:center;">
            <el-button 
              type="text" 
              @click="copyResult"
              :disabled="copying"
              class="copy-btn"
            >
              {{ copying ? '复制中...' : '📋 复制结果' }}
            </el-button>
            <el-button type="primary" plain size="small" @click="exportAs('pdf')">导出为 PDF</el-button>
            <el-button type="primary" plain size="small" @click="exportAs('txt')">导出为 TXT</el-button>
            <el-button type="primary" plain size="small" @click="exportAs('json')">导出为 JSON</el-button>
          </div>
        </div>
        <el-card class="result-card">
          <pre class="result-content">{{ result }}</pre>
        </el-card>
      </section>

      <section v-if="!result" class="feature-section">
        <h3>✨ 系统功能</h3>
        <div class="features-grid">
          <el-card class="feature-card">
            <template #header>
              <div class="card-header">
                <span>🎨 多题型支持</span>
              </div>
            </template>
            <p>支持选择题、判断题、填空题等多种题型，满足不同教学需求。</p>
          </el-card>
          <el-card class="feature-card">
            <template #header>
              <div class="card-header">
                <span>⚡ 智能生成</span>
              </div>
            </template>
            <p>基于AI技术，根据主题快速生成高质量题目，提高教学效率。</p>
          </el-card>
          <el-card class="feature-card">
            <template #header>
              <div class="card-header">
                <span>📚 灵活配置</span>
              </div>
            </template>
            <p>可自定义题目数量和类型，满足个性化教学场景。</p>
          </el-card>
        </div>
      </section>
    </main>

    <footer class="app-footer">
      <p>&copy; {{ new Date().getFullYear() }} 智能出题系统 - 提升教学体验</p>
    </footer>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const form = ref({
  topic: 'Python 基础语法',
  type: 'multiple_choice',
  num: 5
})

const result = ref('')
const loading = ref(false)
const copying = ref(false)
const pdfFile = ref(null)
const importing = ref(false)
const extractedText = ref('')

// 发起请求到后端
const generate = async () => {
  if (!form.value.topic.trim()) {
    ElMessage.warning('请输入主题')
    return
  }

  loading.value = true
  result.value = ''
  try {
    // 使用相对路径，开发环境通过Vite代理，生产环境直接访问
    const apiUrl = import.meta.env.DEV ? '/api/generate' : 'http://localhost:8080/api/generate'
    const res = await axios.post(apiUrl, form.value, {
      timeout: 30000 // 设置30秒超时
    })
    if (res.data.success) {
      result.value = res.data.result
      ElMessage.success('题目生成成功！')
    } else {
      result.value = '❌ 生成失败：' + res.data.message
      ElMessage.error('生成失败，请稍后重试')
    }
  } catch (error) {
    const errorMsg = error.response?.data?.message || error.message || '未知错误'
    result.value = `❌ 请求失败：${errorMsg}`
    ElMessage.error(`请求失败：${errorMsg}`)
  } finally {
    loading.value = false
  }
}

// 选择文件事件
const onFileChange = (e) => {
  const f = e.target.files && e.target.files[0]
  if (f) pdfFile.value = f
}

const clearPdf = () => {
  pdfFile.value = null
  extractedText.value = ''
}

// 上传并提取 PDF 文本
const importPdf = async () => {
  if (!pdfFile.value) {
    ElMessage.warning('请先选择一个 PDF 文件')
    return
  }

  importing.value = true
  try {
    const formData = new FormData()
    formData.append('file', pdfFile.value)

    const apiUrl = import.meta.env.DEV ? '/api/importPdf' : 'http://localhost:8080/api/importPdf'
    const res = await axios.post(apiUrl, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000
    })

    if (res.data && res.data.success) {
      extractedText.value = res.data.text || ''
      // 将提取内容自动放到主题中，方便直接生成；若文本过长只截取一部分
      form.value.topic = (extractedText.value || '').slice(0, 500)
      ElMessage.success('导入并提取成功，已填写到主题中（前500字符）')
    } else {
      ElMessage.error('导入失败: ' + (res.data?.error || '未知错误'))
    }
  } catch (error) {
    const msg = error.response?.data?.error || error.message || '未知错误'
    ElMessage.error('导入失败: ' + msg)
    console.error(error)
  } finally {
    importing.value = false
  }
}

// 导出结果为文件（调用后端并下载）
const exportAs = async (format) => {
  if (!result.value) {
    ElMessage.warning('当前没有可导出的内容')
    return
  }

  try {
    const apiUrl = import.meta.env.DEV ? '/api/export' : 'http://localhost:8080/api/export'
    const payload = {
      content: result.value,
      filename: (form.value.topic || 'questions').replace(/[^a-zA-Z0-9-_]/g, '_'),
      format: format
    }

    const res = await axios.post(apiUrl, payload, {
      responseType: 'arraybuffer',
      timeout: 60000
    })

    // 构造 Blob 并触发下载
    const blob = new Blob([res.data], { type: format === 'pdf' ? 'application/pdf' : 'application/octet-stream' })
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = payload.filename + '.' + format
    document.body.appendChild(a)
    a.click()
    a.remove()
    window.URL.revokeObjectURL(url)

    ElMessage.success('导出已开始')
  } catch (error) {
    const msg = error.response?.data || error.message || '导出失败'
    ElMessage.error('导出失败: ' + msg)
    console.error(error)
  }
}

// 复制结果到剪贴板
const copyResult = async () => {
  if (!result.value) return
  
  copying.value = true
  try {
    await navigator.clipboard.writeText(result.value)
    ElMessage.success('复制成功！')
  } catch (error) {
    ElMessage.error('复制失败，请手动复制')
    console.error('复制失败:', error)
  } finally {
    copying.value = false
  }
}
</script>

<style scoped>
.home-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #333;
}

.app-header {
  text-align: center;
  padding: 40px 20px 20px;
  background: rgba(255, 255, 255, 0.95);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.app-header h1 {
  margin: 0 0 10px;
  font-size: 2.5rem;
  font-weight: 700;
  background: linear-gradient(135deg, #667eea, #764ba2);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.subtitle {
  font-size: 1.1rem;
  color: #666;
  margin: 0;
}

.main-content {
  flex: 1;
  max-width: 900px;
  width: 100%;
  margin: 0 auto;
  padding: 40px 20px;
  display: flex;
  flex-direction: column;
  gap: 40px;
}

.form-section {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 15px;
  padding: 30px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.generate-form {
  max-width: 600px;
  margin: 0 auto;
}

.form-input {
  width: 100%;
  transition: border-color 0.3s ease;
}

.type-group {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
}

.type-radio {
  font-size: 1rem;
}

.slider-container {
  display: flex;
  align-items: center;
  gap: 20px;
  width: 100%;
}

.num-slider {
  flex: 1;
  min-width: 300px;
  /* 增加滑块的高度使它更明显 */
  height: 6px;
}

/* 确保在移动端也有足够的宽度 */
@media (min-width: 768px) {
  .num-slider {
    min-width: 400px;
  }
}

.slider-value {
  min-width: 60px;
  text-align: center;
  font-weight: 500;
  color: #667eea;
  background: #f0f3ff;
  padding: 5px 10px;
  border-radius: 20px;
}

.generate-btn {
  font-size: 1.1rem;
  padding: 12px 30px;
  width: 100%;
  background: linear-gradient(135deg, #667eea, #764ba2);
  border: none;
  transition: all 0.3s ease;
}

.generate-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
}

.result-section {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 15px;
  padding: 30px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.result-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.result-header h2 {
  margin: 0;
  color: #667eea;
}

.copy-btn {
  color: #667eea;
  transition: color 0.3s ease;
}

.copy-btn:hover {
  color: #764ba2;
}

.result-card {
  border: none;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.result-content {
  background: #f8f9fa;
  padding: 20px;
  border-radius: 8px;
  font-size: 0.95rem;
  line-height: 1.6;
  margin: 0;
  overflow-x: auto;
}

.feature-section {
  text-align: center;
}

.feature-section h3 {
  color: white;
  font-size: 1.8rem;
  margin-bottom: 30px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.2);
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 25px;
}

.feature-card {
  background: rgba(255, 255, 255, 0.95);
  border: none;
  border-radius: 12px;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  overflow: hidden;
}

.feature-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 10px 25px rgba(0, 0, 0, 0.15);
}

.card-header {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
  font-weight: 600;
}

.feature-card p {
  color: #555;
  line-height: 1.6;
}

.app-footer {
  text-align: center;
  padding: 20px;
  background: rgba(255, 255, 255, 0.95);
  color: #666;
  margin-top: auto;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .app-header h1 {
    font-size: 2rem;
  }
  
  .main-content {
    padding: 20px;
    gap: 20px;
  }
  
  .form-section,
  .result-section {
    padding: 20px;
  }
  
  .type-group {
    flex-direction: column;
    gap: 10px;
  }
  
  .slider-container {
    flex-direction: column;
    align-items: stretch;
    gap: 10px;
  }
}
</style>
