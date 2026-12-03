package com.xmy.job.core.service;

import com.xmy.framework.common.exception.BizException;
import com.xmy.job.core.code.JobErrorCode;
import com.xmy.job.core.job.HttpInvokeJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobSchedulerService {

    private final Scheduler scheduler;   // Spring Boot 自动注入

    /**
     * 创建 cron 周期任务
     */
    public void addCronJob(String jobName, String group, String cron,
                           Map<String, Object> params) {
        try {
            JobDetail jobDetail = JobBuilder.newJob(HttpInvokeJob.class)
                    .withIdentity(jobName, group)
                    .usingJobData(buildJobData(params))
                    .storeDurably()
                    .build();

            Trigger trigger = TriggerBuilder.newTrigger()
                    .withIdentity(jobName, group)
                    .withSchedule(CronScheduleBuilder.cronSchedule(cron)
                            .withMisfireHandlingInstructionDoNothing())
                    .build();

            scheduler.scheduleJob(jobDetail, trigger);
            log.info("周期任务创建成功 [{}.{}], cron={}", group, jobName, cron);
        } catch (Exception e) {
            // 包括 SchedulerException、cron 表达式非法、同名任务已存在等
            log.error("周期任务创建失败 [{}.{}], cron={}", group, jobName, cron, e);
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED,
                    "周期任务创建失败: " + e.getMessage(), e);
        }
    }

    /**
     * 创建一次性任务
     */
    public void addOnceJob(String jobName, String group, Date fireTime,
                           Map<String, Object> params) {
        try {
            JobDetail jobDetail = JobBuilder.newJob(HttpInvokeJob.class)
                    .withIdentity(jobName, group)
                    .usingJobData(buildJobData(params))
                    .build();

            Trigger trigger = TriggerBuilder.newTrigger()
                    .withIdentity(jobName, group)
                    .startAt(fireTime)      // 到这个时间触发一次，不重复
                    .build();

            scheduler.scheduleJob(jobDetail, trigger);
            log.info("一次性任务创建成功 [{}.{}], fireTime={}", group, jobName, fireTime);
        } catch (Exception e) {
            log.error("一次性任务创建失败 [{}.{}], fireTime={}", group, jobName, fireTime, e);
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED,
                    "一次性任务创建失败: " + e.getMessage(), e);
        }
    }

    public void pause(String jobName, String group) {
        try {
            scheduler.pauseJob(JobKey.jobKey(jobName, group));
            log.info("任务暂停成功 [{}.{}]", group, jobName);
        } catch (SchedulerException e) {
            log.error("任务暂停失败 [{}.{}]", group, jobName, e);
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED,
                    "任务暂停失败: " + e.getMessage(), e);
        }
    }

    public void resume(String jobName, String group) {
        try {
            scheduler.resumeJob(JobKey.jobKey(jobName, group));
            log.info("任务恢复成功 [{}.{}]", group, jobName);
        } catch (SchedulerException e) {
            log.error("任务恢复失败 [{}.{}]", group, jobName, e);
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED,
                    "任务恢复失败: " + e.getMessage(), e);
        }
    }

    public void delete(String jobName, String group) {
        try {
            scheduler.deleteJob(JobKey.jobKey(jobName, group));
            log.info("任务删除成功 [{}.{}]", group, jobName);
        } catch (SchedulerException e) {
            log.error("任务删除失败 [{}.{}]", group, jobName, e);
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED,
                    "任务删除失败: " + e.getMessage(), e);
        }
    }

    private JobDataMap buildJobData(Map<String, Object> params) {
        return params == null ? new JobDataMap() : new JobDataMap(params);
    }
}
