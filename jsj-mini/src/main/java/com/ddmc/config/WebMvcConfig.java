package com.ddmc.config;

import jakarta.annotation.Resource;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 移动端 Web MVC 配置
 *
 * <p>默认鉴权策略：拦截所有接口（/**），仅通过 {@code @NoLoginRequest} 明确放行登录、验证码等必要公开接口；
 * 后续新增业务接口时，除登录校验外还须在 Service 层校验数据归属（基于 {@code UserContext.getUserId()}），
 * 不能仅判断“是否已登录”。</p>
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Resource
    private LoginInterceptor loginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                // 默认全量鉴权：公开接口通过 @NoLoginRequest 显式声明（如 /api/auth/wx-login 等）
                .addPathPatterns("/**")
                .excludePathPatterns(
                        // 容器错误页与静态资源
                        "/error",
                        "/favicon.ico",
                        // 接口文档（开发辅助，非业务接口）
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html");
    }
}
