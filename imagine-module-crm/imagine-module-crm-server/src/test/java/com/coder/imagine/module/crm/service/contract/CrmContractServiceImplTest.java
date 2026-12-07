package com.coder.imagine.module.crm.service.contract;

import cn.hutool.extra.spring.SpringUtil;
import com.coder.imagine.framework.common.biz.system.permission.PermissionCommonApi;
import com.coder.imagine.framework.security.core.LoginUser;
import com.coder.imagine.framework.security.core.util.SecurityFrameworkUtils;
import com.coder.imagine.framework.test.core.ut.BaseMockitoUnitTest;
import com.coder.imagine.module.bpm.api.task.BpmProcessInstanceApi;
import com.coder.imagine.module.bpm.api.task.dto.BpmProcessInstanceCreateReqDTO;
import com.coder.imagine.module.crm.dal.dataobject.contract.CrmContractDO;
import com.coder.imagine.module.crm.dal.dataobject.permission.CrmPermissionDO;
import com.coder.imagine.module.crm.dal.mysql.contract.CrmContractMapper;
import com.coder.imagine.module.crm.dal.mysql.contract.CrmContractProductMapper;
import com.coder.imagine.module.crm.dal.redis.no.CrmNoRedisDAO;
import com.coder.imagine.module.crm.enums.common.CrmAuditStatusEnum;
import com.coder.imagine.module.crm.enums.common.CrmBizTypeEnum;
import com.coder.imagine.module.crm.enums.permission.CrmPermissionLevelEnum;
import com.coder.imagine.module.crm.framework.permission.core.aop.CrmPermissionAspect;
import com.coder.imagine.module.crm.service.business.CrmBusinessService;
import com.coder.imagine.module.crm.service.contact.CrmContactService;
import com.coder.imagine.module.crm.service.customer.CrmCustomerService;
import com.coder.imagine.module.crm.service.permission.CrmPermissionService;
import com.coder.imagine.module.crm.service.product.CrmProductService;
import com.coder.imagine.module.crm.service.receivable.CrmReceivableService;
import com.coder.imagine.module.system.api.user.AdminUserApi;
import com.coder.imagine.module.system.api.user.dto.AdminUserRespDTO;
import com.coder.imagine.module.system.enums.permission.RoleCodeEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import static com.coder.imagine.framework.common.pojo.CommonResult.success;
import static com.coder.imagine.framework.test.core.util.AssertUtils.assertServiceException;
import static com.coder.imagine.module.crm.enums.ErrorCodeConstants.CRM_PERMISSION_DENIED;
import static java.util.Collections.singleton;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * {@link CrmContractServiceImpl} 的单元测试类
 *
 * 通过 {@link AspectJProxyFactory} 代理真实的 Service，并织入真实的 {@link CrmPermissionAspect}，校验合同提交的数据权限
 *
 * @author imagine源码
 */
public class CrmContractServiceImplTest extends BaseMockitoUnitTest {

    private static final Long CONTRACT_ID = 10L;
    private static final Long LOGIN_USER_ID = 100L;
    private static final Long OWNER_USER_ID = 200L;
    private static final Long SUBORDINATE_USER_ID = 300L;

    @InjectMocks
    private CrmContractServiceImpl contractService;
    @InjectMocks
    private CrmPermissionAspect crmPermissionAspect;

    @Mock
    private CrmContractMapper contractMapper;
    @Mock
    private CrmContractProductMapper contractProductMapper;
    @Mock
    private CrmNoRedisDAO noRedisDAO;
    @Mock
    private CrmPermissionService crmPermissionService;
    @Mock
    private CrmProductService productService;
    @Mock
    private CrmCustomerService customerService;
    @Mock
    private CrmBusinessService businessService;
    @Mock
    private CrmContactService contactService;
    @Mock
    private CrmContractConfigService contractConfigService;
    @Mock
    private CrmReceivableService receivableService;
    @Mock
    private AdminUserApi adminUserApi;
    @Mock
    private BpmProcessInstanceApi bpmProcessInstanceApi;
    @Mock
    private PermissionCommonApi permissionCommonApi;

    /**
     * 织入 {@link CrmPermissionAspect} 后的 Service 代理
     */
    private CrmContractService contractServiceProxy;

    private MockedStatic<SpringUtil> springUtilMockedStatic;

    @BeforeEach
    public void setUp() {
        // 代理真实的 Service，织入真实的数据权限切面
        AspectJProxyFactory proxyFactory = new AspectJProxyFactory(contractService);
        proxyFactory.setProxyTargetClass(true);
        proxyFactory.addAspect(crmPermissionAspect);
        contractServiceProxy = proxyFactory.getProxy();
        // mock CrmPermissionUtils#isCrmAdmin() 使用的 PermissionCommonApi
        springUtilMockedStatic = mockStatic(SpringUtil.class);
        springUtilMockedStatic.when(() -> SpringUtil.getBean(PermissionCommonApi.class)).thenReturn(permissionCommonApi);
        // mock 登录用户
        MockHttpServletRequest request = new MockHttpServletRequest();
        SecurityFrameworkUtils.setLoginUser(new LoginUser().setId(LOGIN_USER_ID), request);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    public void tearDown() {
        springUtilMockedStatic.close();
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testSubmitContract_noPermission() {
        // mock 方法：该合同没有任何数据权限
        mockCrmAdmin(false);
        mockContractPermissions(Collections.emptyList());

        // 调用，并断言异常
        assertServiceException(() -> contractServiceProxy.submitContract(CONTRACT_ID, LOGIN_USER_ID),
                CRM_PERMISSION_DENIED, CrmBizTypeEnum.CRM_CONTRACT.getName());
        // 断言：未读写合同，未发起审批流程
        verifyNoInteractions(contractMapper, bpmProcessInstanceApi);
    }

    @Test
    public void testSubmitContract_otherOwner() {
        // mock 方法：该合同的负责人是其他人，当前用户不在团队内，也没有下级
        mockCrmAdmin(false);
        mockContractPermissions(Collections.singletonList(
                buildPermission(OWNER_USER_ID, CrmPermissionLevelEnum.OWNER)));
        when(adminUserApi.getUserListBySubordinate(LOGIN_USER_ID)).thenReturn(success(Collections.emptyList()));

        // 调用，并断言异常
        assertServiceException(() -> contractServiceProxy.submitContract(CONTRACT_ID, LOGIN_USER_ID),
                CRM_PERMISSION_DENIED, CrmBizTypeEnum.CRM_CONTRACT.getName());
        // 断言：未读写合同，未发起审批流程
        verifyNoInteractions(contractMapper, bpmProcessInstanceApi);
    }

    @Test
    public void testSubmitContract_readOnly() {
        // mock 方法：当前用户只有 READ 权限
        mockCrmAdmin(false);
        mockContractPermissions(Arrays.asList(
                buildPermission(OWNER_USER_ID, CrmPermissionLevelEnum.OWNER),
                buildPermission(LOGIN_USER_ID, CrmPermissionLevelEnum.READ)));
        when(adminUserApi.getUserListBySubordinate(LOGIN_USER_ID)).thenReturn(success(Collections.emptyList()));

        // 调用，并断言异常
        assertServiceException(() -> contractServiceProxy.submitContract(CONTRACT_ID, LOGIN_USER_ID),
                CRM_PERMISSION_DENIED, CrmBizTypeEnum.CRM_CONTRACT.getName());
        // 断言：未读写合同，未发起审批流程
        verifyNoInteractions(contractMapper, bpmProcessInstanceApi);
    }

    @Test
    public void testSubmitContract_write() {
        // mock 方法：当前用户有 WRITE 权限
        mockCrmAdmin(false);
        mockContractPermissions(Arrays.asList(
                buildPermission(OWNER_USER_ID, CrmPermissionLevelEnum.OWNER),
                buildPermission(LOGIN_USER_ID, CrmPermissionLevelEnum.WRITE)));
        mockDraftContractAndProcess();

        // 调用
        contractServiceProxy.submitContract(CONTRACT_ID, LOGIN_USER_ID);
        // 断言
        assertContractSubmitted();
    }

    @Test
    public void testSubmitContract_owner() {
        // mock 方法：当前用户是负责人
        mockCrmAdmin(false);
        mockContractPermissions(Collections.singletonList(
                buildPermission(LOGIN_USER_ID, CrmPermissionLevelEnum.OWNER)));
        mockDraftContractAndProcess();

        // 调用
        contractServiceProxy.submitContract(CONTRACT_ID, LOGIN_USER_ID);
        // 断言
        assertContractSubmitted();
    }

    @Test
    public void testSubmitContract_subordinateOwner() {
        // mock 方法：当前用户的下级是负责人
        mockCrmAdmin(false);
        mockContractPermissions(Collections.singletonList(
                buildPermission(SUBORDINATE_USER_ID, CrmPermissionLevelEnum.OWNER)));
        when(adminUserApi.getUserListBySubordinate(LOGIN_USER_ID)).thenReturn(success(Collections.singletonList(
                new AdminUserRespDTO().setId(SUBORDINATE_USER_ID))));
        mockDraftContractAndProcess();

        // 调用
        contractServiceProxy.submitContract(CONTRACT_ID, LOGIN_USER_ID);
        // 断言
        assertContractSubmitted();
    }

    @Test
    public void testSubmitContract_crmAdmin() {
        // mock 方法：当前用户是 CRM 管理员，不在团队内
        mockCrmAdmin(true);
        mockContractPermissions(Collections.singletonList(
                buildPermission(OWNER_USER_ID, CrmPermissionLevelEnum.OWNER)));
        mockDraftContractAndProcess();

        // 调用
        contractServiceProxy.submitContract(CONTRACT_ID, LOGIN_USER_ID);
        // 断言
        assertContractSubmitted();
        verifyNoInteractions(adminUserApi);
    }

    private void mockCrmAdmin(boolean crmAdmin) {
        when(permissionCommonApi.hasAnyRoles(LOGIN_USER_ID, RoleCodeEnum.CRM_ADMIN.getCode())).thenReturn(success(crmAdmin));
    }

    private void mockContractPermissions(List<CrmPermissionDO> permissions) {
        when(crmPermissionService.getPermissionListByBiz(CrmBizTypeEnum.CRM_CONTRACT.getType(), singleton(CONTRACT_ID)))
                .thenReturn(permissions);
    }

    private void mockDraftContractAndProcess() {
        when(contractMapper.selectById(CONTRACT_ID)).thenReturn(new CrmContractDO().setId(CONTRACT_ID)
                .setName("合同001").setAuditStatus(CrmAuditStatusEnum.DRAFT.getStatus()));
        when(bpmProcessInstanceApi.createProcessInstance(eq(LOGIN_USER_ID), argThat((BpmProcessInstanceCreateReqDTO reqDTO) ->
                Objects.equals(reqDTO.getProcessDefinitionKey(), CrmContractServiceImpl.BPM_PROCESS_DEFINITION_KEY)
                        && Objects.equals(reqDTO.getBusinessKey(), String.valueOf(CONTRACT_ID)))))
                .thenReturn(success("process-instance-id"));
    }

    private void assertContractSubmitted() {
        verify(contractMapper).updateById(argThat((CrmContractDO contract) ->
                Objects.equals(contract.getId(), CONTRACT_ID)
                        && Objects.equals(contract.getProcessInstanceId(), "process-instance-id")
                        && Objects.equals(contract.getAuditStatus(), CrmAuditStatusEnum.PROCESS.getStatus())));
    }

    private static CrmPermissionDO buildPermission(Long userId, CrmPermissionLevelEnum level) {
        return new CrmPermissionDO().setBizType(CrmBizTypeEnum.CRM_CONTRACT.getType()).setBizId(CONTRACT_ID)
                .setUserId(userId).setLevel(level.getLevel());
    }

}
