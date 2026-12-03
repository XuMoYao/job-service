package com.xmy.job.application.script;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 通用脚本执行器：只管「安全地跑脚本、拿回 stdout」。
 *
 * <p>标准流程：
 * <ol>
 *   <li>通过 {@link ScriptRegistry} 把脚本名解析为白名单内的真实路径（防任意脚本调用）；</li>
 *   <li>净化参数（拒绝空值、超长与控制字符；列表传参不经 shell，天然无注入风险）；</li>
 *   <li>构造 {@link ProcessBuilder}，设置 {@code PYTHONIOENCODING=utf-8}；</li>
 *   <li>并发读取 stdout / stderr，避免管道缓冲区填满导致进程阻塞死锁；</li>
 *   <li>超时未结束则 {@code destroyForcibly} 强杀；</li>
 *   <li>任何结果都收敛为 {@link ScriptResult} 信封返回，本类不抛异常。</li>
 * </ol>
 *
 * <p>业务语义（退出码是否为错、stdout 如何解析）由调用方决定。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScriptExecutor {

    /** 单个参数最大长度 */
    private static final int MAX_ARG_LENGTH = 256;

    private final ScriptRegistry registry;

    private final ScriptProperties properties;

    /**
     * 执行脚本。
     *
     * @param scriptName 白名单中的脚本名，如 {@code leetcode_recent_ac.py}
     * @param args       脚本参数
     * @return 执行结果信封；data 为 stdout
     */
    public ScriptResult<String> run(String scriptName, String... args) {
        final Path script;
        final List<String> safeArgs;
        try {
            script = registry.resolve(scriptName);
            safeArgs = sanitizeArgs(args);
        } catch (Exception e) {
            return ScriptResult.fail(ScriptResult.CODE_INVALID, e.getMessage());
        }

        List<String> command = new ArrayList<>();
        command.add(properties.getCommand());
        command.add(script.toString());
        command.addAll(safeArgs);

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.environment().put("PYTHONIOENCODING", "utf-8");

        long start = System.currentTimeMillis();
        Process process;
        try {
            process = pb.start();
        } catch (IOException e) {
            return ScriptResult.fail(ScriptResult.CODE_LAUNCH_FAILED, "无法启动脚本进程: " + e.getMessage());
        }

        // 并发读取 stdout / stderr，避免任一管道缓冲区填满导致进程阻塞死锁
        ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
        ByteArrayOutputStream errBuf = new ByteArrayOutputStream();
        Thread outThread = drainAsync(process.getInputStream(), outBuf);
        Thread errThread = drainAsync(process.getErrorStream(), errBuf);

        boolean finished;
        try {
            finished = process.waitFor(properties.getTimeoutSeconds(), TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            return ScriptResult.fail(ScriptResult.CODE_LAUNCH_FAILED, "脚本执行被中断");
        }

        // 进程结束后流会读到 EOF，等待读流线程收尾
        joinQuietly(outThread);
        joinQuietly(errThread);

        if (!finished) {
            process.destroyForcibly();
            return ScriptResult.fail(ScriptResult.CODE_TIMEOUT,
                    "脚本执行超过 " + properties.getTimeoutSeconds() + "s 已被强制终止");
        }

        int exitCode = process.exitValue();
        String stdout = outBuf.toString(StandardCharsets.UTF_8);
        String stderr = errBuf.toString(StandardCharsets.UTF_8);
        log.debug("脚本执行完成: script={}, exitCode={}, duration={}ms",
                scriptName, exitCode, System.currentTimeMillis() - start);

        if (exitCode != 0) {
            return ScriptResult.fail(exitCode,
                    stderr == null || stderr.isBlank() ? "脚本退出码: " + exitCode : stderr.trim());
        }
        return ScriptResult.success(stdout);
    }

    private List<String> sanitizeArgs(String... args) {
        List<String> safe = new ArrayList<>();
        if (args == null) {
            return safe;
        }
        for (String arg : args) {
            if (!StringUtils.hasText(arg)) {
                throw new IllegalArgumentException("脚本参数不能为空");
            }
            if (arg.length() > MAX_ARG_LENGTH) {
                throw new IllegalArgumentException("脚本参数过长");
            }
            for (int i = 0; i < arg.length(); i++) {
                char c = arg.charAt(i);
                if (c == 0 || (c < 32 && c != '\t')) {
                    throw new IllegalArgumentException("脚本参数包含非法字符");
                }
            }
            safe.add(arg);
        }
        return safe;
    }

    private Thread drainAsync(InputStream in, ByteArrayOutputStream target) {
        Thread t = new Thread(() -> {
            byte[] buf = new byte[4096];
            int len;
            try {
                while ((len = in.read(buf)) != -1) {
                    target.write(buf, 0, len);
                }
            } catch (IOException e) {
                // 进程被销毁时流可能异常关闭，忽略
            } finally {
                try {
                    in.close();
                } catch (IOException ignored) {
                    // ignore
                }
            }
        }, "script-exec-drain");
        t.setDaemon(true);
        t.start();
        return t;
    }

    private void joinQuietly(Thread t) {
        try {
            t.join(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
