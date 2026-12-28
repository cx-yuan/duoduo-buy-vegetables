package com.ddmc.framework.web.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.ddmc.common.constant.CacheConstants;
import com.ddmc.common.constant.Constants;
import com.ddmc.common.constant.UserConstants;
import com.ddmc.common.enums.UserStatus;
import com.ddmc.system.mapper.SysUserMapper;
import com.ddmc.system.model.SysUser;
import com.ddmc.system.model.LoginUser;
import com.ddmc.common.core.redis.RedisCache;
import com.ddmc.common.utils.ServletUtils;
import com.ddmc.common.utils.StringUtils;
import com.ddmc.common.utils.http.UserAgentUtils;
import com.ddmc.common.utils.ip.AddressUtils;
import com.ddmc.common.utils.ip.IpUtils;
import com.ddmc.common.utils.uuid.IdUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * token验证处理
 */
@Component
public class TokenService
{
    private static final Logger log = LoggerFactory.getLogger(TokenService.class);

    @Value("${token.header}")
    private String header;

    @Value("${token.secret}")
    private String secret;

    @Value("${token.expireTime}")
    private int expireTime;

    protected static final long MILLIS_SECOND = 1000;

    protected static final long MILLIS_MINUTE = 60 * MILLIS_SECOND;

    private static final Long MILLIS_MINUTE_TWENTY = 20 * 60 * 1000L;

    /** 缓存 SecretKey，避免每次请求都重新派生 */
    private SecretKey signingKey;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private SysUserMapper userMapper;

    /**
     * 初始化签名密钥：
     * HS512 要求 ≥64 字节。若配置的 secret 不够长，走 SHA-512 派生一个安全长度的密钥，
     * 避免启动即抛 WeakKeyException，同时提供足够熵。
     * 生产环境务必通过 JWT_SECRET 环境变量注入 ≥64 字节的随机字符串。
     */
    @PostConstruct
    private void initKey()
    {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("token.secret 未配置");
        }
        byte[] raw = secret.getBytes(StandardCharsets.UTF_8);
        if (raw.length < 64) {
            log.warn("JWT secret 长度不足 64 字节，已自动 SHA-512 派生；生产环境请通过环境变量 JWT_SECRET 注入强密钥");
            try {
                raw = MessageDigest.getInstance("SHA-512").digest(raw);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("派生 JWT 密钥失败", e);
            }
        }
        this.signingKey = Keys.hmacShaKeyFor(raw);
    }

    public LoginUser getLoginUser(HttpServletRequest request)
    {
        String token = getToken(request);
        if (StringUtils.isEmpty(token)) {
            return null;
        }
        try
        {
            Claims claims = parseToken(token);
            String uuid = (String) claims.get(Constants.LOGIN_USER_KEY);
            String userKey = getTokenKey(uuid);
            LoginUser loginUser = redisCache.getCacheObject(userKey);
            if (loginUser == null)
            {
                return null;
            }
            // 每次鉴权校验账号有效性（未删除且状态正常）：已停用账号（如停用团长）即使会话残留或被并发续期也无法继续访问
            if (!isAccountActive(loginUser))
            {
                redisCache.deleteObject(userKey);
                return null;
            }
            return loginUser;
        }
        catch (ExpiredJwtException e)
        {
            log.warn("token 已过期");
        }
        catch (JwtException e)
        {
            log.warn("token 解析失败: {}", e.getMessage());
        }
        catch (Exception e)
        {
            log.error("获取用户信息异常", e);
        }
        return null;
    }

    public void setLoginUser(LoginUser loginUser)
    {
        if (StringUtils.isNotNull(loginUser) && StringUtils.isNotEmpty(loginUser.getToken()))
        {
            refreshToken(loginUser);
        }
    }

    public void delLoginUser(String token)
    {
        if (StringUtils.isNotEmpty(token))
        {
            String userKey = getTokenKey(token);
            redisCache.deleteObject(userKey);
        }
    }

    /**
     * 按用户ID清除其全部已签发的登录会话（用于停用账号后立即使已签发Token失效）
     *
     * @param userId 用户ID
     */
    public void delLoginUserByUserId(Long userId)
    {
        if (userId == null)
        {
            return;
        }
        Collection<String> keys = redisCache.keys(CacheConstants.LOGIN_TOKEN_KEY + "*");
        if (keys == null || keys.isEmpty())
        {
            return;
        }
        for (String key : keys)
        {
            Object cached = redisCache.getCacheObject(key);
            if (cached instanceof LoginUser loginUser && userId.equals(loginUser.getUserId()))
            {
                redisCache.deleteObject(key);
            }
        }
    }

    /**
     * 清除指定用户除当前会话外的其他登录会话（用于修改密码后使其他终端重新登录）
     *
     * @param userId    用户ID
     * @param keepToken 保留的当前会话 token（uuid）
     */
    public void delOtherLoginUsers(Long userId, String keepToken)
    {
        if (userId == null)
        {
            return;
        }
        Collection<String> keys = redisCache.keys(CacheConstants.LOGIN_TOKEN_KEY + "*");
        if (keys == null || keys.isEmpty())
        {
            return;
        }
        for (String key : keys)
        {
            Object cached = redisCache.getCacheObject(key);
            if (cached instanceof LoginUser loginUser && userId.equals(loginUser.getUserId())
                    && (StringUtils.isEmpty(keepToken) || !keepToken.equals(loginUser.getToken())))
            {
                redisCache.deleteObject(key);
            }
        }
    }

    public String createToken(LoginUser loginUser)
    {
        String token = IdUtils.fastUUID();
        loginUser.setToken(token);
        setUserAgent(loginUser);
        loginUser.setLoginTime(System.currentTimeMillis());
        loginUser.setExpireTime(loginUser.getLoginTime() + expireTime * MILLIS_MINUTE);
        // 登录时创建新会话（无条件写入）
        redisCache.setCacheObject(getTokenKey(token), loginUser, expireTime, TimeUnit.MINUTES);

        Map<String, Object> claims = Map.of(
                Constants.LOGIN_USER_KEY, token,
                Constants.JWT_USERNAME, loginUser.getUsername() == null ? "" : loginUser.getUsername());
        return createToken(claims);
    }

    public void verifyToken(LoginUser loginUser)
    {
        long expireTime = loginUser.getExpireTime();
        long currentTime = System.currentTimeMillis();
        if (expireTime - currentTime <= MILLIS_MINUTE_TWENTY)
        {
            refreshToken(loginUser);
        }
    }

    /**
     * 刷新/续期已有会话：仅在 Redis 中该会话仍存在时写入，
     * 防止已撤销（停用/退出/踢下线）的旧 Token 被并发请求或权限刷新重新写回而“复活”。
     */
    public void refreshToken(LoginUser loginUser)
    {
        loginUser.setLoginTime(System.currentTimeMillis());
        loginUser.setExpireTime(loginUser.getLoginTime() + expireTime * MILLIS_MINUTE);
        String userKey = getTokenKey(loginUser.getToken());
        redisCache.setCacheObjectIfPresent(userKey, loginUser, expireTime, TimeUnit.MINUTES);
    }

    /**
     * 校验缓存会话对应的后台账号是否仍有效（未删除且状态正常）
     */
    private boolean isAccountActive(LoginUser loginUser)
    {
        if (loginUser == null || loginUser.getUserId() == null)
        {
            return false;
        }
        SysUser dbUser = userMapper.selectUserById(loginUser.getUserId());
        return dbUser != null
                && !UserStatus.DELETED.getCode().equals(dbUser.getDelFlag())
                && UserConstants.NORMAL.equals(dbUser.getStatus());
    }

    public void setUserAgent(LoginUser loginUser)
    {
        String userAgent = ServletUtils.getRequest().getHeader("User-Agent");
        String ip = IpUtils.getIpAddr();
        loginUser.setIpaddr(ip);
        loginUser.setLoginLocation(AddressUtils.getRealAddressByIP(ip));
        loginUser.setBrowser(UserAgentUtils.getBrowser(userAgent));
        loginUser.setOs(UserAgentUtils.getOperatingSystem(userAgent));
    }

    /**
     * 从数据声明生成令牌 — 带 issuedAt + expiration，不再完全依赖 Redis 注销
     */
    private String createToken(Map<String, Object> claims)
    {
        long now = System.currentTimeMillis();
        Date issuedAt = new Date(now);
        // JWT 本体过期时间比 Redis 略长，保证 refreshToken 场景下旧 token 仍可验签
        Date expiresAt = new Date(now + (expireTime + 30L) * MILLIS_MINUTE);
        return Jwts.builder()
                .claims(claims)
                .issuedAt(issuedAt)
                .expiration(expiresAt)
                .signWith(signingKey, Jwts.SIG.HS512)
                .compact();
    }

    private Claims parseToken(String token)
    {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String getUsernameFromToken(String token)
    {
        Claims claims = parseToken(token);
        // 用户名存在 JWT_USERNAME claim 里，不是 subject
        Object name = claims.get(Constants.JWT_USERNAME);
        return name == null ? null : name.toString();
    }

    private String getToken(HttpServletRequest request)
    {
        String token = request.getHeader(header);
        if (StringUtils.isNotEmpty(token) && token.startsWith(Constants.TOKEN_PREFIX))
        {
            token = token.replace(Constants.TOKEN_PREFIX, "");
        }
        return token;
    }

    private String getTokenKey(String uuid)
    {
        return CacheConstants.LOGIN_TOKEN_KEY + uuid;
    }
}
