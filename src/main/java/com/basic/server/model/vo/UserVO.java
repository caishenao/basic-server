package com.basic.server.model.vo;

import lombok.Data;
import java.util.List;

@Data
public class UserVO {
    private String userId;
    private String username;
    private String realName;
    private String avatar;
    private List<String> roles;
    private String organization;
    private String phone;
    private String email;
    private List<String> groups;
    private String desc;
    private String homePath;
    private String token;
}
