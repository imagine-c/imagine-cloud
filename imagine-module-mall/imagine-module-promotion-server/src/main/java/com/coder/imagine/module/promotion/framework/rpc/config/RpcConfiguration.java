package com.coder.imagine.module.promotion.framework.rpc.config;

import com.coder.imagine.module.infra.api.websocket.WebSocketSenderApi;
import com.coder.imagine.module.member.api.user.MemberUserApi;
import com.coder.imagine.module.product.api.category.ProductCategoryApi;
import com.coder.imagine.module.product.api.sku.ProductSkuApi;
import com.coder.imagine.module.product.api.spu.ProductSpuApi;
import com.coder.imagine.module.system.api.social.SocialClientApi;
import com.coder.imagine.module.system.api.user.AdminUserApi;
import com.coder.imagine.module.trade.api.order.TradeOrderApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration(value = "promotionRpcConfiguration", proxyBeanMethods = false)
@EnableFeignClients(clients = {ProductSkuApi.class, ProductSpuApi.class, ProductCategoryApi.class,
        MemberUserApi.class, TradeOrderApi.class, AdminUserApi.class, SocialClientApi.class,
        WebSocketSenderApi.class})
public class RpcConfiguration {
}
