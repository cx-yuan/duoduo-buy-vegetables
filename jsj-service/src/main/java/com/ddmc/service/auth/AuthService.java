package com.ddmc.service.auth;

import com.ddmc.service.dto.auth.LoginResult;
import com.ddmc.service.dto.auth.PhoneLoginCommand;
import com.ddmc.service.dto.auth.UserProfileDto;
import com.ddmc.service.dto.auth.WxLoginCommand;

/**
 * 认证业务 Service（数据库 + 编排）
 */
public interface AuthService {

    LoginResult wxLogin(WxLoginCommand command);

    void sendPhoneCode(String phone);

    LoginResult phoneLogin(PhoneLoginCommand command);

    UserProfileDto getCurrentUser(Long userId);

    void logout(String token);

    /**
     * 按 token 查询仍有效的登录会话用户 ID；不存在或已过期返回 null。
     */
    Long findActiveUserIdByToken(String token);

    /**
     * 解析当前仍有效的登录 Token 对应的用户 ID：
     * <ul>
     *     <li>以数据库登录会话（user_login_session）为权威依据，要求会话有效且未过期</li>
     *     <li>校验账号存在、未删除且状态正常（status = 1），不允许仅凭 Redis 缓存命中绕过账号状态校验</li>
     *     <li>会话失效、账号禁用/删除或历史遗留的仅存在于 Redis 的旧 Token 均返回 null，并清理残留的 Redis Token（要求重新登录）</li>
     * </ul>
     */
    Long resolveActiveUserId(String token);
}
