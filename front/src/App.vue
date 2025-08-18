<template>
  <div class="layout" v-if="!showDesigner && !showGallery && !showDetails && !showYardDetail && !showSingleYard && !showContainerDetails">
    <aside class="sidebar">
      <div class="brand">TOS Yard Planner</div>

      <div class="panel">
        <h3>堆场列表</h3>
        <div class="yard-list">
          <div v-for="y in yards" :key="y.yardName" class="yard-item" :class="{active: y.yardName===config.yardName}" @click="switchYard(y.yardName)">
            <span>{{ y.yardName }}</span>
            <small>贝{{ y.cols }} × 排{{ y.rows }} / 层{{ y.tiers }}</small>
          </div>
        </div>
        <div class="form-inline">
          <input v-model="newYardName" placeholder="新堆场名称" />
          <button @click="createYard">新增</button>
        </div>
      </div>

      <div class="panel">
        <h3>配置区</h3>
        <div class="form-item">
          <label>堆场名称</label>
          <input v-model="config.yardName" placeholder="如：A01堆场" />
        </div>
        <div class="form-grid">
          <div class="form-item">
            <label>排数(Row)</label>
            <select v-model.number="config.rows" @change="onConfigChange">
              <option v-for="n in 30" :key="n" :value="n">{{ n }} 排</option>
            </select>
          </div>
          <div class="form-item">
            <label>贝位数(Bay)</label>
            <select v-model.number="config.cols" @change="onConfigChange">
              <option v-for="n in 99" :key="n" :value="n">{{ n }} 贝</option>
            </select>
          </div>
          <div class="form-item">
            <label>层数(Tier)</label>
            <select v-model.number="config.tiers">
              <option v-for="n in 10" :key="n" :value="n">{{ n }} 层</option>
            </select>
          </div>  
        </div>
        
        <div class="form-item">
          <button class="primary" @click="saveLayout">保存到后端</button>
          <button class="ghost" @click="loadLayout">从后端加载</button>
        </div>
      </div>
    </aside>

    <main class="content">
      <header class="toolbar">
        <div class="toolbar-left">
          <div class="title">{{ config.yardName || '未命名堆场' }}</div>
          <div class="meta">贝 {{ config.cols }} × 排 {{ config.rows }} · 层 {{ config.tiers }}</div>
        </div>
      </header>

      <teleport to="body">
        <div class="fixed-tools-page">
          <button @click="showDesigner = true">布局设计器</button>
          <button class="primary" @click="showGallery = true">布局方案库</button>
        </div>
      </teleport>

      <!-- 只保留平面视图 -->
      <section class="canvas-wrapper">
        <div class="scrollable-canvas">
          <div class="grid-container">
            <!-- 横向贝位标识 -->
            <div class="bay-numbers">
              <span v-for="c in Math.ceil(config.cols/2)" :key="c" class="bay-label">
                {{ pad2((c-1)*2 + 1) }}
              </span>
            </div>
            
            <!-- 主网格区域 -->
            <div class="grid-with-rows">
              <!-- 纵向排号标识 -->
              <div class="row-numbers">
                <span v-for="r in config.rows" :key="r" class="row-label">{{ pad2(r) }}</span>
              </div>
              
              <!-- 堆场格子网格 -->
              <div class="grid" :style="gridStyle">
                <div
                  v-for="cell in planCells"
                  :key="cell.key"
                  class="cell cell-plan"
                  :title="`贝${cell.c} 排${cell.r}`"
                >
                  <!-- 空白格子，无内容显示 -->
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>
    </main>
  </div>

  <YardDesigner v-else-if="showDesigner" @back="showDesigner = false" />
  <DesignGallery v-else-if="showGallery" @back="showGallery = false" @details="openDetails" />
  <LayoutDetails v-else-if="showDetails" :design-data="detailsData" @back="closeDetails" @yard-details="openYardDetailView" />
  <YardDetailView v-else-if="showYardDetail" :data="yardDetailData" @back="closeYardDetailView" />
  <SingleYardDetails v-else-if="showSingleYard" :data="singleYardData" @back="closeSingleYard" @containers="openContainerDetails" />
  <ContainerDetails v-else :data="containerDetailsData" @back="closeContainerDetails" />
</template>

<script setup>
import { computed, reactive, ref, watch, onMounted } from 'vue'
import YardDesigner from './components/YardDesigner.vue'
import DesignGallery from './components/DesignGallery.vue'
import LayoutDetails from './components/LayoutDetails.vue'
import SingleYardDetails from './components/SingleYardDetails.vue'
import ContainerDetails from './components/ContainerDetails.vue'
import YardDetailView from './components/YardDetailView.vue'

const yards = ref([])
const newYardName = ref('')
const showDesigner = ref(false)
const showGallery = ref(true)  // 默认进入方案库界面

const showDetails = ref(false)
const detailsData = ref({})
const showSingleYard = ref(false)
const singleYardData = ref({})
const showContainerDetails = ref(false)
const containerDetailsData = ref({})
const showYardDetail = ref(false)
const yardDetailData = ref({})

function pad2(n){ return String(n).padStart(2,'0') }

function openDetails(item){
  try{
    const layout = typeof item.layoutData === 'string' ? JSON.parse(item.layoutData) : (item.layoutData||{})
    detailsData.value = {
      ...layout,
      designName: item.designName || layout.designName || layout.name || '未命名方案',
      description: item.description || layout.description || '',
      createdBy: item.createdBy || layout.createdBy || 'system',
      createdTime: item.createdTime || layout.createdTime || undefined,
    }
    showGallery.value = false
    showDetails.value = true
    showSingleYard.value = false
  }catch(e){ alert('无法解析方案布局数据') }
}

function openSingleYard(payload){
  try{
    singleYardData.value = payload || JSON.parse(localStorage.getItem('single-yard-details')||'{}')
    showSingleYard.value = true
    showDetails.value = false
    showGallery.value = false
    showContainerDetails.value = false
  }catch(e){ alert('无法打开堆场详情') }
}

function openContainerDetails(payload){
  try{
    containerDetailsData.value = payload || JSON.parse(localStorage.getItem('container-details')||'{}')
    showContainerDetails.value = true
    showSingleYard.value = false
    showDetails.value = false
    showGallery.value = false
  }catch(e){ alert('无法打开箱子详情') }
}

function openYardDetailView(payload){
  try{
    yardDetailData.value = payload || JSON.parse(localStorage.getItem('yard-detail-data')||'{}')
    showYardDetail.value = true
    showDetails.value = false
    showGallery.value = false
    showSingleYard.value = false
    showContainerDetails.value = false
  }catch(e){ alert('无法打开堆场详情') }
}

function closeYardDetailView(){
  showYardDetail.value = false
  showDetails.value = true
}

function closeContainerDetails(){
  showContainerDetails.value = false
  showSingleYard.value = true
}

function closeSingleYard(){
  showSingleYard.value = false
  showDetails.value = true
}

function closeDetails(){
  showDetails.value = false
  showGallery.value = true
}

const config = reactive({
  yardName: '',
  rows: 10,
  cols: 8,
  tiers: 3,
  cellSize: 88
})

const gridStyle = computed(() => ({
  gridTemplateColumns: `repeat(${Math.ceil(config.cols/2)}, 60px)`,
  gridTemplateRows: `repeat(${config.rows}, 30px)`,
}))

function onConfigChange(){
  if (config.cols < 1) config.cols = 1
  if (config.cols > 99) config.cols = 99
  if (config.rows < 1) config.rows = 1
  if (config.rows > 30) config.rows = 30
}

const planCells = computed(() => {
  const arr = []
  for (let r = 1; r <= config.rows; r++) {
    for (let c = 1; c <= config.cols; c += 2) {
      const key = `R${r}-C${c}`
      arr.push({ key, r, c, type: 'plan' })
    }
  }
  return arr
})

watch(
  () => ({ ...config }),
  (val) => localStorage.setItem('tos-yard-config-' + config.yardName, JSON.stringify(val)),
  { deep: true }
)

function restoreLocal(yardName){
  const saved = localStorage.getItem('tos-yard-config-' + yardName)
  if (saved) {
    try {
      const v = JSON.parse(saved)
      Object.assign(config, v)
      return true
    } catch {}
  }
  return false
}

async function saveLayout() {
  const payload = { yardName: config.yardName, rows: config.rows, cols: config.cols, tiers: config.tiers, cellSize: config.cellSize }
  await fetch('/api/yard-layout/save', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload) })
    .then(r => r.json()).then(() => { alert('保存成功'); loadList() })
    .catch(e => alert('保存失败: ' + e.message))
}

async function loadLayout() {
  const res = await fetch(`/api/yard-layout/get?name=${encodeURIComponent(config.yardName)}`)
  if (!res.ok) return alert('加载失败')
  const v = await res.json()
  if (!v) return alert('无记录')
  Object.assign(config, v)
}

async function loadList(){
  const res = await fetch('/api/yard-layout/list')
  if (res.ok) {
    yards.value = await res.json()
  }
}

function switchYard(name){
  if (name === config.yardName) return
  const ok = restoreLocal(name)
  if (!ok) {
    fetch(`/api/yard-layout/get?name=${encodeURIComponent(name)}`).then(r=>r.json()).then(v=>{
      if (v){
        Object.assign(config, v)
      } else {
        config.yardName = name
      }
    })
  }
}

function createYard(){
  const name = (newYardName.value||'').trim()
  if (!name) return
  config.yardName = name
  saveLayout()
  newYardName.value=''
}

onMounted(() => { loadList(); restoreLocal(config.yardName); })
</script>

<style scoped>
.layout {
  display: grid;
  grid-template-columns: 360px 1fr;
  height: 100vh;
  background: var(--bg); /* 原为渐变，统一为系统底色，消除左右深浅不一致 */
  color: #e5e7eb;
}

.sidebar { padding: 16px; border-right: 1px solid rgba(255, 255, 255, 0.1); overflow-y: auto; background: var(--bg); }
.brand { font-size: 20px; font-weight: 700; margin-bottom: 24px; text-align: center; color: #22d3ee; }

.panel { margin-bottom: 16px; }
.panel h3 { margin: 12px 0; font-size: 14px; opacity: .9; }
.form-item { display: flex; flex-direction: column; gap: 6px; margin: 10px 0; }
.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.form-inline { display: grid; grid-template-columns: 1fr auto; gap: 8px; }
.yard-list { display: grid; gap: 6px; max-height: 220px; overflow: auto; padding-right: 4px; }
.yard-item { display: flex; align-items: center; justify-content: space-between; padding: 8px 10px; border-radius: 8px; background: rgba(255,255,255,0.05); border: 1px solid rgba(255,255,255,0.06); cursor: pointer; }
.yard-item.active, .yard-item:hover { border-color: #22d3ee99; box-shadow: 0 0 0 2px #22d3ee22 inset; }
button { padding: 8px 12px; border-radius: 10px; border: 1px solid rgba(255,255,255,0.12); color: #e5e7eb; background: linear-gradient(180deg, rgba(255,255,255,0.06), rgba(255,255,255,0.02)); cursor: pointer; }
button.primary { border-color: #22d3ee66; box-shadow: 0 0 0 2px #22d3ee22 inset; }
button.ghost { background: transparent; }
button:hover { border-color: #93c5fd66; }

.content { display: flex; flex-direction: column; background: var(--bg); }
.canvas-wrapper { padding: 16px; height: calc(100vh - 58px); overflow: hidden; background: var(--bg); }
.scrollable-canvas { width: 100%; height: 100%; overflow-x: auto; overflow-y: auto; padding: 8px 8px 8px 0; box-sizing: border-box; background: var(--bg); }
.grid-container {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.bay-numbers {
  display: flex;
  margin-left: 30px;
  margin-bottom: 6px;
}

.bay-label {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 60px;
  height: 20px;
  font-size: 12px;
  font-weight: 600;
  color: #cbd5e1;
}

.grid-with-rows {
  display: flex;
  align-items: flex-start;
}

.row-numbers {
  display: flex;
  flex-direction: column;
  margin-right: 6px;
  padding-top: 0;
}

.row-label {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 30px;
  font-size: 12px;
  font-weight: 600;
  color: #cbd5e1;
}

.grid { 
  display: grid; 
  gap: 4px; 
}

.cell {
  position: relative;
  border-radius: 4px;
  transition: all 0.15s;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.06);
  cursor: default;
  width: 60px;
  height: 30px;
}

/* 删除无用交互状态样式 */
/* .cell.active { }
.cell.blocked { } */

.cell:hover {
  border-color: #93c5fd;
  box-shadow: 0 0 0 1px rgba(147, 197, 253, 0.3);
}

.cell.active {
  background: rgba(56, 189, 248, 0.2);
  border-color: #38bdf8;
  box-shadow: 0 0 0 2px rgba(56, 189, 248, 0.3);
}

.cell.blocked {
  background: rgba(239, 68, 68, 0.2);
  border-color: #ef4444;
  cursor: not-allowed;
}

.cell:hover:not(.blocked) {
  border-color: #93c5fd;
  box-shadow: 0 0 0 1px rgba(147, 197, 253, 0.5);
}

input, select { 
  padding: 8px 10px; 
  border-radius: 8px; 
  border: 1px solid rgba(255,255,255,0.12); 
  background: rgba(17,24,39,0.8); 
  color: #e5e7eb; 
  height: 34px;
}
select { appearance: none; background-image: linear-gradient(180deg, rgba(255,255,255,0.06), rgba(255,255,255,0.02)); }
input:focus, select:focus { 
  outline: none; 
  border-color: #22d3ee99; 
  box-shadow: 0 0 0 2px #22d3ee22; 
}

.cell.cell-plan { 
  display: flex; 
  flex-direction: column; 
  justify-content: center; 
  align-items: center;
  padding: 2px;
  font-size: 10px;
}
.cell-mid { flex: 1; display: flex; align-items: center; justify-content: center; gap: 6px; border-radius: 6px; position: relative; }
.cell-bottom-label { font-size: 11px; opacity: .85; text-align: center; margin-top: 4px; }

/* 统一对齐：标签与格子严格一一对应 */
.bay-numbers{ display:flex; margin-left: 30px; margin-bottom: 4px; }
.bay-label{ width:60px; height:20px; line-height:20px; text-align: center; }
.grid{ display:grid; gap:0; }
.row-numbers{ margin-right: 0; }
.row-label{ width: 30px; height: 30px; line-height:30px; text-align: center; }

/* 顶部工具栏 */
.toolbar{
  position: sticky;
  top: 0;
  z-index: 200;
  height: 58px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px 0 18px;
  background: linear-gradient(180deg, rgba(15,23,42,0.65), rgba(15,23,42,0.4));
  backdrop-filter: blur(4px);
  border-bottom: 1px solid rgba(255,255,255,0.06);
}
.toolbar-left{ display:flex; align-items: baseline; gap: 12px; }
.toolbar .title{ font-size: 18px; font-weight: 700; color: #e5e7eb; }
.toolbar .meta{ font-size: 12px; color: #9ca3af; }
.fixed-tools-page{
  position: fixed;
  top: 12px;
  right: 12px;
  display: flex;
  gap: 8px;
  padding: 6px;
  background: rgba(7, 11, 20, 0.9);
  backdrop-filter: blur(4px);
  border: 1px solid rgba(255,255,255,0.06);
  border-radius: 10px;
  z-index: 2147483647;
}
</style>