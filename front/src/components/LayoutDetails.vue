<template>
  <div class="layout-details">
    <header class="details-header">
      <h2>{{ designInfo.designName || '布局方案详情' }}</h2>
      <div class="header-tools">
        <button @click="$emit('back')">返回</button>
      </div>
    </header>

    <main class="details-body">
      <!-- 堆场布局画布 -->
      <!-- 方案库布局画布区域，增加标注 -->
      <section class="yard-layout-panel">
        <div class="canvas" :style="canvasStyle">
          <!-- 如果没有堆场数据显示提示 -->
          <div v-if="placedYards.length === 0" class="empty-state">
            <h3>暂无堆场布局</h3>
            <p>该方案中没有放置任何堆场</p>
            <p class="debug-hint">请检查方案数据格式是否正确</p>
          </div>
          
          <div
            v-for="item in placedYards"
            :key="item.id || (item.yard?.yardName + '-' + item.x + '-' + item.y)"
            class="placed-yard readonly"
            :style="getYardStyle(item)"
          >
            <!-- 悬浮名称标注，仅点击名称进入详情 -->
            <button class="yard-badge" @click="openYardDetails(item)">
              {{ item.yard?.yardName || item.yardName || '未命名堆场' }}
            </button>

            <!-- 贝位标注（顶部） -->
            <div class="bay-labels-top" :style="getBayLabelsStyle(item)">
              <div v-for="bay in getBayNumbers(item)" :key="bay" class="bay-label">{{ formatLabel(bay) }}</div>
            </div>

            <!-- 排号标注（左侧） -->
            <div class="row-labels-left" :style="getRowLabelsStyle(item)">
              <div v-for="row in getRowNumbers(item)" :key="row" class="row-label">{{ formatLabel(row) }}</div>
            </div>

            <!-- 网格：矩形格子+线框+相连 -->
            <div class="yard-grid-minimal" :style="getGridStyle(item)">
              <div
                v-for="cell in getGridCells(item)"
                :key="cell.key"
                class="yard-cell-state"
                :class="{
                  'has-container': cell.hasContainer,
                  'empty-status': cell.hasContainer && cell.isEmpty,
                  'full-status': cell.hasContainer && !cell.isEmpty,
                  'blocked': cell.isBlocked
                }"
              ></div>
            </div>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'

const props = defineProps({
  designData: {
    type: Object,
    default: () => ({})
  }
})

const emit = defineEmits(['back', 'yard-details'])

const designInfo = ref({})
const placedYards = ref([])
const canvasScale = ref(1) // 新增缩放比例

// 画布样式 - 与 YardDesigner 保持一致
const canvasStyle = computed(() => ({
  width: '100%',
  height: '100%',
  minHeight: '800px', // 增加最小高度
  position: 'relative',
  backgroundColor: '#1e293b', // 深色主题背景
  border: '1px solid #374151', // 深色边框
  borderRadius: '8px',
  overflow: 'auto', // 支持滚动
  transform: `scale(${canvasScale.value})`, // 应用缩放
  transformOrigin: '0 0',
  padding: '20px', // 与 YardDesigner 一致的内边距
  // 与 YardDesigner 完全一致的背景网格
  backgroundImage: 'none',
  backgroundSize: 'auto'
}))

// 获取堆场样式（自适应填满容器但不溢出）
function getYardStyle(item) {
  const yard = item.yard || item
  const isPortrait = item.orientation === 'portrait'
  const oddCols = Math.ceil((yard?.cols || 0) / 2)
  const rows = yard?.rows || 0
  // 与 YardDesigner 一致的映射：
  const bayDirection = isPortrait ? rows : oddCols
  const rowDirection = isPortrait ? oddCols : rows
  const bayCellSize = 32
  const rowCellSize = 20
  const gridWidth = bayDirection * bayCellSize
  const gridHeight = rowDirection * rowCellSize
  
  // 增大左上角标注留白，给按钮区更多空间
  const leftLabel = 36 // from 30 -> 36
  const topLabel = 32  // from 25 -> 32
  const totalWidth = gridWidth + leftLabel + 12
  const totalHeight = gridHeight + topLabel + 12
  
  return {
    position: 'absolute',
    left: `${item.x || 0}px`,
    top: `${item.y || 0}px`,
    width: `${totalWidth}px`,
    height: `${totalHeight}px`,
    border: '2px solid #3b82f6',
    borderRadius: '8px',
    backgroundColor: 'rgba(30, 41, 59, 0.8)',
    cursor: 'default',
    boxShadow: 'none',
    overflow: 'hidden'
  }
}

function getGridStyle(item) {
  const yard = item.yard || item
  const isPortrait = item.orientation === 'portrait'
  const oddCols = Math.ceil((yard?.cols || 0) / 2)
  const rows = yard?.rows || 0
  // 与 YardDesigner 一致的映射：
  const bayDirection = isPortrait ? rows : oddCols
  const rowDirection = isPortrait ? oddCols : rows
  const bayCellSize = 32
  const rowCellSize = 20
  return {
    position: 'absolute',
    left: '36px', // 与 getYardStyle 的 leftLabel 对齐
    top: '32px',  // 与 getYardStyle 的 topLabel 对齐
    display: 'grid',
    gridTemplateColumns: `repeat(${bayDirection}, ${bayCellSize}px)`,
    gridTemplateRows: `repeat(${rowDirection}, ${rowCellSize}px)`,
    gap: '0px', // 移除间距，确保对齐
    pointerEvents: 'none',
    zIndex: 1,
    justifyContent: 'start',
    alignContent: 'start',
    backgroundColor: 'transparent' // 移除背景，避免重叠
  }
}

function getBayLabelsStyle(item) {
  const yard = item.yard || item
  const isPortrait = item.orientation === 'portrait'
  const oddCols = Math.ceil((yard?.cols || 0) / 2)
  const rows = yard?.rows || 0
  const bayCount = isPortrait ? rows : oddCols
  const bayCellSize = 32
  return {
    position: 'absolute',
    left: '36px', // 与网格左边界完全对齐
    top: '8px', // 调整顶部偏移，确保标签居中对齐网格列
    display: 'grid',
    gridTemplateColumns: `repeat(${bayCount}, ${bayCellSize}px)`,
    gap: '0px', // 无间距确保对齐
    zIndex: 2
  }
}

function getRowLabelsStyle(item) {
  const yard = item.yard || item
  const isPortrait = item.orientation === 'portrait'
  const oddCols = Math.ceil((yard?.cols || 0) / 2)
  const rows = yard?.rows || 0  
  const rowCount = isPortrait ? oddCols : rows
  const rowCellSize = 20
  return {
    position: 'absolute',
    left: '8px', // 调整左侧偏移，确保标签居中对齐网格行
    top: '32px', // 与网格顶部边界完全对齐
    display: 'grid',
    gridTemplateRows: `repeat(${rowCount}, ${rowCellSize}px)`,
    gap: '0px', // 无间距确保对齐
    zIndex: 2
  }
}

// 获取贝位号码（根据方向正确显示）
function getBayNumbers(item) {
  const yard = item.yard || item
  const isPortrait = item.orientation === 'portrait'
  const oddCols = Math.ceil((yard?.cols || 0) / 2)
  const rows = yard?.rows || 0
  const bayCount = isPortrait ? rows : oddCols  // 贝方向的格子数
  
  const numbers = []
  for (let i = 1; i <= bayCount; i++) {
    numbers.push(i * 2 - 1) // 奇数贝位：1,3,5,7...
  }
  return numbers
}

// 获取排号码（根据方向正确显示）
function getRowNumbers(item) {
  const yard = item.yard || item
  const isPortrait = item.orientation === 'portrait'
  const oddCols = Math.ceil((yard?.cols || 0) / 2)
  const rows = yard?.rows || 0
  const rowCount = isPortrait ? oddCols : rows  // 排方向的格子数
  
  const numbers = []
  for (let i = 1; i <= rowCount; i++) {
    numbers.push(i)
  }
  return numbers
}

function formatLabel(n){
  return String(n).padStart(2,'0')
}
// 计算网格行列（考虑 portrait 旋转）
function getGridConfig(item) {
  const yard = item.yard || item
  const baseCols = Number(yard?.cols) || 0
  const baseRows = Number(yard?.rows) || 0
  const isPortrait = item.orientation === 'portrait'
  const oddCols = Math.ceil(baseCols / 2)
  // 与 YardDesigner 对齐：portrait 时列=rows，行=oddCols；landscape 时列=oddCols，行=baseRows。
  return {
    cols: Math.max(1, isPortrait ? baseRows : oddCols),
    rows: Math.max(1, isPortrait ? oddCols : baseRows),
    totalCols: baseCols,
    totalRows: baseRows,
    tiers: Number(yard?.tiers) || 6
  }
}

// 已移除重复的 getGridStyle 定义，使用上方矩形且相连的实现

// 生成带状态的格子数据（与详情页一致的假数据）
function getGridCells(item) {
  const { cols, rows, totalCols, tiers } = getGridConfig(item)
  const cells = []
  
  // 为每个堆场生成一致的随机种子（基于堆场名称）
  const yardName = item.yard?.yardName || item.yardName || 'default'
  const seed = hashCode(yardName)
  const rng = createSeededRandom(seed)
  
  for (let r = 1; r <= rows; r++) {
    for (let c = 1; c <= cols; c++) {
      const bayNumber = item.orientation === 'portrait' ? r * 2 - 1 : c * 2 - 1
      const rowNumber = item.orientation === 'portrait' ? c : r
      const key = `R${rowNumber}-C${bayNumber}`
      
      // 使用确定性随机数生成状态
      const hasContainer = rng() > 0.3 // 70%概率有箱
      const isEmpty = hasContainer ? rng() > 0.6 : false // 40%概率空箱
      const isBlocked = !hasContainer ? rng() > 0.9 : false // 10%概率禁用
      
      cells.push({ 
        key, 
        r: rowNumber, 
        c: bayNumber,
        hasContainer,
        isEmpty,
        isBlocked,
        containerCount: hasContainer ? Math.floor(rng() * tiers) + 1 : 0
      })
    }
  }
  return cells
}

// 字符串哈希函数（生成一致的种子）
function hashCode(str) {
  let hash = 0
  for (let i = 0; i < str.length; i++) {
    const char = str.charCodeAt(i)
    hash = ((hash << 5) - hash) + char
    hash = hash & hash // 转换为32位整数
  }
  return Math.abs(hash)
}

// 基于种子的随机数生成器
function createSeededRandom(seed) {
  let state = seed
  return function() {
    state = (state * 9301 + 49297) % 233280
    return state / 233280
  }
}

// 打开堆场详情（点击名称时触发）
function openYardDetails(item) {
  // 生成与网格一致的完整假数据
  const gridCells = getGridCells(item)
  const { totalCols, totalRows, tiers } = getGridConfig(item)
  
  // 保存数据到localStorage，确保详情页数据一致
  const yardData = {
    yardName: item.yard?.yardName || item.yardName || '未命名堆场',
    dimensions: {
      cols: totalCols,
      rows: totalRows,
      tiers: tiers
    },
    orientation: item.orientation || 'landscape',
    position: {
      x: item.x || 0,
      y: item.y || 0
    },
    gridData: gridCells, // 传递网格状态数据
    ...item
  }
  localStorage.setItem('yard-detail-data', JSON.stringify(yardData))
  emit('yard-details', yardData)
}

// 初始化数据
onMounted(() => {
  try {
    const data = props.designData || {}
    // 兼容后端 layout 为字符串或对象
    let layout = null
    if (Object.prototype.hasOwnProperty.call(data, 'layout')) {
      if (typeof data.layout === 'string') {
        try {
          layout = JSON.parse(data.layout)
        } catch (e) {
          console.warn('layout 为字符串但解析失败:', e)
        }
      } else if (data.layout && typeof data.layout === 'object') {
        layout = data.layout
      }
    }
    if (!layout && (data.scale !== undefined || Array.isArray(data.yards))) {
      layout = { yards: data.yards, scale: data.scale, showGrid: data.showGrid }
    }

    designInfo.value = {
      designName: data.designName || data.name || '未命名方案',
      description: data.description || '',
      createdBy: data.createdBy || 'system',
      createdTime: data.createdTime || Date.now(),
      scale: layout?.scale,
      showGrid: !!layout?.showGrid
    }

    // 优先使用解析后的 layout
    if (layout?.yards) {
      placedYards.value = layout.yards
    } else if (data.yards) {
      placedYards.value = data.yards
    } else if (data.placedYards) {
      placedYards.value = data.placedYards
    } else {
      placedYards.value = []
    }
    
    // 同步缩放比例，确保与设计器显示一致
    canvasScale.value = layout?.scale || data.scale || 1
  } catch (error) {
    console.error('LayoutDetails 初始化失败:', error)
    designInfo.value = { designName: '数据解析失败' }
    placedYards.value = []
  }
})
</script>

<style scoped>
.layout-details {
  height: 100vh;
  background: radial-gradient(1200px 600px at -20% -20%, #1f2937 0%, #0b1220 60%, #070b14 100%);
  color: #e5e7eb;
  overflow-y: auto;
}

.details-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  border-bottom: 1px solid #374151;
}

.details-header h2 {
  margin: 0;
  color: #f9fafb;
}

.header-tools button {
  padding: 8px 16px;
  background: #3b82f6;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.2s;
}

.header-tools button:hover {
  background: #2563eb;
}

.details-body {
  padding: 20px;
  height: calc(100vh - 80px);
  overflow: auto; /* 添加滚动支持 */
}

.yard-layout-panel {
  height: 100%;
  min-height: 600px; /* 与 YardDesigner 保持一致的最小高度 */
}

.canvas {
  position: relative;
  background: #1e293b;
  border: 1px solid #374151;
  border-radius: 8px;
  height: 100%;
  max-width: 100%; /* 限制最大宽度，避免超出容器 */
  box-sizing: border-box; /* 确保边框计算在内 */
}

/* 卡片仅显示边框，无背景 */
.placed-yard {
  position: absolute;
  border: 2px solid #3b82f6;
  border-radius: 8px;
  background: transparent;
  transition: border-color 0.2s ease, transform 0.2s ease;
}

.placed-yard.readonly { cursor: default; }

.placed-yard:hover {
  transform: translateY(-1px);
  border-color: #2563eb;
}

/* 悬浮名称标注（点击进入详情） */
.yard-badge {
  position: absolute;
  top: 4px;
  left: 6px;
  padding: 1px 6px;
  font-size: 10px;
  line-height: 14px;
  color: #ffffff;
  background: rgba(37, 99, 235, 0.95);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 999px;
  cursor: pointer;
  z-index: 2;
}

.yard-badge:hover {
  background: rgba(29, 78, 216, 0.98);
}

/* 极简网格（对应 rows×cols，仅细线）*/
.yard-grid-minimal {
  position: absolute;
  inset: 0;
  display: grid;
  gap: 0;
  padding: 0; /* 移除内边距，与 YardDesigner 保持一致 */
  pointer-events: none; /* 不拦截点击 */
  z-index: 1;
}

/* 用边框绘制细线，避免双线：只绘制右/下边；首行/首列补上顶/左边 */
.yard-cell-minimal {
  background: transparent;
  border-right: 1px solid rgba(148,163,184,0.35);
  border-bottom: 1px solid rgba(148,163,184,0.35);
}
.yard-cell-minimal.first-row { border-top: 1px solid rgba(148,163,184,0.35); }
.yard-cell-minimal.first-col { border-left: 1px solid rgba(148,163,184,0.35); }

.empty-state {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #cbd5e1;
}

.debug-hint {
  font-size: 12px;
  color: #94a3b8;
}

/* 统一矩形格子状态样式（相连：无间距、无边框） */
.yard-cell-state{ border-radius: 0; background: rgba(255,255,255,0.06); border: 0; }
.yard-cell-state.has-container{ background: rgba(99,102,241,0.3); }
.yard-cell-state.empty-status{ background: rgba(56,189,248,0.35); }
.yard-cell-state.full-status{ background: rgba(234,88,12,0.35); }
.yard-cell-state.blocked{ background: rgba(148,163,184,0.25); }

/* 贝位和排号标注样式 */
.bay-labels-top, .row-labels-left {
  pointer-events: none;
}

.bay-label, .row-label {
  font-size: 11px; /*微调字号，提升可读性且不挤压 */
  color: #cbd5e1;
  text-align: center;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(15,23,42,0.8);
  border: 1px solid rgba(255,255,255,0.1);
}

.bay-label {
  height: 18px;
  width: 32px;
}

.row-label {
  width: 30px;
  height: 20px;
}

/* 矩形格子状态样式（有线框但相连） */
.yard-cell-state {
  border: 1px solid rgba(148,163,184,0.2);
  background: rgba(255,255,255,0.06);
  margin: 0px; /* 移除负边距避免重叠 */
  width: 32px; /* 与标签宽度完全一致 */
  height: 20px; /* 与标签高度完全一致 */
  box-sizing: border-box;
}
.yard-cell-state.has-container{ background: rgba(99,102,241,0.3); }
.yard-cell-state.empty-status{ background: rgba(56,189,248,0.35); }
.yard-cell-state.full-status{ background: rgba(234,88,12,0.35); }
.yard-cell-state.blocked{ background: rgba(148,163,184,0.25); }

/* 保留旧的细线风格（不再使用） */
.yard-grid-minimal{ position: absolute; inset: 0; display:grid; gap:0px; padding:0; pointer-events:none; z-index:1; }
</style>