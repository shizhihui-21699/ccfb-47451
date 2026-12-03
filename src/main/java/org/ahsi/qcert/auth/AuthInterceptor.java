package org.ahsi.qcert.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.common.ApiResponse;
import org.ahsi.qcert.domain.Role;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** 鉴权拦截器：校验 Bearer Token，并按 {@link RequireRoles} 做角色控制。 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final AuthService authService;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        String token = null;
        if (header != null && header.startsWith("Bearer ")) {
            token = header.substring(7).trim();
        }
        User user = token == null ? null : authService.resolve(token);
        if (user == null) {
            writeError(response, 401, "未登录或登录已过期，请重新登录");
            return false;
        }
        CurrentUser.set(user);

        if (handler instanceof HandlerMethod hm) {
            RequireRoles requireRoles = hm.getMethodAnnotation(RequireRoles.class);
            if (requireRoles == null) {
                requireRoles = hm.getBeanType().getAnnotation(RequireRoles.class);
            }
            if (requireRoles != null) {
                Role current = Role.valueOf(user.getRole());
                boolean allowed = Arrays.asList(requireRoles.value()).contains(current);
                if (!allowed) {
                    writeError(response, 403, "当前角色（" + current.getLabel() + "）无权执行该操作");
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        CurrentUser.clear();
    }

    private void writeError(HttpServletResponse response, int httpStatus, String message) throws Exception {
        response.setStatus(httpStatus);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.fail(httpStatus, message)));
    }
}
