package com.xmy.job.application.dto.leetcode;

import lombok.Data;

/**
 * LeetCode 单条最近 AC 提交记录。
 */
@Data
public class LeetCodeSubmission {

    /** 提交 ID */
    private String submissionId;

    /** 提交时间（Unix 秒级时间戳） */
    private Long submitTime;

    /** 英文标题 */
    private String title;

    /** 中文标题 */
    private String translatedTitle;

    /** 标题 slug */
    private String titleSlug;

    /** 题目前端 ID，例如 "3" */
    private String questionFrontendId;
}
