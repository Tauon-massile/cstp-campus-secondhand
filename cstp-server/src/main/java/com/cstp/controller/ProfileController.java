package com.cstp.controller;

import com.cstp.common.BizException;
import com.cstp.common.R;
import com.cstp.common.UserContext;
import com.cstp.service.ProfileService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/** I04 查询本人资料，I05 修改资料（含头像）。 */
@RestController
@RequestMapping("/api/user/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public R<Map<String, Object>> get() {
        Long uid = UserContext.userId();
        if (uid == null) throw new BizException(1002, "登录状态已失效");
        return R.ok(profileService.getProfile(uid));
    }

    @PutMapping
    public R<Map<String, Object>> update(@RequestParam(required = false) String nickname,
                                         @RequestParam(required = false) String phone,
                                         @RequestParam(required = false) String landMark,
                                         @RequestParam(required = false) MultipartFile avatar) throws IOException {
        Long uid = UserContext.userId();
        if (uid == null) throw new BizException(1002, "登录状态已失效");
        return R.ok(profileService.updateProfile(uid, nickname, phone, landMark, avatar));
    }
}
