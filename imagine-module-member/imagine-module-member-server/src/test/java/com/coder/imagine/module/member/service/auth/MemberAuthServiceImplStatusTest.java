package com.coder.imagine.module.member.service.auth;

import com.coder.imagine.framework.common.biz.system.oauth2.OAuth2TokenCommonApi;
import com.coder.imagine.framework.common.enums.CommonStatusEnum;
import com.coder.imagine.framework.common.enums.UserTypeEnum;
import com.coder.imagine.framework.common.pojo.CommonResult;
import com.coder.imagine.framework.test.core.ut.BaseMockitoUnitTest;
import com.coder.imagine.module.member.controller.app.auth.vo.AppAuthSocialLoginReqVO;
import com.coder.imagine.module.member.controller.app.auth.vo.AppAuthWeixinMiniAppLoginReqVO;
import com.coder.imagine.module.member.dal.dataobject.user.MemberUserDO;
import com.coder.imagine.module.member.service.user.MemberUserService;
import com.coder.imagine.module.system.api.logger.LoginLogApi;
import com.coder.imagine.module.system.api.social.SocialClientApi;
import com.coder.imagine.module.system.api.social.SocialUserApi;
import com.coder.imagine.module.system.api.social.dto.SocialUserRespDTO;
import com.coder.imagine.module.system.api.social.dto.SocialWxPhoneNumberInfoRespDTO;
import com.coder.imagine.module.system.enums.logger.LoginLogTypeEnum;
import com.coder.imagine.module.system.enums.logger.LoginResultEnum;
import com.coder.imagine.module.system.enums.social.SocialTypeEnum;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static com.coder.imagine.framework.test.core.util.AssertUtils.assertServiceException;
import static com.coder.imagine.module.member.enums.ErrorCodeConstants.AUTH_LOGIN_USER_DISABLED;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MemberAuthServiceImplStatusTest extends BaseMockitoUnitTest {

    @InjectMocks
    private MemberAuthServiceImpl authService;

    @Mock
    private MemberUserService userService;
    @Mock
    private LoginLogApi loginLogApi;
    @Mock
    private SocialUserApi socialUserApi;
    @Mock
    private SocialClientApi socialClientApi;
    @Mock
    private OAuth2TokenCommonApi oauth2TokenApi;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(loginLogApi.createLoginLog(any())).thenAnswer(invocation -> CommonResult.success(null));
    }

    @Test
    void testSocialLogin_userDisabled() {
        // 准备参数
        AppAuthSocialLoginReqVO reqVO = AppAuthSocialLoginReqVO.builder()
                .type(SocialTypeEnum.GITEE.getType()).code("code").state("state").build();
        MemberUserDO user = MemberUserDO.builder().id(1L).mobile("15601691300")
                .status(CommonStatusEnum.DISABLE.getStatus()).build();
        when(socialUserApi.getSocialUserByCode(UserTypeEnum.MEMBER.getValue(), reqVO.getType(),
                reqVO.getCode(), reqVO.getState(), reqVO.getRedirectUri()))
                .thenReturn(CommonResult.success(new SocialUserRespDTO("openid", "nickname", "avatar", user.getId())));
        when(userService.getUser(user.getId())).thenReturn(user);

        // 调用，并断言
        assertServiceException(() -> authService.socialLogin(reqVO), AUTH_LOGIN_USER_DISABLED);
        verify(loginLogApi).createLoginLog(argThat(o ->
                o.getLogType().equals(LoginLogTypeEnum.LOGIN_SOCIAL.getType())
                        && o.getResult().equals(LoginResultEnum.USER_DISABLED.getResult())
                        && o.getUserId().equals(user.getId())));
        verify(oauth2TokenApi, never()).createAccessToken(any());
    }

    @Test
    void testWeixinMiniAppLogin_userDisabled() {
        // 准备参数
        AppAuthWeixinMiniAppLoginReqVO reqVO = AppAuthWeixinMiniAppLoginReqVO.builder()
                .phoneCode("phone-code").loginCode("login-code").state("state").build();
        SocialWxPhoneNumberInfoRespDTO phoneNumberInfo = new SocialWxPhoneNumberInfoRespDTO();
        phoneNumberInfo.setPurePhoneNumber("15601691300");
        when(socialClientApi.getWxMaPhoneNumberInfo(UserTypeEnum.MEMBER.getValue(), reqVO.getPhoneCode()))
                .thenReturn(CommonResult.success(phoneNumberInfo));
        MemberUserDO user = MemberUserDO.builder().id(1L).mobile(phoneNumberInfo.getPurePhoneNumber())
                .status(CommonStatusEnum.DISABLE.getStatus()).build();
        when(userService.createUserIfAbsent(eq(phoneNumberInfo.getPurePhoneNumber()), isNull(), anyInt()))
                .thenReturn(user);

        // 调用，并断言
        assertServiceException(() -> authService.weixinMiniAppLogin(reqVO), AUTH_LOGIN_USER_DISABLED);
        verify(loginLogApi).createLoginLog(argThat(o ->
                o.getLogType().equals(LoginLogTypeEnum.LOGIN_SOCIAL.getType())
                        && o.getResult().equals(LoginResultEnum.USER_DISABLED.getResult())
                        && o.getUserId().equals(user.getId())));
        verify(socialUserApi, never()).bindSocialUser(any());
        verify(oauth2TokenApi, never()).createAccessToken(any());
    }

}
