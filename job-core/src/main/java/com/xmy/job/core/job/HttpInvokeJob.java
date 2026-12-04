package com.xmy.job.core.job;

import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.quartz.QuartzJobBean;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.Locale;

/**
 * 通用 HTTP 回调任务，禁止同一 Job 并发重入执行。
 */
@Slf4j
@DisallowConcurrentExecution
public class HttpInvokeJob extends QuartzJobBean {
    @Autowired
    private WebClient webClient;

    @Override
    protected void executeInternal(JobExecutionContext context) {
        String jobKey = context.getJobDetail().getKey().toString();
        String method = null;
        String url = null;
        long start = System.currentTimeMillis();

        try {
            JobDataMap data = context.getMergedJobDataMap();
            String serviceName = getTrimmedText(data, "serviceName");
            String path = getTrimmedText(data, "path");
            method = getTrimmedText(data, "method");
            Object body = data.get("body");

            if (!StringUtils.hasText(serviceName) || !StringUtils.hasText(path) || !StringUtils.hasText(method)) {
                log.error("任务[{}] 参数缺失 serviceName={}, path={}, method={}",
                        jobKey, serviceName, path, method);
                return;
            }

            HttpMethod httpMethod = HttpMethod.valueOf(method.toUpperCase(Locale.ROOT));
            url = "http://" + serviceName + (path.startsWith("/") ? path : "/" + path);

            WebClient.RequestBodySpec spec = webClient
                    .method(httpMethod)
                    .uri(url);

            WebClient.RequestHeadersSpec<?> request = hasRequestBody(body, httpMethod)
                    ? spec.contentType(MediaType.APPLICATION_JSON).bodyValue(body)
                    : spec;

            ResponseEntity<String> resp = request
                    .retrieve()
                    .toEntity(String.class)
                    .block(Duration.ofSeconds(40));   // 必须带超时，略大于 HttpClient 响应超时

            log.info("任务[{}] 调用成功 {} {} -> {} 耗时{}ms", jobKey, httpMethod, url,
                    resp == null ? null : resp.getStatusCode(),
                    System.currentTimeMillis() - start);

        } catch (WebClientResponseException e) {
            log.error("任务[{}] 目标服务返回错误 {} {} -> {} {}", jobKey, method, url,
                    e.getStatusCode(), e.getResponseBodyAsString());
        } catch (Exception e) {
            // 参数异常、超时、连接失败、找不到服务实例等
            log.error("任务[{}] 调用失败 {} {}", jobKey, method, url, e);
        }
    }

    private String getTrimmedText(JobDataMap data, String key) {
        Object value = data.get(key);
        return value == null ? null : value.toString().trim();
    }

    private boolean hasRequestBody(Object body, HttpMethod httpMethod) {
        if (body == null || HttpMethod.GET.equals(httpMethod) || HttpMethod.HEAD.equals(httpMethod)) {
            return false;
        }
        if (body instanceof String str) {
            return !str.isBlank();
        }
        return true;
    }
}
