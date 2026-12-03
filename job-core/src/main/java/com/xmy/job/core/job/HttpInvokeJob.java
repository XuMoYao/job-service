package com.xmy.job.core.job;

import lombok.extern.slf4j.Slf4j;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.quartz.QuartzJobBean;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;

@Slf4j
public class HttpInvokeJob extends QuartzJobBean {
    @Autowired
    private WebClient webClient;

    @Override
    protected void executeInternal(JobExecutionContext context) {
        JobDataMap data = context.getMergedJobDataMap();
        String serviceName = data.getString("serviceName");
        String path = data.getString("path");
        String method = data.getString("method");
        String body = data.getString("body");

        String url = "http://" + serviceName + (path.startsWith("/") ? path : "/" + path);
        String jobKey = context.getJobDetail().getKey().toString();

        long start = System.currentTimeMillis();
        try {
            WebClient.RequestBodySpec spec = webClient
                    .method(HttpMethod.valueOf(method.toUpperCase()))
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON);

            WebClient.RequestHeadersSpec<?> request =
                    (body == null || body.isBlank()) ? spec : spec.bodyValue(body);

            ResponseEntity<String> resp = request
                    .retrieve()
                    .toEntity(String.class)
                    .block(Duration.ofSeconds(15));   // 必须带超时，略大于响应超时

            log.info("任务[{}] 调用成功 {} {} -> {} 耗时{}ms", jobKey, method, url,
                    resp == null ? null : resp.getStatusCode(),
                    System.currentTimeMillis() - start);

        } catch (WebClientResponseException e) {
            log.error("任务[{}] 目标服务返回错误 {} {} -> {} {}", jobKey, method, url,
                    e.getStatusCode(), e.getResponseBodyAsString());
        } catch (Exception e) {
            // 超时、连接失败、找不到服务实例等
            log.error("任务[{}] 调用失败 {} {}", jobKey, method, url, e);
        }
    }
}
