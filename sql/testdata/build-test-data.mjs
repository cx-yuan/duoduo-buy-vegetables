/**
 * 多多买菜测试数据生成脚本（仅在本地开发环境使用）
 *
 * 功能：
 *   1. 从 Wikimedia Commons（开放图片站）与 randomuser.me（开放测试头像）下载测试图片到本地上传目录
 *      （默认 D:/jsj/uploadPath，可通过环境变量 DDMC_UPLOAD_ROOT 覆盖），目录与 jsj-admin 静态映射一致：
 *        - /profile/upload/2026/12/28/...  -> upload/2026/12/28/...
 *        - /profile/avatar/consumer/{userId}/avatar.jpg -> avatar/consumer/{userId}/avatar.jpg
 *        - /profile/avatar/seed/leader_xxx.jpg -> avatar/seed/leader_xxx.jpg
 *        - refund-proof/{userId}/{name}.jpg -> refund-proof/{userId}/{name}.jpg（非公开，受控接口读取）
 *   2. 生成完整业务测试数据 SQL：sql/testdata/ddmc_business_test_data.sql
 *      覆盖全部 dd_* 业务表 + 消费者 user/user_sensitive_info + 团长后台账号 sys_user/sys_user_role
 *      + 商城公告 sys_notice，数据之间状态、金额、库存、流水、批次、核销、退款、评价相互一致。
 *
 * 运行：node sql/testdata/build-test-data.mjs
 * 注意：脚本不会连接数据库，只生成本地文件与 SQL 脚本；请按 README 手动导入 SQL。
 */
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const PROJECT_ROOT = path.resolve(__dirname, '../..')
const UPLOAD_ROOT = process.env.DDMC_UPLOAD_ROOT || 'D:/jsj/uploadPath'
const SQL_OUT = path.join(__dirname, 'ddmc_business_test_data.sql')
const SOURCES_OUT = path.join(__dirname, 'image_sources.md')
const IMAGE_DATE_DIR = '2026/12/28'
const UA = 'ddmc-testdata-generator/1.0 (local development test data; contact: dev@example.com)'

// ============================================================
// 一、基础工具
// ============================================================

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

function ensureDir(dir) {
  fs.mkdirSync(dir, { recursive: true })
}

function posixJoin(...parts) {
  return parts.filter(Boolean).join('/').replace(/\/+/g, '/')
}

const imageSources = []

async function fetchWithRetry(url, options = {}, retries = 3) {
  let lastErr
  for (let i = 0; i < retries; i++) {
    try {
      const res = await fetch(url, options)
      if (!res.ok) {
        throw new Error(`HTTP ${res.status} ${url}`)
      }
      return res
    } catch (e) {
      lastErr = e
      await sleep(800 * (i + 1))
    }
  }
  throw lastErr
}

const usedTitles = new Set()

async function searchWikimedia(query, width) {
  const api = 'https://commons.wikimedia.org/w/api.php?action=query&generator=search'
    + '&gsrsearch=' + encodeURIComponent('filetype:bitmap ' + query)
    + '&gsrnamespace=6&gsrlimit=12&prop=imageinfo&iiprop=url|extmetadata&iiurlwidth=' + width
    + '&format=json&origin=*'
  for (let attempt = 0; attempt < 5; attempt++) {
    try {
      const res = await fetchWithRetry(api, { headers: { 'User-Agent': UA } }, 2)
      const json = await res.json()
      if (json && json.error) {
        await sleep(1200 * (attempt + 1))
        continue
      }
      const pages = json && json.query && json.query.pages ? Object.values(json.query.pages) : []
      return pages
        .map((p) => {
          const info = p.imageinfo && p.imageinfo[0] ? p.imageinfo[0] : null
          return {
            title: p.title || '',
            thumbUrl: info && info.thumburl ? info.thumburl : '',
            descriptionUrl: info && info.descriptionurl ? info.descriptionurl : ''
          }
        })
        .filter((x) => x.thumbUrl && x.thumbUrl.includes('thumb.wikimedia.org') && /\.(jpe?g|png)$/i.test(x.title) && !usedTitles.has(x.title))
    } catch (e) {
      await sleep(800 * (attempt + 1))
    }
  }
  return []
}

async function downloadImage(url, relativePathWithoutExt, sourceInfo, allowedExts = ['jpg', 'jpeg', 'png', 'webp']) {
  const res = await fetchWithRetry(url, { headers: { 'User-Agent': UA } })
  const contentType = (res.headers.get('content-type') || '').toLowerCase()
  if (!contentType.startsWith('image/')) {
    throw new Error(`响应不是图片: ${contentType} ${url}`)
  }
  let ext = 'jpg'
  if (contentType.includes('png')) ext = 'png'
  else if (contentType.includes('webp')) ext = 'webp'
  else if (contentType.includes('gif')) ext = 'gif'
  if (!allowedExts.includes(ext)) {
    throw new Error(`不支持的图片类型: ${contentType}`)
  }
  const buf = Buffer.from(await res.arrayBuffer())
  if (buf.length < 3000) {
    throw new Error(`图片文件过小(${buf.length} bytes): ${url}`)
  }
  const relativePath = `${relativePathWithoutExt}.${ext}`
  const dest = path.join(UPLOAD_ROOT, relativePath)
  ensureDir(path.dirname(dest))
  fs.writeFileSync(dest, buf)
  imageSources.push({
    relativePath: relativePath.startsWith('upload/') || relativePath.startsWith('avatar/') ? '/' + posixJoin('profile', relativePath) : '/' + relativePath,
    diskPath: dest,
    source: sourceInfo.descriptionUrl || sourceInfo.url || url,
    title: sourceInfo.title || '',
    bytes: buf.length,
    contentType
  })
  return relativePath
}

function findExistingImage(relativePathBase) {
  for (const ext of ['jpg', 'jpeg', 'png', 'webp']) {
    const rel = `${relativePathBase}.${ext}`
    const dest = path.join(UPLOAD_ROOT, rel)
    try {
      if (fs.existsSync(dest) && fs.statSync(dest).size > 3000) {
        return rel
      }
    } catch (e) { /* ignore */ }
  }
  return null
}

const CURATED_TITLES = {
  'upload/2026/12/28/product/2010_2': ['File:Bowl of soy sauce.jpg'],
  'upload/2026/12/28/product/2011_1': ['File:Chicken flaps wings-UK.jpg'],
  'upload/2026/12/28/product/2011_2': ['File:Fried Chicken Wings (52769476180).jpg'],
  'upload/2026/12/28/product/2012_1': ['File:4 Bananes.jpg'],
  'upload/2026/12/28/product/2012_2': ['File:27 cm banana.JPG'],
  'upload/2026/12/28/product/2013_1': ['File:4-strawberry.jpg'],
  'upload/2026/12/28/product/2013_2': ['File:2019-09-20 aardbeien.jpg'],
  'upload/2026/12/28/product/2014_1': ['File:Aberdeenshire blueberries.jpg'],
  'upload/2026/12/28/product/2014_2': ['File:2021-07-20 19 25 58 A close-up of Hammonton NJ Jersey Fruit Blueberries in Rochelle Park Township, Bergen County, New Jersey.jpg'],
  'upload/2026/12/28/banner/banner1': ["File:Farmer's Market Produce (Unsplash).jpg"],
  'upload/2026/12/28/banner/banner2': ['File:Ameca Local Fruit Market.jpg'],
  'upload/2026/12/28/banner/banner3': ['File:Day at the market.jpg'],
  'upload/2026/12/28/banner/banner4': ['File:At the greengrocers (2901232753).jpg'],
  'refund-proof/800002/proof_damage_001': ['File:A Box of Red Tomatoes at Yuen Long.jpg'],
  'refund-proof/800002/proof_shortage_001': ['File:Empty Coca Cola crate 01.jpg'],
  'refund-proof/800003/proof_quality_001': ['File:2010-365-102 Dude, Where\'s My Yellow? (4516362539).jpg'],
  'refund-proof/800003/proof_damage_002': ['File:A pile of boxes containing KOH coconut.jpg'],
  'refund-proof/800004/proof_damage_001': ['File:Chicken raw egg with broken shell.jpg']
}

const openverseCache = new Map()

async function searchOpenverse(query) {
  if (openverseCache.has(query)) return openverseCache.get(query)
  const api = 'https://api.openverse.org/v1/images/?q=' + encodeURIComponent(query)
    + '&page_size=10&license=cc0,pdm,by,by-sa'
  let json = null
  for (let attempt = 0; attempt < 8; attempt++) {
    try {
      await sleep(6500)
      const res = await fetch(api, { headers: { 'User-Agent': UA, 'Accept': 'application/json' } })
      if (res.status === 429) {
        await sleep(12000)
        continue
      }
      if (!res.ok) {
        await sleep(4000)
        continue
      }
      json = await res.json()
      break
    } catch (e) {
      await sleep(3000)
    }
  }
  const list = (json && Array.isArray(json.results) ? json.results : []).map((item) => ({
    title: item.title || '',
    url: item.url || '',
    thumbUrl: item.thumbnail || '',
    descriptionUrl: item.foreign_landing_url || item.url || '',
    creator: item.creator || '',
    license: item.license ? (item.license + (item.license_version ? ' ' + item.license_version : '')) : '',
    source: item.source || ''
  })).filter((x) => x.url || x.thumbUrl)
  openverseCache.set(query, list)
  return list
}

async function fetchWikimediaImage(queries, width, relativePathBase) {
  const existing = findExistingImage(relativePathBase)
  if (existing) {
    imageSources.push({
      relativePath: existing.startsWith('upload/') || existing.startsWith('avatar/') ? '/' + posixJoin('profile', existing) : '/' + existing,
      diskPath: path.join(UPLOAD_ROOT, existing),
      source: '已存在（沿用上次下载）',
      title: '',
      bytes: fs.statSync(path.join(UPLOAD_ROOT, existing)).size,
      contentType: 'image/*'
    })
    return existing
  }
  const curated = CURATED_TITLES[relativePathBase.replace(/\\/g, '/')]
  if (curated) {
    for (const title of curated) {
      try {
        const url = 'https://commons.wikimedia.org/wiki/Special:FilePath/' + encodeURIComponent(title.replace(/^File:/, '')) + '?width=' + width
        const rel = await downloadImage(url, relativePathBase, {
          descriptionUrl: 'https://commons.wikimedia.org/wiki/' + encodeURIComponent(title.replace(/ /g, '_')),
          title: title + ' (Wikimedia Commons)'
        }, ['jpg', 'jpeg', 'png'])
        await sleep(120)
        return rel
      } catch (e) {
        console.warn(`  指定图片下载失败: ${title} -> ${e.message}`)
      }
    }
  }
  // 优先使用 Openverse（开源开放图片搜索 API，聚合 CC 授权图片），失败时回退 Wikimedia Commons
  for (const query of queries) {
    try {
      const candidates = await searchOpenverse(query)
      for (const candidate of candidates) {
        const key = 'ov:' + (candidate.url || candidate.thumbUrl)
        if (usedTitles.has(key)) continue
        for (const url of [candidate.url, candidate.thumbUrl].filter(Boolean)) {
          try {
            usedTitles.add(key)
            const rel = await downloadImage(url, relativePathBase, {
              ...candidate,
              title: candidate.title + (candidate.creator ? ' / ' + candidate.creator : '') + (candidate.license ? ' (' + candidate.license + ')' : '')
            }, ['jpg', 'jpeg', 'png', 'webp'])
            await sleep(120)
            return rel
          } catch (e) {
            // 尝试候选图下一地址
          }
        }
        usedTitles.delete(key)
      }
    } catch (e) {
      console.warn(`  Openverse 搜索失败(${query}): ${e.message}`)
    }
    await sleep(150)
  }
  // Wikimedia Commons 回退
  for (const query of queries) {
    try {
      const candidates = await searchWikimedia(query, width)
      for (const candidate of candidates.slice(0, 4)) {
        try {
          usedTitles.add(candidate.title)
          const rel = await downloadImage(candidate.thumbUrl, relativePathBase, candidate, ['jpg', 'jpeg', 'png'])
          await sleep(250)
          return rel
        } catch (e) {
          usedTitles.delete(candidate.title)
          console.warn(`  下载失败，尝试下一张: ${candidate.title} -> ${e.message}`)
        }
      }
    } catch (e) {
      console.warn(`  搜索失败(${query}): ${e.message}`)
    }
    await sleep(400)
  }
  throw new Error(`无法获取图片: ${queries.join(' / ')} -> ${relativePathBase}`)
}

async function fetchDirectImage(url, relativePathBase, title) {
  const existing = findExistingImage(relativePathBase)
  if (existing) {
    imageSources.push({
      relativePath: existing.startsWith('avatar/') ? '/' + posixJoin('profile', existing) : '/' + existing,
      diskPath: path.join(UPLOAD_ROOT, existing),
      source: '已存在（沿用上次下载）',
      title: '',
      bytes: fs.statSync(path.join(UPLOAD_ROOT, existing)).size,
      contentType: 'image/*'
    })
    return existing
  }
  const rel = await downloadImage(url, relativePathBase, { url, title }, ['jpg', 'jpeg', 'png'])
  return rel
}

// ============================================================
// 二、图片清单与下载
// ============================================================

const CATEGORY_IMAGES = [
  { key: 'veg', name: 'cat_veg', queries: ['assorted fresh vegetables', 'vegetable basket market'] },
  { key: 'fruit', name: 'cat_fruit', queries: ['assorted fresh fruits', 'fruit basket'] },
  { key: 'meat', name: 'cat_meat', queries: ['raw meat and eggs', 'fresh meat market'] },
  { key: 'seafood', name: 'cat_seafood', queries: ['fresh shrimp seafood', 'fish market fresh seafood'] },
  { key: 'dairy', name: 'cat_dairy', queries: ['milk and dairy products', 'milk bottle glass'] },
  { key: 'grain', name: 'cat_grain', queries: ['rice grains cooking oil', 'rice bowl grains'] }
]

const PRODUCT_IMAGE_QUERIES = {
  2001: ['bok choy', 'pak choi vegetable'],
  2002: ['ripe tomatoes', 'tomatoes fresh'],
  2003: ['red fuji apples', 'apples basket'],
  2004: ['cherries fruit', 'fresh cherries bowl'],
  2005: ['pork belly raw', 'pork meat fresh'],
  2006: ['chicken eggs basket', 'eggs tray'],
  2007: ['raw shrimp prawns', 'fresh shrimp plate'],
  2008: ['milk carton glass', 'milk bottle dairy'],
  2009: ['rice grains bowl', 'uncooked rice'],
  2010: ['soy sauce bottle', 'soy sauce dish'],
  2011: ['raw chicken wings', 'chicken wings plate'],
  2012: ['bananas bunch', 'ripe bananas'],
  2013: ['fresh strawberries', 'strawberries bowl'],
  2014: ['blueberries bowl', 'fresh blueberries']
}

const BANNER_IMAGES = [
  { name: 'banner1', queries: ['fresh vegetable market stall', 'vegetables market'] },
  { name: 'banner2', queries: ['fruit basket apples oranges', 'fruit market stall'] },
  { name: 'banner3', queries: ['grocery vegetables basket', 'fresh produce basket'] },
  { name: 'banner4', queries: ['farm fresh vegetables box', 'vegetable harvest'] }
]

const PROOF_IMAGES = [
  { userId: 800002, name: 'proof_damage_001', queries: ['bruised tomato', 'damaged tomatoes'] },
  { userId: 800002, name: 'proof_shortage_001', queries: ['empty vegetable crate', 'vegetable crate market'] },
  { userId: 800003, name: 'proof_quality_001', queries: ['wilted vegetables', 'yellow vegetable leaves'] },
  { userId: 800003, name: 'proof_damage_002', queries: ['damaged cardboard box', 'crushed box package'] },
  { userId: 800004, name: 'proof_damage_001', queries: ['broken egg shell', 'cracked eggs'] }
]

const AVATARS = [
  { kind: 'consumer', userId: 800001, url: 'https://randomuser.me/api/portraits/men/32.jpg', title: 'randomuser men/32' },
  { kind: 'consumer', userId: 800002, url: 'https://randomuser.me/api/portraits/women/44.jpg', title: 'randomuser women/44' },
  { kind: 'consumer', userId: 800003, url: 'https://randomuser.me/api/portraits/men/75.jpg', title: 'randomuser men/75' },
  { kind: 'consumer', userId: 800004, url: 'https://randomuser.me/api/portraits/women/68.jpg', title: 'randomuser women/68' },
  { kind: 'consumer', userId: 800005, url: 'https://randomuser.me/api/portraits/men/11.jpg', title: 'randomuser men/11' },
  { kind: 'consumer', userId: 800006, url: 'https://randomuser.me/api/portraits/women/26.jpg', title: 'randomuser women/26' },
  { kind: 'leader', name: 'leader_zhang', url: 'https://randomuser.me/api/portraits/men/52.jpg', title: 'randomuser men/52' },
  { kind: 'leader', name: 'leader_wang', url: 'https://randomuser.me/api/portraits/women/35.jpg', title: 'randomuser women/35' },
  { kind: 'leader', name: 'leader_liu', url: 'https://randomuser.me/api/portraits/men/64.jpg', title: 'randomuser men/64' }
]

async function downloadAllImages() {
  console.log('开始下载测试图片到', UPLOAD_ROOT)
  const imageMap = { categories: {}, products: {}, banners: {}, proofs: {}, avatars: {} }

  for (const cat of CATEGORY_IMAGES) {
    const base = posixJoin('upload', IMAGE_DATE_DIR, 'category', cat.name)
    const rel = await fetchWikimediaImage(cat.queries, 640, base)
    imageMap.categories[cat.key] = rel
    console.log('分类图', cat.name, '->', rel)
  }

  for (const spuId of Object.keys(PRODUCT_IMAGE_QUERIES)) {
    const queries = PRODUCT_IMAGE_QUERIES[spuId]
    const list = []
    for (let i = 1; i <= 2; i++) {
      const base = posixJoin('upload', IMAGE_DATE_DIR, 'product', `${spuId}_${i}`)
      const q = i === 1 ? queries : [...queries.slice(1), queries[0] + ' food']
      const rel = await fetchWikimediaImage(q, 640, base)
      list.push(rel)
      console.log('商品图', spuId, i, '->', rel)
    }
    imageMap.products[spuId] = list
  }

  for (const banner of BANNER_IMAGES) {
    const base = posixJoin('upload', IMAGE_DATE_DIR, 'banner', banner.name)
    const rel = await fetchWikimediaImage(banner.queries, 960, base)
    imageMap.banners[banner.name] = rel
    console.log('轮播图', banner.name, '->', rel)
  }

  for (const proof of PROOF_IMAGES) {
    const base = posixJoin('refund-proof', String(proof.userId), proof.name)
    const rel = await fetchWikimediaImage(proof.queries, 640, base)
    imageMap.proofs[`${proof.userId}/${proof.name}`] = rel
    console.log('退款凭证', proof.name, '->', rel)
  }

  for (const avatar of AVATARS) {
    if (avatar.kind === 'consumer') {
      const base = posixJoin('avatar', 'consumer', String(avatar.userId), 'avatar')
      const rel = await fetchDirectImage(avatar.url, base, avatar.title)
      imageMap.avatars[`consumer/${avatar.userId}`] = rel
      console.log('消费者头像', avatar.userId, '->', rel)
    } else {
      const base = posixJoin('avatar', 'seed', avatar.name)
      const rel = await fetchDirectImage(avatar.url, base, avatar.title)
      imageMap.avatars[`leader/${avatar.name}`] = rel
      console.log('团长头像', avatar.name, '->', rel)
    }
  }

  return imageMap
}

// ============================================================
// 三、业务数据定义
// ============================================================

const adminId = 1

const esc = (v) => (v === null || v === undefined ? 'NULL' : "'" + String(v).replace(/\\/g, '\\\\').replace(/'/g, "''") + "'")

const categories = [
  { id: 1001, parentId: 0, code: 'VEG', name: '新鲜蔬菜', iconKey: 'veg', sort: 1 },
  { id: 1011, parentId: 1001, code: 'VEG_LEAF', name: '叶菜类', iconKey: 'product:2001:1', sort: 1 },
  { id: 1012, parentId: 1001, code: 'VEG_ROOT', name: '根茎瓜果', iconKey: 'product:2002:1', sort: 2 },
  { id: 1002, parentId: 0, code: 'FRUIT', name: '时令水果', iconKey: 'fruit', sort: 2 },
  { id: 1021, parentId: 1002, code: 'FRUIT_SEASON', name: '应季鲜果', iconKey: 'product:2003:1', sort: 1 },
  { id: 1022, parentId: 1002, code: 'FRUIT_IMPORT', name: '进口精品', iconKey: 'product:2004:1', sort: 2 },
  { id: 1003, parentId: 0, code: 'MEAT', name: '肉禽蛋品', iconKey: 'meat', sort: 3 },
  { id: 1031, parentId: 1003, code: 'MEAT_PORK', name: '猪牛羊肉', iconKey: 'product:2005:1', sort: 1 },
  { id: 1032, parentId: 1003, code: 'MEAT_EGG', name: '禽蛋类', iconKey: 'product:2006:1', sort: 2 },
  { id: 1004, parentId: 0, code: 'SEAFOOD', name: '水产海鲜', iconKey: 'seafood', sort: 4 },
  { id: 1041, parentId: 1004, code: 'SEAFOOD_FRESH', name: '鲜活水产', iconKey: 'product:2007:1', sort: 1 },
  { id: 1005, parentId: 0, code: 'DAIRY', name: '乳品烘焙', iconKey: 'dairy', sort: 5 },
  { id: 1051, parentId: 1005, code: 'DAIRY_MILK', name: '牛奶酸奶', iconKey: 'product:2008:1', sort: 1 },
  { id: 1006, parentId: 0, code: 'GRAIN', name: '粮油调味', iconKey: 'grain', sort: 6 },
  { id: 1061, parentId: 1006, code: 'GRAIN_RICE', name: '米面粮油', iconKey: 'product:2009:1', sort: 1 },
  { id: 1062, parentId: 1006, code: 'GRAIN_SAUCE', name: '厨房调味', iconKey: 'product:2010:1', sort: 2 }
]

function sku(id, name, unit, price, market, netWeightG, shelfLifeDays, specValueId, extra = {}) {
  return {
    id, name, unit, price, market, netWeightG, shelfLifeDays,
    specValueId,
    barcode: `69000000${id}`,
    status: 1,
    sort: 1,
    stock: null,
    ...extra
  }
}

const products = [
  {
    id: 2001, categoryId: 1011, code: 'SPU2001', name: '有机上海青 300g',
    subtitle: '当日采摘 鲜嫩脆爽 清甜无渣', brand: '绿源农场', origin: '上海崇明',
    storageType: 2, storageDesc: '0-4℃冷藏保存，建议2天内食用',
    publishStatus: 1, isRecommend: 1, sort: 1,
    detailHtml: '<p>精选崇明岛有机基地当日采摘上海青，叶片鲜嫩、茎部脆甜，适合清炒、蒜蓉、煮汤。</p><p>全程冷链配送至社区自提点，请收到后及时冷藏保存。</p>',
    spec: { id: 4001, name: '规格', values: [{ id: 5001, name: '300g/份' }, { id: 5002, name: '500g/份' }] },
    skus: [
      sku(3001, '300g/份', '份', 390, 490, 300, 3, 5001, { sort: 1, stock: { warning: 15, ops: [['init', 40, '库存初始化'], ['inbound', 25, '采购入库'], ['adjust', -5, '月末盘点调整']] } }),
      sku(3002, '500g/份', '份', 590, 790, 500, 3, 5002, { sort: 2, stock: { warning: 10, ops: [['init', 50, '库存初始化']] } })
    ]
  },
  {
    id: 2002, categoryId: 1012, code: 'SPU2002', name: '云南水果番茄 500g',
    subtitle: '自然成熟 沙瓤多汁 酸甜可口', brand: '云岭鲜生', origin: '云南元谋',
    storageType: 1, storageDesc: '阴凉通风处常温保存，避免阳光直射',
    publishStatus: 1, isRecommend: 1, sort: 2,
    detailHtml: '<p>云南元谋露天种植水果番茄，自然成熟后采摘，果肉沙瓤、汁水丰富，可直接生食或炒蛋。</p><p>建议常温存放，尽快食用风味更佳。</p>',
    spec: { id: 4002, name: '规格', values: [{ id: 5003, name: '500g/份' }, { id: 5004, name: '1000g/家庭装' }] },
    skus: [
      sku(3003, '500g/份', '份', 990, 1290, 500, 5, 5003, { sort: 1, stock: { warning: 20, ops: [['init', 60, '库存初始化'], ['inbound', 20, '采购入库']] } }),
      sku(3004, '1000g/家庭装', '份', 1790, 2290, 1000, 5, 5004, { sort: 2, stock: { warning: 10, ops: [['init', 40, '库存初始化']] } })
    ]
  },
  {
    id: 2003, categoryId: 1021, code: 'SPU2003', name: '山东红富士苹果 5斤装',
    subtitle: '脆甜多汁 果香浓郁 产地直发', brand: '烟台果园', origin: '山东烟台',
    storageType: 1, storageDesc: '阴凉处或冰箱冷藏保存',
    publishStatus: 1, isRecommend: 1, sort: 3,
    detailHtml: '<p>山东烟台红富士苹果，果面红润、果肉细腻脆甜，酸甜比例适中，适合全家分享。</p><p>5斤/8斤两种规格可选，独立纸箱包装减少磕碰。</p>',
    spec: { id: 4003, name: '规格', values: [{ id: 5005, name: '5斤/箱' }, { id: 5006, name: '8斤/箱' }] },
    skus: [
      sku(3005, '5斤/箱', '箱', 1990, 2590, 2500, 15, 5005, { sort: 1, stock: { warning: 10, ops: [['init', 15, '库存初始化'], ['adjust', -5, '盘点损耗调整']] } }),
      sku(3006, '8斤/箱', '箱', 2990, 3690, 4000, 15, 5006, { sort: 2, stock: { warning: 10, ops: [['init', 35, '库存初始化']] } })
    ]
  },
  {
    id: 2004, categoryId: 1022, code: 'SPU2004', name: '智利车厘子 2斤装',
    subtitle: '果径饱满 甜脆爆汁 冷链直达', brand: '南美鲜果', origin: '智利',
    storageType: 2, storageDesc: '0-4℃冷藏保存，食用前清洗',
    publishStatus: 1, isRecommend: 1, sort: 4,
    detailHtml: '<p>智利进口车厘子，果肉紧实甜脆，果香浓郁，冷链直达社区自提点。</p><p>到货后请及时冷藏，建议尽快食用。</p>',
    spec: { id: 4004, name: '规格', values: [{ id: 5007, name: '2斤/盒' }, { id: 5008, name: '4斤/礼盒' }] },
    skus: [
      sku(3007, '2斤/盒', '盒', 5990, 6990, 1000, 7, 5007, { sort: 1, stock: { warning: 5, ops: [['init', 5, '库存初始化'], ['adjust', -5, '盘点售罄调整']] } }),
      sku(3008, '4斤/礼盒', '盒', 10990, 12990, 2000, 7, 5008, { sort: 2, stock: { warning: 5, ops: [['init', 30, '库存初始化']] } })
    ]
  },
  {
    id: 2005, categoryId: 1031, code: 'SPU2005', name: '黑猪五花肉 500g',
    subtitle: '肥瘦相间 肉质紧实 冷鲜配送', brand: '山里黑猪', origin: '浙江金华',
    storageType: 2, storageDesc: '0-4℃冷藏保存，建议24小时内烹饪',
    publishStatus: 1, isRecommend: 1, sort: 5,
    detailHtml: '<p>精选黑猪腹部五花肉，肥瘦分层均匀，适合红烧、回锅、烤肉等多种做法。</p><p>冷鲜分割后冷链配送，请收到后及时冷藏。</p>',
    spec: { id: 4005, name: '规格', values: [{ id: 5009, name: '500g/份' }, { id: 5010, name: '1000g/份' }] },
    skus: [
      sku(3009, '500g/份', '份', 2890, 3390, 500, 3, 5009, { sort: 1, stock: { warning: 10, ops: [['init', 45, '库存初始化']] } }),
      sku(3010, '1000g/份', '份', 5590, 6390, 1000, 3, 5010, { sort: 2, stock: { warning: 8, ops: [['init', 28, '库存初始化']] } })
    ]
  },
  {
    id: 2006, categoryId: 1032, code: 'SPU2006', name: '农家散养土鸡蛋 30枚',
    subtitle: '蛋黄饱满 无腥味 农场直供', brand: '田园牧歌', origin: '江苏南通',
    storageType: 1, storageDesc: '阴凉处保存，冷藏更佳',
    publishStatus: 1, isRecommend: 1, sort: 6,
    detailHtml: '<p>农家散养土鸡蛋，蛋壳结实、蛋黄橙黄饱满，适合水煮、蒸蛋、炒菜。</p><p>30枚/盒与60枚/箱两种规格，采用防震蛋托包装。</p>',
    spec: { id: 4006, name: '规格', values: [{ id: 5011, name: '30枚/盒' }, { id: 5012, name: '60枚/箱' }] },
    skus: [
      sku(3011, '30枚/盒', '盒', 2590, 2990, 1500, 30, 5011, { sort: 1, stock: { warning: 10, ops: [['init', 40, '库存初始化']] } }),
      sku(3012, '60枚/箱', '箱', 4890, 5590, 3000, 30, 5012, { sort: 2, stock: null })
    ]
  },
  {
    id: 2007, categoryId: 1041, code: 'SPU2007', name: '鲜活基围虾 500g',
    subtitle: '鲜活直供 肉质弹嫩 清甜鲜美', brand: '海港鲜生', origin: '广东湛江',
    storageType: 2, storageDesc: '0-4℃冷藏保存，建议当天烹饪',
    publishStatus: 1, isRecommend: 1, sort: 7,
    detailHtml: '<p>湛江海域鲜活基围虾，肉质紧实弹嫩，适合白灼、蒜蓉、油焖。</p><p>按份独立包装，冷链配送保持鲜度。</p>',
    spec: null,
    skus: [
      sku(3013, '500g/份', '份', 4590, 5290, 500, 2, null, { sort: 1, stock: { warning: 5, ops: [['init', 22, '库存初始化']] } })
    ]
  },
  {
    id: 2008, categoryId: 1051, code: 'SPU2008', name: '伊利纯牛奶 250ml×12',
    subtitle: '浓醇奶香 优质蛋白 家庭常备', brand: '伊利', origin: '内蒙古呼和浩特',
    storageType: 1, storageDesc: '常温避光保存，开封后请冷藏',
    publishStatus: 1, isRecommend: 1, sort: 8,
    detailHtml: '<p>伊利纯牛奶 250ml 利乐包，奶香浓郁，口感顺滑，适合早餐与日常饮用。</p><p>12盒/箱与24盒/箱规格可选，整箱配送。</p>',
    spec: { id: 4007, name: '规格', values: [{ id: 5013, name: '12盒/箱' }, { id: 5014, name: '24盒/箱' }] },
    skus: [
      sku(3014, '12盒/箱', '箱', 3990, 4790, 3000, 180, 5013, { sort: 1, stock: { warning: 10, ops: [['init', 55, '库存初始化']] } }),
      sku(3015, '24盒/箱', '箱', 7590, 8990, 6000, 180, 5014, { sort: 2, stock: { warning: 6, ops: [['init', 18, '库存初始化']] } })
    ]
  },
  {
    id: 2009, categoryId: 1061, code: 'SPU2009', name: '五常稻花香大米 5kg',
    subtitle: '颗粒饱满 米香浓郁 当季新米', brand: '十月稻田', origin: '黑龙江五常',
    storageType: 1, storageDesc: '阴凉干燥处密封保存',
    publishStatus: 1, isRecommend: 1, sort: 9,
    detailHtml: '<p>黑龙江五常稻花香大米，米粒细长饱满，蒸煮后米香四溢、口感软糯。</p><p>5kg/袋与10kg/袋两种规格，真空包装锁鲜。</p>',
    spec: { id: 4008, name: '规格', values: [{ id: 5015, name: '5kg/袋' }, { id: 5016, name: '10kg/袋' }] },
    skus: [
      sku(3016, '5kg/袋', '袋', 4990, 5990, 5000, 365, 5015, { sort: 1, stock: { warning: 8, ops: [['init', 32, '库存初始化']] } }),
      sku(3017, '10kg/袋', '袋', 9590, 10990, 10000, 365, 5016, { sort: 2, stock: { warning: 5, ops: [['init', 16, '库存初始化']] } })
    ]
  },
  {
    id: 2010, categoryId: 1062, code: 'SPU2010', name: '海天特级生抽 500ml',
    subtitle: '豉香浓郁 鲜味十足 厨房必备', brand: '海天', origin: '广东佛山',
    storageType: 1, storageDesc: '常温避光保存，开封后请拧紧瓶盖',
    publishStatus: 1, isRecommend: 0, sort: 10,
    detailHtml: '<p>海天特级生抽，精选大豆酿造，豉香浓郁，适合凉拌、蘸食、炒菜提鲜。</p><p>500ml 单瓶与双瓶组合可选。</p>',
    spec: { id: 4009, name: '规格', values: [{ id: 5017, name: '500ml/瓶' }, { id: 5018, name: '500ml×2组合' }] },
    skus: [
      sku(3018, '500ml/瓶', '瓶', 1290, 1590, 600, 540, 5017, { sort: 1, stock: { warning: 20, ops: [['init', 85, '库存初始化']] } }),
      sku(3019, '500ml×2组合', '组', 2390, 2890, 1200, 540, 5018, { sort: 2, stock: { warning: 10, ops: [['init', 45, '库存初始化']] } })
    ]
  },
  {
    id: 2011, categoryId: 1032, code: 'SPU2011', name: '冷冻鸡翅中 500g',
    subtitle: '急冻锁鲜 肉质细嫩 烧烤炖煮皆宜', brand: '凤祥食品', origin: '山东潍坊',
    storageType: 3, storageDesc: '-18℃冷冻保存',
    publishStatus: 1, isRecommend: 0, sort: 11,
    detailHtml: '<p>精选鸡翅中，单冻锁鲜，肉质细嫩多汁，适合可乐鸡翅、烤翅、红烧。</p><p>收到后请立即冷冻保存。</p>',
    spec: null,
    skus: [
      sku(3020, '500g/袋', '袋', 3290, 3890, 500, 180, null, { sort: 1, stock: { warning: 10, ops: [['init', 45, '库存初始化']] } })
    ]
  },
  {
    id: 2012, categoryId: 1021, code: 'SPU2012', name: '精选香蕉 1kg',
    subtitle: '自然熟成 软糯香甜 润肠佳品', brand: '琼岛果园', origin: '海南三亚',
    storageType: 1, storageDesc: '常温阴凉处存放，避免挤压',
    publishStatus: 1, isRecommend: 0, sort: 12,
    detailHtml: '<p>海南三亚香蕉，果肉软糯香甜，富含膳食纤维，适合全家日常食用。</p><p>当前批次库存尚未初始化，可在后台库存管理中初始化后售卖。</p>',
    spec: null,
    skus: [
      sku(3021, '1kg/份', '份', 890, 1090, 1000, 5, null, { sort: 1, stock: null })
    ]
  },
  {
    id: 2013, categoryId: 1022, code: 'SPU2013', name: '预售有机草莓 250g',
    subtitle: '奶香浓郁 现摘现发 预售商品', brand: '丹东红颜', origin: '辽宁丹东',
    storageType: 2, storageDesc: '0-4℃冷藏保存，建议当天食用',
    publishStatus: 0, isRecommend: 0, sort: 13,
    detailHtml: '<p>丹东红颜有机草莓预售商品，奶香浓郁、果肉细腻，草稿状态暂不对消费者展示。</p>',
    spec: { id: 4010, name: '规格', values: [{ id: 5019, name: '250g/盒' }] },
    skus: [
      sku(3022, '250g/盒', '盒', 1290, 1590, 250, 3, 5019, { sort: 1, stock: null })
    ]
  },
  {
    id: 2014, categoryId: 1022, code: 'SPU2014', name: '下架进口蓝莓 125g',
    subtitle: '果粉完整 酸甜多汁 已下架测试', brand: '秘鲁鲜果', origin: '秘鲁',
    storageType: 2, storageDesc: '0-4℃冷藏保存',
    publishStatus: 2, isRecommend: 0, sort: 14,
    detailHtml: '<p>秘鲁进口蓝莓，果粒饱满、酸甜适口，当前为已下架状态，用于测试下架商品不展示。</p>',
    spec: { id: 4011, name: '规格', values: [{ id: 5020, name: '125g/盒' }] },
    skus: [
      sku(3023, '125g/盒', '盒', 1590, 1990, 125, 7, 5020, { sort: 1, stock: { warning: 5, ops: [['init', 30, '库存初始化']] } })
    ]
  }
]

const skuById = new Map()
const productBySku = new Map()
for (const p of products) {
  for (const s of p.skus) {
    skuById.set(s.id, s)
    productBySku.set(s.id, p)
  }
}

const consumers = [
  { id: 800001, nickname: '张小明', phone: '13800001001', bio: '喜欢新鲜蔬菜，注重健康饮食', status: 1 },
  { id: 800002, nickname: '李小红', phone: '13800001002', bio: '爱做饭的宝妈，常回购水果和肉蛋', status: 1 },
  { id: 800003, nickname: '王大力', phone: '13800001003', bio: '社区团购老用户，周末喜欢囤粮油', status: 1 },
  { id: 800004, nickname: '赵小美', phone: '13800001004', bio: '热爱烘焙和轻食，关注乳品水果', status: 1 },
  { id: 800005, nickname: '陈小刚', phone: '13800001005', bio: '账号已停用（测试禁用拦截）', status: 0 },
  { id: 800006, nickname: '刘小燕', phone: '13800001006', bio: '新注册用户，暂无历史订单', status: 1 }
]

const pickupPoints = [
  { id: 9101, leaderId: 9001, code: 'PP001', name: '阳光花园东门自提点', province: '上海市', city: '上海市', district: '浦东新区', address: '张江路88号阳光花园东门便民店', contactName: '张建国', contactPhone: '13900002001', businessHours: '07:00-21:00', status: 1 },
  { id: 9102, leaderId: 9001, code: 'PP002', name: '绿城社区生活馆自提点', province: '上海市', city: '上海市', district: '浦东新区', address: '碧波路456号绿城生活馆一楼', contactName: '张建国', contactPhone: '13900002001', businessHours: '07:30-20:30', status: 1 },
  { id: 9103, leaderId: 9002, code: 'PP003', name: '幸福里社区驿站自提点', province: '上海市', city: '上海市', district: '徐汇区', address: '漕溪北路100弄幸福里驿站', contactName: '王秀英', contactPhone: '13900002002', businessHours: '08:00-21:00', status: 1 },
  { id: 9104, leaderId: 9003, code: 'PP004', name: '静安便民自提点（停用测试）', province: '上海市', city: '上海市', district: '静安区', address: '南京西路888号便民服务点', contactName: '刘志强', contactPhone: '13900002003', businessHours: '09:00-18:00', status: 0 }
]

function dt(daysAgo, time) {
  const [h, m, s] = time.split(':').map(Number)
  return { daysAgo, time, sortKey: -daysAgo * 86400 + h * 3600 + m * 60 + s }
}

function sqlDt(value) {
  if (!value) return 'NULL'
  const base = value.daysAgo === 0 ? 'CURDATE()' : `DATE_SUB(CURDATE(), INTERVAL ${value.daysAgo} DAY)`
  return `TIMESTAMP(${base}, '${value.time}')`
}

function sqlDateOffset(offset) {
  if (offset === 0) return 'CURDATE()'
  if (offset > 0) return `DATE_ADD(CURDATE(), INTERVAL ${offset} DAY)`
  return `DATE_SUB(CURDATE(), INTERVAL ${Math.abs(offset)} DAY)`
}

const orders = [
  { id: 9501, userId: 800001, pointId: 9101, pickupOffset: 1, status: 0, payStatus: 0, create: dt(0, '11:30:00'), payTime: null, items: [[3001, 2], [3014, 1]], remark: '请挑选新鲜蔬菜' },
  { id: 9502, userId: 800001, pointId: 9101, pickupOffset: 1, status: 1, payStatus: 1, create: dt(1, '08:50:00'), payTime: dt(1, '09:05:00'), items: [[3003, 1], [3009, 1]], remark: '' },
  { id: 9503, userId: 800002, pointId: 9101, pickupOffset: 1, status: 2, payStatus: 1, create: dt(1, '09:50:00'), payTime: dt(1, '10:00:00'), deliveryTime: dt(0, '06:00:00'), items: [[3005, 2], [3013, 1]], remark: '请放自提点冰柜' },
  { id: 9504, userId: 800002, pointId: 9101, pickupOffset: 0, status: 3, payStatus: 1, create: dt(2, '19:00:00'), payTime: dt(2, '19:05:00'), deliveryTime: dt(0, '05:30:00'), receiveTime: dt(0, '07:30:00'), pickupCode: 'AB2C3D4E', items: [[3006, 1], [3014, 2]], remark: '' },
  { id: 9505, userId: 800003, pointId: 9103, pickupOffset: 0, status: 3, payStatus: 1, create: dt(2, '20:00:00'), payTime: dt(2, '20:05:00'), deliveryTime: dt(0, '06:00:00'), receiveTime: dt(0, '08:00:00'), pickupCode: 'EF5G6H7J', items: [[3002, 1], [3011, 1]], remark: '有退款申请待处理，暂不可核销' },
  { id: 9506, userId: 800004, pointId: 9103, pickupOffset: 0, status: 3, payStatus: 1, create: dt(1, '18:00:00'), payTime: dt(1, '18:05:00'), deliveryTime: dt(0, '06:00:00'), receiveTime: dt(0, '08:00:00'), pickupCode: 'KM8N9P2Q', items: [[3004, 1], [3016, 1]], remark: '' },
  { id: 9507, userId: 800001, pointId: 9101, pickupOffset: 0, status: 4, payStatus: 1, create: dt(2, '08:00:00'), payTime: dt(2, '08:05:00'), deliveryTime: dt(0, '05:30:00'), receiveTime: dt(0, '07:30:00'), finishTime: dt(0, '09:10:00'), pickupCode: 'RS3T4U5V', items: [[3001, 3], [3008, 1]], remark: '' },
  { id: 9508, userId: 800002, pointId: 9101, pickupOffset: -1, status: 4, payStatus: 1, create: dt(3, '10:00:00'), payTime: dt(3, '10:05:00'), deliveryTime: dt(1, '05:30:00'), receiveTime: dt(1, '07:30:00'), finishTime: dt(1, '17:30:00'), pickupCode: 'WX6Y7Z8A', items: [[3009, 2], [3018, 1]], remark: '' },
  { id: 9509, userId: 800003, pointId: 9103, pickupOffset: -1, status: 4, payStatus: 1, create: dt(3, '11:00:00'), payTime: dt(3, '11:05:00'), deliveryTime: dt(1, '05:40:00'), receiveTime: dt(1, '07:40:00'), finishTime: dt(1, '18:00:00'), pickupCode: 'BC2D3E4F', items: [[3010, 1], [3017, 1]], remark: '' },
  { id: 9510, userId: 800004, pointId: 9103, pickupOffset: -1, status: 4, payStatus: 1, create: dt(2, '12:00:00'), payTime: dt(2, '12:05:00'), deliveryTime: dt(1, '05:40:00'), receiveTime: dt(1, '07:40:00'), finishTime: dt(1, '18:20:00'), pickupCode: 'GH5J6K7M', items: [[3015, 1], [3019, 1]], remark: '已核销未评价，可测试提交评价' },
  { id: 9511, userId: 800001, pointId: 9101, pickupOffset: -2, status: 5, payStatus: 0, create: dt(3, '15:00:00'), cancelTime: dt(3, '15:10:00'), cancelReason: '用户主动取消', items: [[3002, 2], [3013, 1]], remark: '' },
  { id: 9512, userId: 800002, pointId: 9101, pickupOffset: -3, status: 6, payStatus: 2, create: dt(4, '09:00:00'), payTime: dt(4, '09:05:00'), items: [[3003, 2], [3011, 1]], remark: '', refundReturn: true, refundReturnTime: dt(0, '11:00:00'), refundReturnNo: 'RF202612280001' },
  { id: 9513, userId: 800003, pointId: 9103, pickupOffset: -1, status: 6, payStatus: 2, create: dt(3, '09:00:00'), payTime: dt(3, '09:05:00'), deliveryTime: dt(1, '05:40:00'), receiveTime: dt(1, '07:40:00'), pickupCode: 'NP2Q3R4S', items: [[3004, 1], [3014, 1]], remark: '已收货后全额退款，不返还库存' },
  { id: 9514, userId: 800004, pointId: 9103, pickupOffset: 1, status: 1, payStatus: 1, create: dt(0, '10:25:00'), payTime: dt(0, '10:30:00'), items: [[3003, 1], [3019, 1]], remark: '存在待审核退款，不可加入配送批次' },
  { id: 9515, userId: 800002, pointId: 9103, pickupOffset: -1, status: 3, payStatus: 1, create: dt(2, '14:00:00'), payTime: dt(2, '14:05:00'), deliveryTime: dt(1, '05:50:00'), receiveTime: dt(1, '08:00:00'), pickupCode: 'TU4V5W6X', items: [[3006, 1], [3018, 2]], remark: '退款审核通过待执行' },
  { id: 9516, userId: 800003, pointId: 9101, pickupOffset: -1, status: 3, payStatus: 1, create: dt(2, '15:00:00'), payTime: dt(2, '15:05:00'), deliveryTime: dt(1, '05:30:00'), receiveTime: dt(1, '07:30:00'), pickupCode: 'YZ7A8B9C', items: [[3010, 1]], remark: '退款已拒绝，可正常核销' },
  { id: 9517, userId: 800006, pointId: 9102, pickupOffset: 1, status: 1, payStatus: 1, create: dt(0, '08:30:00'), payTime: dt(0, '08:35:00'), items: [[3001, 1], [3014, 1]], remark: '未分配批次，可在后台创建配送批次' },
  { id: 9518, userId: 800006, pointId: 9102, pickupOffset: 1, status: 1, payStatus: 1, create: dt(0, '08:55:00'), payTime: dt(0, '09:00:00'), items: [[3003, 1], [3011, 1]], remark: '已加入待配送批次 PB202612280007' }
]

const orderById = new Map(orders.map((o) => [o.id, o]))
const pointById = new Map(pickupPoints.map((p) => [p.id, p]))

// 生成订单明细（固定 ID 9601 起）
let nextOrderItemId = 9601
const orderItems = []
for (const order of orders) {
  for (const [skuId, qty] of order.items) {
    const sku = skuById.get(skuId)
    const product = productBySku.get(skuId)
    if (!sku || !product) throw new Error(`SKU 未定义: ${skuId}`)
    orderItems.push({
      id: nextOrderItemId++,
      orderId: order.id,
      spuId: product.id,
      skuId,
      spuName: product.name,
      skuName: sku.name,
      specText: sku.specValueId ? sku.name : '默认',
      unitName: sku.unit,
      imageUrl: imageMapPlaceholder(product.id, 1),
      unitPriceCent: sku.price,
      quantity: qty,
      amountCent: sku.price * qty,
      createTime: order.create
    })
  }
}

// 图片下载完成后回填真实路径
function imageMapPlaceholder(spuId, index) {
  return `__IMG_PRODUCT_${spuId}_${index}__`
}

const batches = [
  { id: 9701, no: 'PB202612280001', pointId: 9101, pickupOffset: 1, status: 1, create: dt(1, '20:00:00'), dispatch: dt(0, '06:00:00'), receive: null, receiveLeaderId: null, remark: '阳光花园东里社区早班配送', orders: [9503] },
  { id: 9702, no: 'PB202612280002', pointId: 9101, pickupOffset: 0, status: 2, create: dt(1, '21:00:00'), dispatch: dt(0, '05:30:00'), receive: dt(0, '07:30:00'), receiveLeaderId: 9001, remark: '今日早班批次', orders: [9504, 9507] },
  { id: 9703, no: 'PB202612280003', pointId: 9103, pickupOffset: 0, status: 2, create: dt(0, '05:00:00'), dispatch: dt(0, '06:00:00'), receive: dt(0, '08:00:00'), receiveLeaderId: 9002, remark: '幸福里社区今日批次', orders: [9505, 9506] },
  { id: 9704, no: 'PB202612280004', pointId: 9101, pickupOffset: -1, status: 2, create: dt(2, '21:00:00'), dispatch: dt(1, '05:30:00'), receive: dt(1, '07:30:00'), receiveLeaderId: 9001, remark: '昨日批次', orders: [9508, 9516] },
  { id: 9705, no: 'PB202612280005', pointId: 9103, pickupOffset: -1, status: 2, create: dt(2, '21:10:00'), dispatch: dt(1, '05:40:00'), receive: dt(1, '07:40:00'), receiveLeaderId: 9002, remark: '昨日批次（含已完成/已退款订单）', orders: [9509, 9510, 9513] },
  { id: 9706, no: 'PB202612280006', pointId: 9103, pickupOffset: -1, status: 2, create: dt(2, '21:20:00'), dispatch: dt(1, '05:50:00'), receive: dt(1, '08:00:00'), receiveLeaderId: 9002, remark: '昨日批次（含待执行退款订单）', orders: [9515] },
  { id: 9707, no: 'PB202612280007', pointId: 9102, pickupOffset: 1, status: 0, create: dt(0, '09:30:00'), dispatch: null, receive: null, receiveLeaderId: null, remark: '待发货批次，可在后台确认发货', orders: [9518] }
]

const batchOrders = []
let nextBatchOrderId = 9801
for (const batch of batches) {
  for (const orderId of batch.orders) {
    batchOrders.push({ id: nextBatchOrderId++, batchId: batch.id, orderId, createTime: batch.create })
  }
}

const feedbacks = [
  { id: 9901, batchId: 9701, pointId: 9101, leaderId: 9001, skuId: 3005, type: 1, qty: 1, content: '配送箱内少一袋苹果，已拍照留存，请平台核实补发', time: dt(0, '06:30:00') },
  { id: 9902, batchId: 9701, pointId: 9101, leaderId: 9001, skuId: 3013, type: 2, qty: 1, content: '基围虾包装袋破损漏水，建议折价处理', time: dt(0, '06:35:00') },
  { id: 9903, batchId: 9702, pointId: 9101, leaderId: 9001, skuId: 3014, type: 3, qty: null, content: '到货时间比预计晚30分钟，已与消费者沟通', time: dt(0, '07:50:00') }
]

const verifyLogs = [
  { id: 9911, orderId: 9507, pointId: 9101, leaderId: 9001, pickupCode: 'RS3T4U5V', time: dt(0, '09:10:00') },
  { id: 9912, orderId: 9508, pointId: 9101, leaderId: 9001, pickupCode: 'WX6Y7Z8A', time: dt(1, '17:30:00') },
  { id: 9913, orderId: 9509, pointId: 9103, leaderId: 9002, pickupCode: 'BC2D3E4F', time: dt(1, '18:00:00') },
  { id: 9914, orderId: 9510, pointId: 9103, leaderId: 9002, pickupCode: 'GH5J6K7M', time: dt(1, '18:20:00') }
]

const refunds = [
  { id: 9921, no: 'RF202612280001', orderId: 9512, status: 3, reason: '商品破损', description: '收到番茄有挤压破损，申请整单退款', images: ['800002/proof_damage_001'], create: dt(3, '10:00:00'), auditTime: dt(1, '14:00:00'), auditRemark: '审核通过，同意退款', refundTime: dt(0, '11:00:00') },
  { id: 9922, no: 'RF202612280002', orderId: 9505, status: 0, reason: '商品质量问题', description: '上海青部分发黄，影响食用', images: ['800003/proof_quality_001'], create: dt(0, '08:30:00'), auditTime: null, auditRemark: null, refundTime: null },
  { id: 9923, no: 'RF202612280003', orderId: 9515, status: 1, reason: '商品缺货', description: '土鸡蛋缺货未送达，申请退款', images: ['800002/proof_shortage_001'], create: dt(1, '09:00:00'), auditTime: dt(1, '10:00:00'), auditRemark: '审核通过，待执行模拟退款', refundTime: null },
  { id: 9924, no: 'RF202612280004', orderId: 9516, status: 2, reason: '不再需要', description: '临时不需要了', images: [], create: dt(1, '09:30:00'), auditTime: dt(1, '11:00:00'), auditRemark: '商品已到货且无质量问题，不符合退款条件', refundTime: null },
  { id: 9925, no: 'RF202612280005', orderId: 9513, status: 3, reason: '商品破损', description: '牛奶箱体破损渗漏', images: ['800003/proof_damage_002'], create: dt(2, '09:00:00'), auditTime: dt(2, '10:00:00'), auditRemark: '审核通过，同意退款', refundTime: dt(1, '12:00:00') },
  { id: 9926, no: 'RF202612280006', orderId: 9514, status: 0, reason: '商品破损', description: '牛奶箱体破损', images: ['800004/proof_damage_001'], create: dt(0, '11:00:00'), auditTime: null, auditRemark: null, refundTime: null }
]

const reviews = [
  { id: 9931, orderId: 9507, skuId: 3008, userId: 800001, score: 5, status: 1, content: '车厘子很新鲜，个头大，甜脆爆汁，孩子很喜欢，下次还会回购！', create: dt(0, '09:30:00') },
  { id: 9932, orderId: 9508, skuId: 3009, userId: 800002, score: 4, status: 1, content: '五花肉肥瘦相间，做红烧肉很香，包装也很干净。', create: dt(1, '18:10:00') },
  { id: 9933, orderId: 9509, skuId: 3010, userId: 800003, score: 2, status: 0, content: '这次肥肉偏多，体验一般（后台已隐藏，仅我的评价可见）。', create: dt(1, '19:00:00') },
  { id: 9934, orderId: 9509, skuId: 3017, userId: 800003, score: 5, status: 1, content: '大米颗粒饱满，煮饭很香，性价比高。', create: dt(1, '19:05:00') }
]

const leaderApplications = [
  { id: 9201, userId: 800001, name: '张小明', phone: '13800001001', pointName: '阳光花园东门自提点（新申请）', province: '上海市', city: '上海市', district: '浦东新区', address: '张江路88号阳光花园东门', remark: '小区住户，有闲置门面可作自提点，每天可营业12小时', status: 0, auditTime: null, auditRemark: null, leaderId: null, pointId: null, create: dt(0, '09:00:00') },
  { id: 9202, userId: 800004, name: '赵小美', phone: '13800001004', pointName: '幸福里社区自提点', province: '上海市', city: '上海市', district: '徐汇区', address: '漕溪北路100弄幸福里驿站', remark: '已有便利店经营经验，可提供冷藏存放', status: 1, auditTime: dt(3, '10:00:00'), auditRemark: '资料齐全，审核通过', leaderId: 9002, pointId: 9103, create: dt(4, '09:00:00') },
  { id: 9203, userId: 800003, name: '王大力', phone: '13800001003', pointName: '静安便民自提点', province: '上海市', city: '上海市', district: '静安区', address: '南京西路附近', remark: '社区门口有摊位，可代为收发', status: 2, auditTime: dt(3, '11:00:00'), auditRemark: '自提点地址信息不完整，请补充门牌号后重新申请', leaderId: null, pointId: null, create: dt(4, '10:00:00') }
]

const userPickupPoints = [
  { id: 9301, userId: 800001, pointId: 9101 },
  { id: 9302, userId: 800002, pointId: 9101 },
  { id: 9303, userId: 800003, pointId: 9103 },
  { id: 9304, userId: 800004, pointId: 9103 },
  { id: 9305, userId: 800006, pointId: 9102 }
]

const cartItems = [
  { id: 9401, userId: 800001, skuId: 3001, qty: 2, checked: 1 },
  { id: 9402, userId: 800001, skuId: 3014, qty: 1, checked: 1 },
  { id: 9403, userId: 800002, skuId: 3009, qty: 1, checked: 1 },
  { id: 9404, userId: 800002, skuId: 3008, qty: 1, checked: 1 },
  { id: 9405, userId: 800003, skuId: 3017, qty: 1, checked: 1 },
  { id: 9406, userId: 800006, skuId: 3003, qty: 2, checked: 1 },
  { id: 9407, userId: 800006, skuId: 3012, qty: 1, checked: 1 }
]

const favorites = [
  { id: 9951, userId: 800001, spuId: 2001 },
  { id: 9952, userId: 800001, spuId: 2004 },
  { id: 9953, userId: 800002, spuId: 2005 },
  { id: 9954, userId: 800003, spuId: 2009 },
  { id: 9955, userId: 800004, spuId: 2001 },
  { id: 9956, userId: 800006, spuId: 2008 }
]

const banners = [
  { id: 9941, title: '新鲜蔬菜 产地直采', imageKey: 'banner1', jumpType: 2, targetId: 1001, sort: 1, status: 1 },
  { id: 9942, title: '当季水果 甜脆多汁', imageKey: 'banner2', jumpType: 2, targetId: 1002, sort: 2, status: 1 },
  { id: 9943, title: '限时特惠 有机上海青', imageKey: 'banner3', jumpType: 1, targetId: 2001, sort: 3, status: 1 },
  { id: 9944, title: '停用轮播图（测试）', imageKey: 'banner4', jumpType: 0, targetId: null, sort: 4, status: 0 }
]

// ============================================================
// 四、图片占位替换与 SQL 生成
// ============================================================

// 因为业务定义在下载之前生成订单明细时用了占位符，这里提供回填函数
let currentImageMap = null

function resolveImagePlaceholder(str) {
  if (!str || !currentImageMap) return str
  const m = /^__IMG_PRODUCT_(\d+)_(\d+)__$/.exec(str)
  if (!m) return str
  const spuId = m[1]
  const idx = Number(m[2]) - 1
  return '/' + posixJoin('profile', currentImageMap.products[spuId][idx])
}

// 注意：orderItems 在下载前已创建，图片路径在下方生成 SQL 时再解析

// ============================================================
// 五、主流程
// ============================================================

async function main() {
  const imageMap = await downloadAllImages()
  currentImageMap = imageMap

  // 回填订单明细图片路径
  for (const item of orderItems) {
    item.imageUrl = resolveImagePlaceholder(item.imageUrl)
  }

  const sql = []
  const push = (line = '') => sql.push(line)

  push('-- ============================================================')
  push('-- 多多买菜 —— 全业务表测试数据（仅供本地开发/演示环境使用）')
  push('-- 生成时间：2026-12-28')
  push('-- 目标库：ddmc（需已按顺序执行 admin.sql、mini.sql、V001~V019）')
  push('--')
  push('-- 内容覆盖：')
  push('--   商品：16 个分类（6 个一级 + 10 个二级）、14 个 SPU（12 上架 / 1 草稿 / 1 下架）、23 个 SKU、')
  push('--         规格/规格值/SKU规格关联、商品展示图与详情图、库存与库存流水（含初始化/入库/盘点/下单/取消返还/退款返还）')
  push('--   团长与自提点：3 个团长（2 启用 1 停用）、4 个自提点（3 启用 1 停用）、3 条团长入驻申请（待审核/通过/拒绝）')
  push('--   消费者：6 个用户（1 个禁用测试）、常用自提点、购物车、收藏、团长入驻申请')
  push('--   交易：18 笔订单覆盖 待支付/待配送/配送中/待自提/已完成/已取消/已退款，')
  push('--         含 7 个配送批次（待配送/配送中/已收货）、配送异常反馈、4 条真实核销记录、')
  push('--         6 条退款申请（待审核/审核通过/审核拒绝/已退款）、4 条商品评价（含 1 条后台隐藏）')
  push('--   运营：4 条轮播图（3 启用 1 停用）、4 条商城公告（3 正常 1 关闭）')
  push('--   账号：后台团长账号 leader_wang / leader_liu（默认密码 admin123）；')
  push('--         演示账号 community_leader（admin123）已绑定团长张建国与自提点，可直接登录团长端查看数据')
  push('--')
  push('-- 图片位置（默认 D:/jsj/uploadPath，与 jsj-admin ruoyi.profile 一致）：')
  push('--   /profile/upload/2026/12/28/...      -> upload/2026/12/28/...')
  push('--   /profile/avatar/consumer/{userId}/  -> avatar/consumer/{userId}/')
  push('--   /profile/avatar/seed/               -> avatar/seed/')
  push('--   refund-proof/{userId}/...           -> refund-proof/{userId}/...（非公开，仅受控接口访问）')
  push('--')
  push('-- 注意：脚本会先清理本脚本固定 ID 区间内的旧测试数据，再重新写入；请勿在生产库执行。')
  push('-- 未连接数据库、未执行本脚本；请手动执行：mysql -u root -p ddmc < sql/testdata/ddmc_business_test_data.sql')
  push('-- ============================================================')
  push('SET NAMES utf8mb4;')
  push('USE `ddmc`;')
  push('')
  push('START TRANSACTION;')
  push('')

  // ---------- 清理旧测试数据（仅固定 ID/账号范围） ----------
  push('-- ============================================================')
  push('-- 0. 清理本脚本固定 ID 区间内的旧测试数据（不影响其他业务数据）')
  push('-- ============================================================')
  push('DELETE FROM dd_product_review WHERE id BETWEEN 9931 AND 9934;')
  push('DELETE FROM dd_refund WHERE id BETWEEN 9921 AND 9926;')
  push('DELETE FROM dd_pickup_verify_log WHERE id BETWEEN 9911 AND 9914;')
  push('DELETE FROM dd_delivery_feedback WHERE id BETWEEN 9901 AND 9903;')
  push('DELETE FROM dd_delivery_batch_order WHERE id BETWEEN 9801 AND 9812;')
  push('DELETE FROM dd_delivery_batch WHERE id BETWEEN 9701 AND 9707;')
  push('DELETE FROM dd_order_item WHERE id BETWEEN 9601 AND 9635;')
  push('DELETE FROM dd_order WHERE id BETWEEN 9501 AND 9518;')
  push('DELETE FROM dd_cart_item WHERE id BETWEEN 9401 AND 9407;')
  push('DELETE FROM dd_product_favorite WHERE id BETWEEN 9951 AND 9956;')
  push('DELETE FROM dd_user_pickup_point WHERE id BETWEEN 9301 AND 9305;')
  push('DELETE FROM dd_leader_application WHERE id BETWEEN 9201 AND 9203;')
  push('DELETE FROM dd_banner WHERE id BETWEEN 9941 AND 9944;')
  push('DELETE FROM dd_product_image WHERE id BETWEEN 7001 AND 7042;')
  push('DELETE FROM dd_product_sku_spec WHERE id BETWEEN 6001 AND 6022;')
  push('DELETE FROM dd_product_spec_value WHERE id BETWEEN 5001 AND 5020;')
  push('DELETE FROM dd_product_spec WHERE id BETWEEN 4001 AND 4011;')
  push('DELETE FROM dd_product_stock_log WHERE id BETWEEN 8101 AND 8199;')
  push('DELETE FROM dd_product_stock WHERE id BETWEEN 8001 AND 8023;')
  push('DELETE FROM dd_product_sku WHERE id BETWEEN 3001 AND 3023;')
  push('DELETE FROM dd_product_spu WHERE id BETWEEN 2001 AND 2014;')
  push('DELETE FROM dd_product_category WHERE id BETWEEN 1001 AND 1062;')
  push('DELETE FROM dd_pickup_point WHERE id BETWEEN 9101 AND 9104;')
  push('DELETE FROM dd_leader WHERE id BETWEEN 9001 AND 9003;')
  push('DELETE FROM user_sensitive_info WHERE user_id BETWEEN 800001 AND 800006;')
  push('DELETE FROM `user` WHERE id BETWEEN 800001 AND 800006;')
  push("DELETE FROM sys_user_role WHERE user_id IN (SELECT user_id FROM sys_user WHERE user_name IN ('leader_wang','leader_liu'));")
  push("DELETE FROM sys_user WHERE user_name IN ('leader_wang','leader_liu');")
  push('DELETE FROM sys_notice WHERE notice_id IN (20, 21, 22, 23);')
  push('')

  // ---------- 后台团长账号 ----------
  push('-- ============================================================')
  push('-- 1. 后台团长账号（复用 V003 的 community_leader 角色；默认密码 admin123）')
  push('-- ============================================================')
  const passwordHash = '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2'
  push("UPDATE sys_user SET nick_name = '张建国', phonenumber = '13900002001', email = 'zhangjianguo@example.com', sex = '0',")
  push(`  avatar = '/profile/avatar/seed/leader_zhang.jpg' WHERE user_name = 'community_leader' AND del_flag = '0';`)
  push(`INSERT INTO sys_user (user_id, dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar, password, status, del_flag, pwd_update_date, create_by, create_time, update_by, update_time, remark)
SELECT 2012, 103, 'leader_wang', '王秀英', '00', 'wangxiuying@example.com', '13900002002', '1', '/profile/avatar/seed/leader_wang.jpg', '${passwordHash}', '0', '0', CURDATE(), 'admin', CURDATE(), '', CURDATE(), '测试团长账号（默认密码 admin123）'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE user_name = 'leader_wang' OR user_id = 2012);`)
  push(`INSERT INTO sys_user (user_id, dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar, password, status, del_flag, pwd_update_date, create_by, create_time, update_by, update_time, remark)
SELECT 2013, 103, 'leader_liu', '刘志强', '00', 'liuzhiqiang@example.com', '13900002003', '0', '/profile/avatar/seed/leader_liu.jpg', '${passwordHash}', '1', '0', CURDATE(), 'admin', CURDATE(), '', CURDATE(), '测试团长账号（已停用，用于测试禁用拦截）'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE user_name = 'leader_liu' OR user_id = 2013);`)
  push(`INSERT INTO sys_user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM sys_user u
JOIN sys_role r ON r.role_key = 'community_leader' AND r.del_flag = '0'
WHERE u.user_name IN ('community_leader', 'leader_wang', 'leader_liu')
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id);`)
  push('')

  // ---------- 消费者 ----------
  push('-- ============================================================')
  push('-- 2. 消费者用户（user / user_sensitive_info）')
  push('-- ============================================================')
  for (const c of consumers) {
    const avatarRel = imageMap.avatars[`consumer/${c.id}`]
    const avatarUrl = '/' + posixJoin('profile', avatarRel)
    push(`INSERT INTO \`user\` (id, nickname, avatar, bio, status, source_type, register_time, last_active_time, is_delete, create_time, update_time)
VALUES (${c.id}, ${esc(c.nickname)}, ${esc(avatarUrl)}, ${esc(c.bio)}, ${c.status}, 2, ${sqlDt(dt(5, '10:00:00'))}, ${sqlDt(dt(0, '09:00:00'))}, 0, ${sqlDt(dt(5, '10:00:00'))}, ${sqlDt(dt(0, '09:00:00'))});`)
  }
  for (const c of consumers) {
    push(`INSERT INTO user_sensitive_info (user_id, phone, is_delete, create_time, update_time)
VALUES (${c.id}, ${esc(c.phone)}, 0, ${sqlDt(dt(5, '10:00:00'))}, ${sqlDt(dt(5, '10:00:00'))});`)
  }
  push('')

  // ---------- 团长与自提点 ----------
  push('-- ============================================================')
  push('-- 3. 团长与自提点（dd_leader / dd_pickup_point）')
  push('-- ============================================================')
  push(`INSERT INTO dd_leader (id, user_id, leader_name, phone, status, create_by, update_by, create_time, update_time, is_delete)
SELECT 9001, user_id, '张建国', '13900002001', 1, 1, 1, ${sqlDt(dt(10, '09:00:00'))}, ${sqlDt(dt(10, '09:00:00'))}, 0
FROM sys_user WHERE user_name = 'community_leader' AND del_flag = '0' ORDER BY user_id LIMIT 1;`)
  push(`INSERT INTO dd_leader (id, user_id, leader_name, phone, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9002, 2012, '王秀英', '13900002002', 1, 1, 1, ${sqlDt(dt(9, '09:00:00'))}, ${sqlDt(dt(9, '09:00:00'))}, 0),
       (9003, 2013, '刘志强', '13900002003', 0, 1, 1, ${sqlDt(dt(8, '09:00:00'))}, ${sqlDt(dt(8, '09:00:00'))}, 0);`)
  for (const p of pickupPoints) {
    push(`INSERT INTO dd_pickup_point (id, leader_id, point_code, point_name, province, city, district, address, contact_name, contact_phone, business_hours, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (${p.id}, ${p.leaderId}, ${esc(p.code)}, ${esc(p.name)}, ${esc(p.province)}, ${esc(p.city)}, ${esc(p.district)}, ${esc(p.address)}, ${esc(p.contactName)}, ${esc(p.contactPhone)}, ${esc(p.businessHours)}, ${p.status}, 1, 1, ${sqlDt(dt(10, '10:00:00'))}, ${sqlDt(dt(10, '10:00:00'))}, 0);`)
  }
  push('')

  // ---------- 团长入驻申请 ----------
  push('-- ============================================================')
  push('-- 4. 团长入驻申请（dd_leader_application：待审核 / 已通过 / 已拒绝）')
  push('-- ============================================================')
  for (const a of leaderApplications) {
    push(`INSERT INTO dd_leader_application (id, user_id, applicant_name, phone, point_name, province, city, district, address, apply_remark, audit_status, audit_by, audit_time, audit_remark, leader_id, pickup_point_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (${a.id}, ${a.userId}, ${esc(a.name)}, ${esc(a.phone)}, ${esc(a.pointName)}, ${esc(a.province)}, ${esc(a.city)}, ${esc(a.district)}, ${esc(a.address)}, ${esc(a.remark)}, ${a.status}, ${a.status === 0 ? 'NULL' : adminId}, ${a.auditTime ? sqlDt(a.auditTime) : 'NULL'}, ${esc(a.auditRemark)}, ${a.leaderId ?? 'NULL'}, ${a.pointId ?? 'NULL'}, ${a.userId}, ${a.status === 0 ? 'NULL' : adminId}, ${sqlDt(a.create)}, ${sqlDt(a.auditTime || a.create)}, 0);`)
  }
  push('')

  // ---------- 常用自提点 ----------
  push('-- ============================================================')
  push('-- 5. 消费者常用自提点（dd_user_pickup_point）')
  push('-- ============================================================')
  for (const u of userPickupPoints) {
    push(`INSERT INTO dd_user_pickup_point (id, user_id, pickup_point_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (${u.id}, ${u.userId}, ${u.pointId}, ${u.userId}, ${u.userId}, ${sqlDt(dt(4, '10:00:00'))}, ${sqlDt(dt(4, '10:00:00'))}, 0);`)
  }
  push('')

  // ---------- 分类 ----------
  push('-- ============================================================')
  push('-- 6. 商品分类（dd_product_category）')
  push('-- ============================================================')
  for (const c of categories) {
    let iconUrl = null
    if (c.iconKey) {
      if (c.iconKey.startsWith('product:')) {
        const [, spuId, idx] = c.iconKey.split(':')
        iconUrl = '/' + posixJoin('profile', imageMap.products[spuId][Number(idx) - 1])
      } else {
        iconUrl = '/' + posixJoin('profile', imageMap.categories[c.iconKey])
      }
    }
    push(`INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (${c.id}, ${c.parentId}, ${esc(c.code)}, ${esc(c.name)}, ${iconUrl ? esc(iconUrl) : 'NULL'}, ${c.sort}, 1, 1, 1, ${sqlDt(dt(10, '08:00:00'))}, ${sqlDt(dt(10, '08:00:00'))}, 0);`)
  }
  push('')

  // ---------- SPU / 规格 / SKU ----------
  push('-- ============================================================')
  push('-- 7. 商品 SPU / 规格 / 规格值 / SKU（dd_product_spu / dd_product_spec / dd_product_spec_value / dd_product_sku / dd_product_sku_spec）')
  push('-- ============================================================')
  for (const p of products) {
    push(`INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (${p.id}, ${p.categoryId}, ${esc(p.code)}, ${esc(p.name)}, ${esc(p.subtitle)}, ${esc(p.brand)}, ${esc(p.origin)}, ${p.storageType}, ${esc(p.storageDesc)}, ${esc(p.detailHtml)}, ${p.publishStatus}, ${p.isRecommend}, ${p.sort}, 0, 1, 1, ${sqlDt(dt(9, '09:00:00'))}, ${sqlDt(dt(9, '09:00:00'))}, 0);`)
    if (p.spec) {
      push(`INSERT INTO dd_product_spec (id, spu_id, spec_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (${p.spec.id}, ${p.id}, ${esc(p.spec.name)}, 1, 1, 1, ${sqlDt(dt(9, '09:10:00'))}, ${sqlDt(dt(9, '09:10:00'))}, 0);`)
      for (const v of p.spec.values) {
        push(`INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (${v.id}, ${p.spec.id}, ${esc(v.name)}, 1, 1, 1, ${sqlDt(dt(9, '09:11:00'))}, ${sqlDt(dt(9, '09:11:00'))}, 0);`)
      }
    }
    for (const s of p.skus) {
      const specKey = s.specValueId ? `${p.spec.id}:${s.specValueId}` : 'DEFAULT'
      push(`INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (${s.id}, ${p.id}, ${esc('SKU' + s.id)}, ${esc(s.name)}, ${esc(s.barcode)}, ${esc(specKey)}, ${esc(s.unit)}, ${s.netWeightG}, ${s.shelfLifeDays}, ${s.price}, ${s.market}, ${s.status}, ${s.sort}, 0, 1, 1, ${sqlDt(dt(9, '09:20:00'))}, ${sqlDt(dt(9, '09:20:00'))}, 0);`)
    }
  }
  let skuSpecId = 6001
  for (const p of products) {
    for (const s of p.skus) {
      if (!s.specValueId) continue
      push(`INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (${skuSpecId++}, ${p.id}, ${s.id}, ${p.spec.id}, ${s.specValueId}, 1, 1, ${sqlDt(dt(9, '09:21:00'))}, ${sqlDt(dt(9, '09:21:00'))}, 0);`)
    }
  }
  push('')

  // ---------- 商品图片 ----------
  push('-- ============================================================')
  push('-- 8. 商品图片（dd_product_image：展示轮播图 type=1、详情图 type=2）')
  push('-- ============================================================')
  let imageId = 7001
  for (const p of products) {
    const imgs = imageMap.products[String(p.id)]
    push(`INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (${imageId++}, ${p.id}, NULL, 1, ${esc('/' + posixJoin('profile', imgs[0]))}, ${esc(p.name + ' 主图')}, 1, 1, 1, ${sqlDt(dt(9, '09:30:00'))}, ${sqlDt(dt(9, '09:30:00'))}, 0),
       (${imageId++}, ${p.id}, NULL, 1, ${esc('/' + posixJoin('profile', imgs[1]))}, ${esc(p.name + ' 展示图')}, 2, 1, 1, ${sqlDt(dt(9, '09:30:00'))}, ${sqlDt(dt(9, '09:30:00'))}, 0),
       (${imageId++}, ${p.id}, NULL, 2, ${esc('/' + posixJoin('profile', imgs[1]))}, ${esc(p.name + ' 详情图')}, 1, 1, 1, ${sqlDt(dt(9, '09:30:00'))}, ${sqlDt(dt(9, '09:30:00'))}, 0);`)
  }
  push('')

  // ---------- 库存与库存流水 ----------
  push('-- ============================================================')
  push('-- 9. 库存与库存流水（dd_product_stock / dd_product_stock_log）')
  push('--    流水按时间顺序计算 before/after，覆盖：初始化(1)、入库(2)、盘点(3)、下单扣减(4)、取消返还(5)、退款返还(6)')
  push('-- ============================================================')
  const stockLogsBySku = new Map()
  for (const p of products) {
    for (const s of p.skus) {
      if (!s.stock) continue
      const logs = []
      let hour = 8
      for (const [opType, qty, remark] of s.stock.ops) {
        const typeMap = { init: 1, inbound: 2, adjust: 3 }
        logs.push({
          skuId: s.id,
          orderId: null,
          changeType: typeMap[opType],
          changeQty: qty,
          remark,
          operatorId: adminId,
          operatorType: 1,
          time: dt(5, `${String(hour).padStart(2, '0')}:00:00`)
        })
        hour += 1
      }
      stockLogsBySku.set(s.id, logs)
    }
  }
  for (const order of orders) {
    const orderNo = `DD${order.id}`
    for (const [skuId, qty] of order.items) {
      if (!stockLogsBySku.has(skuId)) continue
      stockLogsBySku.get(skuId).push({
        skuId, orderId: order.id, changeType: 4, changeQty: -qty,
        remark: `订单下单扣减：${orderNo}`, operatorId: order.userId, operatorType: 2, time: order.create
      })
      if (order.status === 5) {
        stockLogsBySku.get(skuId).push({
          skuId, orderId: order.id, changeType: 5, changeQty: qty,
          remark: `订单取消返还：${orderNo}`, operatorId: order.userId, operatorType: 2, time: order.cancelTime
        })
      }
      if (order.status === 6 && order.refundReturn) {
        stockLogsBySku.get(skuId).push({
          skuId, orderId: order.id, changeType: 6, changeQty: qty,
          remark: `售后退款返还，退款单号：${order.refundReturnNo}`, operatorId: adminId, operatorType: 1, time: order.refundReturnTime
        })
      }
    }
  }
  let stockLogId = 8101
  const finalStockBySku = new Map()
  const stockRows = []
  for (const p of products) {
    for (const s of p.skus) {
      if (!s.stock) continue
      const logs = stockLogsBySku.get(s.id).slice().sort((a, b) => a.time.sortKey - b.time.sortKey)
      let running = 0
      const logSqlParts = []
      for (const log of logs) {
        const before = running
        const after = before + log.changeQty
        if (after < 0) throw new Error(`SKU ${s.id} 库存流水计算为负数: ${before} + ${log.changeQty}`)
        running = after
        logSqlParts.push(`(${stockLogId++}, ${s.id}, ${log.orderId ?? 'NULL'}, ${log.changeType}, ${log.changeQty}, ${before}, ${after}, ${esc(log.remark)}, ${log.operatorType}, ${log.operatorId}, ${log.operatorId}, ${sqlDt(log.time)}, ${sqlDt(log.time)}, 0)`)
      }
      finalStockBySku.set(s.id, running)
      stockRows.push({ skuId: s.id, stockQuantity: running, warningQuantity: s.stock.warning })
      if (logSqlParts.length > 0) {
        push('INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES')
        push(logSqlParts.join(',\n') + ';')
      }
    }
  }
  for (const row of stockRows) {
    push(`INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (${8000 + (row.skuId - 3000)}, ${row.skuId}, ${row.stockQuantity}, ${row.warningQuantity}, 1, 1, ${sqlDt(dt(5, '08:00:00'))}, ${sqlDt(dt(0, '11:00:00'))}, 0);`)
  }
  push('')

  // 校验库存关键状态
  const expectStock = { 3005: 8, 3007: 0, 3001: 54, 3002: 49, 3003: 77, 3004: 38, 3006: 33, 3008: 29, 3009: 42, 3010: 26, 3011: 38, 3013: 21, 3014: 50, 3015: 17, 3016: 31, 3017: 15, 3018: 82, 3019: 43, 3020: 45, 3023: 30 }
  for (const [skuId, expected] of Object.entries(expectStock)) {
    if (finalStockBySku.get(Number(skuId)) !== expected) {
      throw new Error(`SKU ${skuId} 最终库存计算异常: 期望 ${expected} 实际 ${finalStockBySku.get(Number(skuId))}`)
    }
  }

  // ---------- 轮播图 ----------
  push('-- ============================================================')
  push('-- 10. 轮播图（dd_banner）')
  push('-- ============================================================')
  for (const b of banners) {
    const imgUrl = '/' + posixJoin('profile', imageMap.banners[b.imageKey])
    push(`INSERT INTO dd_banner (id, title, image_url, jump_type, target_id, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (${b.id}, ${esc(b.title)}, ${esc(imgUrl)}, ${b.jumpType}, ${b.targetId ?? 'NULL'}, ${b.sort}, ${b.status}, 1, 1, ${sqlDt(dt(9, '10:00:00'))}, ${sqlDt(dt(9, '10:00:00'))}, 0);`)
  }
  push('')

  // ---------- 购物车与收藏 ----------
  push('-- ============================================================')
  push('-- 11. 购物车与收藏（dd_cart_item / dd_product_favorite）')
  push('-- ============================================================')
  for (const c of cartItems) {
    push(`INSERT INTO dd_cart_item (id, user_id, sku_id, quantity, is_checked, create_by, update_by, create_time, update_time, is_delete)
VALUES (${c.id}, ${c.userId}, ${c.skuId}, ${c.qty}, ${c.checked}, ${c.userId}, ${c.userId}, ${sqlDt(dt(2, '10:00:00'))}, ${sqlDt(dt(0, '09:00:00'))}, 0);`)
  }
  for (const f of favorites) {
    push(`INSERT INTO dd_product_favorite (id, user_id, spu_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (${f.id}, ${f.userId}, ${f.spuId}, ${f.userId}, ${f.userId}, ${sqlDt(dt(3, '10:00:00'))}, ${sqlDt(dt(3, '10:00:00'))}, 0);`)
  }
  push('')

  // ---------- 订单与明细 ----------
  push('-- ============================================================')
  push('-- 12. 订单与订单明细（dd_order / dd_order_item）')
  push('-- ============================================================')
  for (const order of orders) {
    const point = pointById.get(order.pointId)
    const fullAddress = `${point.province}${point.city}${point.district}${point.address}`
    const items = orderItems.filter((i) => i.orderId === order.id)
    const totalQty = items.reduce((sum, i) => sum + i.quantity, 0)
    const totalAmount = items.reduce((sum, i) => sum + i.amountCent, 0)
    const paidAmount = order.payStatus === 0 ? 0 : totalAmount
    const refundAmount = order.status === 6 ? totalAmount : 0
    const updateTime = order.finishTime || order.cancelTime || order.refundReturnTime || order.payTime || order.create
    push(`INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (${order.id}, ${esc('DD' + order.id)}, ${order.userId}, ${point.id}, ${esc(point.name)}, ${esc(fullAddress)}, ${esc(point.contactName)}, ${esc(point.contactPhone)}, ${sqlDateOffset(order.pickupOffset)}, ${order.pickupCode ? esc(order.pickupCode) : 'NULL'}, ${totalQty}, ${totalAmount}, ${paidAmount}, ${refundAmount}, ${order.status}, ${order.payStatus}, ${sqlDt(order.payTime)}, ${sqlDt(order.deliveryTime)}, ${sqlDt(order.receiveTime)}, ${sqlDt(order.finishTime)}, ${sqlDt(order.cancelTime)}, ${esc(order.cancelReason || null)}, ${esc(order.remark || null)}, NULL, NULL, ${order.userId}, ${order.userId}, ${sqlDt(order.create)}, ${sqlDt(updateTime)}, 0);`)
  }
  for (const item of orderItems) {
    push(`INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (${item.id}, ${item.orderId}, ${item.spuId}, ${item.skuId}, ${esc(item.spuName)}, ${esc(item.skuName)}, ${esc(item.specText)}, ${esc(item.unitName)}, ${esc(item.imageUrl)}, ${item.unitPriceCent}, ${item.quantity}, ${item.amountCent}, ${orderById.get(item.orderId).userId}, ${orderById.get(item.orderId).userId}, ${sqlDt(item.createTime)}, ${sqlDt(item.createTime)}, 0);`)
  }
  push('')

  // ---------- 配送批次 ----------
  push('-- ============================================================')
  push('-- 13. 配送批次与批次订单关联（dd_delivery_batch / dd_delivery_batch_order）')
  push('-- ============================================================')
  for (const b of batches) {
    push(`INSERT INTO dd_delivery_batch (id, batch_no, pickup_point_id, pickup_date, status, dispatch_time, receive_time, receive_leader_id, remark, create_by, update_by, create_time, update_time, is_delete)
VALUES (${b.id}, ${esc(b.no)}, ${b.pointId}, ${sqlDateOffset(b.pickupOffset)}, ${b.status}, ${sqlDt(b.dispatch)}, ${sqlDt(b.receive)}, ${b.receiveLeaderId ?? 'NULL'}, ${esc(b.remark)}, 1, 1, ${sqlDt(b.create)}, ${sqlDt(b.receive || b.dispatch || b.create)}, 0);`)
  }
  for (const bo of batchOrders) {
    push(`INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (${bo.id}, ${bo.batchId}, ${bo.orderId}, 1, 1, ${sqlDt(bo.createTime)}, ${sqlDt(bo.createTime)}, 0);`)
  }
  push('')

  // ---------- 配送异常反馈 ----------
  push('-- ============================================================')
  push('-- 14. 配送异常反馈（dd_delivery_feedback）')
  push('-- ============================================================')
  for (const f of feedbacks) {
    push(`INSERT INTO dd_delivery_feedback (id, batch_id, pickup_point_id, leader_id, sku_id, feedback_type, quantity, content, create_by, update_by, create_time, update_time, is_delete)
VALUES (${f.id}, ${f.batchId}, ${f.pointId}, ${f.leaderId}, ${f.skuId ?? 'NULL'}, ${f.type}, ${f.qty ?? 'NULL'}, ${esc(f.content)}, 1, 1, ${sqlDt(f.time)}, ${sqlDt(f.time)}, 0);`)
  }
  push('')

  // ---------- 核销记录 ----------
  push('-- ============================================================')
  push('-- 15. 提货核销记录（dd_pickup_verify_log）')
  push('-- ============================================================')
  for (const v of verifyLogs) {
    const order = orderById.get(v.orderId)
    push(`INSERT INTO dd_pickup_verify_log (id, order_id, pickup_point_id, leader_id, pickup_code, verify_time, create_by, update_by, create_time, update_time, is_delete)
VALUES (${v.id}, ${v.orderId}, ${v.pointId}, ${v.leaderId}, ${esc(v.pickupCode)}, ${sqlDt(v.time)}, 1, 1, ${sqlDt(v.time)}, ${sqlDt(v.time)}, 0);`)
    if (!order) throw new Error(`核销记录订单不存在: ${v.orderId}`)
  }
  push('')

  // ---------- 退款申请 ----------
  push('-- ============================================================')
  push('-- 16. 售后退款申请（dd_refund，image_urls 为凭证相对路径 JSON 数组）')
  push('-- ============================================================')
  for (const r of refunds) {
    const order = orderById.get(r.orderId)
    const items = orderItems.filter((i) => i.orderId === r.orderId)
    const totalAmount = items.reduce((sum, i) => sum + i.amountCent, 0)
    const imagePaths = r.images.map((key) => imageMap.proofs[key])
    const imageJson = imagePaths.length ? JSON.stringify(imagePaths) : null
    const auditBy = r.status === 0 ? 'NULL' : adminId
    const updateTime = r.refundTime || r.auditTime || r.create
    push(`INSERT INTO dd_refund (id, refund_no, order_id, user_id, refund_amount_cent, reason, description, image_urls, status, audit_by, audit_time, audit_remark, refund_time, create_by, update_by, create_time, update_time, is_delete)
VALUES (${r.id}, ${esc(r.no)}, ${r.orderId}, ${order.userId}, ${totalAmount}, ${esc(r.reason)}, ${esc(r.description)}, ${imageJson ? esc(imageJson) : 'NULL'}, ${r.status}, ${auditBy}, ${sqlDt(r.auditTime)}, ${esc(r.auditRemark)}, ${sqlDt(r.refundTime)}, ${order.userId}, ${r.status === 0 ? order.userId : adminId}, ${sqlDt(r.create)}, ${sqlDt(updateTime)}, 0);`)
  }
  push('')

  // ---------- 商品评价 ----------
  push('-- ============================================================')
  push('-- 17. 商品评价（dd_product_review，含 1 条后台隐藏评价）')
  push('-- ============================================================')
  for (const rv of reviews) {
    const item = orderItems.find((i) => i.orderId === rv.orderId && i.skuId === rv.skuId)
    if (!item) throw new Error(`评价对应订单明细不存在: order=${rv.orderId} sku=${rv.skuId}`)
    push(`INSERT INTO dd_product_review (id, order_item_id, user_id, spu_id, sku_id, score, content, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (${rv.id}, ${item.id}, ${rv.userId}, ${item.spuId}, ${rv.skuId}, ${rv.score}, ${esc(rv.content)}, ${rv.status}, ${rv.userId}, ${rv.userId}, ${sqlDt(rv.create)}, ${sqlDt(rv.create)}, 0);`)
  }
  push('')

  // ---------- 商城公告 ----------
  push('-- ============================================================')
  push('-- 18. 商城公告（sys_notice，notice_type=3 商城公告；消费者端仅展示 status=0 正常公告）')
  push('-- ============================================================')
  const notices = [
    { id: 20, title: '多多买菜社区团购服务升级公告', content: '<p>亲爱的邻居们：</p><p>多多买菜社区团购服务现已全面升级，支持线上下单、次日到自提点自提，新鲜蔬果、肉禽蛋品、粮油调味一站购齐。</p><p>感谢大家的支持与信任，我们将持续为大家提供新鲜、实惠、便捷的社区购物体验。</p>', status: '0', days: 5, time: '09:00:00' },
    { id: 21, title: '生鲜商品售后规则说明', content: '<p>为保障消费者权益，生鲜商品支持在订单支付后按规则申请整单全额退款：</p><p>1. 商品破损、缺货或质量问题请在提货后及时申请售后并上传凭证；</p><p>2. 平台审核通过后将执行模拟退款；</p><p>3. 已分配配送批次但未确认收货的订单需等待自提点确认收货后执行退款。</p>', status: '0', days: 3, time: '10:00:00' },
    { id: 22, title: '自提点营业时间调整通知', content: '<p>因冬季作息调整，部分自提点营业时间调整为 07:00-21:00，请各位邻居合理安排提货时间。</p><p>如需帮助，请联系所属自提点团长或平台客服。</p>', status: '0', days: 1, time: '11:00:00' },
    { id: 23, title: '已关闭测试公告（消费者端不展示）', content: '<p>该公告已关闭，用于验证消费者端仅展示正常状态的商城公告。</p>', status: '1', days: 2, time: '12:00:00' }
  ]
  for (const n of notices) {
    push(`INSERT INTO sys_notice (notice_id, notice_title, notice_type, notice_content, status, create_by, create_time, update_by, update_time, remark)
VALUES (${n.id}, ${esc(n.title)}, '3', ${esc(n.content)}, ${esc(n.status)}, 'admin', ${sqlDt(dt(n.days, n.time))}, '', ${sqlDt(dt(n.days, n.time))}, '测试商城公告');`)
  }
  push('')
  push('COMMIT;')
  push('')
  push('-- ============================================================')
  push('-- 导入后核对（可手动执行）：')
  push('-- SELECT COUNT(1) AS category_count FROM dd_product_category WHERE id BETWEEN 1001 AND 1062;')
  push('-- SELECT COUNT(1) AS spu_count FROM dd_product_spu WHERE id BETWEEN 2001 AND 2014;')
  push('-- SELECT COUNT(1) AS sku_count FROM dd_product_sku WHERE id BETWEEN 3001 AND 3023;')
  push('-- SELECT COUNT(1) AS order_count FROM dd_order WHERE id BETWEEN 9501 AND 9518;')
  push('-- SELECT COUNT(1) AS stock_warning FROM dd_product_stock WHERE stock_quantity > 0 AND stock_quantity <= warning_quantity;')
  push('-- SELECT COUNT(1) AS stock_out FROM dd_product_stock WHERE stock_quantity <= 0;')
  push('-- SELECT COUNT(1) AS pending_refund FROM dd_refund WHERE status = 0 AND is_delete = 0;')
  push('-- SELECT COUNT(1) AS pending_application FROM dd_leader_application WHERE audit_status = 0 AND is_delete = 0;')
  push('-- ============================================================')

  fs.writeFileSync(SQL_OUT, sql.join('\n') + '\n', 'utf8')

  // 记录图片来源
  const sourceLines = [
    '# 测试图片下载来源记录',
    '',
    '> 本文件由 `sql/testdata/build-test-data.mjs` 自动生成，记录每张测试图片对应的开放图片站点来源。',
    '> 图片已下载到本地上传目录（默认 `D:/jsj/uploadPath`），仅用于本地开发/演示环境测试数据。',
    '',
    '| 本地文件 | 大小(bytes) | 类型 | 来源 |',
    '|---|---:|---|---|'
  ]
  for (const s of imageSources) {
    const localRel = s.diskPath.replace(/\\/g, '/').replace(UPLOAD_ROOT.replace(/\\/g, '/'), '').replace(/^\//, '')
    sourceLines.push(`| ${localRel} | ${s.bytes} | ${s.contentType} | ${s.source || s.title} |`)
  }
  fs.writeFileSync(SOURCES_OUT, sourceLines.join('\n') + '\n', 'utf8')

  console.log('SQL 已生成:', SQL_OUT)
  console.log('图片来源已记录:', SOURCES_OUT)
  console.log('订单数:', orders.length, '订单明细数:', orderItems.length, '库存流水数:', stockLogId - 8101)
}

main().catch((e) => {
  console.error('生成失败:', e)
  process.exit(1)
})
