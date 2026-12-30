package com.cstp.entity;

/** t_meet_slot 可面交时段。 */
public class MeetSlot {
    private Long slotId;
    private Long goodsId;
    private Integer weekdayType;
    private String startTime;
    private String endTime;
    private Integer seq;

    public Long getSlotId() { return slotId; }
    public void setSlotId(Long slotId) { this.slotId = slotId; }
    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }
    public Integer getWeekdayType() { return weekdayType; }
    public void setWeekdayType(Integer weekdayType) { this.weekdayType = weekdayType; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public Integer getSeq() { return seq; }
    public void setSeq(Integer seq) { this.seq = seq; }
}
