package com.coder.imagine.framework.sse.core.sender.rocketmq;

import com.coder.imagine.framework.sse.core.session.SseEmitterSessionManager;
import com.coder.imagine.framework.sse.core.message.SseMessage;
import com.coder.imagine.framework.sse.core.sender.SseMessageSender;
import org.apache.rocketmq.spring.core.RocketMQTemplate;

/**
 * 基于 RocketMQ 的 {@link SseMessageSender} 实现类
 *
 * @author imagine源码
 */
public class RocketMQSseMessageSender extends SseMessageSender {

    private final RocketMQTemplate rocketMQTemplate;

    private final String topic;

    public RocketMQSseMessageSender(SseEmitterSessionManager sessionManager, long sendTimeoutMillis, int maxSendFailures,
                                    RocketMQTemplate rocketMQTemplate, String topic) {
        super(sessionManager, sendTimeoutMillis, maxSendFailures);
        this.rocketMQTemplate = rocketMQTemplate;
        this.topic = topic;
    }

    @Override
    protected void doPublish(SseMessage message) {
        rocketMQTemplate.syncSend(topic, message);
    }

}
