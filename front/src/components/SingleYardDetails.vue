<template>
  <div class="single-yard-details">
    <header class="header">
      <h2>{{ yardName }}</h2>
      <div class="tools">
        <button @click="$emit('back')">返回</button>
      </div>
    </header>
    <main class="body">
      <div class="canvas" :style="canvasStyle">
        <div class="yard-card">
          <div class="yard-header">
            <div class="meta">
              <span>贝位: {{ yard.cols }}</span>
              <span>排数: {{ yard.rows }}</span>
              <span>层数: {{ yard.tiers }}</span>
            </div>
          </div>
          <div class="yard-container">
            <!-- 顶部贝位标号 -->
            <div class="bay-labels-top">
              <div class="bay-label" v-for="bay in bayNumbers" :key="'top-' + bay">{{ formatLabel(bay) }}</div>
            </div>
            
            <!-- 主网格区域，左侧排数标号 + 中间格子网格 + 右侧排数标号 -->
            <div class="grid-with-labels">
              <!-- 左侧排数标号 -->
              <div class="row-labels-left">
                <div class="row-label" v-for="row in rowNumbers" :key="'left-' + row">{{ formatLabel(row) }}</div>
              </div>
              
              <!-- 中间格子网格 -->
              <div class="yard-grid" :style="gridStyle">
                <div
                  v-for="cell in cells"
                  :key="cell.key"
                  class="yard-cell"
                  :class="{
                    'has-container': cell.hasContainer,
                    'empty-status': cell.hasContainer && cell.isEmpty,
                    'full-status': cell.hasContainer && !cell.isEmpty,
                    'double-bay': cell.isDoubleBay
                  }"
                  @click="openContainerDetails(cell)"
                ></div>
              </div>
              
              <!-- 右侧排数标号 -->
              <div class="row-labels-right">
                <div class="row-label" v-for="row in rowNumbers" :key="'right-' + row">{{ formatLabel(row) }}</div>
              </div>
            </div>
            
            <!-- 底部贝位标号 -->
            <div class="bay-labels-bottom">
              <div class="bay-label" v-for="bay in bayNumbers" :key="'bottom-' + bay">{{ formatLabel(bay) }}</div>
            </div>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'

const emit = defineEmits(['back','containers'])
const props = defineProps({
  data: { type: Object, default: () => ({}) }
})

const yardName = computed(() => props.data?.name || props.data?.yard?.yardName || '堆场详情')
const orientation = computed(() => {
  // 优先使用新的 yardOrientation 数字字段，缺失时默认为0（上贝左排）
  if (typeof props.data?.yardOrientation === 'number') {
    return props.data.yardOrientation
  }
  // 如果是方案数据，也检查堆场的 yardOrientation
  if (typeof props.data?.yard?.yardOrientation === 'number') {
    return props.data.yard.yardOrientation
  }
  // 默认方向
  return 0
})
const yard = computed(() => props.data?.yard || {})

const detailsScale = ref(1)
const canvasStyle = computed(() => ({
  transform: `scale(${detailsScale.value})`,
  transformOrigin: '0 0',
}))

import { getGridConfig, getGridConfigUtil, calculateBayRow, getBayNumbers, getBayNumbersUtil, getRowNumbers, getRowNumbersUtil } from '@/utils/yardOrientation'

const cells = computed(() => {
  const list = []
  const orientationValue = orientation.value
  const { cols, rows } = getGridConfigUtil(yard.value, orientationValue)
  
  for (let row=1; row<=rows; row++){
    for (let col=1; col<=cols; col++){
      const { bayNumber, rowNumber } = calculateBayRow(col - 1, row - 1, orientationValue, yard.value)
      const key = `R${rowNumber}-C${bayNumber}`
      const hasContainer = Math.random() > 0.3
      const isEmpty = hasContainer ? Math.random() > 0.6 : false
      const isDoubleBay = hasContainer ? Math.random() > 0.9 : false
      // 生成示例容器数量
      const containers = Array.from({length: Math.floor(Math.random()*4)}, (_,i)=>({
        id: `${key}-T${i+1}`,
        containerNumber: `MSCU${String(Math.floor(Math.random()*1e7)).padStart(7,'0')}`,
        tier: i+1,
        isEmpty: Math.random()>0.6,
        containerType: Math.random()>0.5?'20GP':'40HQ',
        size: Math.random()>0.7?'40尺':'20尺',
        weight: (2+Math.random()*25).toFixed(1),
        owner: '示例'
      }))
      list.push({ key, hasContainer, isEmpty, isDoubleBay, containers, row: rowNumber, bay: bayNumber })
    }
  }
  return list
})

function openContainerDetails(cell){
  const payload = {
    name: yardName.value,
    orientation: orientation.value, // 直接使用数字方向
    yardOrientation: orientation.value, // 确保传递数字方向值
    yard: yard.value,
    position: cell.key,
    containers: cell.containers
  }
  // 本地存储备份
  localStorage.setItem('container-details', JSON.stringify(payload))
  emit('containers', payload)
}
const rowNumbers = computed(()=>{
  const orientationValue = orientation.value
  return getRowNumbersUtil(yard.value, orientationValue)
})
const bayNumbers = computed(()=>{
  const orientationValue = orientation.value
  return getBayNumbersUtil(yard.value, orientationValue)
})
function formatLabel(n){ return String(n).padStart(2,'0') }

// 根据四方向重构网格样式
const gridStyle = computed(() => {
  if (!yard.value || !Object.keys(yard.value).length) return { display: 'none' }
  
  const orientationValue = orientation.value
  const { cols, rows } = getGridConfigUtil(yard.value, orientationValue)
  
  const parentWidth = window.innerWidth - 280
  const parentHeight = window.innerHeight - 200
  const maxCellWidth = Math.floor(parentWidth / cols) - 1
  const maxCellHeight = Math.floor(parentHeight / rows) - 1
  const cellSize = Math.min(maxCellWidth, maxCellHeight, 24)
  
  return {
    display: 'grid',
    position: 'relative',
    padding: '16px',
    gridTemplateColumns: `repeat(${cols}, ${cellSize}px)`,
    gridTemplateRows: `repeat(${rows}, ${cellSize}px)`,
    gap: '1px',
    background: '#f3f4f6',
    borderRadius: '6px',
    border: '1px solid #e5e7eb',
    justifyContent: 'center',
    alignContent: 'center',
    maxWidth: `${cols * (cellSize + 1) + 32}px`
  }
})
</script>

<style scoped>
.single-yard-details{ height: 100vh; display:flex; flex-direction: column; background: radial-gradient(1200px 600px at -20% -20%, #1f2937 0%, #0b1220 60%, #070b14 100%); color:#e5e7eb; }
.header{ display:flex; align-items:center; justify-content:space-between; padding:16px 24px; border-bottom:1px solid rgba(255,255,255,0.06); background: rgba(15,23,42,0.3); }
.body{ flex:1; overflow:auto; padding:24px; }
.canvas{ position: relative; min-height: 600px; transform-origin: 0 0; border: 1px solid rgba(255,255,255,0.06); border-radius: 8px; overflow: auto; padding: 16px; }
.yard-card{ width: 100%; height: calc(100vh - 200px); min-height: 400px; background: rgba(255,255,255,0.05); border: 1px solid rgba(255,255,255,0.1); border-radius: 8px; display:flex; flex-direction: column; }
.yard-header{ padding:8px 12px; border-bottom:1px solid rgba(255,255,255,0.1); background: rgba(15,23,42,0.4); }
.yard-container{ flex:1; padding: 12px 12px 12px 12px; display:flex; flex-direction: column; gap:8px; }
.grid-with-labels{ flex:1; display:grid; grid-template-columns: auto 1fr auto; gap:8px; min-height: 220px; }
.bay-labels-top,.bay-labels-bottom{ display:grid; gap:4px; }
.row-labels-left,.row-labels-right{ display:grid; gap:4px; }
.bay-label,.row-label{ font-size: 12px; color:#cbd5e1; text-align:center; }
.yard-grid{ display:grid; gap:6px; width:100%; height:100%; align-content:start; justify-content:center; }
.yard-cell{ min-width: 18px; min-height: 14px; max-width: 28px; max-height: 22px; border-radius:2px; border:1px solid rgba(255,255,255,0.15); background: rgba(255,255,255,0.06); }
.yard-cell.has-container{ border-color: rgba(255,255,255,0.25); }
.yard-cell.has-container.empty-status{ background: rgba(56,189,248,0.25); border-color: rgba(56,189,248,0.45); }
.yard-cell.has-container.full-status{ background: rgba(234,88,12,0.25); border-color: rgba(234,88,12,0.45); }
.yard-cell.double-bay{ box-shadow: 0 0 0 2px rgba(99,102,241,0.3); }
button{ padding: 6px 10px; border-radius: 8px; font-size: 12px; border: 1px solid rgba(255,255,255,0.12); color: #e5e7eb; background: linear-gradient(180deg, rgba(255,255,255,0.06), rgba(255,255,255,0.02)); cursor: pointer; }
button:hover{ border-color: #93c5fd66; }
</style>