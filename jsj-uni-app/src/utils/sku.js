import { multiplyCent } from './mall'

/**
 * 商品 SKU 规格联动工具
 *
 * 说明：规格ID、规格值ID、SKU ID 均为雪花ID字符串，前端统一按字符串比较，避免精度丢失。
 * 本文件同时提供统一的 SKU 选择结果结构（buildSkuSelectionPayload），
 * 供下一阶段购物车/订单复用，本阶段不产生任何下单或支付行为。
 */

/**
 * 判断 SKU 是否与当前已选规格值完全匹配
 * @param {object} sku SKU对象（含 specValueIds）
 * @param {Array} specs 规格列表
 * @param {object} selected 已选规格值映射 { [specId]: valueId }
 */
export function isSkuMatch(sku, specs, selected) {
  if (!specs || specs.length === 0) return true
  const ids = (sku && sku.specValueIds) || []
  if (ids.length !== specs.length) return false
  return specs.every(spec => {
    const valueId = selected ? selected[spec.id] : undefined
    if (!valueId) return false
    return ids.indexOf(valueId) > -1
  })
}

/**
 * 计算某个规格值在当前其他已选条件下的组合状态：
 * - enabled：存在启用的 SKU 组合
 * - disabled：仅存在停用的 SKU 组合
 * - none：不存在任何 SKU 组合
 */
export function getValueState(skus, specs, selected, specId, valueId) {
  let hasEnabled = false
  let hasDisabled = false
  const probe = { ...(selected || {}), [specId]: valueId }
  for (const sku of skus || []) {
    const ids = sku.specValueIds || []
    if (ids.indexOf(valueId) === -1) continue
    let matched = true
    for (const spec of specs || []) {
      const target = probe[spec.id]
      if (target && ids.indexOf(target) === -1) {
        matched = false
        break
      }
    }
    if (!matched) continue
    if (sku.status === 1) {
      hasEnabled = true
    } else {
      hasDisabled = true
    }
  }
  if (hasEnabled) return 'enabled'
  if (hasDisabled) return 'disabled'
  return 'none'
}

/**
 * 按当前已选规格值匹配真实 SKU
 * 单规格商品（无规格）自动返回唯一启用SKU（无启用SKU时返回第一条）
 */
export function findMatchedSku(skus, specs, selected) {
  const list = skus || []
  if (!specs || specs.length === 0) {
    return list.find(sku => sku.status === 1) || list[0] || null
  }
  if (!specs.every(spec => selected && selected[spec.id])) {
    return null
  }
  return list.find(sku => isSkuMatch(sku, specs, selected)) || null
}

/**
 * 构建统一的 SKU 选择结果结构（供下一阶段购物车/订单使用）
 * @returns {object|null} { spuId, skuId, skuName, specText, unitName, salePriceCent, quantity, totalPriceCent }
 */
export function buildSkuSelectionPayload(detail, sku, quantity) {
  if (!detail || !sku) return null
  const count = Number(quantity) || 0
  const priceCent = sku.salePriceCent === null || sku.salePriceCent === undefined
    ? null : String(sku.salePriceCent)
  return {
    spuId: detail.id,
    skuId: sku.id,
    skuName: sku.skuName,
    specText: sku.specText,
    unitName: sku.unitName,
    salePriceCent: priceCent,
    quantity: count,
    totalPriceCent: multiplyCent(priceCent, count)
  }
}
