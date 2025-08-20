<template>
  <div class="container-details">
    <header class="header">
      <h2>{{ yardName }} - 箱子详情</h2>
      <div class="tools">
        <button @click="$emit('back')">返回堆场</button>
      </div>
    </header>
    <main class="body">
      <div class="details-content">
        <!-- 堆场总览区域 -->
        <div class="yard-overview">
          <div class="overview-header">
            <h3>堆场总览</h3>
            <div class="yard-meta">
              <span>贝位: {{ yard.cols }}</span>
              <span>排数: {{ yard.rows }}</span>
              <span>层数: {{ yard.tiers }}</span>
              <span>总箱量: {{ totalContainers }}</span>
            </div>
          </div>
          <div class="overview-grid" :style="overviewGridStyle">
            <div
              v-for="cell in overviewCells"
              :key="cell.key"
              class="overview-cell"
              :class="{
                'has-container': cell.hasContainer,
                'empty-status': cell.hasContainer && cell.isEmpty,
                'full-status': cell.hasContaidner && !cell.isEmpty,
                'selected': selectedPosition === cell.key
              }"
              @click="selectPosition(cell)"
              :title="`${cell.key} - ${cell.containers.length}箱`"
            >
              <span class="container-count">{{ cell.containers.length }}</span>
            </div>
          </div>
        </div>

        <!-- 详细信息区域 -->
        <div class="details-panel">
          <div class="position-info" v-if="selectedPosition">
            <h4>位置信息: {{ selectedPosition }}</h4>
            <div class="position-meta">
              <span>贝位: {{ getPositionBay(selectedPosition) }}</span>
              <span>排数: {{ getPositionRow(selectedPosition) }}</span>
              <span>箱子数量: {{ selectedContainers.length }}</span>
            </div>
          </div>

          <!-- 箱子列表 -->
          <div class="container-list" v-if="selectedContainers.length > 0">
            <h5>箱子列表</h5>
            <div class="container-table">
              <div class="table-header">
                <span>层</span>
                <span>箱号</span>
                <span>类型</span>
                <span>状态</span>
                <span>尺寸</span>
                <span>重量(T)</span>
                <span>货主</span>
              </div>
              <div
                v-for="container in selectedContainers"
                :key="container.id"
                class="container-row"
                :class="{ 'empty-container': container.isEmpty }"
              >
                <span>{{ container.tier }}</span>
                <span class="container-number">{{ container.containerNumber }}</span>
                <span>{{ container.containerType }}</span>
                <span class="status">{{ container.isEmpty ? '空箱' : '重箱' }}</span>
                <span>{{ container.size }}</span>
                <span>{{ container.weight }}</span>
                <span>{{ container.owner }}</span>
              </div>
            </div>
          </div>

          <!-- 空位置提示 -->
          <div class="empty-position" v-else-if="selectedPosition">
            <p>该位置暂无集装箱</p>
          </div>

          <!-- 默认提示 -->
          <div class="default-hint" v-else>
            <p>点击堆场网格中的位置查看详细信息</p>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  data: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['back'])

const yardName = computed(() => props.data?.name || props.data?.yard?.yardName || '堆场详情')
const orientation = computed(() => {
  // 优先使用新的 yardOrientation 数字字段，缺失时默认为0
  if (typeof props.data?.yardOrientation === 'number') return props.data.yardOrientation
  if (typeof props.data?.yard?.yardOrientation === 'number') return props.data.yard.yardOrientation
  return 0
})
const yard = computed(() => props.data?.yard || {})

const selectedPosition = ref('')
const selectedContainers = ref([])

// 生成详细的集装箱数据
const containerData = computed(() => {
  const data = new Map()
  const tiers = yard.value.tiers || 3
  const orientationValue = orientation.value
  const { cols, rows } = getGridConfigUtil(yard.value, orientationValue)
  
  for (let row = 1; row <= rows; row++) {
    for (let col = 1; col <= cols; col++) {
      const { bayNumber, rowNumber } = calculateBayRow(col - 1, row - 1, orientationValue, yard.value)
      const key = `R${rowNumber}-C${bayNumber}`
      const containers = []
      
      // 随机生成该位置的箱子（0-3层）
      const containerCount = Math.floor(Math.random() * (tiers + 1))
      for (let tier = 1; tier <= containerCount; tier++) {
        const isEmpty = Math.random() > 0.6
        const containerTypes = ['20GP', '40GP', '40HQ', '45HQ']
        const owners = ['马士基', '中远海运', '达飞', '赫伯罗特', '现代商船', 'ONE', 'MSC']
        
        containers.push({
          id: `${key}-T${tier}`,
          containerNumber: generateContainerNumber(),
          tier: tier,
          isEmpty: isEmpty,
          containerType: containerTypes[Math.floor(Math.random() * containerTypes.length)],
          size: Math.random() > 0.7 ? '40尺' : '20尺',
          weight: isEmpty ? '2.3' : (15 + Math.random() * 20).toFixed(1),
          owner: owners[Math.floor(Math.random() * owners.length)]
        })
      }
      
      data.set(key, containers)
    }
  }
  return data
})

// 生成集装箱号
function generateContainerNumber() {
  const letters = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'
  const prefix = Array.from({length: 4}, () => letters[Math.floor(Math.random() * letters.length)]).join('')
  const numbers = Math.floor(Math.random() * 1000000).toString().padStart(6, '0')
  const checkDigit = Math.floor(Math.random() * 10)
  return `${prefix}${numbers}${checkDigit}`
}

import { getGridConfig, getGridConfigUtil, calculateBayRow } from '@/utils/yardOrientation'

// 总览网格样式
const overviewGridStyle = computed(() => {
  const orientationValue = orientation.value
  const { cols, rows } = getGridConfigUtil(yard.value, orientationValue)
  
  return {
    display: 'grid',
    gridTemplateColumns: `repeat(${cols}, 40px)`,
    gridTemplateRows: `repeat(${rows}, 30px)`,
    gap: '2px',
    justifyContent: 'center',
    margin: '16px 0'
  }
})

// 总览网格数据
const overviewCells = computed(() => {
  const list = []
  const orientationValue = orientation.value
  const { cols, rows } = getGridConfigUtil(yard.value, orientationValue)
  
  for (let row = 1; row <= rows; row++) {
    for (let col = 1; col <= cols; col++) {
      const { bayNumber, rowNumber } = calculateBayRow(col - 1, row - 1, orientationValue, yard.value)
      const key = `R${rowNumber}-C${bayNumber}`
      const containers = containerData.value.get(key) || []
      const hasContainer = containers.length > 0
      const isEmpty = containers.length > 0 ? containers.every(c => c.isEmpty) : false
      
      list.push({
        key,
        hasContainer,
        isEmpty,
        containers
      })
    }
  }
  return list
})

// 总箱量
const totalContainers = computed(() => {
  let total = 0
  containerData.value.forEach(containers => {
    total += containers.length
  })
  return total
})

// 选择位置
function selectPosition(cell) {
  selectedPosition.value = cell.key
  selectedContainers.value = cell.containers
}

// 获取位置的贝位
function getPositionBay(position) {
  const match = position.match(/R\d+-C(\d+)/)
  return match ? formatLabel(parseInt(match[1])) : '-'
}

// 获取位置的排号
function getPositionRow(position) {
  const match = position.match(/R(\d+)-C\d+/)
  return match ? formatLabel(parseInt(match[1])) : '-'
}

function formatLabel(n) {
  return String(n).padStart(2, '0')
}
</script>

<style scoped>
.container-details {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: radial-gradient(1200px 600px at -20% -20%, #1f2937 0%, #0b1220 60%, #070b14 100%);
  color: #e5e7eb;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 24px;
  border-bottom: 1px solid rgba(255,255,255,0.06);
  background: rgba(15,23,42,0.3);
}

.header h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}

.body {
  flex: 1;
  overflow: auto;
  padding: 24px;
}

.details-content {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
  height: 100%;
}

.yard-overview {
  background: rgba(255,255,255,0.05);
  border: 1px solid rgba(255,255,255,0.1);
  border-radius: 8px;
  padding: 16px;
}

.overview-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(255,255,255,0.1);
}

.overview-header h3 {
  margin: 0;
  font-size: 16px;
}

.yard-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #cbd5e1;
}

.overview-cell {
  background: rgba(255,255,255,0.06);
  border: 1px solid rgba(255,255,255,0.15);
  border-radius: 2px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  transition: all 0.2s;
}

.overview-cell:hover {
  background: rgba(255,255,255,0.1);
  border-color: rgba(255,255,255,0.25);
}

.overview-cell.selected {
  border-color: #3b82f6;
  background: rgba(59,130,246,0.2);
}

.overview-cell.has-container.empty-status {
  background: rgba(56,189,248,0.25);
  border-color: rgba(56,189,248,0.45);
}

.overview-cell.has-container.full-status {
  background: rgba(234,88,12,0.25);
  border-color: rgba(234,88,12,0.45);
}

.container-count {
  font-weight: 600;
}

.details-panel {
  background: rgba(255,255,255,0.05);
  border: 1px solid rgba(255,255,255,0.1);
  border-radius: 8px;
  padding: 16px;
  overflow: auto;
}

.position-info h4 {
  margin: 0 0 12px 0;
  font-size: 16px;
  color: #3b82f6;
}

.position-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #cbd5e1;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(255,255,255,0.1);
}

.container-list h5 {
  margin: 0 0 12px 0;
  font-size: 14px;
}

.container-table {
  font-size: 12px;
}

.table-header {
  display: grid;
  grid-template-columns: 40px 120px 60px 50px 50px 60px 1fr;
  gap: 8px;
  padding: 8px 0;
  border-bottom: 1px solid rgba(255,255,255,0.1);
  font-weight: 600;
  color: #cbd5e1;
}

.container-row {
  display: grid;
  grid-template-columns: 40px 120px 60px 50px 50px 60px 1fr;
  gap: 8px;
  padding: 8px 0;
  border-bottom: 1px solid rgba(255,255,255,0.05);
  transition: background-color 0.2s;
}

.container-row:hover {
  background: rgba(255,255,255,0.05);
}

.container-row.empty-container {
  color: #38bdf8;
}

.container-number {
  font-family: monospace;
  font-weight: 600;
}

.status {
  font-weight: 600;
}

.empty-position, .default-hint {
  text-align: center;
  color: #9ca3af;
  margin-top: 40px;
}

button {
  padding: 8px 16px;
  border-radius: 6px;
  border: 1px solid rgba(255,255,255,0.12);
  color: #e5e7eb;
  background: linear-gradient(180deg, rgba(255,255,255,0.06), rgba(255,255,255,0.02));
  cursor: pointer;
  font-size: 14px;
}

button:hover {
  border-color: #93c5fd66;
  background: linear-gradient(180deg, rgba(255,255,255,0.1), rgba(255,255,255,0.04));
}
</style>