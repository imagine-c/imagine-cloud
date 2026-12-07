package com.coder.imagine.module.oa.job.schedule;

import cn.hutool.core.util.StrUtil;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.coder.imagine.framework.tenant.core.job.TenantJob;
import com.coder.imagine.module.oa.service.schedule.OaScheduleService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * OA 日程提醒 Job
 *
 * @author imagine源码
 */
@Component
public class OaScheduleReminderJob {

    @Resource
    private OaScheduleService scheduleService;

    @XxlJob("oaScheduleReminderJob")
    @TenantJob
    public String execute() {
        int count = scheduleService.sendScheduleReminders();
        return StrUtil.format("发送日程提醒 {} 条", count);
    }

}
