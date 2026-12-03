package com.xmy.job.application.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 新增一次性任务的请求体。
 *
 * <p>{@code params} 会原样写入 JobDataMap，HttpInvokeJob 目前从中读取
 * {@code serviceName}、{@code path}、{@code method}、{@code body} 四个键。
 */
@Data
public class OnceTimerRequest {

    /** 任务名，同一 group 下唯一 */
    private String jobName;

    /** 任务分组 */
    private String group;

    /** 触发时间，ISO 格式如 2026-12-03T10:30:00 */
    private LocalDateTime fireTime;

    /** 透传给任务的参数 */
    private Map<String, Object> params;
}
