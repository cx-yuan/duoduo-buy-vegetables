package com.ddmc.request.favorite;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 商品收藏/取消收藏入参
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class FavoriteSpuReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 商品SPU ID */
    private Long spuId;
}
