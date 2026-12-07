package com.coder.imagine.module.infra.controller.admin.supportchat;

import com.coder.imagine.framework.apilog.core.annotation.ApiAccessLog;
import com.coder.imagine.framework.common.enums.UserTypeEnum;
import com.coder.imagine.framework.common.pojo.CommonResult;
import com.coder.imagine.framework.security.core.LoginUser;
import com.coder.imagine.framework.security.core.util.SecurityFrameworkUtils;
import com.coder.imagine.framework.tenant.core.util.TenantUtils;
import com.coder.imagine.module.infra.controller.admin.supportchat.vo.SupportChatDataSourceRespVO;
import com.coder.imagine.module.infra.controller.admin.supportchat.vo.SupportChatQueryReqVO;
import com.coder.imagine.module.infra.service.db.SupportChatDataSourceService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;

import static com.coder.imagine.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static com.coder.imagine.framework.common.exception.util.ServiceExceptionUtil.exception;
import static com.coder.imagine.framework.common.pojo.CommonResult.success;

/** 以当前后台用户的身份访问客服专用的连接目录与个人数据查询。 */
@Hidden
@RestController
@RequestMapping("/infra/support-chat")
@PreAuthorize("isAuthenticated()")
@ApiAccessLog(enable = false)
public class SupportChatDataSourceController {

    @Resource
    private SupportChatDataSourceService dataSourceService;

    @GetMapping("/data-sources")
    public CommonResult<List<SupportChatDataSourceRespVO>> getDataSources(HttpServletRequest request) {
        requireLoginUser(request);
        return success(dataSourceService.getDataSources());
    }

    @PostMapping("/query")
    public CommonResult<String> query(@Valid @RequestBody SupportChatQueryReqVO reqVO, HttpServletRequest request) {
        LoginUser user = requireLoginUser(request);
        return success(dataSourceService.query(reqVO, user));
    }

    private LoginUser requireLoginUser(HttpServletRequest request) {
        LoginUser user = SecurityFrameworkUtils.getLoginUser();
        // AI 服务直连并传入登录令牌；只使用认证所得的身份和所属租户。
        if (request.getHeader(SecurityFrameworkUtils.LOGIN_USER_HEADER) != null || user == null
                || !UserTypeEnum.ADMIN.getValue().equals(user.getUserType()) || user.getId() == null
                || (TenantUtils.isTenantEnable() && user.getTenantId() == null)) {
            throw exception(FORBIDDEN);
        }
        return user;
    }

}
