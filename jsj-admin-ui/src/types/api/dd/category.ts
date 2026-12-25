/** 商品分类查询参数 */
export interface CategoryQueryParams {
  /** 分类名称（模糊匹配） */
  categoryName?: string
  /** 状态：0停用 1启用 */
  status?: string | number
}

/** 商品分类信息 */
export interface DdProductCategory {
  /** 分类ID（雪花ID，字符串传递避免精度丢失） */
  id?: string
  /** 父分类ID，0为根分类 */
  parentId?: string
  /** 分类编码 */
  categoryCode?: string
  /** 分类名称 */
  categoryName?: string
  /** 分类图标相对路径 */
  iconUrl?: string
  /** 排序 */
  sortOrder?: number
  /** 状态：0停用 1启用 */
  status?: number
  /** 创建人 */
  createBy?: string
  /** 创建时间 */
  createTime?: string
  /** 更新时间 */
  updateTime?: string
  /** 子分类（前端树形结构） */
  children?: DdProductCategory[]
}
