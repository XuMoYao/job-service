package com.xmy.job.application.controller;

import com.xmy.job.core.service.JobSchedulerService;
import lombok.RequiredArgsConstructor;
import org.quartz.SchedulerException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final JobSchedulerService jobSchedulerService;

    @PostMapping("/demo")
    public String demo()  {
        Map<String, Object> params = new HashMap<>();
        params.put("serviceName", "notify-service");
        params.put("path", "/email");
        params.put("method", "POST");

        // 每 10 秒触发一次
        try {
            jobSchedulerService.addCronJob("demo-job", "default", "0/10 * * * * ?", params);
        } catch (SchedulerException e) {
            throw new RuntimeException(e);
        }
        return "ok";
    }

    @DeleteMapping("/demo")
    public String remove()  {
        try {
            jobSchedulerService.delete("demo-job", "default");
        } catch (SchedulerException e) {
            throw new RuntimeException(e);
        }
        return "ok";
    }
}
