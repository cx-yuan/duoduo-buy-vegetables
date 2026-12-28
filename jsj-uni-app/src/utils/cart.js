/**
 * 购物车结算选择结果工具
 *
 * 说明：金额统一按「分」字符串传递，避免 JavaScript Number 精度丢失；
 * 此处统一整理后端返回的「有效且已勾选」购物车记录ID与金额，供订单结算/创建复用。
 */

/**
 * 构建统一的购物车选中记录结构
 * @param {object} cart 购物车列表接口返回数据（CartListVo）
 * @returns {object|null} { cartItemIds, totalQuantity, totalAmountCent }
 */
export function buildCartSelectionPayload(cart) {
  if (!cart) return null
  const cartItemIds = (cart.checkedValidItemIds || []).map(String)
  const amount = cart.validCheckedAmountCent
  return {
    cartItemIds,
    totalQuantity: Number(cart.validCheckedQuantity || 0),
    totalAmountCent: amount === null || amount === undefined || amount === '' ? '0' : String(amount)
  }
}
