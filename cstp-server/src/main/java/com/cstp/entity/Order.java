package com.cstp.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** t_order 订单实体。 */
public class Order {
    private Long orderId;
    private Long buyerId;
    private Long sellerId;
    private Long goodsId;
    private LocalDate meetDate;
    private Integer slotSeq;
    private String landmark;
    private Integer status;
    private Integer closeReason;
    private String remark;
    private Integer changeCount;
    private LocalDateTime createdAt;
    private LocalDateTime sellerRespondAt;
    private LocalDateTime buyerConfirmAt;
    private LocalDateTime finishedAt;
    private LocalDateTime closedAt;

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getBuyerId() { return buyerId; }
    public void setBuyerId(Long buyerId) { this.buyerId = buyerId; }
    public Long getSellerId() { return sellerId; }
    public void setSellerId(Long sellerId) { this.sellerId = sellerId; }
    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }
    public LocalDate getMeetDate() { return meetDate; }
    public void setMeetDate(LocalDate meetDate) { this.meetDate = meetDate; }
    public Integer getSlotSeq() { return slotSeq; }
    public void setSlotSeq(Integer slotSeq) { this.slotSeq = slotSeq; }
    public String getLandmark() { return landmark; }
    public void setLandmark(String landmark) { this.landmark = landmark; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public Integer getCloseReason() { return closeReason; }
    public void setCloseReason(Integer closeReason) { this.closeReason = closeReason; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Integer getChangeCount() { return changeCount; }
    public void setChangeCount(Integer changeCount) { this.changeCount = changeCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getSellerRespondAt() { return sellerRespondAt; }
    public void setSellerRespondAt(LocalDateTime sellerRespondAt) { this.sellerRespondAt = sellerRespondAt; }
    public LocalDateTime getBuyerConfirmAt() { return buyerConfirmAt; }
    public void setBuyerConfirmAt(LocalDateTime buyerConfirmAt) { this.buyerConfirmAt = buyerConfirmAt; }
    public LocalDateTime getFinishedAt() { return finishedAt; }
    public void setFinishedAt(LocalDateTime finishedAt) { this.finishedAt = finishedAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
}
