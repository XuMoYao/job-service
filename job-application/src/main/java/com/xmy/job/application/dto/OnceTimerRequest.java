package com.xmy.job.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 新增一次性任务的请求体。
 *
 * <p>{@code params} 会写入 JobDataMap，HttpInvokeJob 目前从中读取
 * {@code serviceName}、{@code path}、{@code method}、{@code body} 四个键。
 */
@Data
public class OnceTimerRequest {

    /** 任务名，同一 group 下唯一 */
    @NotBlank(message = "jobName 不能为空")
    private String jobName;

    /** 任务分组 */
    @NotBlank(message = "group 不能为空")
    private String group;

    /** 触发时间，ISO 格式如 2026-12-03T10:30:00 */
    @NotNull(message = "fireTime 不能为空")
    private LocalDateTime fireTime;

    /** 透传给任务的参数 */
    @NotEmpty(message = "params 不能为空")
    private Map<String, Object> params;
}
