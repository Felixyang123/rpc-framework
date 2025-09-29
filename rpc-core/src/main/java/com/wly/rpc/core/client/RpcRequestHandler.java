package com.wly.rpc.core.client;

import com.wly.rpc.callable.RpcCallable;
import com.wly.rpc.core.exception.RpcException;
import com.wly.rpc.core.protocol.RpcResponse;
import io.netty.channel.Channel;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.*;

/**
 * RPC请求处理器，用于管理请求ID与Future的映射关系
 */
@Slf4j
public class RpcRequestHandler {

    private static final Map<String, RpcFuture<RpcResponse>> REQUEST_MAP = new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<String, CopyOnWriteArraySet<String>> CHANNEL_REQ_IDS_MAP = new ConcurrentHashMap<>();

    // 超时时间监控映射
    private static final Map<String, Long> TIMEOUT_MAP = new ConcurrentHashMap<>();

    // 默认超时时间（毫秒）
    private static final long DEFAULT_TIMEOUT = 5000;

    // 清理过期请求的线程
    private static volatile boolean cleanupThreadStarted = false;
    private static final Object LOCK = new Object();

    @Setter
    private static ExecutorService CALLBACK_EXECUTOR = Executors.newSingleThreadExecutor();

    /**
     * 注册请求Future
     */
    public static void put(String requestId, RpcFuture<RpcResponse> future) {
        put(requestId, future, DEFAULT_TIMEOUT);
    }

    /**
     * 注册请求Future，指定超时时间
     */
    public static void put(String requestId, RpcFuture<RpcResponse> future, long timeout) {
        REQUEST_MAP.put(requestId, future);
        TIMEOUT_MAP.put(requestId, System.currentTimeMillis() + timeout);
        Optional.ofNullable(channelId(future)).ifPresent(channelId ->
                CHANNEL_REQ_IDS_MAP.computeIfAbsent(channelId, k -> new CopyOnWriteArraySet<>()).add(requestId));

        // 启动清理线程（懒加载）
        startCleanupThreadIfNeeded();
    }

    private static String channelId(RpcFuture<RpcResponse> future) {
        return Optional.ofNullable(future.getChannel()).map(channel -> channel.id().asLongText()).orElse(null);
    }

    /**
     * 完成请求，触发Future的完成
     */
    public static void complete(String requestId, RpcResponse response) {
        RpcFuture<RpcResponse> future = REQUEST_MAP.remove(requestId);
        TIMEOUT_MAP.remove(requestId);

        if (future != null) {
            removeReqId(requestId, future);
            if (response.isSuccess()) {
                future.complete(response);
                callbackOnSuccess(future.getCallables(), response);
            } else {
                RpcException rpcException = new RpcException("RPC调用失败: " + response.getError());
                future.completeExceptionally(rpcException);
                callbackOnFailure(future.getCallables(), rpcException);
            }
        } else {
            log.error("无法找到对应的请求Future: {}", requestId);
        }
    }

    private static void callbackOnSuccess(List<RpcCallable> callables, RpcResponse response) {
        CALLBACK_EXECUTOR.submit(() -> callables.forEach(callable -> callable.onSuccess(response.getResult())));
    }

    private static void callbackOnFailure(List<RpcCallable> callables, RpcException exception) {
        CALLBACK_EXECUTOR.submit(() -> callables.forEach(callable -> callable.onFailure(exception)));
    }

    private static void removeReqId(String requestId, RpcFuture<RpcResponse> future) {
        Optional.ofNullable(channelId(future)).ifPresent(channelId -> CHANNEL_REQ_IDS_MAP.computeIfPresent(channelId,
                (k, reqIds) -> {
                    reqIds.remove(requestId);
                    return reqIds;
                }));
    }

    /**
     * 获取请求Future
     */
    public static RpcFuture<RpcResponse> get(String requestId) {
        return REQUEST_MAP.get(requestId);
    }

    /**
     * 移除请求（超时或取消时调用）
     */
    public static RpcFuture<RpcResponse> remove(String requestId) {
        TIMEOUT_MAP.remove(requestId);
        return REQUEST_MAP.remove(requestId);
    }

    /**
     * 检查请求是否已超时
     */
    public static boolean isTimeout(String requestId) {
        Long expireTime = TIMEOUT_MAP.get(requestId);
        if (expireTime == null) {
            return true; // 如果不存在，认为已超时
        }
        return System.currentTimeMillis() > expireTime;
    }

    /**
     * 获取所有未完成的请求数量
     */
    public static int getPendingRequestCount() {
        return REQUEST_MAP.size();
    }

    /**
     * 启动清理过期请求的线程
     */
    private static void startCleanupThreadIfNeeded() {
        if (!cleanupThreadStarted) {
            synchronized (LOCK) {
                if (!cleanupThreadStarted) {
                    Thread cleanupThread = new Thread(new TimeoutCleanupTask(), "RpcRequestHandler-Cleanup");
                    cleanupThread.setDaemon(true);
                    cleanupThread.start();
                    cleanupThreadStarted = true;
                }
            }
        }
    }

    /**
     * 清理过期请求的任务
     */
    private static class TimeoutCleanupTask implements Runnable {
        @Override
        public void run() {
            while (true) {
                try {
                    // 每30秒清理一次过期请求
                    TimeUnit.SECONDS.sleep(30);
                    cleanupExpiredRequests();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    log.error("清理过期请求任务出错", e);
                }
            }
        }

        private void cleanupExpiredRequests() {
            long currentTime = System.currentTimeMillis();
            int cleanedCount = 0;

            for (Map.Entry<String, Long> entry : TIMEOUT_MAP.entrySet()) {
                String requestId = entry.getKey();
                Long expireTime = entry.getValue();

                if (expireTime != null && currentTime > expireTime) {
                    RpcFuture<RpcResponse> future = remove(requestId);
                    if (future != null) {
                        removeReqId(requestId, future);
                        future.completeExceptionally(
                                new RpcException("请求超时, requestId: " + requestId + ", 超时时间: " + (expireTime - currentTime + DEFAULT_TIMEOUT) + "ms")
                        );
                        cleanedCount++;
                    }
                }
            }

            if (cleanedCount > 0) {
                log.info("清理过期请求: {}", cleanedCount);
            }
        }
    }

    /**
     * 清理所有未完成的请求（连接断开时调用）
     */
    public static void cleanupAllRequests(Channel channel) {
        String channelId = channel.id().asLongText();
        CHANNEL_REQ_IDS_MAP.computeIfPresent(channelId, (k, requestIds) -> {
            for (String requestId : requestIds) {
                RpcFuture<RpcResponse> future = remove(requestId);
                if (future != null) {
                    future.completeExceptionally(new RpcException("连接断开"));
                }
            }
            requestIds.clear();
            return requestIds;
        });
    }

    /**
     * 获取超时映射的副本（用于监控）
     */
    public static Map<String, Long> getTimeoutMapSnapshot() {
        return new ConcurrentHashMap<>(TIMEOUT_MAP);
    }

    /**
     * 获取请求映射的副本（用于监控）
     */
    public static Map<String, RpcFuture<RpcResponse>> getRequestMapSnapshot() {
        return new ConcurrentHashMap<>(REQUEST_MAP);
    }
}