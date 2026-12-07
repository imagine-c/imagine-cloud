package com.coder.imagine.framework.sse.config;

import com.coder.imagine.framework.sse.core.sender.kafka.KafkaSseMessageConsumer;
import com.coder.imagine.framework.sse.core.sender.kafka.KafkaSseMessageSender;
import com.coder.imagine.framework.sse.core.sender.local.LocalSseMessageSender;
import com.coder.imagine.framework.sse.core.sender.rabbitmq.RabbitMQSseMessageConsumer;
import com.coder.imagine.framework.sse.core.sender.rabbitmq.RabbitMQSseMessageSender;
import com.coder.imagine.framework.sse.core.sender.redis.RedisSseMessageConsumer;
import com.coder.imagine.framework.sse.core.sender.redis.RedisSseMessageSender;
import com.coder.imagine.framework.sse.core.sender.rocketmq.RocketMQSseMessageConsumer;
import com.coder.imagine.framework.sse.core.sender.rocketmq.RocketMQSseMessageSender;
import com.coder.imagine.framework.mq.redis.config.ImagineRedisMQConsumerAutoConfiguration;
import com.coder.imagine.framework.mq.redis.core.RedisMQTemplate;
import com.coder.imagine.framework.sse.core.controller.SseController;
import com.coder.imagine.framework.sse.core.session.SseEmitterSessionManager;
import com.coder.imagine.framework.sse.core.scheduler.SseHeartbeatScheduler;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.util.Assert;

/**
 * SSE 自动配置，默认关闭，通过 imagine.sse.enable=true 开启
 *
 * 1. 消息发送器按 imagine.sse.sender-type 创建，MQ 使用 imagine.sse.sender-xxx 配置，与 WebSocket 的发送器、消息、Consumer 相互独立
 * 2. Bean 名称统一使用 imagineSse 前缀，与 AI 等模块自有的 SSE 生成流隔离
 *
 * @author imagine源码
 */
@AutoConfiguration(before = ImagineRedisMQConsumerAutoConfiguration.class) // before ImagineRedisMQConsumerAutoConfiguration 的原因是，需要保证 RedisSseMessageConsumer 先创建，才能创建 RedisMessageListenerContainer
@ConditionalOnProperty(prefix = "imagine.sse", name = "enable", havingValue = "true")
@EnableConfigurationProperties(SseProperties.class)
public class ImagineSseAutoConfiguration {

    @Bean
    public SseEmitterSessionManager imagineSseEmitterSessionManager(SseProperties sseProperties) {
        return new SseEmitterSessionManager(sseProperties.getSendTimeout().toMillis());
    }

    @Bean
    public SseHeartbeatScheduler imagineSseHeartbeatScheduler(SseEmitterSessionManager imagineSseEmitterSessionManager,
                                                            SseProperties sseProperties) {
        return new SseHeartbeatScheduler(imagineSseEmitterSessionManager,
                sseProperties.getHeartbeatInterval().toMillis(), sseProperties.getSendTimeout().toMillis());
    }

    @Bean
    public SseController imagineSseController(SseEmitterSessionManager imagineSseEmitterSessionManager,
                                            SseProperties sseProperties) {
        return new SseController(imagineSseEmitterSessionManager, sseProperties);
    }

    // ==================== Sender 相关 ====================

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "imagine.sse", name = "sender-type", havingValue = "local", matchIfMissing = true)
    public static class LocalSseMessageSenderConfiguration {

        @Bean
        public LocalSseMessageSender imagineSseMessageSender(SseEmitterSessionManager imagineSseEmitterSessionManager,
                                                           SseProperties sseProperties) {
            return new LocalSseMessageSender(imagineSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures());
        }

    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "imagine.sse", name = "sender-type", havingValue = "redis")
    public static class RedisSseMessageSenderConfiguration {

        @Bean
        public RedisSseMessageSender imagineSseMessageSender(SseEmitterSessionManager imagineSseEmitterSessionManager,
                                                           SseProperties sseProperties, RedisMQTemplate redisMQTemplate) {
            return new RedisSseMessageSender(imagineSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures(), redisMQTemplate);
        }

        @Bean
        public RedisSseMessageConsumer imagineSseRedisMessageConsumer(RedisSseMessageSender imagineSseMessageSender) {
            return new RedisSseMessageConsumer(imagineSseMessageSender);
        }

    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "imagine.sse", name = "sender-type", havingValue = "rocketmq")
    public static class RocketMQSseMessageSenderConfiguration {

        @Bean
        public RocketMQSseMessageSender imagineSseMessageSender(SseEmitterSessionManager imagineSseEmitterSessionManager,
                                                              SseProperties sseProperties, RocketMQTemplate rocketMQTemplate) {
            String topic = sseProperties.getSenderRocketmq().getTopic();
            Assert.hasText(topic, "imagine.sse.sender-rocketmq.topic 不能为空");
            return new RocketMQSseMessageSender(imagineSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures(), rocketMQTemplate, topic);
        }

        @Bean
        public RocketMQSseMessageConsumer imagineSseRocketMQMessageConsumer(RocketMQSseMessageSender imagineSseMessageSender) {
            return new RocketMQSseMessageConsumer(imagineSseMessageSender);
        }

    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "imagine.sse", name = "sender-type", havingValue = "rabbitmq")
    public static class RabbitMQSseMessageSenderConfiguration {

        @Bean
        public RabbitMQSseMessageSender imagineSseMessageSender(SseEmitterSessionManager imagineSseEmitterSessionManager,
                                                              SseProperties sseProperties, RabbitTemplate rabbitTemplate,
                                                              @Qualifier("imagineSseTopicExchange") TopicExchange imagineSseTopicExchange) {
            return new RabbitMQSseMessageSender(imagineSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures(), rabbitTemplate, imagineSseTopicExchange);
        }

        @Bean
        public RabbitMQSseMessageConsumer imagineSseRabbitMQMessageConsumer(RabbitMQSseMessageSender imagineSseMessageSender) {
            return new RabbitMQSseMessageConsumer(imagineSseMessageSender);
        }

        /**
         * 创建 SSE 使用的 Topic Exchange
         */
        @Bean
        public TopicExchange imagineSseTopicExchange(SseProperties sseProperties) {
            String exchange = sseProperties.getSenderRabbitmq().getExchange();
            Assert.hasText(exchange, "imagine.sse.sender-rabbitmq.exchange 不能为空");
            return new TopicExchange(exchange,
                    true,  // durable: 是否持久化
                    false);  // exclusive: 是否排它
        }

    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "imagine.sse", name = "sender-type", havingValue = "kafka")
    public static class KafkaSseMessageSenderConfiguration {

        @Bean
        public KafkaSseMessageSender imagineSseMessageSender(SseEmitterSessionManager imagineSseEmitterSessionManager,
                                                           SseProperties sseProperties, KafkaTemplate<Object, Object> kafkaTemplate) {
            String topic = sseProperties.getSenderKafka().getTopic();
            Assert.hasText(topic, "imagine.sse.sender-kafka.topic 不能为空");
            return new KafkaSseMessageSender(imagineSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures(), kafkaTemplate, topic);
        }

        @Bean
        public KafkaSseMessageConsumer imagineSseKafkaMessageConsumer(KafkaSseMessageSender imagineSseMessageSender) {
            return new KafkaSseMessageConsumer(imagineSseMessageSender);
        }

    }

}
