package com.xmy.job.application.script;

/**
 * 脚本执行结果信封。
 *
 * <p>脚本层的统一返回契约：{@code code} 表示执行状态，{@code message} 为错误信息，
 * {@code data} 为脚本标准输出（由调用方决定如何解析）。
 *
 * <p>code 约定：
 * <ul>
 *   <li>{@code 0} 执行成功</li>
 *   <li>{@code >0} 脚本进程退出码（脚本自身失败）</li>
 *   <li>{@link #CODE_TIMEOUT} 超时</li>
 *   <li>{@link #CODE_LAUNCH_FAILED} 进程启动失败 / 执行被中断</li>
 *   <li>{@link #CODE_INVALID} 脚本名未注册 / 参数非法</li>
 * </ul>
 *
 * @param code    执行状态码
 * @param message 错误信息（成功时为空或 "success"）
 * @param data    脚本 stdout 内容
 */
public record ScriptResult<T>(int code, String message, T data) {

    public static final int CODE_SUCCESS = 0;

    public static final int CODE_TIMEOUT = -1;

    public static final int CODE_LAUNCH_FAILED = -2;

    public static final int CODE_INVALID = -3;

    public static <T> ScriptResult<T> success(T data) {
        return new ScriptResult<>(CODE_SUCCESS, "success", data);
    }

    public static <T> ScriptResult<T> fail(int code, String message) {
        return new ScriptResult<>(code, message, null);
    }

    public boolean isSuccess() {
        return code == CODE_SUCCESS;
    }
}
