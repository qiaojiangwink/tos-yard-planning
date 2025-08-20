<template>
  <div class="yard-detail-view">
    <header class="header">
      <h2>{{ yardName }} - 堆场详情</h2>
      <div class="tools">
        <button @click="$emit('back')">返回</button>
      </div>
    </header>
    <main class="body single-column">
      <div class="yard-container">
        <div class="debug-info" v-if="showDebug">
          <p>堆场尺寸: {{ yard.cols }}贝 × {{ yard.rows }}排 × {{ yard.tiers }}层</p>
          <p>奇数贝位数: {{ Math.ceil((yard.cols || 0) / 2) }}</p>
          <p>格子总数: {{ cells.length }}</p>
        </div>

        <!-- 主网格区域：两行两列布局 -->
        <div class="grid-with-labels one-side">
          <!-- 顶部奇数贝位标号（第1行第2列，与网格列严格对齐） -->
          <div class="bay-labels-top" v-if="bayNumbers.length > 0">
            <div
              class="bay-label"
              v-for="bay in bayNumbers"
              :key="'top-' + bay"
              :class="{ selected: selectedBay === bay }"
              @click="selectedBay = bay"
            >
              {{ formatLabel(bay) }}
            </div>
          </div>
          
          <!-- 左侧排数标号（第2行第1列） -->
          <div class="row-labels-left" v-if="rowNumbers.length > 0">
            <div class="row-label" v-for="row in rowNumbers" :key="'left-' + row">{{ formatLabel(row) }}</div>
          </div>
          
          <!-- 中间格子网格（第2行第2列） -->
          <div class="yard-grid" :style="gridStyle">
            <div
              v-for="cell in cells"
              :key="cell.key"
              class="yard-cell"
              :class="{
                'has-container': cell.hasContainer,
                'empty-status': cell.hasContainer && cell.isEmpty,
                'full-status': cell.hasContainer && !cell.isEmpty,
                'double-bay': cell.isDoubleBay,
                'active-bay': selectedBay === cell.c,
                'blocked': cell.isBlocked
              }"
              :title="cell.tooltip"
              @click="selectedBay = cell.c"
            >
              <!-- 顶部网格不显示箱号详情，仅用颜色与高亮表示 -->
            </div>
          </div>
        </div>
        
        <!-- 贝位排x层y 详情矩阵 -->
        <div class="bay-detail" v-if="selectedBay">
          <div class="bay-detail-header">
            选中贝位：<strong>{{ formatLabel(selectedBay) }}</strong>
            <span class="hint">X 轴为排（1 → {{ rowDirectionCount }}），Y 轴为层（{{ tiersCount }} → 1）</span>
          </div>

          <div class="matrix">
            <!-- 顶部 X 轴：排号 -->
            <div class="axis-top">
              <div class="axis-top-label">排 →</div>
              <div class="axis-top-items">
                <div v-for="r in rowDirectionCount" :key="'x-'+r" class="axis-x">{{ formatLabel(r) }}</div>
              </div>
            </div>

            <!-- 左侧 Y 轴 + 内容网格 -->
            <div class="matrix-body">
              <div class="axis-left" :style="{ gridTemplateRows: `repeat(${tiersCount}, 24px)` }">
                <div v-for="t in tiersCount" :key="'y-'+t" class="axis-y">{{ formatLabel(tiersCount - t + 1) }}</div>
              </div>
              <div class="cells-grid" :style="matrixCellsStyle">
                <template v-for="(rowArr, ri) in bayMatrix" :key="'row-'+ri">
                  <div
                    v-for="slot in rowArr"
                    :key="slot.key"
                    class="slot-cell"
                    :class="{
                      'slot-has': slot.hasContainer,
                      'slot-empty': slot.hasContainer && slot.isEmpty,
                      'slot-full': slot.hasContainer && !slot.isEmpty
                    }"
                    :title="`排${slot.r} 层${slot.t} ${slot.hasContainer ? ('- ' + slot.containerNumber) : '- 空位'}`"
                  >
                    <div v-if="slot.hasContainer" class="slot-number">{{ slot.containerNumber }}</div>
                  </div>
                </template>
              </div>
            </div>
          </div>
        </div>

        <!-- 如果没有数据显示提示 -->
        <div class="no-data" v-if="cells.length === 0">
          <p>暂无堆场数据</p>
          <p>请检查传入的数据格式</p>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { getBayNumbers ,getBayNumbersUtil, getRowNumbers, getRowNumbersUtil, getGridConfig, getGridConfigUtil, calculateBayRow } from '@/utils/yardOrientation'

const props = defineProps({
  data: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['back'])
const showDebug = ref(false)

const yardName = computed(() => {
  return props.data?.yardName || 
         props.data?.name || 
         props.data?.yard?.yardName || 
         props.data?.dimensions?.name || 
         '堆场详情'
})

const yard = computed(() => {
  if (props.data?.yard) {
    return props.data.yard
  } else if (props.data?.dimensions) {
    return props.data.dimensions
  } else {
    return {
      cols: props.data?.cols || 10,
      rows: props.data?.rows || 8, 
      tiers: props.data?.tiers || 6
    }
  }
})

// 统一方向：优先使用 yardOrientation 数字字段
const orientation = computed(() => {
  if (typeof props.data?.yardOrientation === 'number') return props.data.yardOrientation
  if (typeof props.data?.yard?.yardOrientation === 'number') return props.data.yard.yardOrientation
  // 默认方向为0
  return 0
})

// 四方向：通过工具获取网格列/行
const bayDirectionCount = computed(() => {
  const { cols } = getGridConfigUtil(yard.value, orientation.value)
  return cols
})
const rowDirectionCount = computed(() => {
  const { rows } = getGridConfigUtil(yard.value, orientation.value)
  return rows
})

const selectedBay = ref(null)
const rowsCount = computed(() => yard.value.rows || 8)
const tiersCount = computed(() => yard.value.tiers || 6)

watch(() => yard.value.cols, () => {
  // 当堆场尺寸变化时，重置并默认选中第一贝
  selectedBay.value = null
  const arr = bayNumbers.value
  if (arr && arr.length) {
    selectedBay.value = arr[0]
  }
})

// 生成网格样式（与方案库方向一致）
const gridStyle = computed(() => {
  const cols = bayDirectionCount.value
  const rows = rowDirectionCount.value
  const cellWidth = 32
  const cellHeight = 20
  return {
    display: 'grid',
    gridTemplateColumns: `repeat(${cols}, ${cellWidth}px)`,
    gridTemplateRows: `repeat(${rows}, ${cellHeight}px)`,
    gap: '0px',
    justifyContent: 'start',
    alignContent: 'start',
    backgroundColor: '#374151',
    padding: '0px',
    borderRadius: '4px'
  }
})

// 生成堆场格子数据（与方案库方向一致）
const cells = computed(() => {
  if (props.data?.gridData) {
    return props.data.gridData.map(cell => ({
      ...cell,
      containerNumber: cell.hasContainer ? generateContainerNumber(cell.key) : '',
      containerType: cell.hasContainer ? getRandomContainerType(cell.key) : '',
      tooltip: `贝${cell.c} 排${cell.r} ${cell.hasContainer ? `- ${generateContainerNumber(cell.key)}` : '- 空位'}`
    }))
  }
  const list = []
  const baseRows = yard.value.rows || 8
  const baseCols = yard.value.cols || 10
  const { cols, rows } = getGridConfigUtil(yard.value, orientation.value)
  const bayCount = cols
  const rowCount = rows
  const nameSeed = props.data?.yardName || props.data?.name || 'default'
  const rng = createSeededRandom(hashCode(nameSeed))
  for (let r = 1; r <= rowCount; r++) {
    for (let c = 1; c <= bayCount; c++) {
      const { bayNumber, rowNumber } = calculateBayRow(c - 1, r - 1, orientation.value, yard.value)
      const key = `R${rowNumber}-C${bayNumber}`
      const hasContainer = rng() > 0.3
      const isEmpty = hasContainer ? rng() > 0.6 : false
      const isBlocked = !hasContainer ? rng() > 0.9 : false
      const containerNumber = hasContainer ? generateContainerNumber(key) : ''
      const containerType = hasContainer ? getRandomContainerType(key) : ''
      const isDoubleBay = (c % 2 === 0) && rng() > 0.8
      list.push({
        key,
        r: rowNumber,
        c: bayNumber,
        hasContainer,
        isEmpty,
        isBlocked,
        isDoubleBay,
        containerNumber,
        containerType,
        tooltip: `贝${bayNumber} 排${rowNumber} ${hasContainer ? `- ${containerNumber}` : '- 空位'}`
      })
    }
  }
  return list
})

// 排号数组（与方案库方向一致）
const rowNumbers = computed(() => {
  const count = rowDirectionCount.value
  return Array.from({length: count}, (_, i) => i + 1)
})

// 奇数贝位号数组（与方案库方向一致）
const bayNumbers = computed(() => {
  const count = bayDirectionCount.value
  return Array.from({length: count}, (_, i) => i * 2 + 1)
})

// 选中贝位的排 x 层矩阵（稳定随机，美观）
const bayMatrix = computed(() => {
  const rows = rowDirectionCount.value
  const tiers = tiersCount.value
  // 获取首个贝号作为默认值，避免null引用
  const firstBay = bayNumbers.value?.[0] || 1
  const bay = selectedBay.value || firstBay
  const rng = createSeededRandom(hashCode(`${yardName.value}-B${bay}`))
  const matrix = []
  for (let t = tiers; t >= 1; t--) {
    const rowArr = []
    for (let r = 1; r <= rows; r++) {
      const key = `B${bay}-R${r}-T${t}`
      const hasContainer = rng() > 0.35
      const isEmpty = hasContainer ? rng() > 0.6 : false
      const containerType = hasContainer ? getRandomContainerType(key) : ''
      const containerNumber = hasContainer ? generateContainerNumber(key) : ''
      rowArr.push({ key, r, t, hasContainer, isEmpty, containerType, containerNumber })
    }
    matrix.push(rowArr)
  }
  return matrix
})

const matrixCellsStyle = computed(() => ({
  display: 'grid',
  gridTemplateColumns: `repeat(${rowDirectionCount.value}, 80px)`,
  gridTemplateRows: `repeat(${tiersCount.value}, 24px)`,
  gap: '0px',
  justifyContent: 'start',
  alignContent: 'start'
}))

function generateContainerNumber(seed = '') {
  const prefixes = ['MSCU', 'TGHU', 'PONU', 'FCIU', 'GVTU', 'HJMU', 'TCLU']
  const hashSeed = hashCode(seed)
  const prefix = prefixes[hashSeed % prefixes.length]
  const number = 1000000 + (hashSeed % 9000000)
  const checkDigit = hashSeed % 10
  return `${prefix}${number}${checkDigit}`
}

function getRandomContainerType(seed = '') {
  const types = ['20GP', '40GP', '40HQ', '45HQ', '20OT', '40OT']
  const hashSeed = hashCode(seed)
  return types[hashSeed % types.length]
}

function hashCode(str) {
  let hash = 0
  for (let i = 0; i < str.length; i++) {
    const char = str.charCodeAt(i)
    hash = ((hash << 5) - hash) + char
    hash = hash & hash
  }
  return Math.abs(hash)
}

function createSeededRandom(seed) {
  let state = seed
  return function() {
    state = (state * 9301 + 49297) % 233280
    return state / 233280
  }
}

onMounted(() => {
  // 初始化选中贝，避免首次渲染为空
  if (!selectedBay.value && bayNumbers.value && bayNumbers.value.length) {
    selectedBay.value = bayNumbers.value[0]
  }
  console.log('YardDetailView 数据:', props.data)
  console.log('解析后的堆场:', yard.value)
  console.log('格子数量:', cells.value.length)
})

function formatLabel(n) { return String(n).padStart(2, '0') }
</script>

<style scoped>
.yard-detail-view {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: radial-gradient(1200px 600px at -20% -20%, #1f2937 0%, #0b1220 60%, #070b14 100%);
  color: #e5e7eb;
}
.header { display: flex; align-items: center; justify-content: space-between; padding: 16px 24px; border-bottom: 1px solid rgba(255,255,255,0.06); background: rgba(15,23,42,0.3); }
.header h2 { margin: 0; font-size: 18px; font-weight: 600; }
.body { flex: 1; overflow: auto; padding: 24px; }
.body.single-column { display: block; }
.yard-container { background: rgba(255,255,255,0.05); border: 1px solid rgba(255,255,255,0.1); border-radius: 8px; padding: 16px; display: flex; flex-direction: column; gap: 12px; }
.debug-info { background: rgba(255, 0, 0, 0.1); padding: 8px; border-radius: 4px; font-size: 12px; border: 1px solid rgba(255, 0, 0, 0.3); }

/* 两行两列网格布局 */
.grid-with-labels.one-side { 
  display: grid; 
  grid-template-columns: auto 1fr; 
  grid-template-rows: auto 1fr; 
  gap: 12px; 
  min-height: 0; 
  align-items: start; 
}

/* 顶部贝位标签放在第1行第2列，与网格的列宽(32px)严格对齐 */
.grid-with-labels.one-side .bay-labels-top { 
  grid-column: 2; 
  grid-row: 1; 
  display: grid; 
  grid-auto-flow: column; 
  grid-auto-columns: 32px; 
  justify-content: start; 
  gap: 0; 
  margin: 0; 
}

/* 左侧排号在第2行第1列 */
.grid-with-labels.one-side .row-labels-left { 
  grid-column: 1; 
  grid-row: 2; 
}

/* 主网格在第2行第2列 */
.grid-with-labels.one-side .yard-grid { 
  grid-column: 2; 
  grid-row: 2; 
}

.bay-label { font-size: 12px; color: #cbd5e1; text-align: center; background: rgba(255,255,255,0.05); border: 1px solid rgba(255,255,255,0.1); padding: 4px 2px; border-radius: 2px; height: 18px; line-height: 18px; }
.row-labels-left { display: grid; gap: 0px; align-content: start; }
.row-label { font-size: 12px; color: #cbd5e1; text-align: center; background: rgba(255,255,255,0.05); border: 1px solid rgba(255,255,255,0.1); padding: 0px 4px; border-radius: 2px; height: 20px; width: 30px; display: flex; align-items: center; justify-content: center; line-height: 20px; }
.yard-grid { display: grid; gap: 0px; justify-content: start; align-content: start; background: #374151; padding: 0px; border-radius: 4px; }
.yard-cell { width: 32px; height: 20px; border: 1px solid rgba(255,255,255,0.15); background: rgba(255,255,255,0.06); display: flex; flex-direction: column; align-items: center; justify-content: center; font-size: 8px; transition: all 0.2s; margin: 0; }
.yard-cell:hover { background: rgba(255,255,255,0.1); border-color: rgba(255,255,255,0.3); }
.yard-cell.has-container { background: rgba(99,102,241,0.3); }
.yard-cell.has-container.empty-status { background: rgba(56,189,248,0.35); }
.yard-cell.has-container.full-status { background: rgba(234,88,12,0.35); }
.yard-cell.blocked { background: rgba(148,163,184,0.25); }
.yard-cell.double-bay { box-shadow: 0 0 0 2px rgba(99,102,241,0.3); }
.container-info { text-align: center; line-height: 1; padding: 0 1px; }
.container-number { font-family: 'Courier New', monospace; font-size: 6px; color: #f1f5f9; margin-bottom: 0px; letter-spacing: 0.1px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.container-type { font-size: 5px; color: #cbd5e1; }
.no-data { text-align: center; padding: 40px; color: #94a3b8; }
button { padding: 8px 16px; border-radius: 6px; border: 1px solid rgba(255,255,255,0.12); color: #e5e7eb; background: linear-gradient(180deg, rgba(255,255,255,0.06), rgba(255,255,255,0.02)); cursor: pointer; font-size: 14px; }
button:hover { border-color: #93c5fd66; background: linear-gradient(180deg, rgba(255,255,255,0.1), rgba(255,255,255,0.04)); }
.tools button { padding: 4px 10px; font-size: 12px; border-radius: 6px; }

/* 新增：交互与详情矩阵样式 */
.bay-labels-top .bay-label { cursor: pointer; user-select: none; }
.bay-labels-top .bay-label.selected { background: rgba(99,102,241,0.25); border-color: rgba(99,102,241,0.5); color: #e0e7ff; }
.yard-cell.active-bay { outline: 2px solid rgba(99,102,241,0.35); outline-offset: -2px; }
.bay-detail { margin-top: 16px; background: rgba(255,255,255,0.05); border: 1px solid rgba(255,255,255,0.08); border-radius: 8px; padding: 12px; }
.bay-detail-header { display: flex; align-items: center; gap: 12px; font-size: 13px; color: #e5e7eb; margin-bottom: 8px; }
.bay-detail-header .hint { color: #94a3b8; font-size: 12px; }
.matrix { display: flex; flex-direction: column; gap: 8px; }
.axis-top { display: grid; grid-template-columns: 30px 1fr; align-items: center; gap: 8px; }
.axis-top-label { font-size: 12px; color: #cbd5e1; }
.axis-top-items { display: grid; grid-auto-flow: column; grid-auto-columns: 80px; justify-content: start; gap: 0; }
.axis-top .axis-x { font-size: 10px; color: #cbd5e1; text-align: center; background: rgba(255,255,255,0.05); border: 1px solid rgba(255,255,255,0.1); border-radius: 2px; height: 16px; line-height: 16px; }
.matrix-body { display: grid; grid-template-columns: auto 1fr; gap: 8px; }
.axis-left { display: grid; gap: 0; align-content: start; }
.axis-left .axis-y { font-size: 10px; color: #cbd5e1; text-align: center; background: rgba(255,255,255,0.05); border: 1px solid rgba(255,255,255,0.1); border-radius: 2px; height: 24px; line-height: 24px; width: 30px; }
.cells-grid { background: #1f2937; border: 1px solid rgba(255,255,255,0.08); border-radius: 4px; padding: 4px; }
.slot-cell { width: 80px; height: 24px; border: 1px solid rgba(255,255,255,0.12); background: rgba(255,255,255,0.04); display: flex; align-items: center; justify-content: center; position: relative; font-size: 10px; }
.slot-cell .slot-dot { width: 8px; height: 8px; border-radius: 999px; display: inline-block; }
.slot-number { font-family: 'Courier New', monospace; font-size: 10px; color: #e5e7eb; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; width: 100%; padding: 0 2px; text-align: center; }
.slot-cell.slot-has { border-color: rgba(255,255,255,0.2); }
.slot-cell.slot-empty { background: rgba(56,189,248,0.25); border-color: rgba(56,189,248,0.45); }
.slot-cell.slot-empty .slot-dot { background: #38bdf8; box-shadow: 0 0 6px #38bdf8; }
.slot-cell.slot-full { background: rgba(234,88,12,0.25); border-color: rgba(234,88,12,0.45); }
.slot-cell.slot-full .slot-dot { background: #f97316; box-shadow: 0 0 6px #f97316; }
</style>
