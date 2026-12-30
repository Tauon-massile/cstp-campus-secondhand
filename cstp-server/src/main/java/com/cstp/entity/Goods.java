package com.cstp.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** t_goods 商品实体。 */
public class Goods {
    private Long goodsId;
    private Long seller;
    private String title;
    private String description;
    private BigDecimal price;
    private Integer condition;
    private Integer category;
    private String landmark;
    private Integer status;
    private LocalDateTime listedAt;
    private LocalDateTime bookDeadline;
    private Integer version;
    /** 下架来源：0 卖家主动下架 1 管理员强制下架（不可重新上架）。 */
    private Integer offlineSource;

    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }
    public Long getSeller() { return seller; }
    public void setSeller(Long seller) { this.seller = seller; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Integer getCondition() { return condition; }
    public void setCondition(Integer condition) { this.condition = condition; }
    public Integer getCategory() { return category; }
    public void setCategory(Integer category) { this.category = category; }
    public String getLandmark() { return landmark; }
    public void setLandmark(String landmark) { this.landmark = landmark; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getListedAt() { return listedAt; }
    public void setListedAt(LocalDateTime listedAt) { this.listedAt = listedAt; }
    public LocalDateTime getBookDeadline() { return bookDeadline; }
    public void setBookDeadline(LocalDateTime bookDeadline) { this.bookDeadline = bookDeadline; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public Integer getOfflineSource() { return offlineSource; }
    public void setOfflineSource(Integer offlineSource) { this.offlineSource = offlineSource; }
}
