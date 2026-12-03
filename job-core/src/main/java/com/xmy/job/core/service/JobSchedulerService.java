package com.xmy.job.core.service;

import com.xmy.job.core.job.HttpInvokeJob;
import lombok.RequiredArgsConstructor;
import org.quartz.*;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class JobSchedulerService {

    private final Scheduler scheduler;   // Spring Boot 自动注入

    /** 创建 cron 周期任务 */
    public void addCronJob(String jobName, String group, String cron,
                           Map<String, Object> params) throws SchedulerException {
        JobDetail jobDetail = JobBuilder.newJob(HttpInvokeJob.class)
                .withIdentity(jobName, group)
                .usingJobData(new JobDataMap(params))
                .storeDurably()
                .build();

        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity(jobName, group)
                .withSchedule(CronScheduleBuilder.cronSchedule(cron)
                        .withMisfireHandlingInstructionDoNothing())
                .build();

        scheduler.scheduleJob(jobDetail, trigger);
    }

    /** 创建一次性任务 */
    public void addOnceJob(String jobName, String group, Date fireTime,
                           Map<String, Object> params) throws SchedulerException {
        JobDetail jobDetail = JobBuilder.newJob(HttpInvokeJob.class)
                .withIdentity(jobName, group)
                .usingJobData(new JobDataMap(params))
                .build();

        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity(jobName, group)
                .startAt(fireTime)      // 到这个时间触发一次，不重复
                .build();

        scheduler.scheduleJob(jobDetail, trigger);
    }

    public void pause(String jobName, String group) throws SchedulerException {
        scheduler.pauseJob(JobKey.jobKey(jobName, group));
    }

    public void resume(String jobName, String group) throws SchedulerException {
        scheduler.resumeJob(JobKey.jobKey(jobName, group));
    }

    public void delete(String jobName, String group) throws SchedulerException {
        scheduler.deleteJob(JobKey.jobKey(jobName, group));
    }
}
