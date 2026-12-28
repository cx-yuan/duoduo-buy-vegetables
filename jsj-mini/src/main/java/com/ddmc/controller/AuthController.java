package com.ddmc.controller;

import com.ddmc.common.NoLoginRequest;
import com.ddmc.common.Result;
import com.ddmc.common.TokenUtil;
import com.ddmc.common.UserContext;
import com.ddmc.exception.ServiceException;
import com.ddmc.request.auth.PhoneLoginReq;
import com.ddmc.request.auth.SendCodeReq;
import com.ddmc.request.auth.WxLoginReq;
import com.ddmc.response.auth.CurrentUserResp;
import com.ddmc.response.auth.PhoneLoginResp;
import com.ddmc.response.auth.WxLoginResp;
import com.ddmc.service.auth.AuthService;
import com.ddmc.service.dto.auth.LoginResult;
import com.ddmc.service.dto.auth.PhoneLoginCommand;
import com.ddmc.service.dto.auth.UserProfileDto;
import com.ddmc.service.dto.auth.WxLoginCommand;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证相关接口 — 登录 / 当前用户 / 退出
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Resource
    private AuthService authService;

    @NoLoginRequest
    @PostMapping("/wx-login")
    public Result<WxLoginResp> wxLogin(@Valid @RequestBody WxLoginReq req, HttpServletRequest request) {
        WxLoginCommand command = new WxLoginCommand();
        command.setCode(req.getCode());
        command.setNickname(req.getNickname());
        command.setAvatar(req.getAvatar());
        command.setDeviceType(resolveDeviceType(request));
        command.setClientIp(resolveClientIp(request));
        return Result.ok(toWxLoginResp(authService.wxLogin(command)));
    }

    @NoLoginRequest
    @PostMapping("/send-code")
    public Result<Void> sendCode(@Valid @RequestBody SendCodeReq req) {
        authService.sendPhoneCode(req.getPhone());
        return Result.ok();
    }

    @NoLoginRequest
    @PostMapping("/phone-login")
    public Result<PhoneLoginResp> phoneLogin(@Valid @RequestBody PhoneLoginReq req, HttpServletRequest request) {
        PhoneLoginCommand command = new PhoneLoginCommand();
        command.setPhone(req.getPhone());
        command.setCode(req.getCode());
        command.setDeviceType(resolveDeviceType(request));
        command.setClientIp(resolveClientIp(request));
        return Result.ok(toPhoneLoginResp(authService.phoneLogin(command)));
    }

    @PostMapping("/current-user")
    public Result<CurrentUserResp> currentUser() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new ServiceException("未登录", 401);
        }
        return Result.ok(toCurrentUserResp(authService.getCurrentUser(userId)));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String token = TokenUtil.resolveFrom(request);
        authService.logout(token);
        return Result.ok();
    }

    /**
     * 设备类型：优先取客户端请求头 X-Client-Type，默认 mini
     */
    private String resolveDeviceType(HttpServletRequest request) {
        String clientType = request.getHeader("X-Client-Type");
        return StringUtils.hasText(clientType) ? clientType.trim() : "mini";
    }

    /**
     * 客户端IP：优先取 X-Forwarded-For 第一个地址
     */
    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            int index = forwarded.indexOf(',');
            return (index > 0 ? forwarded.substring(0, index) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }

    private WxLoginResp toWxLoginResp(LoginResult result) {
        WxLoginResp resp = new WxLoginResp();
        resp.setToken(result.getToken());
        resp.setUserId(result.getUserId());
        resp.setNickname(result.getNickname());
        resp.setAvatar(result.getAvatar());
        return resp;
    }

    private PhoneLoginResp toPhoneLoginResp(LoginResult result) {
        PhoneLoginResp resp = new PhoneLoginResp();
        resp.setToken(result.getToken());
        resp.setUserId(result.getUserId());
        resp.setNickname(result.getNickname());
        resp.setAvatar(result.getAvatar());
        return resp;
    }

    private CurrentUserResp toCurrentUserResp(UserProfileDto dto) {
        CurrentUserResp resp = new CurrentUserResp();
        resp.setUserId(dto.getUserId());
        resp.setNickname(dto.getNickname());
        resp.setAvatar(dto.getAvatar());
        resp.setBio(dto.getBio());
        resp.setMaskedPhone(dto.getMaskedPhone());
        return resp;
    }
}
