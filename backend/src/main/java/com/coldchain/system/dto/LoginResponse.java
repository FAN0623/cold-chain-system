package com.coldchain.system.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录返回：Access + Refresh Token
 */
@Data
@AllArgsConstructor
public class LoginResponse {

    private String accessToken;
    private String refreshToken;
}
