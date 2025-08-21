<template>
  <div class="yard-designer">
    <header class="designer-header">
      <div class="header-left">
        <h2>堆场布局设计器</h2>
      </div>
      <div class="header-center">
        <!-- 中间区域预留 -->
      </div>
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
      <aside class="left-panel">
        <!-- 堆场库 -->
        <div class="panel-card yard-card">
          <div class="card-header">
            <h3 class="card-title">堆场库</h3>
          </div>
          <div class="card-content">
            <div class="yard-list">
              <div
                v-for="yard in availableYards"
                :key="yard.yardName"
                class="yard-item"
                draggable="true"
                @dragstart="handleDragStart($event, yard)"
              >
                <div class="yard-info">
                  <div class="yard-name">{{ yard.yardName }}</div>
                  <div class="yard-size">{{ yard.cols }}贝×{{ yard.rows }}排×{{ yard.tiers }}层</div>
                </div>
                <div class="yard-grid">
                  <div
                    v-for="i in Math.min(yard.cols * yard.rows, 16)"
                    :key="i"
                    class="grid-cell"
                  ></div>
                </div>
              </div>
            </div>
          </div>
        </div>
        
        <!-- 素材库 -->
        <div class="panel-card material-card">
          <div class="card-header">
            <h3 class="card-title">素材库</h3>
          </div>
          <div class="card-content">
            <div class="material-list">
              <div
                 v-for="material in availableMaterials"
                 :key="material.type"
                 class="material-item"
                 draggable="true"
                 @dragstart="handleMaterialDragStart($event, material)"
               >
                 <div class="material-label">{{ material.name }}</div>
                 <div class="material-icon" v-html="material.icon"></div>
               </div>
            </div>
          </div>
        </div>
      </aside>

      <main class="canvas-area">
        <div class="canvas-toolbar">
          <label>缩放:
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
            <input type="checkbox" v-model="showGrid" />
            显示网格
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
                <button @click="rotateYard(item)" class="rotate-btn" :title="`旋转堆场（当前：${orientationLabel(item.yardOrientation)}）`">⟲</button>
                <button @click="removeYard(item)" class="remove-btn">×</button>
              </div>
            </div>
            <div class="yard-grid" :style="getYardGridStyle(item.yard, item.yardOrientation)">
              <div
                v-for="cell in getYardCells(item.yard)"
                :key="cell.key"
                class="yard-cell"
                :class="{ active: cell.active, blocked: cell.blocked }"
              ></div>
            </div>
            <div class="yard-footer">
              {{ item.yard.cols }}贝×{{ item.yard.rows }}排×{{ item.yard.tiers }}层 ｜ 方向：{{ orientationLabel(item.yardOrientation) }}
            </div>
          </div>
          
          <!-- 已放置的素材 -->
          <div
            v-for="(material, index) in placedMaterials"
            :key="`material-${index}`"
            class="placed-material"
            :style="{
              left: material.x + 'px',
              top: material.y + 'px',
              width: material.width + 'px',
              height: material.height + 'px',
              transform: `rotate(${material.rotation || 0}deg)`
            }"
            @mousedown="startMaterialDrag($event, material, index)"
          >
            <div class="material-content" v-html="material.scaledIcon"></div>
            <div class="material-actions">
              <button
                class="rotate-btn"
                @click.stop="rotateMaterial(index)"
                title="旋转"
              >
                ↻
              </button>
              <button
                class="remove-btn"
                @click.stop="removeMaterial(index)"
                title="删除"
              >
                ×
              </button>
            </div>
            <!-- 缩放手柄 -->
            <div class="resize-handles">
              <div class="resize-handle resize-e" @mousedown.stop="startResize($event, index, 'e')"></div>
              <div class="resize-handle resize-s" @mousedown.stop="startResize($event, index, 's')"></div>
              <div class="resize-handle resize-se" @mousedown.stop="startResize($event, index, 'se')"></div>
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
// 导入四方向工具类
import { 
  YARD_ORIENTATIONS,
  getBayNumbers, 
  getRowNumbers, 
  getGridConfig
} from '@/utils/yardOrientation'

const emit = defineEmits(['back'])

// 堆场库数据
const availableYards = ref([])
const placedYards = ref([])
// 素材库数据
const availableMaterials = ref([
  {
    type: 'road',
    name: '道路',
    icon: `<svg width="90" height="50" viewBox="0 0 120 60" fill="none">
      <rect x="5" y="20" width="110" height="20" fill="#4a5568" stroke="#2d3748" stroke-width="1.5"/>
      <line x1="5" y1="30" x2="115" y2="30" stroke="#ffd700" stroke-width="1.5" stroke-dasharray="6,3"/>
      <rect x="10" y="24" width="6" height="3" fill="#e2e8f0"/>
      <rect x="25" y="33" width="6" height="3" fill="#e2e8f0"/>
      <rect x="50" y="24" width="6" height="3" fill="#e2e8f0"/>
      <rect x="75" y="33" width="6" height="3" fill="#e2e8f0"/>
      <rect x="100" y="24" width="6" height="3" fill="#e2e8f0"/>
    </svg>`
  },
  {
    type: 'light',
    name: '高杆灯',
    icon: `<svg width="80" height="80" viewBox="0 0 100 100" fill="none">
      <rect x="47" y="20" width="6" height="60" fill="#718096"/>
      <circle cx="50" cy="15" r="8" fill="#ffd700" stroke="#f6ad55" stroke-width="2"/>
      <path d="M42 15 L58 15 M44 10 L56 10 M46 20 L54 20" stroke="#ffd700" stroke-width="1" opacity="0.6"/>
      <rect x="45" y="75" width="10" height="8" fill="#4a5568"/>
    </svg>`
  },
  {
    type: 'tree',
    name: '树林',
    icon: `<svg width="80" height="80" viewBox="0 0 100 100" fill="none">
      <rect x="46" y="60" width="8" height="20" fill="#8b4513"/>
      <circle cx="50" cy="45" r="18" fill="#22c55e"/>
      <circle cx="42" cy="35" r="12" fill="#16a34a"/>
      <circle cx="58" cy="38" r="14" fill="#15803d"/>
      <circle cx="35" cy="50" r="10" fill="#22c55e"/>
      <circle cx="65" cy="52" r="11" fill="#16a34a"/>
    </svg>`
  },
  {
    type: 'crane',
    name: '吊具',
    icon: `<svg width="80" height="80" viewBox="0 0 100 100" fill="none">
      <rect x="15" y="45" width="70" height="8" fill="#ef4444"/>
      <rect x="12" y="40" width="6" height="18" fill="#dc2626"/>
      <rect x="82" y="40" width="6" height="18" fill="#dc2626"/>
      <rect x="47" y="25" width="6" height="25" fill="#374151"/>
      <rect x="44" y="20" width="12" height="8" fill="#6b7280"/>
      <line x1="20" y1="53" x2="20" y2="70" stroke="#374151" stroke-width="2"/>
      <line x1="80" y1="53" x2="80" y2="70" stroke="#374151" stroke-width="2"/>
      <rect x="17" y="70" width="6" height="4" fill="#1f2937"/>
      <rect x="77" y="70" width="6" height="4" fill="#1f2937"/>
    </svg>`
  }
])
const placedMaterials = ref([])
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

// 素材拖拽处理
function handleMaterialDragStart(event, material) {
  const payload = JSON.stringify({ ...material, isMaterial: true })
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
  const data = JSON.parse(raw)
  
  const rect = event.currentTarget.getBoundingClientRect()
  const x = (event.clientX - rect.left) / canvasScale.value
  const y = (event.clientY - rect.top) / canvasScale.value
  
  if (data.isMaterial) {
    // 处理素材放置
    const newMaterial = {
      ...data,
      x: Math.max(0, x - 20),
      y: Math.max(0, y - 20),
      width: 60,
      height: 60,
      rotation: 0,
      scaledIcon: data.icon
    }
    delete newMaterial.isMaterial
    // 计算SVG缩放后的图标 - 统一处理所有素材
    const scaledIcon = data.icon.replace(/width="\d+"/, `width="${newMaterial.width}"`).replace(/height="\d+"/, `height="${newMaterial.height}"`)
    newMaterial.scaledIcon = scaledIcon
    placedMaterials.value.push(newMaterial)
  } else {
    // 处理堆场放置
    const yardData = data
    // 方向：默认0（上贝左排），按住shift切换1（上排左贝）
    const yardOrientation = event.shiftKey ? 1 : 0
    
    // 根据方向计算显示尺寸（用网格配置推导）
    const grid0 = getGridConfig(yardData, yardOrientation)
    const bayCellSize = 32
    const rowCellSize = 20
    const gridWidth = grid0.cols * bayCellSize
    const gridHeight = grid0.rows * rowCellSize
    const leftLabel = 36
    const topLabel = 32
    const totalWidth = gridWidth + leftLabel + 12
    const totalHeight = gridHeight + topLabel + 12
    
    const newItem = {
      id: Date.now() + Math.random(),
      yard: yardData,
      x: Math.max(0, x - 60),
      y: Math.max(0, y - 30),
      width: totalWidth,
      height: totalHeight,
      yardOrientation
    }
    
    placedYards.value.push(newItem)
  }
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
  // 在四个方向中循环：0 -> 1 -> 2 -> 3 -> 0
  const currentOrientation = item.yardOrientation ?? 0
  const nextOrientation = (currentOrientation + 1) % 4
  item.yardOrientation = nextOrientation

  // 根据新方向重新计算容器宽高（与 getYardStyle 计算一致）
  const { cols, rows } = getGridConfig(item.yard, nextOrientation)
  const bayCellSize = 32
  const rowCellSize = 20
  const gridWidth = cols * bayCellSize
  const gridHeight = rows * rowCellSize
  const leftLabel = 36
  const topLabel = 32
  item.width = gridWidth + leftLabel + 12
  item.height = gridHeight + topLabel + 12
  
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
  const orientation = item.yardOrientation ?? 0
  const { cols, rows } = getGridConfig(yard, orientation)
  const bayCellSize = 32
  const rowCellSize = 20
  const gridWidth = cols * bayCellSize
  const gridHeight = rows * rowCellSize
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

function getYardGridStyle(yard, yardOrientation) {
  const orientation = typeof yardOrientation === 'number' ? yardOrientation : 0
  const { cols, rows } = getGridConfig(yard, orientation)
  const bayCellSize = 32
  const rowCellSize = 20
  return {
    display: 'grid',
    position: 'absolute',
    left: '36px',
    top: '32px',
    padding: '0px', // 覆盖类样式的 padding:8px
    gridTemplateColumns: `repeat(${cols}, ${bayCellSize}px)`,
    gridTemplateRows: `repeat(${rows}, ${rowCellSize}px)`,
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

// 增加：方向中文标签映射
const ORIENTATION_TEXT = ['上贝左排','上排左贝','上贝右到左','上排倒序左贝']
function orientationLabel(o){
  const v = typeof o === 'number' ? o : 0
  return ORIENTATION_TEXT[v] ?? '上贝左排'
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
    layout: { scale: canvasScale.value, showGrid: showGrid.value, yards: placedYards.value, materials: placedMaterials.value },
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
    materials: placedMaterials.value.map(m=>({ ...m })),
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
  if (confirm('确定要清空画布吗？')) {
    placedYards.value = []
    placedMaterials.value = []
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
    const layout = data && (data.scale !== undefined || Array.isArray(data.yards)) ? data : { scale: data?.scale, showGrid: data?.showGrid, yards: data?.yards, materials: data?.materials }
    
    // 调试输出：检查方向数据
    console.log('==== YardDesigner 数据加载调试 ====')
    console.log('选中方案:', item.designName)
    console.log('原始 layoutData:', item.layoutData)
    console.log('解析后的 layout:', layout)
    console.log('加载的堆场数据:', layout?.yards)
    if (layout?.yards) {
      layout.yards.forEach((yard, idx) => {
        console.log(`堆场 ${idx + 1}:`, yard.yard?.yardName, '方向:', yard.yardOrientation ?? 0)
      })
    }
    
    placedYards.value = (layout?.yards || []).map(normalizeYardItem)
    placedMaterials.value = layout?.materials || []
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
      placedYards.value = (data.yards || []).map(normalizeYardItem)
      placedMaterials.value = data.materials || []
       canvasScale.value = data.scale || 1
       showGrid.value = !!data.showGrid
    }catch{}
    localStorage.removeItem('yard-design-preview')
  }
})
 
// 规范化：确保每个画布堆场项都有数字方向，并按方向计算容器尺寸
function normalizeYardItem(item){
  const yardOrientation = typeof item?.yardOrientation === 'number' 
    ? item.yardOrientation : 0
  const { cols, rows } = getGridConfig(item.yard, yardOrientation)
  const bayCellSize = 32
  const rowCellSize = 20
  const gridWidth = cols * bayCellSize
  const gridHeight = rows * rowCellSize
  const leftLabel = 36
  const topLabel = 32
  const width = gridWidth + leftLabel + 12
  const height = gridHeight + topLabel + 12
  return { ...item, yardOrientation, width, height }
}

// 删除重复的 loadAvailableYards 定义，保留一个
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

// 素材拖拽处理
function startMaterialDrag(event, material, index) {
  if (event.target.closest('.remove-btn') || event.target.closest('.rotate-btn') || event.target.closest('.resize-handle')) return
  
  const draggedMaterial = { material, index }
  const rect = event.currentTarget.getBoundingClientRect()
  const offset = {
    x: event.clientX - rect.left,
    y: event.clientY - rect.top
  }
  
  function handleMouseMove(e) {
    const canvas = document.querySelector('.canvas')
    const canvasRect = canvas.getBoundingClientRect()
    
    material.x = (e.clientX - canvasRect.left - offset.x) / canvasScale.value
    material.y = (e.clientY - canvasRect.top - offset.y) / canvasScale.value
  }
  
  function handleMouseUp() {
    document.removeEventListener('mousemove', handleMouseMove)
    document.removeEventListener('mouseup', handleMouseUp)
  }
  
  document.addEventListener('mousemove', handleMouseMove)
  document.addEventListener('mouseup', handleMouseUp)
  event.preventDefault()
}

// 素材旋转
function rotateMaterial(index) {
  const material = placedMaterials.value[index]
  if (material) {
    material.rotation = (material.rotation || 0) + 90
    if (material.rotation >= 360) material.rotation = 0
  }
}

// 删除素材
function removeMaterial(index) {
  placedMaterials.value.splice(index, 1)
}

// 素材缩放处理
function startResize(event, index, direction) {
  const material = placedMaterials.value[index]
  if (!material) return
  
  const startX = event.clientX
  const startY = event.clientY
  const startWidth = material.width
  const startHeight = material.height
  
  function handleMouseMove(e) {
    const deltaX = (e.clientX - startX) / canvasScale.value
    const deltaY = (e.clientY - startY) / canvasScale.value
    
    if (direction === 'e') {
      material.width = Math.max(20, startWidth + deltaX)
    } else if (direction === 's') {
      material.height = Math.max(20, startHeight + deltaY)
    } else if (direction === 'se') {
      material.width = Math.max(20, startWidth + deltaX)
      material.height = Math.max(20, startHeight + deltaY)
    }
    
    // 更新SVG图标尺寸 - 统一处理所有素材
     const originalIcon = availableMaterials.value.find(m => m.type === material.type)?.icon || material.icon
     material.scaledIcon = originalIcon.replace(/width="\d+"/, `width="${material.width}"`).replace(/height="\d+"/, `height="${material.height}"`)
  }
  
  function handleMouseUp() {
    document.removeEventListener('mousemove', handleMouseMove)
    document.removeEventListener('mouseup', handleMouseUp)
  }
  
  document.addEventListener('mousemove', handleMouseMove)
  document.addEventListener('mouseup', handleMouseUp)
  event.preventDefault()
}

</script>
<style scoped>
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
  height: calc(100vh - 80px);
}

.left-panel {
   width: 280px;
   background: #1e293b;
   border-right: 1px solid #374151;
   display: flex;
   flex-direction: column;
   height: calc(100vh - 60px);
   overflow: hidden;
   padding: 12px 0;
 }

.panel-card {
   background: rgba(30, 41, 59, 0.8);
   border: 1px solid rgba(255, 255, 255, 0.1);
   border-radius: 8px;
   margin: 0 12px 12px 12px;
   display: flex;
   flex-direction: column;
   overflow: hidden;
   box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
 }

.yard-card {
   flex: 0.55;
 }
 
 .material-card {
   flex: 0.45;
 }

.card-header {
  padding: 12px 16px;
  background: rgba(15, 23, 42, 0.8);
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  flex-shrink: 0;
}

.card-title {
  color: #e2e8f0;
  font-size: 14px;
  font-weight: 600;
  margin: 0;
}

.card-content {
   flex: 1;
   overflow-y: auto;
   padding: 0;
 }
 
 .card-content::-webkit-scrollbar {
   width: 6px;
 }
 
 .card-content::-webkit-scrollbar-track {
   background: rgba(15, 23, 42, 0.3);
   border-radius: 3px;
 }
 
 .card-content::-webkit-scrollbar-thumb {
   background: rgba(148, 163, 184, 0.3);
   border-radius: 3px;
   transition: background 0.2s;
 }
 
 .card-content::-webkit-scrollbar-thumb:hover {
   background: rgba(148, 163, 184, 0.5);
 }

.yard-list {
  padding: 0;
}

.material-list {
   padding: 0;
   overflow-x: hidden;
 }

.yard-item {
  padding: 12px 16px;
  cursor: grab;
  transition: all 0.2s;
  border-bottom: 1px solid rgba(255, 255, 255, 0.05);
  display: flex;
  align-items: center;
  gap: 12px;
}

.yard-item:hover {
  background-color: rgba(59, 130, 246, 0.1);
  border-color: rgba(59, 130, 246, 0.2);
}

.yard-item:active {
  cursor: grabbing;
}

.yard-info {
  flex: 1;
}

.yard-name {
  color: #e2e8f0;
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 2px;
}

.yard-size {
  color: #94a3b8;
  font-size: 11px;
  margin-bottom: 0;
}

.yard-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 1px;
  width: 56px;
  height: 36px;
  background: rgba(52, 152, 219, 0.15);
  border: 1px solid rgba(52, 152, 219, 0.3);
  border-radius: 4px;
  padding: 3px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.grid-cell {
  background: rgba(52, 152, 219, 0.7);
  border-radius: 1px;
  transition: background-color 0.2s;
}

.yard-item:hover .grid-cell {
  background: rgba(52, 152, 219, 0.9);
}

.canvas-area {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  position: relative;
  z-index: 0;
  height: 100%;
}

.canvas-toolbar {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 12px 16px;
  background: rgba(15, 23, 42, 0.8);
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  flex-shrink: 0;
}

.canvas-toolbar label {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #e2e8f0;
  font-size: 14px;
}

.canvas-toolbar select,
.canvas-toolbar input[type="checkbox"] {
  background: rgba(30, 41, 59, 0.8);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 4px;
  color: #e2e8f0;
  padding: 4px 8px;
}

/* 新的顶部工具栏样式 */
.designer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(15, 23, 42, 0.9);
  height: 80px;
}

.header-left h2 {
  margin: 0;
  font-size: 18px;
  color: #e2e8f0;
}

.header-center {
  display: flex;
  align-items: center;
  gap: 20px;
}

.toolbar-item {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #e2e8f0;
  font-size: 14px;
}

.toolbar-item select,
.toolbar-item input[type="checkbox"] {
  background: rgba(30, 41, 59, 0.8);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 4px;
  color: #e2e8f0;
  padding: 4px 8px;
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
  padding: 12px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.header-tools {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

/* 恢复丢失的删除按钮基础样式，替换掉无选择器的孤儿样式块 */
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

.material-item {
   padding: 20px 16px;
   cursor: grab;
   transition: all 0.2s;
   border-bottom: 1px solid rgba(255, 255, 255, 0.05);
   display: flex;
   align-items: center;
   justify-content: space-between;
   min-height: 60px;
 }

.material-item:hover {
  background-color: rgba(34, 197, 94, 0.1);
  border-color: rgba(34, 197, 94, 0.2);
}

.material-item:active {
  cursor: grabbing;
}

.material-icon {
   width: 88px;
   height: 38px;
   flex-shrink: 0;
   display: flex;
   align-items: center;
   justify-content: center;
   margin-right: 4px;
 }
 
 .material-icon svg {
   max-width: 100%;
   max-height: 100%;
   width: auto;
   height: auto;
 }
 
 .material-label {
   color: #e2e8f0;
   font-size: 13px;
   font-weight: 400;
   line-height: 1.2;
   flex: 1;
   text-align: left;
 }

/* 已放置素材样式 */
.placed-material {
  position: absolute;
  border: none;
  background: transparent;
  cursor: move;
  user-select: none;
  display: flex;
  align-items: center;
  justify-content: center;
}

.placed-material:hover {
  border-color: #22d3ee;
  box-shadow: 0 0 0 2px rgba(34, 211, 238, 0.2);
}

.placed-material .material-content {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  pointer-events: none;
}

.placed-material .material-actions {
  position: absolute;
  top: -8px;
  right: -8px;
  display: flex;
  gap: 4px;
  opacity: 0;
  transition: opacity 0.2s;
}

.placed-material:hover .material-actions {
  opacity: 1;
}

/* 缩放手柄 */
.resize-handles {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.resize-handle {
  position: absolute;
  background: #22d3ee;
  border: 1px solid #0891b2;
  pointer-events: auto;
  opacity: 0;
  transition: opacity 0.2s;
}

.placed-material:hover .resize-handle {
  opacity: 1;
}

.resize-e {
  right: -4px;
  top: 50%;
  transform: translateY(-50%);
  width: 8px;
  height: 20px;
  cursor: e-resize;
}

.resize-s {
  bottom: -4px;
  left: 50%;
  transform: translateX(-50%);
  width: 20px;
  height: 8px;
  cursor: s-resize;
}

.resize-se {
  right: -4px;
  bottom: -4px;
  width: 8px;
  height: 8px;
  cursor: se-resize;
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