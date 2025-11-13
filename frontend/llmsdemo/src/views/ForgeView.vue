<template>
  <div class="forge-view">
    <div class="left">
      <ControlPanel />
      <ExportButton />
    </div>
    <div class="right">
      <QuestionList />
    </div>
  </div>
</template>

<script setup>
import ControlPanel from '../components/ControlPanel.vue'
import QuestionList from '../components/QuestionList.vue'
import ExportButton from '../components/ExportButton.vue'
</script>

<style scoped>
.forge-view { display: flex; gap: 16px; padding: 12px }
.left { width: 320px }
.right { flex: 1 }
</style>
