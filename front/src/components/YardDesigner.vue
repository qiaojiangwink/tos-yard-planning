<template>
  <div class="yard-designer">
    <header class="designer-header">
      <h2>堆场布局设计器</h2>
      <div class="header-tools">
        <button @click="openSaveModal" class="primary">保存布局</button>
        <button @click="openRenameModal" class="ghost">重命名</button>
        <!-- 方案下拉选择器 -->
        <label class="inline">
          加载方案:
          <select v-model="selectedDesignId" @change="onSelectDesignChange" class="select-adaptive">
            <option value="">选择方案</option>
            <option v-for="d in designOptions" :key="d.id" :value="d.id">{{ d.designName }}</option>
          </select>
        </label>
        <button @click="reloadDesignOptions">刷新列表</button>
        <button @click="clearCanvas">清空画布</button>
        <button @click="$emit('back')">返回</button>
      </div>
    </header>

    <div class="designer-body">
      <aside class="yard-palette">
        <h3>堆场库</h3>
        <div class="available-yards">
          <div
            v-for="yard in availableYards"
            :key="yard.yardName"
            class="yard-item"
            draggable="true"
            @dragstart="handleDragStart($event, yard)"
          >
            <div class="yard-preview">
              <div class="yard-title">{{ yard.yardName }}</div>
              <div class="yard-info">{{ yard.cols }}×{{ yard.rows }}×{{ yard.tiers }}</div>
              <div class="yard-mini-grid">
                <div
                  v-for="i in Math.min(yard.cols * yard.rows, 16)"
                  :key="i"
                  class="mini-cell"
                ></div>
              </div>
            </div>
          </div>
        </div>
      </aside>

      <main class="canvas-area">
        <div class="canvas-toolbar">
          <label>
            缩放:
            <select v-model.number="canvasScale">
              <option :value="0.25">25%</option>
              <option :value="0.5">50%</option>
              <option :value="0.75">75%</option>
              <option :value="1">100%</option>
              <option :value="1.25">125%</option>
              <option :value="1.5">150%</option>
              <option :value="2">200%</option>
            </select>
          </label>
          <label>
            网格:
            <input type="checkbox" v-model="showGrid" />
          </label>
        </div>
        
        <div
          class="canvas"
          :style="canvasStyle"
          @drop="handleDrop"
          @dragover.prevent
          @dragenter.prevent
        >
          <div
            v-for="item in placedYards"
            :key="item.id"
            class="placed-yard"
            :style="getYardStyle(item)"
            @mousedown="startDrag($event, item)"
          >
            <div class="yard-header">
              <span class="yard-name">{{ item.yard.yardName }}</span>
              <div class="yard-actions">
                <button @click="rotateYard(item)" class="rotate-btn" title="旋转堆场">⟲</button>
                <button @click="removeYard(item)" class="remove-btn">×</button>
              </div>
            </div>
            <div class="yard-grid" :style="getYardGridStyle(item.yard, item.orientation)">
              <div
                v-for="cell in getYardCells(item.yard)"
                :key="cell.key"
                class="yard-cell"
                :class="{ active: cell.active, blocked: cell.blocked }"
              ></div>
            </div>
            <div class="yard-footer">
              {{ item.yard.cols }}×{{ item.yard.rows }}×{{ item.yard.tiers }}
            </div>
          </div>
        </div>
      </main>
    </div>

    <!-- 自定义模态框 -->
    <!-- 保存弹窗 -->
    <div v-if="showSaveModal" class="modal-mask">
      <div class="modal">
        <header>保存布局</header>
        <section>
          <label>方案名称</label>
          <input v-model="formName" placeholder="请输入方案名称" />
        </section>
        <footer>
          <button @click="showSaveModal=false">取消</button>
          <button class="primary" @click="confirmSave">保存</button>
        </footer>
      </div>
    </div>

    <!-- 重命名弹窗 -->
    <div v-if="showRenameModal" class="modal-mask">
      <div class="modal">
        <header>重命名方案</header>
        <section>
          <label>新名称</label>
          <input v-model="formName" placeholder="请输入新名称" />
        </section>
        <footer>
          <button @click="showRenameModal=false">取消</button>
          <button class="primary" @click="confirmRename">确认</button>
        </footer>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'

const emit = defineEmits(['back'])

// 堆场库数据
const availableYards = ref([])
const placedYards = ref([])
const canvasScale = ref(1)
const showGrid = ref(true)
const draggedItem = ref(null)
const dragOffset = ref({ x: 0, y: 0 })

// 方案下拉数据
const designOptions = ref([])
const selectedDesignId = ref('')

// 弹窗状态
const showSaveModal = ref(false)
const showRenameModal = ref(false)
const formName = ref('')

const canvasStyle = computed(() => ({
  width: '100%',
  height: '100%',
  minHeight: '800px', // 与方案库保持一致的最小高度
  maxHeight: 'calc(100vh - 160px)', // 固定最大高度，避免无限扩展
  position: 'relative',
  backgroundColor: '#1e293b',
  border: '1px solid #374151',
  borderRadius: '8px',
  overflow: 'scroll', // 强制显示滚动条，弥补与方案库的显示差异
  transform: `scale(${canvasScale.value})`,
  transformOrigin: '0 0',
  padding: '20px', // 与方案库一致的内边距
  backgroundImage: showGrid.value ? 
    'linear-gradient(rgba(255,255,255,0.1) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,0.1) 1px, transparent 1px)' : 
    'none',
  backgroundSize: showGrid.value ? '20px 20px' : 'auto',
}))

const selectedDesign = computed(() => designOptions.value.find(d => String(d.id) === String(selectedDesignId.value)) || null)

function handleDragStart(event, yard) {
  const payload = JSON.stringify(yard)
  event.dataTransfer.setData('application/json', payload)
  event.dataTransfer.setData('text/plain', payload)
  event.dataTransfer.effectAllowed = 'copy'
}

function handleDrop(event) {
  event.preventDefault()
  let raw = ''
  try { raw = event.dataTransfer.getData('application/json') } catch {}
  if (!raw) {
    try { raw = event.dataTransfer.getData('text/plain') } catch {}
  }
  if (!raw) return
  const yardData = JSON.parse(raw)
  
  const rect = event.currentTarget.getBoundingClientRect()
  const x = (event.clientX - rect.left) / canvasScale.value
  const y = (event.clientY - rect.top) / canvasScale.value
  
  // 默认横放(landscape)或根据shift键决定竖放(portrait)  
  const isPortrait = event.shiftKey
  const orientation = isPortrait ? 'portrait' : 'landscape'
  
  // 根据方向计算显示尺寸
  const baseWidth = Math.max(200, yardData.cols * 12 + 40)
  const baseHeight = Math.max(150, yardData.rows * 8 + 60)
  
  const newItem = {
    id: Date.now() + Math.random(),
    yard: yardData,
    x: Math.max(0, x - 60),
    y: Math.max(0, y - 30),
    width: isPortrait ? baseHeight : baseWidth,
    height: isPortrait ? baseWidth : baseHeight,
    orientation: orientation
  }
  
  placedYards.value.push(newItem)
}

function startDrag(event, item) {
  if (event.target.closest('.remove-btn')) return
  
  draggedItem.value = item
  const rect = (event.currentTarget || event.target).getBoundingClientRect()
  dragOffset.value = {
    x: event.clientX - rect.left,
    y: event.clientY - rect.top
  }
  
  document.addEventListener('mousemove', handleMouseMove)
  document.addEventListener('mouseup', handleMouseUp)
  event.preventDefault()
}

function handleMouseMove(event) {
  if (!draggedItem.value) return
  
  const canvas = document.querySelector('.canvas')
  const rect = canvas.getBoundingClientRect()
  
  draggedItem.value.x = (event.clientX - rect.left - dragOffset.value.x) / canvasScale.value
  draggedItem.value.y = (event.clientY - rect.top - dragOffset.value.y) / canvasScale.value
}

function handleMouseUp() {
  draggedItem.value = null
  document.removeEventListener('mousemove', handleMouseMove)
  document.removeEventListener('mouseup', handleMouseUp)
}

function removeYard(item) {
  const index = placedYards.value.findIndex(p => p.id === item.id)
  if (index > -1) {
    placedYards.value.splice(index, 1)
  }
}

function rotateYard(item){
  if (!item) return
  // 切换方向
  const nextOrientation = item.orientation === 'portrait' ? 'landscape' : 'portrait'
  // 互换宽高
  const prevWidth = item.width
  const prevHeight = item.height
  item.width = prevHeight
  item.height = prevWidth
  item.orientation = nextOrientation
  
  // 边界约束，避免旋转后跑出画布
  const canvas = document.querySelector('.canvas')
  if (canvas){
    const rect = canvas.getBoundingClientRect()
    const maxX = (rect.width / canvasScale.value) - item.width
    const maxY = (rect.height / canvasScale.value) - item.height
    if (item.x > maxX) item.x = Math.max(0, maxX)
    if (item.y > maxY) item.y = Math.max(0, maxY)
    if (item.x < 0) item.x = 0
    if (item.y < 0) item.y = 0
  }
}

function getYardStyle(item) {
  const yard = item.yard
  const isPortrait = item.orientation === 'portrait'
  const cols = Math.ceil((yard?.cols || 0) / 2)
  const rows = yard?.rows || 0
  const bayDirection = isPortrait ? rows : cols
  const rowDirection = isPortrait ? cols : rows
  const bayCellSize = 32
  const rowCellSize = 20
  const gridWidth = bayDirection * bayCellSize
  const gridHeight = rowDirection * rowCellSize
  const leftLabel = 36
  const topLabel = 32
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
    cursor: 'move',
    overflow: 'hidden'
  }
}

function getYardGridStyle(yard, orientation) {
  const isPortrait = orientation === 'portrait'
  const cols = Math.ceil((yard?.cols || 0) / 2)
  const rows = yard?.rows || 0
  const bayDirection = isPortrait ? rows : cols
  const rowDirection = isPortrait ? cols : rows
  const bayCellSize = 32
  const rowCellSize = 20
  return {
    display: 'grid',
    position: 'absolute',
    left: '36px',
    top: '32px',
    padding: '0px', // 覆盖类样式的 padding:8px
    gridTemplateColumns: `repeat(${bayDirection}, ${bayCellSize}px)`,
    gridTemplateRows: `repeat(${rowDirection}, ${rowCellSize}px)`,
    gap: '0px',
    justifyContent: 'start',
    alignContent: 'start'
  }
}

function getYardCells(yard) {
  const cells = []
  for (let r = 1; r <= yard.rows; r++) {
    for (let c = 1; c <= yard.cols; c++) {
      const key = `R${r}-C${c}`
      cells.push({
        key,
        active: yard.active?.includes(key) || false,
        blocked: yard.blocked?.includes(key) || false,
      })
    }
  }
  return cells
}

async function loadAvailableYards() {
  try {
    const response = await fetch('/api/yard-layout/list')
    if (response.ok) {
      availableYards.value = await response.json()
    }
  } catch (error) {
    console.error('加载堆场列表失败:', error)
  }
}

// 弹窗相关方法
function openSaveModal(){
  // 若选择了方案，默认使用其名称；否则给一个建议名
  formName.value = (designOptions.value.find(d => String(d.id) === String(selectedDesignId.value))?.designName) || `布局_${new Date().toLocaleString()}`
  showSaveModal.value = true
}

function openRenameModal(){
  const current = designOptions.value.find(d => String(d.id) === String(selectedDesignId.value))
  if (!current) {
    alert('请先在下拉中选择要重命名的方案')
    return
  }
  formName.value = current?.designName || ''
  showRenameModal.value = true
}

async function confirmSave(){
  const name = (formName.value||'').trim()
  if (!name) return alert('请输入名称')
  await innerSaveByName(name)
  showSaveModal.value = false
}

async function confirmRename(){
  const current = designOptions.value.find(d => String(d.id) === String(selectedDesignId.value))
  if (!current) return alert('请先在下拉中选择要重命名的方案')
  const newName = (formName.value||'').trim()
  if (!newName) return alert('请输入新名称')
  if (newName === current.designName) { showRenameModal.value = false; return }
  try{
    const res = await fetch('/api/yard-design/rename', { method:'POST', headers:{'Content-Type':'application/json'}, body: JSON.stringify({ oldName: current.designName, newName }) })
    if (!res.ok) throw new Error('重命名失败')
    alert('重命名成功')
    await reloadDesignOptions()
    // 选中变更后的项
    const target = designOptions.value.find(d => d.designName === newName)
    if (target) selectedDesignId.value = String(target.id)
  }catch(e){ alert(e.message || '重命名失败') }
  showRenameModal.value = false
}

async function innerSaveByName(name){
  const design = {
    name,
    description: '',
    layout: { scale: canvasScale.value, showGrid: showGrid.value, yards: placedYards.value },
    createdBy: 'system'
  }
  try {
    const res = await fetch('/api/yard-design/save', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(design) })
    if (!res.ok) throw new Error('后端保存失败')
  } catch (e) { console.warn('后端保存失败，已降级保存到本地：', e) }
  const designs = JSON.parse(localStorage.getItem('yard-designs') || '[]')
  const idx = designs.findIndex(d => d.name === name)
  const payload = { name, designName: name, ...design.layout, // yards包含orientation
    yards: placedYards.value.map(y=>({ ...y })),
    timestamp: new Date().toISOString() }
  if (idx >= 0) designs[idx] = payload; else designs.push(payload)
  localStorage.setItem('yard-designs', JSON.stringify(designs))
  alert('保存成功')
  await reloadDesignOptions()
}

async function saveDesign(){
  // 兼容旧按钮事件，转到弹窗
  openSaveModal()
}

function clearCanvas() {
  if (confirm('确认清空画布？')) {
    placedYards.value = []
  }
}

async function reloadDesignOptions(){
  try{
    const res = await fetch('/api/yard-design/list')
    if (res.ok){
      designOptions.value = await res.json()
    }
  }catch(e){ console.error('加载方案列表失败:', e) }
}

function onSelectDesignChange(){
  const id = selectedDesignId.value
  if (!id) return
  const item = designOptions.value.find(d => String(d.id) === String(id))
  if (!item) return
  try{
    const data = typeof item.layoutData === 'string' ? JSON.parse(item.layoutData) : item.layoutData
    const layout = data && (data.scale !== undefined || Array.isArray(data.yards)) ? data : { scale: data?.scale, showGrid: data?.showGrid, yards: data?.yards }
    
    // 调试输出：检查方向数据
    console.log('==== YardDesigner 数据加载调试 ====')
    console.log('选中方案:', item.designName)
    console.log('原始 layoutData:', item.layoutData)
    console.log('解析后的 layout:', layout)
    console.log('加载的堆场数据:', layout?.yards)
    if (layout?.yards) {
      layout.yards.forEach((yard, idx) => {
        console.log(`堆场 ${idx + 1}:`, yard.yard?.yardName, '方向:', yard.orientation)
      })
    }
    
    placedYards.value = layout?.yards || []
    canvasScale.value = layout?.scale ?? 1
    showGrid.value = !!layout?.showGrid
  }catch(e){ 
    console.error('布局数据格式错误:', e)
    alert('布局数据格式错误') 
  }
}

onMounted(() => {
  loadAvailableYards()
  reloadDesignOptions()
  // 处理来自方案库预览的数据
  const preview = localStorage.getItem('yard-design-preview')
  if (preview){
    try{
      const data = JSON.parse(preview)
      placedYards.value = data.yards || []
      canvasScale.value = data.scale || 1
      showGrid.value = !!data.showGrid
    }catch{}
    localStorage.removeItem('yard-design-preview')
  }
})
</script>

<style scoped>
.yard-designer {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: radial-gradient(1200px 600px at -20% -20%, #1f2937 0%, #0b1220 60%, #070b14 100%);
  color: #e5e7eb;
}

.designer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 24px;
  border-bottom: 1px solid rgba(255,255,255,0.06);
  background: rgba(15,23,42,0.3);
}

.designer-header h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.header-tools {
  display: flex;
  gap: 12px;
}

/* 适配下拉与背景的视觉冲突：半透明 + 边框 + 聚焦高亮 + 统一高度 */
.header-tools .inline { 
  display: inline-flex; 
  align-items: center; 
  gap: 8px; 
}

.header-tools .inline .select-adaptive { 
  height: 32px; 
  border-radius: 8px; 
  border: 1px solid rgba(255,255,255,0.12); 
  background: rgba(17,24,39,0.5); 
  color: #e5e7eb; 
  padding: 0 10px; 
  backdrop-filter: blur(6px); 
}

.header-tools .inline .select-adaptive:focus { 
  outline: none; 
  border-color: #22d3ee99; 
  box-shadow: 0 0 0 2px #22d3ee22; 
}

.designer-body {
  flex: 1;
  display: grid;
  grid-template-columns: 280px 1fr;
  overflow: hidden;
  position: relative;
  z-index: 0;
}

.yard-palette {
  border-right: 1px solid rgba(255,255,255,0.06);
  background: rgba(15,23,42,0.3);
  padding: 16px;
  overflow-y: auto;
  position: relative;
  z-index: 1;
}

.yard-palette h3 {
  margin: 0 0 16px 0;
  font-size: 16px;
}

.available-yards {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yard-item {
  cursor: grab;
  border-radius: 8px;
  overflow: hidden;
  transition: transform 0.2s;
}

.yard-item:hover {
  transform: translateY(-2px);
}

.yard-item:active {
  cursor: grabbing;
}

.yard-preview {
  background: rgba(255,255,255,0.05);
  border: 1px solid rgba(255,255,255,0.1);
  border-radius: 8px;
  padding: 12px;
}

.yard-title {
  font-weight: 600;
  margin-bottom: 4px;
}

.yard-info {
  font-size: 12px;
  color: #9ca3af;
  margin-bottom: 8px;
}

.yard-mini-grid {
  display: grid;
  grid-template-columns: repeat(4, 12px); /* 从 8px 放大50%到 12px */
  gap: 1px;
  max-width: 60px; /* 从 40px 放大到 60px */
}

.mini-cell {
  width: 12px; /* 从 8px 放大50%到 12px */
  height: 9px; /* 从 6px 放大50%到 9px */
  background: rgba(56,189,248,0.3);
  border-radius: 1px;
}

.canvas-area {
  display: flex;
  flex-direction: column;
  overflow: hidden; /* 避免外层出现双滚动 */
  position: relative;
  z-index: 0;
  height: calc(100vh - 0px); /* 固定视口高度 */
}

.canvas {
  flex: 1;
  position: relative;
  overflow: auto;
  min-height: 600px;
  transform-origin: 0 0;
}

.placed-yard {
  position: absolute;
  background: rgba(255,255,255,0.08);
  border: 1px solid rgba(255,255,255,0.12);
  border-radius: 8px;
  cursor: move;
  user-select: none;
  display: flex;
  flex-direction: column;
}

.placed-yard:hover {
  border-color: #22d3ee66;
  box-shadow: 0 0 0 2px #22d3ee22;
}

.yard-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: rgba(15,23,42,0.5);
  border-bottom: 1px solid rgba(255,255,255,0.1);
}

.yard-name {
  font-weight: 600;
  font-size: 14px;
}

.remove-btn {
  width: 20px;
  height: 20px;
  border: none;
  background: rgba(239,68,68,0.2);
  color: #ef4444;
  border-radius: 4px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  line-height: 1;
}

.remove-btn:hover {
  background: rgba(239,68,68,0.3);
}

.yard-grid {
  display: grid;
  gap: 1px;
  padding: 8px;
  flex: 1;
  place-content: center;
}

.yard-cell {
  background: rgba(255,255,255,0.1);
  border-radius: 1px;
}

.yard-cell.active {
  background: rgba(56,189,248,0.4);
}

.yard-cell.blocked {
  background: rgba(239,68,68,0.4);
}

.yard-footer {
  padding: 4px 8px;
  font-size: 11px;
  color: #9ca3af;
  text-align: center;
  border-top: 1px solid rgba(255,255,255,0.1);
  background: rgba(15,23,42,0.3);
}

/* 自定义模态框 */
.modal-mask { 
  position: fixed; 
  inset: 0; 
  background: rgba(0,0,0,0.5); 
  display: flex; 
  align-items: center; 
  justify-content: center; 
  z-index: 1000; 
}

.modal { 
  width: 420px; 
  max-width: 90vw; 
  background: rgba(2,6,23,0.9); 
  border: 1px solid rgba(255,255,255,0.1); 
  border-radius: 12px; 
  box-shadow: 0 20px 60px rgba(0,0,0,0.4); 
  overflow: hidden; 
}

.modal header { 
  padding: 14px 16px; 
  border-bottom: 1px solid rgba(255,255,255,0.06); 
  font-weight: 600; 
}

.modal section { 
  padding: 16px; 
  display: grid; 
  gap: 10px; 
}

.modal footer { 
  padding: 12px 16px; 
  display: flex; 
  gap: 10px; 
  justify-content: flex-end; 
  border-top: 1px solid rgba(255,255,255,0.06); 
}

.modal input { 
  height: 34px; 
  border-radius: 8px; 
  border: 1px solid rgba(255,255,255,0.12); 
  background: rgba(255,255,255,0.06); 
  color: #e5e7eb; 
  padding: 0 10px; 
}

button {
  padding: 8px 16px;
  border: 1px solid rgba(255,255,255,0.12);
  border-radius: 6px;
  background: linear-gradient(180deg, rgba(255,255,255,0.06), rgba(255,255,255,0.02));
  color: #e5e7eb;
  cursor: pointer;
  font-size: 14px;
}

button.primary {
  border-color: #22d3ee66;
  box-shadow: 0 0 0 2px #22d3ee22 inset;
}

button.ghost {
  background: transparent;
  border-color: rgba(255,255,255,0.2);
}

button:hover {
  border-color: #93c5fd66;
}

select, input {
  padding: 4px 8px;
  border: 1px solid rgba(255,255,255,0.1);
  border-radius: 4px;
  background: rgba(17,24,39,0.6);
  color: #e5e7eb;
  font-size: 14px;
  border-color: rgba(255,255,255,0.12);
}

label {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
}

.yard-actions{ display:flex; gap:8px; }
.rotate-btn{ padding:2px 6px; border-radius:6px; border:1px solid rgba(255,255,255,0.2); background:rgba(255,255,255,0.06); color:#e5e7eb; cursor:pointer; font-size:12px; }
.rotate-btn:hover{ transform: translateY(-1px); border-color:#93c5fd66; }
</style>