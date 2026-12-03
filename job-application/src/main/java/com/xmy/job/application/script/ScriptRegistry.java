package com.xmy.job.application.script;

import com.xmy.framework.common.exception.BizException;
import com.xmy.job.application.code.JobErrorCode;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * 脚本白名单注册表：脚本名称 → 磁盘上的真实路径。
 *
 * <p>只有注册过的脚本才允许被执行（白名单），杜绝任意路径脚本调用：
 * <ul>
 *   <li>启动时扫描 classpath {@code scripts/} 下的 {@code *.py}，释放到临时目录后注册
 *       （兼容 IDE 与 jar 包两种运行方式）；</li>
 *   <li>若配置了 {@code xmy.job.python.scripts-dir}，额外注册该目录下的 {@code *.py}。</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScriptRegistry {

    /** 脚本名白名单：仅允许字母/数字/_/./- 且必须以 .py 结尾，防止路径穿越 */
    private static final Pattern SCRIPT_NAME = Pattern.compile("^[\\w.-]+\\.py$");

    /** classpath 下脚本目录前缀 */
    private static final String CLASSPATH_SCRIPT_DIR = "scripts/";

    private final ScriptProperties properties;

    /** 白名单：脚本名 → 真实路径 */
    private final Map<String, Path> registry = new ConcurrentHashMap<>();

    /** classpath 脚本释放到的临时工作目录 */
    private Path workDir;

    @PostConstruct
    public void init() throws IOException {
        workDir = Files.createTempDirectory("job-scripts-");
        workDir.toFile().deleteOnExit();

        registerClasspathScripts();
        registerExternalScripts();

        log.info("脚本白名单注册完成: {}", registry.keySet());
    }

    /**
     * 解析脚本名为真实路径；未注册或名称非法时抛出 {@link BizException}。
     */
    public Path resolve(String scriptName) {
        if (!StringUtils.hasText(scriptName) || !SCRIPT_NAME.matcher(scriptName).matches()) {
            throw new BizException(JobErrorCode.SCRIPT_INVALID_PARAM, "非法的脚本名: " + scriptName);
        }
        Path path = registry.get(scriptName);
        if (path == null) {
            throw new BizException(JobErrorCode.SCRIPT_NOT_FOUND, "未注册的脚本: " + scriptName);
        }
        return path;
    }

    /** 已注册（允许执行）的脚本名集合 */
    public Set<String> listRegistered() {
        return Set.copyOf(registry.keySet());
    }

    private void registerClasspathScripts() throws IOException {
        ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources(
                ResourcePatternResolver.CLASSPATH_ALL_URL_PREFIX + CLASSPATH_SCRIPT_DIR + "*.py");
        for (Resource resource : resources) {
            String name = resource.getFilename();
            if (name == null || !SCRIPT_NAME.matcher(name).matches()) {
                continue;
            }
            Path target = workDir.resolve(name);
            try (InputStream in = resource.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            target.toFile().deleteOnExit();
            registry.put(name, target);
            log.debug("注册 classpath 脚本: {} -> {}", name, target);
        }
    }

    private void registerExternalScripts() throws IOException {
        if (!StringUtils.hasText(properties.getScriptsDir())) {
            return;
        }
        Path dir = Path.of(properties.getScriptsDir()).toAbsolutePath().normalize();
        if (!Files.isDirectory(dir)) {
            log.warn("配置的外部脚本目录不存在: {}", dir);
            return;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.py")) {
            for (Path p : stream) {
                String name = p.getFileName().toString();
                if (SCRIPT_NAME.matcher(name).matches() && Files.isRegularFile(p)) {
                    registry.put(name, p);
                    log.debug("注册外部脚本: {} -> {}", name, p);
                }
            }
        }
    }
}
