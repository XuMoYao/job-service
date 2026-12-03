package com.xmy.job.application.script;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Python 脚本执行配置，前缀 {@code xmy.job.python}。
 *
 * <p>脚本查找顺序（由 {@link ScriptRegistry} 实现）：
 * <ol>
 *   <li>从 classpath 的 {@code scripts/} 目录扫描并注册（随项目打包，默认方式）；</li>
 *   <li>若配置了 {@link #scriptsDir}，额外扫描该外部目录下的 {@code *.py} 并注册。</li>
 * </ol>
 */
@Data
@Component
@ConfigurationProperties(prefix = "xmy.job.python")
public class ScriptProperties {

    /** Python 可执行命令，例如 {@code python} / {@code python3} / 绝对路径 */
    private String command = "python";

    /** 单次脚本执行超时时间（秒），超时后强制销毁进程 */
    private int timeoutSeconds = 30;

    /**
     * 外部脚本目录。不填则只注册 classpath {@code scripts/} 下的脚本。
     * <p>例如 {@code ./scripts} 或 {@code /data/job/scripts}。
     */
    private String scriptsDir;
}
