package com.coder.imagine.module.trade.framework.rpc.config;

import com.coder.imagine.module.member.api.address.MemberAddressApi;
import com.coder.imagine.module.member.api.config.MemberConfigApi;
import com.coder.imagine.module.member.api.level.MemberLevelApi;
import com.coder.imagine.module.member.api.point.MemberPointApi;
import com.coder.imagine.module.member.api.user.MemberUserApi;
import com.coder.imagine.module.pay.api.order.PayOrderApi;
import com.coder.imagine.module.pay.api.refund.PayRefundApi;
import com.coder.imagine.module.pay.api.transfer.PayTransferApi;
import com.coder.imagine.module.pay.api.wallet.PayWalletApi;
import com.coder.imagine.module.product.api.category.ProductCategoryApi;
import com.coder.imagine.module.product.api.comment.ProductCommentApi;
import com.coder.imagine.module.product.api.sku.ProductSkuApi;
import com.coder.imagine.module.product.api.spu.ProductSpuApi;
import com.coder.imagine.module.promotion.api.bargain.BargainActivityApi;
import com.coder.imagine.module.promotion.api.bargain.BargainRecordApi;
import com.coder.imagine.module.promotion.api.combination.CombinationRecordApi;
import com.coder.imagine.module.promotion.api.coupon.CouponApi;
import com.coder.imagine.module.promotion.api.discount.DiscountActivityApi;
import com.coder.imagine.module.promotion.api.point.PointActivityApi;
import com.coder.imagine.module.promotion.api.reward.RewardActivityApi;
import com.coder.imagine.module.promotion.api.seckill.SeckillActivityApi;
import com.coder.imagine.module.system.api.notify.NotifyMessageSendApi;
import com.coder.imagine.module.system.api.social.SocialClientApi;
import com.coder.imagine.module.system.api.social.SocialUserApi;
import com.coder.imagine.module.system.api.user.AdminUserApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration(value = "tradeRpcConfiguration", proxyBeanMethods = false)
@EnableFeignClients(clients = {
        BargainActivityApi.class, BargainRecordApi.class, CombinationRecordApi.class,
        CouponApi.class, DiscountActivityApi.class, RewardActivityApi.class, SeckillActivityApi.class, PointActivityApi.class,
        MemberUserApi.class, MemberPointApi.class, MemberLevelApi.class, MemberAddressApi.class, MemberConfigApi.class,
        ProductSpuApi.class, ProductSkuApi.class, ProductCommentApi.class, ProductCategoryApi.class,
        PayOrderApi.class, PayRefundApi.class, PayTransferApi.class, PayWalletApi.class,
        AdminUserApi.class, NotifyMessageSendApi.class, SocialClientApi.class, SocialUserApi.class
})
public class RpcConfiguration {
}
