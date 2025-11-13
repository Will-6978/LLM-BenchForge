import { defineStore } from 'pinia'
import api from '../services/api'

export const useBenchmarkStore = defineStore('benchmark', {
  state: () => ({
    generatedQuestions: [],
    isLoading: false,
    errorMessage: null,
    templatesMeta: [],
    templateMatrix: {},
    templatesLoading: false,
    templatesLoaded: false,
    ragFile: null,
    ragFileName: '',
  }),
  getters: {
    trapTypes(state) {
      return Object.keys(state.templateMatrix)
    },
    formatsByTrap: (state) => (trapType) => {
      if (!trapType) return []
      return Object.keys(state.templateMatrix[trapType] || {})
    },
    templateByCombination: (state) => (trapType, questionFormat) => {
      if (!trapType || !questionFormat) return undefined
      const trapKey = trapType.toUpperCase()
      const formatKey = questionFormat.toUpperCase()
      return state.templateMatrix[trapKey]?.[formatKey]
    },
    hasRagFile(state) {
      return !!state.ragFile
    },
  },
  actions: {
    async fetchTemplates(force = false) {
      if (this.templatesLoading || (this.templatesLoaded && !force)) {
        return
      }
      this.templatesLoading = true
      this.errorMessage = null
      try {
        const { data } = await api.fetchTemplates()
        const metas = Array.isArray(data) ? data : []
        this.templatesMeta = metas
        const matrix = {}
        metas.forEach((meta) => {
          if (!meta?.trapType || !meta?.questionFormat) return
          const trapKey = String(meta.trapType).toUpperCase()
          const formatKey = String(meta.questionFormat).toUpperCase()
          if (!matrix[trapKey]) {
            matrix[trapKey] = {}
          }
          matrix[trapKey][formatKey] = meta
        })
        this.templateMatrix = matrix
        this.templatesLoaded = true
      } catch (error) {
        this.errorMessage =
          '获取模板列表失败：' + (error.response?.data?.message || error.message || String(error))
      } finally {
        this.templatesLoading = false
      }
    },

    setRagFile(file) {
      this.ragFile = file
      this.ragFileName = file ? file.name : ''
    },

    clearRagFile() {
      this.setRagFile(null)
    },

    async generate(request) {
      this.isLoading = true
      this.errorMessage = null
      this.generatedQuestions = []
      try {
        const payload = {
          ...request,
          parameters: { ...(request.parameters || {}) },
        }
        const meta = this.templateByCombination(payload.trapType, payload.questionFormat)
        if (meta?.key && !payload.promptTemplateKey) {
          payload.promptTemplateKey = meta.key
        }
        let response
        if (payload.promptTemplateKey === 'RAG_PROBE') {
          // 兼容旧字段：当 promptTemplateKey 直接为 RAG_PROBE
          if (!this.ragFile) {
            throw new Error('请先上传用于 RAG 的上下文文件')
          }
          response = await api.generateWithFile(this.ragFile, payload)
        } else if (payload.trapType?.toUpperCase() === 'RAG_PROBE') {
          if (!this.ragFile) {
            throw new Error('请先上传用于 RAG 的上下文文件')
          }
          response = await api.generateWithFile(this.ragFile, payload)
        } else {
          response = await api.generateText(payload)
        }
        this.generatedQuestions = response.data || []
      } catch (error) {
        const message =
          error.response?.data?.message ||
          error.response?.data?.error ||
          error.message ||
          String(error)
        this.errorMessage = `生成失败：${message}`
      } finally {
        this.isLoading = false
      }
    },
  },
})
