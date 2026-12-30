package com.cstp.entity;

/** t_goods_image 商品图片。 */
public class GoodsImage {
    private Long imageId;
    private Long goodsId;
    private String path;
    private Integer seq;

    public Long getImageId() { return imageId; }
    public void setImageId(Long imageId) { this.imageId = imageId; }
    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }
    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }
    public Integer getSeq() { return seq; }
    public void setSeq(Integer seq) { this.seq = seq; }
}
