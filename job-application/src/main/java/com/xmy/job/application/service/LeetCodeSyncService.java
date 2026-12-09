package com.xmy.job.application.service;

import com.xmy.framework.common.config.DynamicConfigReader;
import com.xmy.framework.common.exception.BizException;
import com.xmy.job.application.dto.leetcode.LeetCodeSubmission;
import com.xmy.job.application.dto.leetcode.User;
import com.xmy.job.application.script.ScriptExecutor;
import com.xmy.job.application.script.ScriptResult;
import com.xmy.job.core.code.JobErrorCode;
import com.xmy.job.core.tools.UnixTimeUtils;
import com.xmy.notify.api.client.NotifyClient;
import com.xmy.notify.api.dto.EmailMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * LeetCode 最近 AC 同步业务：调用脚本 → 解析 JSON → 去重 → 入库。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LeetCodeSyncService {

    /**
     * userSlug 只允许字母、数字、下划线、连字符，防止传入奇怪的参数
     */
    private static final Pattern SLUG_PATTERN = Pattern.compile("^[\\w-]{1,64}$");

    /**
     * 白名单中的脚本名（classpath scripts/ 下的文件名）
     */
    private static final String SCRIPT_NAME = "leetcode_recent_ac.py";

    private final ScriptExecutor scriptExecutor;

    private final ObjectMapper objectMapper;

    /**
     * 简易入库：submissionId -> 提交记录（内存实现，后续可平滑替换为 DB 持久层）
     */
    private final Map<String, LeetCodeSubmission> store = new ConcurrentHashMap<>();

    private final NotifyClient notifyClient;

    private final DynamicConfigReader dynamicConfigReader;

    /**
     * 同步某用户的最近 AC 提交。
     *
     * @return 本次新入库的提交列表（已按 submissionId 去重）
     */
    public void sendWarnMessage() {
        List<User> userList = dynamicConfigReader.getObjectList("leetcode.recipients.users", User.class);
        for (User user : userList) {
            String userSlug = user.getName();
            if (userSlug == null || !SLUG_PATTERN.matcher(userSlug).matches()) {
                throw new BizException(JobErrorCode.SCRIPT_INVALID_PARAM, "非法的 userSlug: " + userSlug);
            }

            ScriptResult<String> result = scriptExecutor.run(SCRIPT_NAME, userSlug);
            if (!result.isSuccess()) {
                log.warn("leetcode 脚本执行失败: userSlug={}, code={}, message={}",
                        userSlug, result.code(), result.message());
                throw new BizException(mapErrorCode(result.code()), result.message());
            }

            List<LeetCodeSubmission> submissions = parse(result.data());
            // 取出最新一条，判断时间是不是今天
            LeetCodeSubmission lastSubmission = submissions.getFirst();
            LocalDateTime submissionTime = UnixTimeUtils.fromSeconds(lastSubmission.getSubmitTime(), UnixTimeUtils.ZONE_SHANGHAI);
            if (submissionTime.isAfter(LocalDateTime.now())) {
                continue;
            }

            EmailMessage message = new EmailMessage();
            message.setToAddress(user.getEmail());
            message.setSubject("LeetCode 刷题提醒");
            message.setHtmlBody("距离上一次力扣提交，已经过去 " + Duration.between(submissionTime, LocalDateTime.now()).toDays() + "天");
            message.setFromAlias("徐墨耀");
            notifyClient.sendEmail(message);
        }
    }

    private List<LeetCodeSubmission> parse(String stdout) {
        try {
            JsonNode root = objectMapper.readTree(stdout);
            JsonNode submissions = root.path("data").path("recentACSubmissions");
            List<LeetCodeSubmission> items = new ArrayList<>();
            if (submissions.isArray()) {
                for (JsonNode node : submissions) {
                    LeetCodeSubmission item = new LeetCodeSubmission();
                    // submissionId 在脚本输出中是数字，兼容文本形式
                    JsonNode idNode = node.path("submissionId");
                    item.setSubmissionId(idNode.isNumber() ? String.valueOf(idNode.asLong()) : idNode.asString());
                    JsonNode submitTime = node.path("submitTime");
                    item.setSubmitTime(submitTime.isNumber() ? submitTime.asLong() : null);
                    JsonNode q = node.path("question");
                    item.setTitle(q.path("title").asString());
                    item.setTranslatedTitle(q.path("translatedTitle").asString());
                    item.setTitleSlug(q.path("titleSlug").asString());
                    item.setQuestionFrontendId(q.path("questionFrontendId").asString());
                    items.add(item);
                }
            }
            return items;
        } catch (Exception e) {
            log.error("解析 leetcode 脚本输出失败: stdout={}", stdout, e);
            throw new BizException(JobErrorCode.SCRIPT_EXECUTE_FAILED, "脚本结果解析失败", e);
        }
    }

    /**
     * 把脚本层信封的 code 映射为业务错误码
     */
    private JobErrorCode mapErrorCode(int scriptCode) {
        return switch (scriptCode) {
            case ScriptResult.CODE_TIMEOUT -> JobErrorCode.SCRIPT_TIMEOUT;
            case ScriptResult.CODE_INVALID -> JobErrorCode.SCRIPT_INVALID_PARAM;
            default -> JobErrorCode.SCRIPT_EXECUTE_FAILED;
        };
    }
}
