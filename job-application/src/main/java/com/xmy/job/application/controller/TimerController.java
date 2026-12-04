package com.xmy.job.application.controller;

import com.xmy.framework.common.model.Response;
import com.xmy.job.application.dto.CronTimerRequest;
import com.xmy.job.application.dto.OnceTimerRequest;
import com.xmy.job.core.service.JobSchedulerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.ZoneId;
import java.util.Date;

/**
 * 定时任务管理接口（薄封装，调度操作与异常处理都在 {@link JobSchedulerService}）。
 */
@RestController
@RequestMapping("/timers")
@RequiredArgsConstructor
public class TimerController {

    private final JobSchedulerService jobSchedulerService;

    /** 新增 cron 周期任务 */
    @PostMapping("/cron")
    public Response<Void> createCron(@Valid @RequestBody CronTimerRequest request) {
        jobSchedulerService.addCronJob(request.getJobName(), request.getGroup(),
                request.getCron(), request.getParams());
        return Response.success();
    }

    /** 新增一次性任务 */
    @PostMapping("/once")
    public Response<Void> createOnce(@Valid @RequestBody OnceTimerRequest request) {
        Date fireTime = Date.from(request.getFireTime()
                .atZone(ZoneId.systemDefault()).toInstant());
        jobSchedulerService.addOnceJob(request.getJobName(), request.getGroup(),
                fireTime, request.getParams());
        return Response.success();
    }

    /** 暂停任务 */
    @PutMapping("/pause")
    public Response<Void> pause(@RequestParam String group, @RequestParam String jobName) {
        jobSchedulerService.pause(jobName, group);
        return Response.success();
    }

    /** 恢复任务 */
    @PutMapping("/resume")
    public Response<Void> resume(@RequestParam String group, @RequestParam String jobName) {
        jobSchedulerService.resume(jobName, group);
        return Response.success();
    }

    /** 删除任务 */
    @DeleteMapping("/delete")
    public Response<Void> delete(@RequestParam String group, @RequestParam String jobName) {
        jobSchedulerService.delete(jobName, group);
        return Response.success();
    }
}
