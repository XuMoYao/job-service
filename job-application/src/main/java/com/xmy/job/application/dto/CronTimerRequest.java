package com.xmy.job.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Map;

/**
 * 新增 cron 周期任务的请求体。
 *
 * <p>{@code params} 会写入 JobDataMap，HttpInvokeJob 目前从中读取
 * {@code serviceName}、{@code path}、{@code method}、{@code body} 四个键。
 */
@Data
public class CronTimerRequest {

    /** 任务名，同一 group 下唯一 */
    @NotBlank(message = "jobName 不能为空")
    private String jobName;

    /** 任务分组 */
    @NotBlank(message = "group 不能为空")
    private String group;

    /** cron 表达式 */
    @NotBlank(message = "cron 不能为空")
    private String cron;

    /** 透传给任务的参数 */
    @NotEmpty(message = "params 不能为空")
    private Map<String, Object> params;
}
