<template>
  <div class="design-gallery">
    <header class="gallery-header">
      <h2>堆场布局方案库</h2>
      <div class="header-tools">
        <button @click="reload">刷新</button>
        <button @click="$emit('back')">返回</button>
      </div>
    </header>

    <main class="gallery-body">
      <section class="filters">
        <input v-model="keyword" placeholder="搜索方案名称/描述" />
      </section>

      <section class="cards">
        <div v-if="filtered.length === 0" class="empty">暂无方案</div>
        <article v-for="item in filtered" :key="item.id" class="card">
          <h3 class="name">{{ item.designName }}</h3>
          <p class="desc">{{ item.description || '无描述' }}</p>
          <div class="meta">
            <span>创建人：{{ item.createdBy || 'system' }}</span>
            <span>创建时间：{{ fmt(item.createdTime) }}</span>
          </div>
          <div class="card-actions">
            <button @click="viewDetails(item)" class="details-btn">查看详情</button>
          </div>
        </article>
      </section>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'

const emit = defineEmits(['back', 'details'])
const list = ref([])
const keyword = ref('')

function fmt(v){
  if (!v) return '-'
  try { return new Date(v).toLocaleString() } catch { return String(v) }
}

const filtered = computed(()=>{
  const k = keyword.value.trim().toLowerCase()
  if (!k) return list.value
  return list.value.filter(it =>
    (it.designName||'').toLowerCase().includes(k) ||
    (it.description||'').toLowerCase().includes(k)
  )
})

async function reload(){
  const res = await fetch('/api/yard-design/list')
  if (res.ok){
    list.value = await res.json()
  }
}


 function viewDetails(item){
   emit('details', item)
 }

onMounted(reload)
</script>

<style scoped>
.design-gallery { height: 100vh; display: flex; flex-direction: column; background: radial-gradient(1200px 600px at -20% -20%, #1f2937 0%, #0b1220 60%, #070b14 100%); color: #e5e7eb; }
.gallery-header { display: flex; align-items: center; justify-content: space-between; padding: 16px 24px; border-bottom: 1px solid rgba(255,255,255,0.06); background: rgba(15,23,42,0.3); }
.gallery-body { flex: 1; overflow: auto; padding: 16px; }
.filters { display: flex; gap: 12px; margin-bottom: 16px; }
.filters input { padding: 8px 10px; border-radius: 8px; border: 1px solid rgba(255,255,255,0.12); background: rgba(255,255,255,0.06); color: #e5e7eb; }
.cards { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 12px; }
.card { border: 1px solid rgba(255,255,255,0.12); border-radius: 10px; padding: 12px; background: rgba(255,255,255,0.06); cursor: pointer; }
.card:hover { border-color: #22d3ee66; box-shadow: 0 0 0 2px #22d3ee22; }
.name { margin: 0 0 6px 0; font-size: 16px; }
.desc { margin: 0 0 10px 0; font-size: 13px; color: #cbd5e1; }
.meta { display: flex; justify-content: space-between; font-size: 12px; color: #9ca3af; }
.card-actions{ display:flex; gap:8px; margin-top:10px; }
.preview-btn{ border-color:#22d3ee66; }
 .details-btn{ border-color:#a78bfa66; }
</style>