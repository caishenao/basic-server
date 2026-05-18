package com.basic.server.controller;

import com.basic.server.common.Result;
import com.basic.server.common.UserContext;
import com.basic.server.model.vo.UserVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/user")
public class UserController {
    @GetMapping("/info")
    public Result<UserVO> getUserInfo() {
        UserVO user = UserContext.getUser();
        if (user == null) {
            user = new UserVO();
            user.setUserId("1");
            user.setUsername("admin");
            user.setRealName("Asset Manager");
            user.setRoles(List.of("admin", "asset:manage", "asset:audit"));
            user.setHomePath("/home");
            user.setDesc("Local asset management demo account");
        }
        return Result.success(user);
    }
}
