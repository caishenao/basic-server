package com.basic.server.controller;

import com.basic.server.common.Result;
import com.basic.server.common.UserContext;
import com.basic.server.model.vo.UserVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
public class UserController {

    @GetMapping("/info")
    public Result<UserVO> getUserInfo() {
        UserVO user = UserContext.getUser();
        return Result.success(user);
    }
}
