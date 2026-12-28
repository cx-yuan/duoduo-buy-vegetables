/** 库存列表查询参数 */
export interface StockQueryParams {
  pageNum?: number
  pageSize?: number
  /** 商品名称 */
  spuName?: string
  /** 商品分类ID（含下级分类） */
  categoryId?: string
  /** SKU名称或编码 */
  skuKeyword?: string
  /** SKU状态：0停用 1启用 */
  skuStatus?: string | number
  /** 库存状态：0未初始化 1缺货 2库存预警 3库存正常 */
  stockStatus?: string | number
}

/** 库存列表行（以SKU为主，未初始化库存时库存字段为空） */
export interface StockListVo {
  /** 库存记录ID，未初始化时为空 */
  id?: string
  skuId?: string
  spuId?: string
  spuName?: string
  coverImage?: string
  categoryId?: string
  categoryName?: string
  skuCode?: string
  skuName?: string
  specText?: string
  unitName?: string
  stockQuantity?: number | null
  warningQuantity?: number | null
  /** 库存状态：0未初始化 1缺货 2库存预警 3库存正常 */
  stockStatus?: number
  skuStatus?: number
  updateTime?: string
}

/** 库存流水查询参数 */
export interface StockLogQueryParams {
  pageNum?: number
  pageSize?: number
  spuName?: string
  skuKeyword?: string
  changeType?: string | number
  orderKeyword?: string
  skuId?: string
  beginTime?: string
  endTime?: string
}

/** 库存流水列表行 */
export interface StockLogListVo {
  id?: string
  skuId?: string
  spuName?: string
  skuCode?: string
  skuName?: string
  specText?: string
  changeType?: number
  beforeQuantity?: number
  changeQuantity?: number
  afterQuantity?: number
  remark?: string
  createBy?: string
  /** 操作人类型：1后台用户，2消费者 */
  operatorType?: number
  operatorName?: string
  orderId?: string
  orderNo?: string
  createTime?: string
}

/** 库存变动结果 */
export interface StockChangeResultVo {
  skuId?: string
  beforeQuantity?: number
  changeQuantity?: number
  afterQuantity?: number
  stockStatus?: number
  changed?: boolean
}

/** 库存初始化入参 */
export interface StockInitCommand {
  skuId?: string
  stockQuantity?: number
  warningQuantity?: number
  remark?: string
}

/** 商品入库入参 */
export interface StockInboundCommand {
  skuId?: string
  quantity?: number
  remark?: string
}

/** 盘点调整入参 */
export interface StockAdjustCommand {
  skuId?: string
  actualQuantity?: number
  remark?: string
}

/** 库存预警设置入参 */
export interface StockWarningCommand {
  skuId?: string
  warningQuantity?: number
}
