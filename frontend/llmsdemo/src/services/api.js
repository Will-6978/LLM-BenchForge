import axios from 'axios'

const apiClient = axios.create({
  baseURL: 'http://localhost:8080/api',
  headers: {
    'Content-Type': 'application/json',
  },
})

export default {
  fetchTemplates() {
    return apiClient.get('/meta/templates')
  },

  generateText(request) {
    return apiClient.post('/generate/text', request)
  },

  generateWithFile(file, request) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append(
      'payload',
      new Blob([JSON.stringify(request)], { type: 'application/json' })
    )

    return apiClient.post('/generate/file', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    })
  },
}
