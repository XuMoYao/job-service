package com.xmy.job.application.controller;

import com.xmy.framework.common.model.Response;
import com.xmy.job.application.dto.BirthdayReq;

import com.xmy.job.core.service.BirthdayService;
import com.xmy.notify.api.dto.EmailMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/birthday")
@RequiredArgsConstructor
public class BirthdayController {
    private final BirthdayService birthdayService;

    @PostMapping("/add")
    public Response<Void> addBirthday(@RequestBody BirthdayReq req) {
        birthdayService.add(req.getName(), req.getBirthdayType(), req.getBirthdayMD());
        return Response.success();
    }


    /**
     * 每天凌晨 00:10 执行一次
     * @return
     */
    @PostMapping("/refreshThisYearBirthdays")
    public Response<Void> refreshThisYearBirthdays() {
        birthdayService.refreshThisYearBirthdays();
        return Response.success();
    }

    /**
     * 每天早上九点执行一次
     * @return
     */
    @PostMapping("/push/today")
    public Response<Void> pushToday() {
        birthdayService.pushToday();
        return Response.success();
    }

    /**
     * 触发：每个月的27号 十点执行一次
     */
    @PostMapping("/push/nextMonth")
    public Response<Void> pushNextMonth() {
        birthdayService.pushNextMonth();
        return Response.success();
    }
}
