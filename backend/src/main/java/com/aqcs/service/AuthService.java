package com.aqcs.service;

import com.aqcs.common.BizException;
import com.aqcs.dto.AuthDtos;
import com.aqcs.entity.SysUser;
import com.aqcs.mapper.SysUserMapper;
import com.aqcs.security.JwtService;
import com.aqcs.security.LoginUser;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest req) {
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.username()));
        if (user == null || !passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new BizException(400, "用户名或密码错误");
        }
        if (user.getEnabled() == null || user.getEnabled() != 1) {
            throw new BizException(403, "账号已停用");
        }
        LoginUser loginUser = LoginUser.of(user);
        String token = jwtService.generate(loginUser);
        return new AuthDtos.LoginResponse(token, user.getId(), user.getUsername(),
                user.getRealName(), user.getRole());
    }
}
