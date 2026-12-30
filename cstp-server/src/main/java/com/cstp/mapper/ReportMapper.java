package com.cstp.mapper;

import com.cstp.entity.Report;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface ReportMapper {

    @Insert("INSERT INTO t_report (target_type, target_id, reporter_id, reason, note, status, created_at) " +
            "VALUES (#{targetType}, #{targetId}, #{reporterId}, #{reason}, #{note}, #{status}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "reportId")
    int insert(Report report);

    /** 24 小时去重：同举报人同类型同对象在 since 之后是否已有受理记录。 */
    @Select("SELECT * FROM t_report WHERE reporter_id=#{reporterId} AND target_type=#{targetType} " +
            "AND target_id=#{targetId} AND created_at >= #{since} ORDER BY created_at DESC LIMIT 1")
    Report findRecent(@Param("reporterId") Long reporterId, @Param("targetType") Integer targetType,
                      @Param("targetId") Long targetId, @Param("since") LocalDateTime since);

    @Select("SELECT * FROM t_report WHERE report_id=#{id} LIMIT 1")
    Report selectById(Long id);

    /** I27 举报处置队列：联表取举报人昵称、商品标题或被举报用户昵称，按受理时间倒序。 */
    @Select("SELECT r.report_id AS reportId, r.target_type AS targetType, r.target_id AS targetId, " +
            "r.reporter_id AS reporterId, ru.nickname AS reporterNickname, r.reason, r.note, " +
            "r.status, r.created_at AS createdAt, g.title AS goodsTitle, g.status AS goodsStatus, " +
            "g.seller AS sellerId, u.nickname AS targetNickname, u.status AS targetUserStatus " +
            "FROM t_report r " +
            "JOIN t_user ru ON ru.user_id = r.reporter_id " +
            "LEFT JOIN t_goods g ON r.target_type = 1 AND g.goods_id = r.target_id " +
            "LEFT JOIN t_user u ON r.target_type = 2 AND u.user_id = r.target_id " +
            "ORDER BY r.created_at DESC")
    List<Map<String, Object>> listQueue();

    /** 处置状态回写：1 通过 2 驳回。 */
    @Update("UPDATE t_report SET status=#{status} WHERE report_id=#{reportId} AND status=0")
    int updateStatus(@Param("reportId") Long reportId, @Param("status") int status);

    /** 全部举报计数（处置率分母）。 */
    @Select("SELECT COUNT(*) FROM t_report")
    long countAll();

    /** 已处置计数（状态 1 通过 / 2 驳回，处置率分子）。 */
    @Select("SELECT COUNT(*) FROM t_report WHERE status IN (1,2)")
    long countHandled();
}
