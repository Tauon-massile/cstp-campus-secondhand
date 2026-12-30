package com.cstp.entity;

import java.time.LocalDateTime;

/** t_oper_log 后台操作日志实体，仅记元数据，不落请求体原文。 */
public class OperLog {
    private Long logId;
    private Long operatorId;
    private String action;
    private String target;
    private Integer result;
    private LocalDateTime createdAt;

    public Long getLogId() { return logId; }
    public void setLogId(Long logId) { this.logId = logId; }
    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(Long operatorId) { this.operatorId = operatorId; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target; }
    public Integer getResult() { return result; }
    public void setResult(Integer result) { this.result = result; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
