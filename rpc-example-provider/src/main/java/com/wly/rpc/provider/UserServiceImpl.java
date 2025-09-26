package com.wly.rpc.provider;

import com.wly.rpc.annotation.RpcService;
import com.wly.rpc.api.UserDTO;
import com.wly.rpc.api.UserService;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
@RpcService(serviceInterface = UserService.class)
public class UserServiceImpl implements UserService {
    private final ConcurrentMap<Long, UserDTO> userMap = new ConcurrentHashMap<>();
    @Override
    public UserDTO getUserById(Long id) {
        return userMap.computeIfAbsent(id, k -> new UserDTO(id, "wly", 11));
    }
}
