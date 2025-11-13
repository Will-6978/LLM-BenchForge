import { defineStore } from 'pinia'
import api from '../services/api'

export const useBenchmarkStore = defineStore('benchmark', {
  state: () => ({
    generatedQuestions: [], // QuestionDTO 列表
    isLoading: false,
    errorMessage: null,

    // (关键) "高级选项"的数据来源
    availableTemplates: [ 
      { key: "LOGIC_TRAP", name: "逻辑陷阱", params: ["topic"] },
      { key: "FACTUAL_TRAP", name: "事实陷阱", params: ["topic"] },
      { key: "RAG_PROBE", name: "RAG探针", params: [] } 
      // TODO: 应该从后端 /api/meta/templates 接口获取
    ]
  }),
  actions: {
    async generate(request) {
      this.isLoading = true;
      this.errorMessage = null;
      this.generatedQuestions = [];
      try {
        const response = await api.generateText(request);
        // response is axios response; data contains the generated list
        this.generatedQuestions = response.data;
      } catch (error) {
        this.errorMessage = '生成失败：' + (error.message || String(error));
      } finally {
        this.isLoading = false;
      }
    },
    // TODO: 添加 RAG 生成的 action
  },
})
