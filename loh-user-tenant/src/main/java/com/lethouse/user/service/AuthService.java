package com.lethouse.user.service;

import com.lethouse.user.dto.LoginRequest;
import com.lethouse.user.dto.LoginResponse;
import com.lethouse.user.dto.RegisterRequest;

public interface AuthService {
    LoginResponse login(LoginRequest req);

    LoginResponse register(RegisterRequest req);
}
