package com.basic.server.config;

import com.basic.server.common.UserContext;
import com.basic.server.model.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.casbin.casdoor.entity.User;
import org.casbin.casdoor.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.stream.Collectors;

@Component
public class AuthenticationInterceptor implements HandlerInterceptor {

    @Autowired
    private AuthService casdoorAuthService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            try {
                User casdoorUser = casdoorAuthService.parseJwtToken(token);
                if (casdoorUser != null) {
                    UserVO userVO = new UserVO();
                    userVO.setUserId(casdoorUser.id);
                    userVO.setUsername(casdoorUser.name);
                    userVO.setRealName(casdoorUser.displayName);
                    userVO.setAvatar(casdoorUser.avatar);
                    userVO.setEmail(casdoorUser.email);
                    userVO.setPhone(casdoorUser.phone);
                    userVO.setOrganization(casdoorUser.owner);
                    
                    // Roles and permissions
                    if (casdoorUser.roles != null) {
                        userVO.setRoles(casdoorUser.roles.stream()
                                .map(role -> role.name)
                                .collect(Collectors.toList()));
                    }
                    
                    if (casdoorUser.groups != null) {
                        userVO.setGroups(casdoorUser.groups);
                    }
                    
                    userVO.setToken(token);
                    UserContext.setUser(userVO);
                }
            } catch (Exception e) {
                // Log and continue as per "不需要认证拦截"
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
