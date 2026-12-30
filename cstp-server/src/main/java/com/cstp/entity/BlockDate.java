package com.cstp.entity;

import java.time.LocalDate;

/** t_block_date 排除日期。 */
public class BlockDate {
    private Long blockId;
    private Long goodsId;
    private LocalDate blockDate;

    public Long getBlockId() { return blockId; }
    public void setBlockId(Long blockId) { this.blockId = blockId; }
    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }
    public LocalDate getBlockDate() { return blockDate; }
    public void setBlockDate(LocalDate blockDate) { this.blockDate = blockDate; }
}
