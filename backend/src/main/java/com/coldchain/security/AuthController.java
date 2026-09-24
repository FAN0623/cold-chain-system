package com.coldchain.security;

import com.coldchain.common.BusinessException;
import com.coldchain.common.Result;
import com.coldchain.common.ResultCode;
import com.coldchain.system.dto.LoginRequest;
import com.coldchain.system.dto.LoginResponse;
import com.coldchain.system.dto.RefreshRequest;
import com.coldchain.system.dto.UserInfoVO;
import com.coldchain.system.entity.SysUser;
import com.coldchain.system.mapper.SysUserMapper;
import com.coldchain.system.service.SysMenuService;
import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

/**
 * 认证接口：登录 / 刷新 / 登出 / 当前用户
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String REFRESH_KEY = "cc:refresh:";
    private static final String FAIL_KEY = "cc:login:fail:";

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate stringRedisTemplate;
    private final SysUserMapper sysUserMapper;
    private final SysMenuService sysMenuService;

    @Value("${app.login-max-fail:5}")
    private int loginMaxFail;

    @Value("${app.login-lock-minutes:10}")
    private long loginLockMinutes;

    /**
     * 登录：校验 + 签发令牌（含登录失败锁定）
     */
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        String username = request.getUsername();
        checkLocked(username);
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, request.getPassword()));
            LoginUser loginUser = (LoginUser) authentication.getPrincipal();
            stringRedisTemplate.delete(FAIL_KEY + username);
            return Result.success(issueTokens(loginUser));
        } catch (BadCredentialsException e) {
            recordFail(username);
            throw new BusinessException(ResultCode.LOGIN_FAIL);
        } catch (DisabledException e) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }
    }

    /**
     * 刷新令牌：校验 refresh 有效且与 Redis 一致后签发新令牌
     */
    @PostMapping("/refresh")
    public Result<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        Claims claims;
        try {
            claims = jwtUtil.parseToken(request.getRefreshToken());
        } catch (Exception e) {
            throw new BusinessException(ResultCode.REFRESH_INVALID);
        }
        String username = claims.getSubject();
        String stored = stringRedisTemplate.opsForValue().get(REFRESH_KEY + username);
        if (stored == null || !stored.equals(request.getRefreshToken())) {
            throw new BusinessException(ResultCode.REFRESH_INVALID);
        }
        SysUser user = sysUserMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, username));
        if (user == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.REFRESH_INVALID);
        }
        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getPassword(),
                user.getRealName(), user.getStatus() == 1, null, null);
        return Result.success(issueTokens(loginUser));
    }

    /**
     * 登出：作废 refresh 令牌
     */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                String username = jwtUtil.getUsername(jwtUtil.parseToken(authorization.substring(7)));
                stringRedisTemplate.delete(REFRESH_KEY + username);
            } catch (Exception ignored) {
                // token 已失效则无需处理
            }
        }
        return Result.success();
    }

    /**
     * 当前登录用户信息 + 动态路由 + 权限点
     */
    @GetMapping("/me")
    public Result<UserInfoVO> me() {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        UserInfoVO vo = new UserInfoVO();
        vo.setId(loginUser.getUserId());
        vo.setUsername(loginUser.getUsername());
        vo.setRealName(loginUser.getRealName());
        vo.setRoles(loginUser.getRoles());
        vo.setPerms(loginUser.getPerms());
        vo.setRouters(sysMenuService.buildUserRouters(loginUser.getUserId()));
        return Result.success(vo);
    }

    private LoginResponse issueTokens(LoginUser loginUser) {
        String accessToken = jwtUtil.generateAccessToken(loginUser.getUserId(), loginUser.getUsername());
        String refreshToken = jwtUtil.generateRefreshToken(loginUser.getUsername());
        stringRedisTemplate.opsForValue().set(REFRESH_KEY + loginUser.getUsername(), refreshToken,
                Duration.ofMillis(jwtUtil.getRefreshExpireMsForRedis()));
        return new LoginResponse(accessToken, refreshToken);
    }

    private void checkLocked(String username) {
        String value = stringRedisTemplate.opsForValue().get(FAIL_KEY + username);
        if (value != null && Integer.parseInt(value) >= loginMaxFail) {
            throw new BusinessException(ResultCode.LOGIN_LOCKED);
        }
    }

    private void recordFail(String username) {
        Long count = stringRedisTemplate.opsForValue().increment(FAIL_KEY + username);
        if (count != null && count == 1) {
            stringRedisTemplate.expire(FAIL_KEY + username, Duration.ofMinutes(loginLockMinutes));
        }
    }
}
