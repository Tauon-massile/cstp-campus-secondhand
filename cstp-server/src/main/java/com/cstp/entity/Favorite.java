package com.cstp.entity;

import java.time.LocalDateTime;

/** t_favorite 收藏关系实体。 */
public class Favorite {
    private Long favId;
    private Long userId;
    private Long goodsId;
    private LocalDateTime createdAt;

    public Long getFavId() { return favId; }
    public void setFavId(Long favId) { this.favId = favId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
