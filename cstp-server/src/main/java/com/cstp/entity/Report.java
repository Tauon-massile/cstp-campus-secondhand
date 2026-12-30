package com.cstp.entity;

import java.time.LocalDateTime;

/** t_report 举报受理实体，对象以类型加编号弱引用，不设外键。 */
public class Report {
    private Long reportId;
    private Integer targetType;
    private Long targetId;
    private Long reporterId;
    private Integer reason;
    private String note;
    private Integer status;
    private LocalDateTime createdAt;

    public Long getReportId() { return reportId; }
    public void setReportId(Long reportId) { this.reportId = reportId; }
    public Integer getTargetType() { return targetType; }
    public void setTargetType(Integer targetType) { this.targetType = targetType; }
    public Long getTargetId() { return targetId; }
    public void setTargetId(Long targetId) { this.targetId = targetId; }
    public Long getReporterId() { return reporterId; }
    public void setReporterId(Long reporterId) { this.reporterId = reporterId; }
    public Integer getReason() { return reason; }
    public void setReason(Integer reason) { this.reason = reason; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
