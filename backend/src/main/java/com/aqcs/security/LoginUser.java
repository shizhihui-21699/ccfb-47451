package com.aqcs.security;

import com.aqcs.entity.SysUser;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serializable;

/** 登录主体，放入 SecurityContext */
@Data
@AllArgsConstructor
public class LoginUser implements Serializable {
    private Long userId;
    private String username;
    private String realName;
    private String role;

    public static LoginUser of(SysUser u) {
        return new LoginUser(u.getId(), u.getUsername(), u.getRealName(), u.getRole());
    }
}
