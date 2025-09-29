package com.wly.rpc.provider;

import com.wly.rpc.annotation.RpcReference;
import com.wly.rpc.api.UserDTO;
import com.wly.rpc.api.UserService;
import com.wly.rpc.callable.BaseCallable;
import com.wly.rpc.callable.CallableFactory;
import com.wly.rpc.core.client.RpcFutureWrapper;
import com.wly.rpc.core.client.RpcResponseHelper;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.util.StopWatch;

@SpringBootTest
@Slf4j
public class RequestCallTypeTest {
    @RpcReference(callType = RpcReference.CallType.SYNC)
    private UserService syncUserService;
    @RpcReference(callType = RpcReference.CallType.ASYNC)
    private UserService asyncUserService;
    @RpcReference(callType = RpcReference.CallType.ONEWAY)
    private UserService onewayUserService;
    @RpcReference(callType = RpcReference.CallType.CALLBACK, callable = TestCallable.class)
    private UserService callbackUserService;

    @Autowired
    private TestCallable testCallable;

    @Test
    @DisplayName("同步调用-SYNC")
    void sync_test() {
        StopWatch sw = new StopWatch();
        sw.start();
        UserDTO user = syncUserService.getUserById(1L);
        sw.stop();
        Assertions.assertNotNull(user);
        Assertions.assertTrue(sw.getTotalTimeMillis() >= 2000);
    }

    @Test
    @DisplayName("异步调用-ASYNC")
    void async_test() {
        StopWatch sw = new StopWatch();
        sw.start();
        UserDTO user = asyncUserService.getUserById(2L);
        sw.stop();
        Assertions.assertNull(user);
        Assertions.assertTrue(sw.getTotalTimeMillis() < 2000);

        user = (UserDTO) RpcFutureWrapper.getCurrentFuture().get();

        Assertions.assertNotNull(user);
        Assertions.assertEquals(2L, user.getId());
    }

    @Test
    @DisplayName("发送即忘-ONEWAY")
    void oneway_test() {
        StopWatch sw = new StopWatch();
        sw.start();
        UserDTO user = callbackUserService.getUserById(3L);
        sw.stop();
        Assertions.assertNull(user);
        Assertions.assertTrue(sw.getTotalTimeMillis() < 2000);
    }

    @Test
    @DisplayName("回调-CALLBACK")
    @SneakyThrows
    void callback_test() {
        StopWatch sw = new StopWatch();
        sw.start();
        UserDTO user = callbackUserService.getUserById(4L);
        sw.stop();
        Assertions.assertNull(user);
        Assertions.assertTrue(sw.getTotalTimeMillis() < 2000);
        Thread.sleep(3000L);
    }

    public static class TestCallable extends BaseCallable {
        public TestCallable() {
            CallableFactory.register(TestCallable.class, this);
        }

        @Override
        protected void success(Object result) {
            UserDTO userDTO = (UserDTO) RpcResponseHelper.convertResult(result, UserDTO.class);
            Assertions.assertEquals(4L, userDTO.getId());
            log.info("测试回调成功，user:{}", result);
        }

        @Override
        protected void failure(Throwable throwable) {
            log.info("测试回调失败");
        }

        @Override
        public void register() {

        }
    }
}
