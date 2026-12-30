package com.cstp.mapper;

import com.cstp.entity.Goods;
import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface GoodsMapper {

    @Insert("INSERT INTO t_goods (seller, title, description, price, `condition`, category, landmark, status, listed_at, book_deadline, version) " +
            "VALUES (#{seller}, #{title}, #{description}, #{price}, #{condition}, #{category}, #{landmark}, 0, #{listedAt}, #{bookDeadline}, 0)")
    @Options(useGeneratedKeys = true, keyProperty = "goodsId")
    int insert(Goods goods);

    @Select("SELECT * FROM t_goods WHERE goods_id = #{id} LIMIT 1")
    Goods selectById(Long id);

    /** 编辑可改字段：标题、描述、价格、成色、分类（面交地点不改）。 */
    @Update("UPDATE t_goods SET title=#{title}, description=#{description}, price=#{price}, " +
            "`condition`=#{condition}, category=#{category} WHERE goods_id=#{goodsId} AND seller=#{seller} AND status=0")
    int updateEditable(Goods goods);

    @Update("UPDATE t_goods SET status=#{status}, version=version+1 WHERE goods_id=#{goodsId}")
    int updateStatus(@Param("goodsId") Long goodsId, @Param("status") int status);

    /** 管理员强制下架：置已下架并标记 offline_source=1，卖家不可重新上架。 */
    @Update("UPDATE t_goods SET status=2, offline_source=1, version=version+1 WHERE goods_id=#{goodsId}")
    int markAdminOffline(@Param("goodsId") Long goodsId);

    /** 后台商品管理列表（只读），联表卖家昵称，按上架时间倒序。 */
    @Select("SELECT g.goods_id AS goodsId, g.seller, g.title, g.price, g.`condition` AS cond, g.category, " +
            "g.landmark, g.status, g.offline_source AS offlineSource, g.listed_at AS listedAt, " +
            "u.nickname AS sellerNickname " +
            "FROM t_goods g LEFT JOIN t_user u ON u.user_id = g.seller " +
            "ORDER BY g.listed_at DESC")
    List<Map<String, Object>> listAllAdmin();

    /** 卖家自有商品列表（只读），按上架时间倒序，含下架来源。 */
    @Select("SELECT goods_id AS goodsId, seller, title, description, price, `condition` AS cond, category, " +
            "landmark, status, offline_source AS offlineSource, listed_at AS listedAt, book_deadline AS bookDeadline " +
            "FROM t_goods WHERE seller=#{sellerId} ORDER BY listed_at DESC")
    List<Map<String, Object>> listBySeller(Long sellerId);

    /**
     * U15 锁货：以商品编号、在售状态与当前版本号为条件，把商品置为已预订（4）并递增版本号；
     * 影响行数 1 才继续建单，0 即并发冲突。状态条件保证同一商品同时只有一单能锁住。
     */
    @Update("UPDATE t_goods SET status=4, version=version+1 " +
            "WHERE goods_id=#{goodsId} AND status=0 AND version=#{version}")
    int claimByVersion(@Param("goodsId") Long goodsId, @Param("version") int version);

    @Delete("DELETE FROM t_goods WHERE goods_id=#{goodsId}")
    int deleteById(Long goodsId);

    /** 解锁：仅当商品处于已预订（4）时恢复在售，避免把已售出或已下架的商品误改回在售。 */
    @Update("UPDATE t_goods SET status=0, version=version+1 WHERE goods_id=#{goodsId} AND status=4")
    int unlockIfLocked(@Param("goodsId") Long goodsId);

    /** 在售商品计数（U22 在售量统计，只读）。 */
    @Select("SELECT COUNT(*) FROM t_goods WHERE status=0")
    long countOnSale();

    /** U08 扫描：在售且已过可预约截止。 */
    @Select("SELECT * FROM t_goods WHERE status=0 AND book_deadline < #{now}")
    List<Goods> listExpired(LocalDateTime now);

    /** U09 检索：仅在售，条件组合、排序、分页。 */
    @Select("<script>" +
            "SELECT goods_id, seller, title, description, price, `condition`, category, landmark, status, listed_at, book_deadline " +
            "FROM t_goods WHERE status=0 " +
            "<if test='category != null'> AND category=#{category}</if>" +
            "<if test='condition != null'> AND `condition`=#{condition}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND (title LIKE CONCAT('%',#{keyword},'%') OR description LIKE CONCAT('%',#{keyword},'%'))</if>" +
            "<if test='priceMin != null'> AND price &gt;= #{priceMin}</if>" +
            "<if test='priceMax != null'> AND price &lt;= #{priceMax}</if>" +
            " ORDER BY " +
            "<choose>" +
            "<when test='sort==\"price_asc\"'> price ASC</when>" +
            "<when test='sort==\"price_desc\"'> price DESC</when>" +
            "<when test='sort==\"publish_asc\"'> listed_at ASC</when>" +
            "<otherwise> listed_at DESC</otherwise>" +
            "</choose>" +
            " LIMIT #{offset}, #{size}" +
            "</script>")
    List<Goods> search(@Param("category") Integer category, @Param("condition") Integer condition,
                       @Param("keyword") String keyword, @Param("priceMin") BigDecimal priceMin,
                       @Param("priceMax") BigDecimal priceMax, @Param("sort") String sort,
                       @Param("offset") int offset, @Param("size") int size);

    /** U09 检索总数（与 search 同条件，不含分页）。 */
    @Select("<script>" +
            "SELECT COUNT(*) FROM t_goods WHERE status=0 " +
            "<if test='category != null'> AND category=#{category}</if>" +
            "<if test='condition != null'> AND `condition`=#{condition}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND (title LIKE CONCAT('%',#{keyword},'%') OR description LIKE CONCAT('%',#{keyword},'%'))</if>" +
            "<if test='priceMin != null'> AND price &gt;= #{priceMin}</if>" +
            "<if test='priceMax != null'> AND price &lt;= #{priceMax}</if>" +
            "</script>")
    long countSearch(@Param("category") Integer category, @Param("condition") Integer condition,
                     @Param("keyword") String keyword, @Param("priceMin") BigDecimal priceMin,
                     @Param("priceMax") BigDecimal priceMax);
}
