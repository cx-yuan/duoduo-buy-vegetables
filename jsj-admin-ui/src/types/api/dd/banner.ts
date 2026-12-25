/** 轮播图列表查询参数 */
export interface BannerQueryParams {
  pageNum?: number
  pageSize?: number
  /** 标题 */
  title?: string
  /** 跳转类型：0不跳转 1商品详情 2商品分类 */
  jumpType?: string | number
  /** 状态：0停用 1启用 */
  status?: string | number
}

/** 轮播图列表行 / 详情 */
export interface BannerListVo {
  id?: string
  title?: string
  imageUrl?: string
  jumpType?: number
  targetId?: string
  targetName?: string
  targetValid?: boolean
  sortOrder?: number
  status?: number
  createTime?: string
  updateTime?: string
}

/** 轮播图新增/编辑入参 */
export interface BannerSaveCommand {
  id?: string
  title?: string
  imageUrl?: string
  jumpType?: number
  targetId?: string
  sortOrder?: number
  status?: number
}

/** 轮播图启停入参 */
export interface BannerStatusCommand {
  id?: string
  status?: number
}

/** 轮播图跳转目标选项 */
export interface BannerTargetOptionVo {
  id?: string
  name?: string
  code?: string
}
