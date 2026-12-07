package com.coder.imagine.module.oa.service.travel.listener;

import com.coder.imagine.module.bpm.api.event.BpmProcessInstanceStatusEvent;
import com.coder.imagine.module.bpm.api.event.BpmProcessInstanceStatusEventListener;
import com.coder.imagine.module.oa.enums.BpmModelConstants;
import com.coder.imagine.module.oa.service.travel.OaTravelApplyService;
import jakarta.annotation.Resource;
import com.coder.imagine.module.oa.enums.ApiConstants;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 出差申请审批结果监听器
 *
 * @author imagine源码
 */
@RestController
@Validated
public class OaTravelApplyStatusListener extends BpmProcessInstanceStatusEventListener {

    @Resource
    private OaTravelApplyService travelApplyService;

    @Override
    public String getProcessDefinitionKey() {
        return BpmModelConstants.TRAVEL_APPLY;
    }

    @Override
    @PostMapping(ApiConstants.PREFIX + "/travel-apply/update-audit-status") // 提供给 bpm-server RPC 调用
    protected void onEvent(@RequestBody BpmProcessInstanceStatusEvent event) {
        travelApplyService.updateTravelApplyStatus(Long.parseLong(event.getBusinessKey()), event.getStatus());
    }

}
