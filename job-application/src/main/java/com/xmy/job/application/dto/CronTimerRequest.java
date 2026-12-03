package com.xmy.job.application.dto;

import lombok.Data;

import java.util.Map;

/**
 * 新增 cron 周期任务的请求体。
 *
 * <p>{@code params} 会原样写入 JobDataMap，HttpInvokeJob 目前从中读取
 * {@code serviceName}、{@code path}、{@code method}、{@code body} 四个键。
 */
@Data
public class CronTimerRequest {

    /** 任务名，同一 group 下唯一 */
    private String jobName;

    /** 任务分组 */
    private String group;

    /** cron 表达式 */
    private String cron;

    /** 透传给任务的参数 */
    private Map<String, Object> params;
}
