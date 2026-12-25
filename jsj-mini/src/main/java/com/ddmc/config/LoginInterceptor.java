package com.ddmc.config;

import com.ddmc.common.NoLoginRequest;
import com.ddmc.common.TokenUtil;
import com.ddmc.common.UserContext;
import com.ddmc.service.auth.AuthService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录拦截：统一交由 AuthService.resolveActiveUserId 校验登录会话有效性与账号状态。
 * <p>不再以 Redis 缓存命中作为放行依据：每次请求都会校验数据库登录会话有效、账号未删除且状态正常，
 * 账号被禁用或会话失效后立即拒绝访问。</p>
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Resource
    private AuthService authService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        NoLoginRequest methodAnnotation = handlerMethod.getMethodAnnotation(NoLoginRequest.class);
        NoLoginRequest classAnnotation = handlerMethod.getBeanType().getAnnotation(NoLoginRequest.class);
        if (methodAnnotation != null || classAnnotation != null) {
            return true;
        }

        String token = TokenUtil.resolveFrom(request);
        if (token == null || token.isEmpty()) {
            sendUnauthorized(response, "未登录");
            return false;
        }

        Long userId = authService.resolveActiveUserId(token);
        if (userId == null) {
            sendUnauthorized(response, "登录已失效或账号已被禁用，请重新登录");
            return false;
        }

        UserContext.setUserId(userId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private void sendUnauthorized(HttpServletResponse response, String message) throws Exception {
        response.setStatus(401);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"message\":\"" + message + "\"}");
    }
}
