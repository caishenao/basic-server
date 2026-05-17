package com.basic.server.common;

import com.basic.server.model.vo.UserVO;

public class UserContext {
    private static final ThreadLocal<UserVO> USER_HOLDER = new ThreadLocal<>();

    public static void setUser(UserVO user) {
        USER_HOLDER.set(user);
    }

    public static UserVO getUser() {
        return USER_HOLDER.get();
    }

    public static void clear() {
        USER_HOLDER.remove();
    }
}
