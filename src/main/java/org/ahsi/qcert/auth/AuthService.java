package org.ahsi.qcert.auth;

import lombok.RequiredArgsConstructor;
import org.ahsi.qcert.common.BizException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final AuthTokenRepository tokenRepository;

    @Transactional
    public LoginResult login(String username, String password) {
        User user = userRepository.findByUsername(username == null ? "" : username.trim())
                .orElseThrow(() -> new BizException(401, "用户名或密码错误"));
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BizException(403, "账号已停用");
        }
        if (!Passwords.matches(password == null ? "" : password, user.getSalt(), user.getPasswordHash())) {
            throw new BizException(401, "用户名或密码错误");
        }
        AuthToken token = new AuthToken();
        token.setToken(UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", ""));
        token.setUserId(user.getId());
        token.setCreatedAt(LocalDateTime.now());
        tokenRepository.save(token);
        return new LoginResult(token.getToken(), toUserInfo(user));
    }

    @Transactional(readOnly = true)
    public User resolve(String token) {
        AuthToken authToken = tokenRepository.findById(token).orElse(null);
        if (authToken == null) {
            return null;
        }
        return userRepository.findById(authToken.getUserId()).orElse(null);
    }

    @Transactional
    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            tokenRepository.deleteById(token);
        }
    }

    public UserInfo toUserInfo(User u) {
        return new UserInfo(u.getId(), u.getUsername(), u.getRealName(), u.getRole(),
                u.getOrgName(), u.getPhone());
    }

    public record LoginResult(String token, UserInfo user) {
    }

    public record UserInfo(Long id, String username, String realName, String role,
                           String orgName, String phone) {
    }
}
