package com.aqcs.controller;

import com.aqcs.common.R;
import com.aqcs.dto.AuthDtos;
import com.aqcs.security.LoginUser;
import com.aqcs.security.SecurityUtil;
import com.aqcs.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public R<AuthDtos.LoginResponse> login(@Valid @RequestBody AuthDtos.LoginRequest req) {
        return R.ok(authService.login(req));
    }

    @GetMapping("/me")
    public R<LoginUser> me() {
        return R.ok(SecurityUtil.current());
    }
}
