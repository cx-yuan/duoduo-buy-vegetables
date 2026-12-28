/** 商品列表查询参数 */
export interface ProductQueryParams {
  pageNum?: number
  pageSize?: number
  /** 商品名称 */
  spuName?: string
  /** 商品编码 */
  spuCode?: string
  /** 商品分类ID（含下级分类） */
  categoryId?: string
  /** 上下架状态：0草稿 1已上架 2已下架 */
  publishStatus?: string | number
  /** 推荐状态：0否 1是 */
  isRecommend?: string | number
}

/** 商品列表行 */
export interface ProductListVo {
  id?: string
  spuCode?: string
  spuName?: string
  categoryId?: string
  categoryName?: string
  coverImage?: string
  priceMinCent?: number | string | null
  priceMaxCent?: number | string | null
  publishStatus?: number
  isRecommend?: number
  createTime?: string
  updateTime?: string
}

/** 商品规格值（详情） */
export interface ProductSpecValueVo {
  id?: string
  valueName?: string
  sortOrder?: number
}

/** 商品规格（详情） */
export interface ProductSpecVo {
  id?: string
  specName?: string
  sortOrder?: number
  values?: ProductSpecValueVo[]
}

/** 商品SKU（详情） */
export interface ProductSkuVo {
  id?: string
  skuCode?: string
  skuName?: string
  barcode?: string
  unitName?: string
  netWeightG?: number
  shelfLifeDays?: number
  salePriceCent?: number | string
  marketPriceCent?: number | string
  status?: number
  sortOrder?: number
  specKey?: string
  specValueIds?: string[]
  specText?: string
  imageUrl?: string
  /** 是否已被订单/库存/购物车/评价等业务引用（已引用SKU仅允许停用） */
  referenced?: boolean
}

/** 商品图片（详情） */
export interface ProductImageVo {
  id?: string
  skuId?: string
  imageUrl?: string
  altText?: string
  sortOrder?: number
}

/** 商品详情 */
export interface ProductDetailVo {
  id?: string
  categoryId?: string
  categoryName?: string
  spuCode?: string
  spuName?: string
  subtitle?: string
  brandName?: string
  originPlace?: string
  storageType?: number
  storageDesc?: string
  detailContent?: string
  publishStatus?: number
  isRecommend?: number
  /** 乐观锁版本号，编辑保存时必须原样回传 */
  version?: number
  createTime?: string
  updateTime?: string
  specs?: ProductSpecVo[]
  skus?: ProductSkuVo[]
  displayImages?: ProductImageVo[]
  detailImages?: ProductImageVo[]
}

/** 规格值保存项 */
export interface ProductSpecValueSave {
  id?: string
  /** 客户端引用键：已存在规格值用其ID，新增规格值用前端临时键 */
  clientKey?: string
  valueName?: string
  sortOrder?: number
}

/** 规格保存项 */
export interface ProductSpecSave {
  id?: string
  specName?: string
  sortOrder?: number
  values?: ProductSpecValueSave[]
}

/** SKU保存项 */
export interface ProductSkuSave {
  id?: string
  skuCode?: string
  skuName?: string
  barcode?: string
  unitName?: string
  netWeightG?: number
  shelfLifeDays?: number
  /** 售价（分） */
  salePriceCent?: number
  /** 参考价（分） */
  marketPriceCent?: number
  status?: number
  sortOrder?: number
  /** 规格值引用键列表（按规格顺序） */
  specValueKeys?: string[]
  imageUrl?: string
}

/** 商品新增/编辑提交参数 */
export interface ProductSaveCommand {
  id?: string
  categoryId?: string
  spuCode?: string
  spuName?: string
  subtitle?: string
  brandName?: string
  originPlace?: string
  storageType?: number
  storageDesc?: string
  detailContent?: string
  publishStatus?: number
  isRecommend?: number
  /** 乐观锁版本号：编辑保存时必传 */
  version?: number
  specs?: ProductSpecSave[]
  skus?: ProductSkuSave[]
  displayImages?: string[]
  detailImages?: string[]
}
