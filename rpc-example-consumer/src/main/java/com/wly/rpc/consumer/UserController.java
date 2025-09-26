package com.wly.rpc.consumer;

import com.wly.rpc.annotation.RpcReference;
import com.wly.rpc.api.UserDTO;
import com.wly.rpc.api.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
public class UserController {
    @RpcReference
    private UserService userService;

    @GetMapping
    public UserDTO getUser(@RequestParam("userId") Long userId) {
        return userService.getUserById(userId);
    }
}
