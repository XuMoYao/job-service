package com.xmy.job.application.controller;

import com.xmy.framework.common.model.Response;
import com.xmy.job.application.dto.LeetCodeSubmission;
import com.xmy.job.application.service.LeetCodeSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * LeetCode 同步接口（薄封装，业务都在 {@link LeetCodeSyncService}）。
 */
@RestController
@RequestMapping("/leetcode")
@RequiredArgsConstructor
public class LeetCodeController {

    private final LeetCodeSyncService leetCodeSyncService;


    /**
     * 每天下午一点中检测一次，当天是否刷力扣，没有则发邮件通知
     * @param userSlug
     * @return
     */
    @PostMapping("/sendWarnMessage")
    public Response<Void> sendWarnMessage(@RequestParam String userSlug) {
        leetCodeSyncService.sendWarnMessage(userSlug);
        return Response.success();
    }

    /** 查看已入库的全部提交 */
    @GetMapping("/submissions")
    public Response<List<LeetCodeSubmission>> list() {
        return Response.success(leetCodeSyncService.listAll());
    }
}
