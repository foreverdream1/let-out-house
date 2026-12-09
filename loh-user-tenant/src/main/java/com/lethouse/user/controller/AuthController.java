package com.lethouse.user.controller;

import com.lethouse.common.result.R;
import com.lethouse.user.dto.LoginRequest;
import com.lethouse.user.dto.LoginResponse;
import com.lethouse.user.dto.RegisterRequest;
import com.lethouse.user.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
/**
 * 认证接口：登录与注册，注册成功即签发 token。
 */
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public R<LoginResponse> register(@RequestBody @Valid RegisterRequest request){
        return R.ok(authService.register(request));
    }

    @PostMapping("/login")
    public R<LoginResponse> login(@RequestBody @Valid LoginRequest request){
        return R.ok(authService.login(request));
    }
}
