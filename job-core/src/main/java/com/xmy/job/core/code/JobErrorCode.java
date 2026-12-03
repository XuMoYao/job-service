package com.xmy.job.core.code;

import com.xmy.framework.common.code.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 调度中心错误码。
 *
 * <p>编码规则：5 位数字，0 开头由框架独占，调度服务使用 1 开头。
 * <ul>
 *   <li>10xxx 脚本执行域：参数、脚本文件、超时、执行失败</li>
 *   <li>11xxx 定时任务域：调度操作失败</li>
 * </ul>
 *
 * <p>最终对外呈现为「服务名缩写.数字编码」，例如 {@code JOB.10003}，
 * 服务名缩写由配置 {@code xmy.service.abbr} 决定。
 */
@Getter
@RequiredArgsConstructor
public enum JobErrorCode implements ErrorCode {

    // ---------- 10xxx 脚本执行 ----------
    /** 脚本名 / 脚本入参不合法（包含非法字符、为空等） */
    SCRIPT_INVALID_PARAM("10001", "脚本参数不合法"),

    /** 脚本未在白名单注册或文件不存在 */
    SCRIPT_NOT_FOUND("10002", "脚本不存在"),

    /** 脚本执行超过配置的超时时间 */
    SCRIPT_TIMEOUT("10003", "脚本执行超时"),

    /** 脚本退出码非 0 或结果解析失败 */
    SCRIPT_EXECUTE_FAILED("10004", "脚本执行失败"),

    // ---------- 11xxx 定时任务调度 ----------
    /** Quartz 调度操作失败（新增、暂停、恢复、删除） */
    TIMER_SCHEDULE_FAILED("11001", "定时任务调度失败");

    private final String code;

    private final String message;
}
