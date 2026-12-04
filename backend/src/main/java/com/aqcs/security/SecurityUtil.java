package com.aqcs.security;

import com.aqcs.common.BizException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** 获取当前登录人工具 */
public class SecurityUtil {

    public static LoginUser current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof LoginUser user)) {
            throw new BizException(401, "未登录或登录已过期");
        }
        return user;
    }

    public static Long currentUserId() {
        return current().getUserId();
    }
}
