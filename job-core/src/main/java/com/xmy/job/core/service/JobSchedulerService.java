package com.xmy.job.core.service;

import com.xmy.framework.common.exception.BizException;
import com.xmy.job.core.code.JobErrorCode;
import com.xmy.job.core.job.HttpInvokeJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.Serializable;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobSchedulerService {

    private static final Set<HttpMethod> SUPPORTED_METHODS = Set.of(HttpMethod.values());

    private final Scheduler scheduler;

    /**
     * 创建 cron 周期任务
     */
    public void addCronJob(String jobName, String group, String cron,
                           Map<String, Object> params) {
        validateJobIdentity(jobName, group);
        if (!StringUtils.hasText(cron) || !CronExpression.isValidExpression(cron.trim())) {
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED, "非法的 cron 表达式: " + cron);
        }
        JobDataMap jobDataMap = validateAndBuildJobData(params);

        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity(jobName, group)
                .withSchedule(CronScheduleBuilder.cronSchedule(cron.trim())
                        .withMisfireHandlingInstructionDoNothing())
                .build();

        scheduleHttpJob(jobName, group, jobDataMap, trigger, true, "周期任务", "cron=" + cron);
    }

    /**
     * 创建一次性任务
     */
    public void addOnceJob(String jobName, String group, Date fireTime,
                           Map<String, Object> params) {
        validateJobIdentity(jobName, group);
        if (fireTime == null) {
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED, "触发时间 fireTime 不能为空");
        }
        JobDataMap jobDataMap = validateAndBuildJobData(params);

        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity(jobName, group)
                .startAt(fireTime)      // 到这个时间触发一次，不重复
                .build();

        scheduleHttpJob(jobName, group, jobDataMap, trigger, false, "一次性任务", "fireTime=" + fireTime);
    }

    private void scheduleHttpJob(String jobName, String group, JobDataMap jobDataMap,
                                 Trigger trigger, boolean durable, String taskType, String detailLog) {
        try {
            if (scheduler.checkExists(JobKey.jobKey(jobName, group))) {
                throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED,
                        "定时任务已存在: " + group + "." + jobName);
            }
            JobBuilder jobBuilder = JobBuilder.newJob(HttpInvokeJob.class)
                    .withIdentity(jobName, group)
                    .usingJobData(jobDataMap);
            if (durable) {
                jobBuilder.storeDurably();
            }

            scheduler.scheduleJob(jobBuilder.build(), trigger);
            log.info("{}创建成功 [{}.{}], {}", taskType, group, jobName, detailLog);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("{}创建失败 [{}.{}], {}", taskType, group, jobName, detailLog, e);
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED,
                    taskType + "创建失败: " + e.getMessage(), e);
        }
    }

    public void pause(String jobName, String group) {
        validateJobIdentity(jobName, group);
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
        validateJobIdentity(jobName, group);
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
        validateJobIdentity(jobName, group);
        try {
            scheduler.deleteJob(JobKey.jobKey(jobName, group));
            log.info("任务删除成功 [{}.{}]", group, jobName);
        } catch (SchedulerException e) {
            log.error("任务删除失败 [{}.{}]", group, jobName, e);
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED,
                    "任务删除失败: " + e.getMessage(), e);
        }
    }

    private void validateJobIdentity(String jobName, String group) {
        if (!StringUtils.hasText(jobName) || !StringUtils.hasText(group)) {
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED, "jobName 和 group 不能为空");
        }
    }

    private JobDataMap validateAndBuildJobData(Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED, "params 不能为空");
        }
        String serviceName = requireNonBlankParam(params, "serviceName");
        String path = requireNonBlankParam(params, "path");
        String method = requireNonBlankParam(params, "method").toUpperCase(Locale.ROOT);
        HttpMethod httpMethod = HttpMethod.valueOf(method);
        if (!SUPPORTED_METHODS.contains(httpMethod)) {
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED, "不支持的 HTTP method: " + method);
        }

        for (Map.Entry<String, Object> entry : params.entrySet()) {
            Object value = entry.getValue();
            if (value != null && !(value instanceof Serializable)) {
                throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED,
                        "params 参数不可序列化: " + entry.getKey());
            }
        }

        JobDataMap jobDataMap = new JobDataMap(params);
        jobDataMap.put("serviceName", serviceName);
        jobDataMap.put("path", path);
        jobDataMap.put("method", method);
        return jobDataMap;
    }

    private String requireNonBlankParam(Map<String, Object> params, String key) {
        Object value = params.get(key);
        if (!(value instanceof String str) || !StringUtils.hasText(str)) {
            throw new BizException(JobErrorCode.TIMER_SCHEDULE_FAILED,
                    "params." + key + " 必须为非空字符串");
        }
        return str.trim();
    }
}
