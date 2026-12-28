/**
 * 购物车结算选择结果工具
 *
 * 说明：本阶段不开发订单结算与支付；此处统一整理后端返回的「有效且已勾选」购物车记录ID与金额，
 * 供下一阶段订单结算/创建复用，禁止在本阶段产生虚假下单或支付结果。
 */

/**
 * 构建统一的购物车选中记录结构
 * @param {object} cart 购物车列表接口返回数据（CartListVo）
 * @returns {object|null} { cartItemIds, totalQuantity, totalAmountCent }
 */
export function buildCartSelectionPayload(cart) {
  if (!cart) return null
  const cartItemIds = (cart.checkedValidItemIds || []).map(String)
  return {
    cartItemIds,
    totalQuantity: Number(cart.validCheckedQuantity || 0),
    totalAmountCent: Number(cart.validCheckedAmountCent || 0)
  }
}
