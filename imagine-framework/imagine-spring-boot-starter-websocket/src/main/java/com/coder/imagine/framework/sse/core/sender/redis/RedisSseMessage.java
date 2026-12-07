package com.coder.imagine.framework.sse.core.sender.redis;

import com.coder.imagine.framework.mq.redis.core.pubsub.AbstractRedisChannelMessage;
import com.coder.imagine.framework.sse.core.message.SseMessage;
import lombok.Data;

/**
 * Redis 广播 SSE 的消息
 *
 * Channel 默认使用类名，与 WebSocket 的 RedisWebSocketMessage 天然隔离
 *
 * @author imagine源码
 */
@Data
public class RedisSseMessage extends AbstractRedisChannelMessage {

    /**
     * SSE 的消息
     */
    private SseMessage message;

}
