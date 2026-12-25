package com.ddmc.request.mall;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 消费者端商品列表查询入参（分类浏览 / 关键词搜索 / 排序）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class MallProductListReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 分类ID（包含其下级分类），为空表示全部有效分类 */
    private Long categoryId;

    /** 关键词（商品名称、副标题） */
    private String keyword;

    /** 排序：default 默认，priceAsc 价格升序，priceDesc 价格降序 */
    private String sortType;

    /** 页码，从1开始 */
    private Integer pageNum;

    /** 每页数量 */
    private Integer pageSize;
}
