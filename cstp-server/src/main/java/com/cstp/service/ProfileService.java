package com.cstp.service;

import com.cstp.common.BizException;
import com.cstp.entity.User;
import com.cstp.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * U03 资料服务：I04 查询本人资料与信用分；I05 修改昵称、手机号摘要、默认地标与头像。
 * 学号、邮箱、口令不接受修改；手机号只存 SHA-256 摘要，不回显明文。
 */
@Service
public class ProfileService {

    /** M1 阶段地标编码集合 P01-P08，后续改由 t_dict 字典校验。 */
    private static final Set<String> LAND_MARKS =
            Set.of("P01", "P02", "P03", "P04", "P05", "P06", "P07", "P08");

    private final UserMapper userMapper;
    private final Path avatarDir;

    public ProfileService(UserMapper userMapper,
                          @Value("${cstp.upload.avatar-dir}") String avatarDir) {
        this.userMapper = userMapper;
        this.avatarDir = Path.of(avatarDir);
    }

    /** I04 本人资料。 */
    public Map<String, Object> getProfile(Long userId) {
        User u = userMapper.selectById(userId);
        if (u == null) throw new BizException(1002, "登录状态已失效，请重新登录");
        Map<String, Object> m = new HashMap<>();
        m.put("userId", u.getUserId());
        m.put("nickname", u.getNickname());
        m.put("avatar", u.getAvatar());
        m.put("landMark", u.getLandMark());
        m.put("credit", u.getCredit());
        m.put("role", u.getRole());
        m.put("status", u.getStatus());
        m.put("phoneBound", u.getPhoneHash() != null && !u.getPhoneHash().isBlank());
        return m;
    }

    /** I05 修改资料，返回最新资料。头像可空。 */
    public Map<String, Object> updateProfile(Long userId, String nickname, String phone,
                                              String landMark, MultipartFile avatar) throws IOException {
        User u = userMapper.selectById(userId);
        if (u == null) throw new BizException(1002, "登录状态已失效，请重新登录");

        Map<String, String> errors = new HashMap<>();
        // 昵称 2-12 字、敏感词
        String nick = nickname == null ? u.getNickname() : nickname.trim();
        if (nick.length() < 2 || nick.length() > 12) {
            errors.put("nickname", "昵称应为2至12字");
        }
        // 手机号：可空，非空须11位1开头；仅存摘要
        String phoneHash = u.getPhoneHash();
        if (phone != null && !phone.isBlank()) {
            if (!phone.matches("1\\d{10}")) {
                errors.put("phone", "手机号应为11位且以1开头");
            } else {
                phoneHash = sha256Hex(phone);
            }
        }
        // 地标：可空，非空须为字典内编码
        String mark = landMark == null ? u.getLandMark() : landMark.trim();
        if (mark != null && !mark.isBlank() && !LAND_MARKS.contains(mark)) {
            errors.put("landMark", "地标编码非法");
        }
        if (!errors.isEmpty()) throw new BizException(errors);

        // 头像：JPEG/PNG ≤2MB，转 JPEG 按用户编号命名落盘
        String avatarPath = u.getAvatar();
        if (avatar != null && !avatar.isEmpty()) {
            avatarPath = saveAvatar(userId, avatar);
        }

        userMapper.updateProfile(userId, nick, phoneHash, mark, avatarPath);
        return getProfile(userId);
    }

    private String saveAvatar(Long userId, MultipartFile file) throws IOException {
        String type = file.getContentType();
        long size = file.getSize();
        if (size > 2 * 1024 * 1024) {
            throw new BizException(Map.of("avatar", "头像不得超过2MB"));
        }
        boolean jpeg = "image/jpeg".equals(type) || "image/jpg".equals(type);
        boolean png = "image/png".equals(type);
        if (!jpeg && !png) {
            throw new BizException(Map.of("avatar", "头像仅支持JPEG或PNG格式"));
        }
        Files.createDirectories(avatarDir);
        BufferedImage src = ImageIO.read(file.getInputStream());
        if (src == null) {
            throw new BizException(Map.of("avatar", "图片格式无法识别"));
        }
        Path target = avatarDir.resolve(userId + ".jpg");
        ImageIO.write(src, "jpg", target.toFile());
        return "/upload/avatar/" + userId + ".jpg";
    }

    private static String sha256Hex(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(text.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("摘要计算失败", e);
        }
    }
}
