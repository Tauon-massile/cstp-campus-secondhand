package com.cstp.mapper;

import com.cstp.entity.User;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface UserMapper {

    @Select("SELECT * FROM t_user WHERE student_no = #{studentNo} LIMIT 1")
    User selectByStudentNo(String studentNo);

    @Select("SELECT * FROM t_user WHERE email = #{email} LIMIT 1")
    User selectByEmail(String email);

    @Select("SELECT * FROM t_user WHERE user_id = #{userId} LIMIT 1")
    User selectById(Long userId);

    @Insert("INSERT INTO t_user (student_no, email, nickname, password_hash, credit, role, status, register_time) " +
            "VALUES (#{studentNo}, #{email}, #{nickname}, #{passwordHash}, 60.00, 0, 0, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "userId")
    int insert(User user);

    @Update("UPDATE t_user SET nickname = #{nickname}, phone_hash = #{phoneHash}, " +
            "land_mark = #{landMark}, avatar = #{avatar} WHERE user_id = #{userId}")
    int updateProfile(@Param("userId") Long userId, @Param("nickname") String nickname,
                      @Param("phoneHash") String phoneHash, @Param("landMark") String landMark,
                      @Param("avatar") String avatar);

    @Update("UPDATE t_user SET last_login_time = #{time} WHERE user_id = #{userId}")
    int updateLastLogin(@Param("userId") Long userId, @Param("time") LocalDateTime time);

    /** U20 写回信用分字段，不改用户状态；仅写本字段，归属 U20。 */
    @Update("UPDATE t_user SET credit = #{credit} WHERE user_id = #{userId}")
    int updateCredit(@Param("userId") Long userId, @Param("credit") java.math.BigDecimal credit);

    /** 后台用户列表（只读），按注册时间倒序。 */
    @Select("SELECT user_id AS userId, student_no AS studentNo, email, nickname, land_mark AS landMark, " +
            "credit, role, status, register_time AS registerTime FROM t_user ORDER BY user_id")
    List<Map<String, Object>> listAll();

    /** 账号状态回写：0 正常 1 封禁 2 注销（U21 处置出口）。 */
    @Update("UPDATE t_user SET status=#{status} WHERE user_id=#{userId}")
    int updateStatus(@Param("userId") Long userId, @Param("status") int status);

    /** 注销匿名化：清空联系方式与头像，昵称置匿名占位；学号邮箱保留以约束唯一。 */
    @Update("UPDATE t_user SET nickname=#{anonymous}, phone_hash=NULL, avatar=NULL, land_mark=NULL " +
            "WHERE user_id=#{userId}")
    int anonymize(@Param("userId") Long userId, @Param("anonymous") String anonymous);
}
