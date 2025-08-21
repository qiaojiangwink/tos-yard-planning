<template>
  <div class="layout-details">
    <header class="details-header">
      <h2>{{ designInfo.designName || '布局方案详情' }}</h2>
      <div class="header-tools">
        <button
            @click="togglePlanningMode"
            :class="{ active: planningMode }"
            class="planning-toggle"
        >
          {{ planningMode ? '退出规划' : '堆场规划' }}
        </button>
        <button
            v-if="planningRegions.length > 0"
            @click="toggleRegionDisplay"
            :class="{ active: showRegions }"
            class="region-toggle"
        >
          {{ showRegions ? '隐藏区域' : '显示区域' }}
        </button>
        <!-- 删除了重复的 显示/隐藏 区域按钮 -->
        <button @click="$emit('back')">返回</button>
      </div>
    </header>

    <main class="details-body">
      <!-- 堆场布局画布 -->
      <!-- 方案库布局画布区域，增加标注 -->
      <section class="yard-layout-panel">
        <div class="canvas" :style="canvasStyle" @mousedown="startSelection">
          <!-- 选择框覆盖层 -->
          <div v-if="planningMode" :style="selectionBoxStyle"></div>

          <!-- 规划区域渲染层 -->
          <template v-if="planningMode || showRegions">
            <div
                v-for="r in planningRegions"
                :key="r.id"
                class="plan-region"
                :style="{ left: r.x + 'px', top: r.y + 'px', width: r.width + 'px', height: r.height + 'px', background: r.color }"
            >
              <!-- 在规划矩形中央显示 yard_name/yardName -->
              <div class="plan-region-label">{{ r.yardName || r.yard_name || '' }}</div>
            </div>
          </template>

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
          
          <!-- 已放置的素材（只读显示） -->
          <div
             v-for="(material, index) in placedMaterials"
             :key="`material-${index}`"
             class="placed-material readonly"
             :style="{
               left: material.x + 'px',
               top: material.y + 'px',
               width: material.width + 'px',
               height: material.height + 'px',
               transform: `rotate(${material.rotation || 0}deg)`
             }"
           >
             <div class="material-content" v-html="material.scaledIcon || material.icon"></div>
           </div>
        </div>
      </section>
    </main>

    <!-- 规划配置弹窗 -->
    <div v-if="showPlanningDialog" class="modal-mask">
      <div class="modal">
        <header>堆场规划</header>
        <section class="plan-form">
          <div class="form-grid">
            <!-- 新增：堆场名称（yard_name） -->
            <label>堆场名称</label>
            <input v-model="planningForm.yardName" placeholder="如：YARD-A"/>

            <label>内外贸</label>
            <select v-model="planningForm.tradeType">
              <option value="内贸">内贸</option>
              <option value="外贸">外贸</option>
            </select>

            <label>箱公司</label>
            <input v-model="planningForm.company" placeholder="如：MSK/COSCO"/>

            <label>空重</label>
            <select v-model="planningForm.weightType">
              <option value="空">空</option>
              <option value="重">重</option>
            </select>

            <label>箱尺寸</label>
            <select v-model="planningForm.sizeType">
              <option>20GP</option>
              <option>40GP</option>
              <option>40HQ</option>
              <option>45HQ</option>
            </select>

            <label>箱型</label>
            <select v-model="planningForm.containerType">
              <option>20GP</option>
              <option>40GP</option>
              <option>40HQ</option>
              <option>45HQ</option>
              <option>20OT</option>
              <option>40OT</option>
            </select>

            <label>起始贝</label>
            <input v-model="planningForm.startBay" placeholder="如：07"/>
            <label>终止贝</label>
            <input v-model="planningForm.endBay" placeholder="如：09"/>

            <label>起始排</label>
            <input v-model="planningForm.startRow" placeholder="如：03"/>
            <label>终止排</label>
            <input v-model="planningForm.endRow" placeholder="如：05"/>

            <label>起始层</label>
            <input v-model.number="planningForm.startTier" type="number" min="1"/>
            <label>终止层</label>
            <input v-model.number="planningForm.endTier" type="number" min="1"/>

            <label>作业规则</label>
            <select v-model="planningForm.rule">
              <option>从左到右</option>
              <option>从右到左</option>
              <option>从下到上</option>
              <option>从上到下</option>
            </select>

            <label>自动删除</label>
            <select v-model="planningForm.autoDelete">
              <option>否</option>
              <option>是</option>
            </select>
          </div>
        </section>
        <footer>
          <button @click="showPlanningDialog=false">取消</button>
          <button class="primary" @click="savePlanningRegion">保存</button>
        </footer>
      </div>
    </div>
  </div>
</template>

<script setup>
import {computed, ref, onMounted, onUnmounted} from 'vue'
// 导入四方向工具类
import { 
  getBayNumbers as getBayNumbersUtil, 
  getRowNumbers as getRowNumbersUtil, 
  getGridConfig as getGridConfigUtil, 
  YARD_ORIENTATIONS,
  calculateBayRow
} from '@/utils/yardOrientation'

const props = defineProps({
  designData: {
    type: Object,
    default: () => ({})
  }
})

const emit = defineEmits(['back', 'yard-details'])

const designInfo = ref({})
const placedYards = ref([])
const placedMaterials = ref([])
const canvasScale = ref(1)

// 堆场规划相关状态  
const planningMode = ref(false)
const showRegions = ref(false)
const planningRegions = ref([])
const isSelecting = ref(false)
const selectionStart = ref({x: 0, y: 0})
const selectionEnd = ref({x: 0, y: 0})
const selectionBox = ref(null)
const showPlanningDialog = ref(false)
const selectedRegion = ref(null)

// 规划表单数据
const planningForm = ref({
  yardName: '',
  tradeType: '内贸',
  company: '',
  weightType: '空',
  sizeType: '20GP',
  containerType: '20GP',
  startBay: '',
  endBay: '',
  startRow: '',
  endRow: '',
  startTier: 1,
  endTier: 5,
  rule: '从左到右',
  autoDelete: '否'
})

// 堆场规划切换
function togglePlanningMode() {
  planningMode.value = !planningMode.value
  if (!planningMode.value) {
    isSelecting.value = false
    selectionBox.value = null
  }
}

// 规划区域显示切换
function toggleRegionDisplay() {
  showRegions.value = !showRegions.value
}

// 开始拖拽选择
function startSelection(event) {
  if (!planningMode.value) return

  const canvas = event.currentTarget
  const rect = canvas.getBoundingClientRect()
  const x = (event.clientX - rect.left) / canvasScale.value
  const y = (event.clientY - rect.top) / canvasScale.value

  isSelecting.value = true
  selectionStart.value = {x, y}
  selectionEnd.value = {x, y}

  window.addEventListener('mousemove', updateSelection)
  window.addEventListener('mouseup', finishSelection, {once: true})
}

// 更新选择框
function updateSelection(event) {
  if (!isSelecting.value) return

  const canvas = document.querySelector('.canvas')
  if (!canvas) return
  const rect = canvas.getBoundingClientRect()
  const x = (event.clientX - rect.left) / canvasScale.value
  const y = (event.clientY - rect.top) / canvasScale.value

  selectionEnd.value = {x, y}
}

// 完成选择，显示配置弹窗
function finishSelection() {
  if (!isSelecting.value) return

  window.removeEventListener('mousemove', updateSelection)
  isSelecting.value = false

  const minX = Math.min(selectionStart.value.x, selectionEnd.value.x)
  const minY = Math.min(selectionStart.value.y, selectionEnd.value.y)
  const maxX = Math.max(selectionStart.value.x, selectionEnd.value.x)
  const maxY = Math.max(selectionStart.value.y, selectionEnd.value.y)

  const width = maxX - minX
  const height = maxY - minY

  // 只有拖拽区域足够大才继续
  if (width <= 8 || height <= 8) return

  // 查找当前选择所在的堆场（以中心点为准）
  const centerX = (minX + maxX) / 2
  const centerY = (minY + maxY) / 2
  const yardItem = findYardForRect(centerX, centerY)
  if (!yardItem) {
    alert('请在某个堆场的网格区域内进行框选')
    return
  }

  // 将选择吸附到网格并计算贝/排
  const snapped = snapSelectionToGrid(yardItem, minX, minY, maxX, maxY)
  if (!snapped) {
    alert('请选择至少覆盖一个完整的网格单元')
    return
  }

  // 设置吸附后的选区并预填表单
  selectedRegion.value = {
    x: snapped.left,
    y: snapped.top,
    width: snapped.width,
    height: snapped.height,
    yardOrientation: yardItem.yardOrientation ?? 0
  }
  // 自动识别：起止贝、起止排
  planningForm.value.startBay = snapped.startBay
  planningForm.value.endBay = snapped.endBay
  planningForm.value.startRow = pad2(snapped.startRow)
  planningForm.value.endRow = pad2(snapped.endRow)
  // 若未填写 yardName，默认使用堆场名称
  if (!planningForm.value.yardName) {
    const yn = yardItem.yard?.yardName || yardItem.yardName || ''
    planningForm.value.yardName = yn
  }

  showPlanningDialog.value = true
}

// 在已放置堆场中，根据点坐标找到包含该点的堆场
function findYardForRect(cx, cy) {
  for (const item of placedYards.value) {
    const b = getYardBounds(item)
    if (cx >= b.left && cx <= b.left + b.width && cy >= b.top && cy <= b.top + b.height) {
      return item
    }
  }
  return null
}

// 计算堆场的包围盒
function getYardBounds(item) {
  const style = getYardStyle(item)
  const left = Number(item.x || 0)
  const top = Number(item.y || 0)
  const width = parseInt(String(style.width)) || 0
  const height = parseInt(String(style.height)) || 0
  return { left, top, width, height }
}

// 吸附选择到网格并返回贝/排范围
function snapSelectionToGrid(item, minX, minY, maxX, maxY) {
  // 与样式中保持一致的常量
  const leftLabel = 36
  const topLabel = 32
  const bayCellSize = 32
  const rowCellSize = 20

  const bounds = getYardBounds(item)
  const gridLeft = bounds.left + leftLabel
  const gridTop = bounds.top + topLabel

  const { cols, rows } = getGridConfig(item)
  const gridWidth = cols * bayCellSize
  const gridHeight = rows * rowCellSize

  // 将选择框裁剪到网格区域
  const selMinX = Math.max(minX, gridLeft)
  const selMaxX = Math.min(maxX, gridLeft + gridWidth)
  const selMinY = Math.max(minY, gridTop)
  const selMaxY = Math.min(maxY, gridTop + gridHeight)

  if (selMaxX <= selMinX || selMaxY <= selMinY) return null

  // 转成网格内的局部坐标
  const localMinX = selMinX - gridLeft
  const localMaxX = selMaxX - gridLeft
  const localMinY = selMinY - gridTop
  const localMaxY = selMaxY - gridTop

  // 计算吸附后的网格索引范围
  let startCol = Math.floor(localMinX / bayCellSize)
  let endCol = Math.ceil(localMaxX / bayCellSize) - 1
  let startRow = Math.floor(localMinY / rowCellSize)
  let endRow = Math.ceil(localMaxY / rowCellSize) - 1

  startCol = Math.max(0, Math.min(cols - 1, startCol))
  endCol = Math.max(0, Math.min(cols - 1, endCol))
  startRow = Math.max(0, Math.min(rows - 1, startRow))
  endRow = Math.max(0, Math.min(rows - 1, endRow))

  if (endCol < startCol || endRow < startRow) return null

  // 计算吸附后的像素框
  const snappedLeft = gridLeft + startCol * bayCellSize
  const snappedTop = gridTop + startRow * rowCellSize
  const snappedWidth = (endCol - startCol + 1) * bayCellSize
  const snappedHeight = (endRow - startRow + 1) * rowCellSize

  // 使用四方向工具计算贝排范围
  const yard = item.yard || item
  const orientation = item.yardOrientation ?? 0
  
  // 计算各个角落的贝排号
  const startTopLeft = calculateBayRow(startCol, startRow, orientation, yard)
  const endTopLeft = calculateBayRow(endCol, startRow, orientation, yard)
  const startBottomRight = calculateBayRow(startCol, endRow, orientation, yard)
  const endBottomRight = calculateBayRow(endCol, endRow, orientation, yard)
  
  // 找出贝/排的最小最大值
  const bayNumbers = [startTopLeft.bayNumber, endTopLeft.bayNumber, startBottomRight.bayNumber, endBottomRight.bayNumber]
  const rowNumbers = [startTopLeft.rowNumber, endTopLeft.rowNumber, startBottomRight.rowNumber, endBottomRight.rowNumber]
  
  const startBayNum = Math.min(...bayNumbers)
  const endBayNum = Math.max(...bayNumbers)
  const startRowNum = Math.min(...rowNumbers)
  const endRowNum = Math.max(...rowNumbers)

  return {
    left: snappedLeft,
    top: snappedTop,
    width: snappedWidth,
    height: snappedHeight,
    startBay: pad2(startBayNum),
    endBay: pad2(endBayNum),
    startRow: startRowNum,
    endRow: endRowNum
  }
}

function pad2(n) { return String(n).padStart(2, '0') }

// 组件卸载时清理事件
onUnmounted(() => {
  window.removeEventListener('mousemove', updateSelection)
})

// 保存规划区域
async function savePlanningRegion() {
  if (!selectedRegion.value) return

  const regionData = {
    ...planningForm.value,
    ...selectedRegion.value,
    yardOrientation: selectedRegion.value?.yardOrientation ?? null,
    designId: designInfo.value.designName, // 暂时使用方案名作为ID
    color: getRandomColor()
  }

  try {
    // 调用后端API保存
    const response = await fetch('/api/yard-plan/save', {
      method: 'POST',
      headers: {'Content-Type': 'application/json'},
      body: JSON.stringify(regionData)
    })

    if (response.ok) {
      planningRegions.value.push(regionData)
      showPlanningDialog.value = false
      selectedRegion.value = null
      // 重置表单
      resetPlanningForm()
      alert('规划区域保存成功')
    } else {
      throw new Error('保存失败')
    }
  } catch (error) {
    // 降级到本地存储
    planningRegions.value.push(regionData)
    showPlanningDialog.value = false
    selectedRegion.value = null
    resetPlanningForm()
    console.warn('后端保存失败，已保存到本地:', error)
    alert('规划区域保存成功（本地）')
  }
}

// 重置表单
function resetPlanningForm() {
  planningForm.value = {
    yardName: '',
    tradeType: '内贸',
    company: '',
    weightType: '空重',
    sizeType: '20GP',
    containerType: '20GP',
    startBay: '',
    endBay: '',
    startRow: '',
    endRow: '',
    startTier: 1,
    endTier: 5,
    rule: '从左到右',
    autoDelete: '否'
  }
}

// 生成随机颜色
function getRandomColor() {
  const colors = [
    'rgba(34, 197, 94, 0.3)',   // 绿色
    'rgba(59, 130, 246, 0.3)',  // 蓝色
    'rgba(168, 85, 247, 0.3)',  // 紫色
    'rgba(236, 72, 153, 0.3)',  // 粉色
    'rgba(251, 146, 60, 0.3)',  // 橙色
    'rgba(14, 165, 233, 0.3)',  // 天蓝色
  ]
  return colors[Math.floor(Math.random() * colors.length)]
}

// 计算选择框样式
const selectionBoxStyle = computed(() => {
  if (!isSelecting.value) return {display: 'none'}

  const minX = Math.min(selectionStart.value.x, selectionEnd.value.x)
  const minY = Math.min(selectionStart.value.y, selectionEnd.value.y)
  const width = Math.abs(selectionEnd.value.x - selectionStart.value.x)
  const height = Math.abs(selectionEnd.value.y - selectionStart.value.y)

  return {
    position: 'absolute',
    left: `${minX}px`,
    top: `${minY}px`,
    width: `${width}px`,
    height: `${height}px`,
    border: '2px dashed #22d3ee',
    background: 'rgba(34, 211, 238, 0.1)',
    pointerEvents: 'none',
    zIndex: 1000
  }
})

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
  const orientation = item.yardOrientation ?? 0
  const { cols, rows } = getGridConfigUtil(yard, orientation)
  const bayCellSize = 32
  const rowCellSize = 20
  const gridWidth = cols * bayCellSize
  const gridHeight = rows * rowCellSize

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
  const orientation = item.yardOrientation ?? 0
  const { cols, rows } = getGridConfigUtil(yard, orientation)
  const bayCellSize = 32
  const rowCellSize = 20
  return {
    position: 'absolute',
    left: '36px',
    top: '32px',
    display: 'grid',
    gridTemplateColumns: `repeat(${cols}, ${bayCellSize}px)`,
    gridTemplateRows: `repeat(${rows}, ${rowCellSize}px)`,
    gap: '0px',
    pointerEvents: 'none',
    zIndex: 1,
    justifyContent: 'start',
    alignContent: 'start',
    backgroundColor: 'transparent'
  }
}

function getBayLabelsStyle(item) {
  const yard = item.yard || item
  const orientation = item.yardOrientation ?? 0
  const { cols } = getGridConfigUtil(yard, orientation)
  const bayCellSize = 32
  return {
    position: 'absolute',
    left: '36px',
    top: '8px',
    display: 'grid',
    gridTemplateColumns: `repeat(${cols}, ${bayCellSize}px)`,
    gap: '0px',
    zIndex: 2
  }
}

function getRowLabelsStyle(item) {
  const yard = item.yard || item
  const orientation = item.yardOrientation ?? 0
  const { rows } = getGridConfigUtil(yard, orientation)
  const rowCellSize = 20
  return {
    position: 'absolute',
    left: '8px',
    top: '32px',
    display: 'grid',
    gridTemplateRows: `repeat(${rows}, ${rowCellSize}px)`,
    gap: '0px',
    zIndex: 2
  }
}

// 获取贝位号码（统一使用工具类）
function getBayNumbers(item) {
  const yard = item.yard || item
  const orientation = item.yardOrientation ?? 0
  return getBayNumbersUtil(yard, orientation)
}

// 获取排号码（统一使用工具类）
function getRowNumbers(item) {
  const yard = item.yard || item
  const orientation = item.yardOrientation ?? 0
  return getRowNumbersUtil(yard, orientation)
}

function formatLabel(n) {
  return String(n).padStart(2, '0')
}

// 计算网格行列（使用工具类配置）
function getGridConfig(item) {
  const yard = item.yard || item
  const orientation = item.yardOrientation ?? 0
  const gridConfig = getGridConfigUtil(yard, orientation)
  
  return {
    cols: gridConfig.cols,
    rows: gridConfig.rows,
    totalCols: Number(yard?.cols) || 0,
    totalRows: Number(yard?.rows) || 0,
    tiers: Number(yard?.tiers) || 6
  }
}

// 已移除重复的 getGridStyle 定义，使用上方矩形且相连的实现

// 生成带状态的格子数据（与详情页一致的假数据）
function getGridCells(item) {
  const {cols, rows, totalCols, tiers} = getGridConfig(item)
  const cells = []
  const orientation = item.yardOrientation ?? 0
  const yard = item.yard || item

  // 为每个堆场生成一致的随机种子（基于堆场名称）
  const yardName = item.yard?.yardName || item.yardName || 'default'
  const seed = hashCode(yardName)
  const rng = createSeededRandom(seed)

  for (let r = 1; r <= rows; r++) {
    for (let c = 1; c <= cols; c++) {
      // 使用工具类计算贝位排号
      const { bayNumber, rowNumber } = calculateBayRow(c - 1, r - 1, orientation, yard)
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
  return function () {
    state = (state * 9301 + 49297) % 233280
    return state / 233280
  }
}

// 打开堆场详情（点击名称时触发）
function openYardDetails(item) {
  // 生成与网格一致的完整假数据
  const gridCells = getGridCells(item)
  const {totalCols, totalRows, tiers} = getGridConfig(item)

  // 保存数据到localStorage，确保详情页数据一致
  const yardData = {
    yardName: item.yard?.yardName || item.yardName || '未命名堆场',
    dimensions: {
      cols: totalCols,
      rows: totalRows,
      tiers: tiers
    },
    orientation: item.yardOrientation ?? 0,
    yardOrientation: item.yardOrientation ?? 0,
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

// 规划区域
async function loadPlanningRegions() {
  if (!designInfo.value.designName) return

  try {
    const response = await fetch(`/api/yard-plan/list?designId=${encodeURIComponent(designInfo.value.designName)}`)
    if (response.ok) {
      const regions = await response.json()
      planningRegions.value = regions
    } else {
      throw new Error('加载失败')
    }
  } catch (error) {
    console.warn('后端加载失败，使用本地存储:', error)
    // 可以从localStorage读取本地规划数据作为降级方案
    const localKey = `yard-plan-${designInfo.value.designName}`
    const localData = localStorage.getItem(localKey)
    if (localData) {
      try {
        planningRegions.value = JSON.parse(localData)
      } catch (e) {
        console.warn('本地数据解析失败:', e)
      }
    }
  }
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
      layout = {yards: data.yards, scale: data.scale, showGrid: data.showGrid, materials: data.materials}
    }

    designInfo.value = {
      designName: data.designName || data.name || '未命名方案',
      description: data.description || '',
      createdBy: data.createdBy || 'system',
      createdTime: data.createdTime || Date.now(),
      scale: layout?.scale,
      showGrid: !!layout?.showGrid
    }

    // 规范化：确保每个画布堆场项都有数字方向 yardOrientation
    function normalizeYardItem(item) {
      const yardOrientation = typeof item?.yardOrientation === 'number'
        ? item.yardOrientation
        : 0
      return { ...item, yardOrientation }
    }
    // 优先使用解析后的 layout
    if (layout?.yards) {
      placedYards.value = layout.yards.map(normalizeYardItem)
    } else if (data.yards) {
      placedYards.value = data.yards.map(normalizeYardItem)
    } else if (data.placedYards) {
      placedYards.value = data.placedYards.map(normalizeYardItem)
    } else {
      placedYards.value = []
    }

    // 处理素材数据
    if (layout?.materials) {
      placedMaterials.value = layout.materials
    } else if (data.materials) {
      placedMaterials.value = data.materials
    } else if (data.placedMaterials) {
      placedMaterials.value = data.placedMaterials
    } else {
      placedMaterials.value = []
    }

    // 同步缩放比例，确保与设计器显示一致
    canvasScale.value = layout?.scale || data.scale || 1

    // 加载规划区域
    loadPlanningRegions()
  } catch (error) {
    console.error('LayoutDetails 初始化失败:', error)
    designInfo.value = {designName: '数据解析失败'}
    placedYards.value = []
    placedMaterials.value = []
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

.header-tools {
  display: flex;
  gap: 8px;
}

.header-tools button {
  padding: 8px 16px;
  background: #3b82f6;
  color: white;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.2s;
  font-size: 14px;
}

.header-tools button:hover {
  background: #2563eb;
}

.header-tools button.active {
  background: #22d3ee;
}

.header-tools button.active:hover {
  background: #0891b2;
}

.planning-toggle {
  background: #059669 !important;
}

.planning-toggle:hover {
  background: #047857 !important;
}

.planning-toggle.active {
  background: #dc2626 !important;
}

.planning-toggle.active:hover {
  background: #b91c1c !important;
}

.region-toggle {
  background: #7c3aed !important;
}

.region-toggle:hover {
  background: #6d28d9 !important;
}

.details-body {
  padding: 20px;
  height: calc(100vh - 80px);
  overflow: auto;
}

.yard-layout-panel {
  height: 100%;
  min-height: 600px;
}

.canvas {
  position: relative;
  background: #1e293b;
  border: 1px solid #374151;
  border-radius: 8px;
  height: 100%;
  max-width: 100%;
  box-sizing: border-box;
}

/* 规划区域样式 */
.plan-region {
  position: absolute;
  border: 2px solid rgba(34, 211, 238, 0.8);
  border-radius: 4px;
  z-index: 500;
  pointer-events: none;
}

/* 卡片仅显示边框，无背景 */
.placed-yard {
  position: absolute;
  border: 2px solid #3b82f6;
  border-radius: 8px;
  background: transparent;
  transition: border-color 0.2s ease, transform 0.2s ease;
}

.placed-yard.readonly {
  cursor: default;
}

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
.yard-cell-state {
  border-radius: 0;
  background: rgba(255, 255, 255, 0.06);
  border: 0;
}

.yard-cell-state.has-container {
  background: rgba(99, 102, 241, 0.3);
}

.yard-cell-state.empty-status {
  background: rgba(56, 189, 248, 0.35);
}

.yard-cell-state.full-status {
  background: rgba(234, 88, 12, 0.35);
}

.yard-cell-state.blocked {
  background: rgba(148, 163, 184, 0.25);
}

/* 贝位和排号标注样式 */
.bay-labels-top, .row-labels-left {
  pointer-events: none;
}

.bay-label, .row-label {
  font-size: 11px;
  color: #cbd5e1;
  text-align: center;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(255, 255, 255, 0.1);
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
  border: 1px solid rgba(148, 163, 184, 0.2);
  background: rgba(255, 255, 255, 0.06);
  margin: 0px;
  width: 32px;
  height: 20px;
  box-sizing: border-box;
}

.yard-cell-state.has-container {
  background: rgba(99, 102, 241, 0.3);
}

.yard-cell-state.empty-status {
  background: rgba(56, 189, 248, 0.35);
}

.yard-cell-state.full-status {
  background: rgba(234, 88, 12, 0.35);
}

.yard-cell-state.blocked {
  background: rgba(148, 163, 184, 0.25);
}

.yard-grid-minimal {
  position: absolute;
  inset: 0;
  display: grid;
  gap: 0px;
  padding: 0;
  pointer-events: none;
  z-index: 1;
}

/* 模态框样式 - 复用YardDesigner样式 */
.modal-mask {
  position: fixed;
  z-index: 9998;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
}

.modal {
  background: #1e293b;
  border: 1px solid #374151;
  border-radius: 8px;
  padding: 0;
  width: 90%;
  max-width: 600px;
  max-height: 80vh;
  display: flex;
  flex-direction: column;
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.25);
}

.modal header {
  padding: 16px 20px;
  border-bottom: 1px solid #374151;
  font-weight: 600;
  color: #f9fafb;
  font-size: 16px;
}

.modal section {
  padding: 20px;
  flex: 1;
  overflow-y: auto;
}

.modal footer {
  padding: 16px 20px;
  border-top: 1px solid #374151;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.modal footer button {
  padding: 8px 16px;
  border: 1px solid #374151;
  border-radius: 6px;
  background: #374151;
  color: #e5e7eb;
  cursor: pointer;
  transition: all 0.2s;
}

.modal footer button:hover {
  background: #4b5563;
  border-color: #6b7280;
}

.modal footer button.primary {
  background: #3b82f6;
  border-color: #3b82f6;
  color: white;
}

.modal footer button.primary:hover {
  background: #2563eb;
  border-color: #2563eb;
}

/* 表单网格样式 */
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  align-items: center;
}

.form-grid label {
  color: #d1d5db;
  font-size: 14px;
  font-weight: 500;
}

.form-grid input,
.form-grid select {
  padding: 8px 12px;
  border: 1px solid #374151;
  border-radius: 6px;
  background: #374151;
  color: #e5e7eb;
  font-size: 14px;
}

.form-grid input:focus,
.form-grid select:focus {
  outline: none;
  border-color: #3b82f6;
  box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.1);
}

.form-grid input::placeholder {
  color: #9ca3af;
}

/* 素材样式 */
 .placed-material {
   position: absolute;
   border: none;
   background: transparent;
   display: flex;
   flex-direction: column;
   align-items: center;
   justify-content: center;
 }
 
 .placed-material.readonly {
   pointer-events: none;
 }
 
 .material-content {
   flex: 1;
   display: flex;
   align-items: center;
   justify-content: center;
   width: 100%;
   height: 100%;
 }
 
 .material-content svg {
   max-width: 100%;
   max-height: 100%;
 }
/***** 规划区域中间的名称标签 *****/
.plan-region-label {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  color: #fff;
  font-size: 12px;
  padding: 2px 6px;
  background: rgba(0, 0, 0, 0.35);
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-radius: 4px;
  pointer-events: none;
  white-space: nowrap;
}

.form-grid input::placeholder {
  color: #9ca3af;
}
</style>