package org.ahsi.qcert.auth;

/** 当前请求登录用户（由 AuthInterceptor 在请求线程内写入，结束时清理）。 */
public final class CurrentUser {

    private static final ThreadLocal<User> HOLDER = new ThreadLocal<>();

    private CurrentUser() {
    }

    public static void set(User user) {
        HOLDER.set(user);
    }

    public static User get() {
        return HOLDER.get();
    }

    public static Long id() {
        User u = HOLDER.get();
        return u == null ? null : u.getId();
    }

    public static String username() {
        User u = HOLDER.get();
        return u == null ? null : u.getUsername();
    }

    public static String displayName() {
        User u = HOLDER.get();
        return u == null ? "系统" : u.getRealName();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
