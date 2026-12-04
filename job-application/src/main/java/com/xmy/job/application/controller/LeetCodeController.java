package com.xmy.job.application.controller;

import com.xmy.framework.common.model.Response;
import com.xmy.job.application.service.LeetCodeSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * LeetCode 同步接口（薄封装，业务都在 {@link LeetCodeSyncService}）。
 */
@RestController
@RequestMapping("/leetcode")
@RequiredArgsConstructor
public class LeetCodeController {

    private final LeetCodeSyncService leetCodeSyncService;

    @PostMapping("/sendWarnMessage")
    public Response<Void> sendWarnMessage() {
        leetCodeSyncService.sendWarnMessage();
        return Response.success();
    }

}
