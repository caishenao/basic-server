package com.basic.server.controller;

import com.basic.server.common.Result;
import com.basic.server.common.UserContext;
import com.basic.server.model.vo.UserVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {
    @PostMapping("/login")
    public Result<Map<String, String>> login(@RequestBody(required = false) Map<String, String> params) {
        String username = params == null ? "admin" : params.getOrDefault("username", "admin");
        Map<String, String> payload = new HashMap<>();
        payload.put("accessToken", "local-demo-token-" + username);
        return Result.success(payload);
    }

    @PostMapping("/logout")
    public Result<Boolean> logout() {
        return Result.success(true);
    }

    @PostMapping("/refresh")
    public Result<String> refreshToken() {
        return Result.success("local-demo-token-refresh");
    }

    @GetMapping("/codes")
    public Result<List<String>> getAccessCodes() {
        UserVO user = UserContext.getUser();
        if (user != null && user.getRoles() != null) {
            return Result.success(user.getRoles());
        }
        return Result.success(new ArrayList<>(List.of("admin", "asset:manage", "asset:audit")));
    }
}
