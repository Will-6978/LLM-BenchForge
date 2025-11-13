import axios from 'axios'

const apiClient = axios.create({
  baseURL: 'http://localhost:8080/api', // 你的 Spring Boot 地址
  headers: {
    'Content-Type': 'application/json',
  },
})

export default {
  // 对应后端的 GenerationRequest
  generateText(request) {
    return apiClient.post('/generate/text', request)
  },

  // TODO: 实现 RAG 文件上传 (需要用 FormData)
  generateFile(file, request) {
    // ...
  }
}
