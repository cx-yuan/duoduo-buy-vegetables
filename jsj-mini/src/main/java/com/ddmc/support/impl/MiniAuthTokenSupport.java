package com.ddmc.support.impl;

import com.ddmc.common.cachekey.user.NewUserLockCacheKey;
import com.ddmc.common.cachekey.user.SmsCodeCacheKey;
import com.ddmc.common.cachekey.user.SmsSendLimitCacheKey;
import com.ddmc.common.cachekey.user.TokenCacheKey;
import com.ddmc.service.support.AuthTokenSupport;
import com.ddmc.util.MiniRedisUtil;
import jakarta.annotation.Resource;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

@Component
public class MiniAuthTokenSupport implements AuthTokenSupport {

    /** 原子比较并删除锁：仅当锁值等于本次持有者令牌时才删除，避免锁过期后误删他人重新获取的锁 */
    private static final DefaultRedisScript<Long> COMPARE_AND_DELETE_SCRIPT;

    static {
        COMPARE_AND_DELETE_SCRIPT = new DefaultRedisScript<>();
        COMPARE_AND_DELETE_SCRIPT.setResultType(Long.class);
        COMPARE_AND_DELETE_SCRIPT.setScriptText(
                "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end");
    }

    @Resource
    private MiniRedisUtil miniRedisUtil;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private Environment environment;

    @Override
    public void storeToken(String token, Long userId) {
        miniRedisUtil.set(new TokenCacheKey(token), userId);
    }

    @Override
    public Long removeTokenAndGetUserId(String token) {
        Object userIdObj = miniRedisUtil.getAndDelete(new TokenCacheKey(token));
        return userIdObj != null ? Long.valueOf(userIdObj.toString()) : null;
    }

    @Override
    public boolean tryAcquireSmsSendLimit(String phone) {
        return miniRedisUtil.setIfAbsent(new SmsSendLimitCacheKey(phone), 1);
    }

    @Override
    public void storeSmsCode(String phone, String code) {
        miniRedisUtil.set(new SmsCodeCacheKey(phone), code);
    }

    @Override
    public String consumeSmsCode(String phone) {
        return miniRedisUtil.getAndDelete(new SmsCodeCacheKey(phone));
    }

    @Override
    public String tryAcquireNewUserLock(String lockKey) {
        NewUserLockCacheKey cacheKey = new NewUserLockCacheKey(lockKey);
        String lockToken = UUID.randomUUID().toString().replace("-", "");
        // 锁值使用原始字符串（StringRedisTemplate），便于 Lua 原子比较并删除
        Boolean ok = stringRedisTemplate.opsForValue().setIfAbsent(cacheKey.buildKey(), lockToken,
                cacheKey.getExpireTime(), cacheKey.getExpireTimeUnit());
        return Boolean.TRUE.equals(ok) ? lockToken : null;
    }

    @Override
    public void releaseNewUserLock(String lockKey, String lockToken) {
        if (!StringUtils.hasText(lockToken)) {
            return;
        }
        String key = new NewUserLockCacheKey(lockKey).buildKey();
        try {
            stringRedisTemplate.execute(COMPARE_AND_DELETE_SCRIPT, Collections.singletonList(key), lockToken);
        } catch (Exception e) {
            // 锁将在过期时间后自动释放，释放异常不阻断业务结果
        }
    }

    @Override
    public boolean isDevProfile() {
        String[] active = environment.getActiveProfiles();
        if (active.length == 0) {
            active = environment.getDefaultProfiles();
        }
        return Arrays.stream(active).anyMatch(p -> p.equalsIgnoreCase("dev") || p.equalsIgnoreCase("local"));
    }
}
