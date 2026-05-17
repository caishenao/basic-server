package com.basic.server.controller;

import com.basic.server.common.Result;
import com.basic.server.common.UserContext;
import com.basic.server.model.vo.UserVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @GetMapping("/codes")
    public Result<List<String>> getAccessCodes() {
        UserVO user = UserContext.getUser();
        if (user != null && user.getRoles() != null) {
            return Result.success(user.getRoles());
        }
        return Result.success(new ArrayList<>());
    }
}
