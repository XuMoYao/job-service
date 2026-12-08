package com.xmy.job.application.controller;

import com.xmy.framework.common.model.Response;
import com.xmy.job.application.dto.BirthdayReq;

import com.xmy.job.core.service.BirthdayService;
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
        birthdayService.addBirthday(req.getName(), req.getBirthdayType(), req.getBirthdayMD());
        return Response.success();
    }


    @PostMapping("/refreshThisYearBirthdays")
    public Response<Void> refreshThisYearBirthdays() {
        birthdayService.refreshThisYearBirthdays();
        return Response.success();
    }

    @PostMapping("/push/today")
    public Response<Void> pushToday() {
        birthdayService.pushToday();
        return Response.success();
    }

    /**
     * 触发：推送下个月过生日的人员。建议每月最后几天或月底执行一次。
     */
    @PostMapping("/push/nextMonth")
    public Response<Void> pushNextMonth() {
        birthdayService.pushNextMonth();
        return Response.success();
    }
}
