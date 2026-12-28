package com.ddmc.controller;

import com.ddmc.common.Result;
import com.ddmc.common.UserContext;
import com.ddmc.exception.ServiceException;
import com.ddmc.request.user.UpdateProfileReq;
import com.ddmc.response.auth.CurrentUserResp;
import com.ddmc.service.auth.UserProfileService;
import com.ddmc.service.dto.auth.UpdateProfileCommand;
import com.ddmc.service.dto.auth.UserProfileDto;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 消费者个人中心（C15）：个人资料查询/修改、头像上传
 *
 * <p>默认鉴权拦截（需登录），当前消费者身份统一取自 UserContext，不接收客户端指定的用户ID；
 * 仅允许修改昵称、个人简介与头像，手机号仅脱敏展示，不支持换绑/注销/密码登录。</p>
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Resource
    private UserProfileService userProfileService;

    /**
     * 查询当前登录消费者个人资料（含脱敏手机号）
     */
    @GetMapping("/profile")
    public Result<CurrentUserResp> profile() {
        return Result.ok(toResp(userProfileService.getProfile(requireUserId())));
    }

    /**
     * 修改当前登录消费者昵称与个人简介
     */
    @PutMapping("/profile")
    public Result<CurrentUserResp> updateProfile(@Valid @RequestBody UpdateProfileReq req) {
        Long userId = requireUserId();
        if (req == null) {
            throw new ServiceException("个人资料参数不能为空");
        }
        UpdateProfileCommand command = new UpdateProfileCommand();
        command.setNickname(req.getNickname());
        command.setBio(req.getBio());
        return Result.ok(toResp(userProfileService.updateProfile(userId, command)));
    }

    /**
     * 上传并更新当前登录消费者头像（单张最大2MB，仅 jpg/jpeg/png/gif/bmp，校验真实图片内容与像素尺寸）
     */
    @PostMapping("/avatar")
    public Result<CurrentUserResp> uploadAvatar(@RequestParam("file") MultipartFile file) {
        Long userId = requireUserId();
        if (file == null || file.isEmpty()) {
            throw new ServiceException("请选择要上传的头像图片");
        }
        try {
            return Result.ok(toResp(userProfileService.updateAvatar(userId, file.getOriginalFilename(), file.getBytes())));
        } catch (IOException e) {
            throw new ServiceException("头像图片读取失败，请重试");
        }
    }

    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new ServiceException("未登录", 401);
        }
        return userId;
    }

    private CurrentUserResp toResp(UserProfileDto dto) {
        CurrentUserResp resp = new CurrentUserResp();
        resp.setUserId(dto.getUserId());
        resp.setNickname(dto.getNickname());
        resp.setAvatar(dto.getAvatar());
        resp.setBio(dto.getBio());
        resp.setMaskedPhone(dto.getMaskedPhone());
        return resp;
    }
}
