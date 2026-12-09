package com.xmy.job.core.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xmy.framework.common.code.CommonErrorCode;
import com.xmy.framework.common.config.DynamicConfigReader;
import com.xmy.framework.common.exception.BizException;
import com.xmy.job.core.code.BirthdayConstants;
import com.xmy.job.core.entity.TBirthday;
import com.xmy.job.core.mapper.BirthdayMapper;
import com.xmy.job.core.tools.SolarBirthdayCalculator;
import com.xmy.notify.api.client.NotifyClient;
import com.xmy.notify.api.dto.EmailMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

@Service
@Slf4j
@RequiredArgsConstructor
public class BirthdayService {
    private static final int BATCH_SIZE = 500;

    private static final String TO_ADDRESS_KEY = "birthday.push.to-address";

    private static final String FROM_ALIAS = "Momo生日助手";

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy年M月d日");

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy年M月");

    private final BirthdayMapper birthdayMapper;

    private final NotifyClient notifyClient;

    private final DynamicConfigReader configReader;

    // ======================== 新增 ========================

    /**
     * @param name         姓名
     * @param birthdayType 生日类型：S 阳历 / L 农历
     * @param birthdayMd   生日月日，MMdd
     */
    public void add(String name, String birthdayType, String birthdayMd) {
        checkMonthDay(birthdayType, birthdayMd);

        TBirthday birthday = new TBirthday();
        birthday.setName(name.trim());
        birthday.setBirthdayType(birthdayType);
        birthday.setBirthdayMd(birthdayMd);
        // 计算下一次阳历生日（含今天）
        birthday.setSolarBirthday(SolarBirthdayCalculator.nextBirthday(birthdayType, birthdayMd));

        birthdayMapper.insert(birthday);
    }

    /**
     * 注解只能校验格式，月日是否真实存在在这里补
     */
    private void checkMonthDay(String type, String md) {
        int month = Integer.parseInt(md.substring(0, 2));
        int day = Integer.parseInt(md.substring(2));

        if (BirthdayConstants.LUNAR.equals(type)) {
            // 农历每月最多 30 天
            if (day > 30) {
                throw new BizException(CommonErrorCode.BAD_REQUEST, "农历日期不能超过三十: " + md);
            }
        } else {
            // 用闰年校验，保证 0229 合法，同时拦截 0230、0431 这类不存在的日期
            if (!YearMonth.of(2000, month).isValidDay(day)) {
                throw new BizException(CommonErrorCode.BAD_REQUEST, "阳历日期不存在: " + md);
            }
        }
    }

    // ======================== 刷新 ========================

    /**
     * 刷新生日：只处理 solar_birthday 已经过了的人，更新为下一次阳历生日。
     * 还没过的（含今天）不动。
     */
    @Transactional(rollbackFor = Exception.class)
    public void refreshThisYearBirthdays() {
        LocalDate today = LocalDate.now();

        // 只查已过期（或从未计算过）的记录，只取计算需要的字段
        List<TBirthday> expired = birthdayMapper.selectList(
                new LambdaQueryWrapper<TBirthday>()
                        .select(TBirthday::getId, TBirthday::getBirthdayType, TBirthday::getBirthdayMd)
                        .isNull(TBirthday::getSolarBirthday)
                        .or()
                        .lt(TBirthday::getSolarBirthday, today));
        if (expired.isEmpty()) {
            log.info("没有需要刷新的生日");
            return;
        }

        List<TBirthday> toUpdate = new ArrayList<>(expired.size());
        for (TBirthday b : expired) {
            try {
                TBirthday upd = new TBirthday();
                upd.setId(b.getId());
                upd.setSolarBirthday(SolarBirthdayCalculator.nextBirthday(
                        b.getBirthdayType(), b.getBirthdayMd(), today));
                toUpdate.add(upd);
            } catch (Exception e) {
                // 单条数据异常不影响其他人
                log.error("计算下一次生日失败, id={}, type={}, md={}",
                        b.getId(), b.getBirthdayType(), b.getBirthdayMd(), e);
            }
        }

        // 分批更新，避免单条 SQL 过长
        for (int i = 0; i < toUpdate.size(); i += BATCH_SIZE) {
            birthdayMapper.batchUpdateSolarBirthday(
                    toUpdate.subList(i, Math.min(i + BATCH_SIZE, toUpdate.size())));
        }
        log.info("刷新生日完成, 需刷新 {} 条, 成功 {} 条", expired.size(), toUpdate.size());
    }

    // ======================== 推送 ========================

    /**
     * 推送今天过生日的人
     */
    public void pushToday() {
        LocalDate today = LocalDate.now();

        List<TBirthday> list = birthdayMapper.selectList(
                new LambdaQueryWrapper<TBirthday>().eq(TBirthday::getSolarBirthday, today));
        if (list.isEmpty()) {
            log.info("今天没有人过生日");
            return;
        }

        push("今日生日提醒 " + DATE_FMT.format(today),
                "今天有 " + list.size() + " 位朋友过生日",
                list,
                b -> today);
    }

    /**
     * 推送下个月过生日的人
     */
    public void pushNextMonth() {
        YearMonth next = YearMonth.now().plusMonths(1);

        // solar_birthday 存的是"接下来的阳历生日"，落在下个月的就是下个月过生日的人
        List<TBirthday> list = birthdayMapper.selectList(
                new LambdaQueryWrapper<TBirthday>()
                        .ge(TBirthday::getSolarBirthday, next.atDay(1))
                        .le(TBirthday::getSolarBirthday, next.atEndOfMonth())
                        .orderByAsc(TBirthday::getSolarBirthday));
        if (list.isEmpty()) {
            log.info("{} 没有人过生日", next);
            return;
        }

        push("下月生日提醒 " + MONTH_FMT.format(next),
                "下个月（" + MONTH_FMT.format(next) + "）有 " + list.size() + " 位朋友过生日",
                list,
                TBirthday::getSolarBirthday);
    }

    /**
     * 拼装并发送邮件，今天和下个月两个推送共用
     *
     * @param subject 邮件主题
     * @param title   正文标题
     * @param list    要提醒的人
     * @param dateOf  取这个人这次生日对应的阳历日期
     */
    private void push(String subject, String title, List<TBirthday> list, Function<TBirthday, LocalDate> dateOf) {
        // 每次现取，Nacos 里改了收件人不用重启
        String toAddress = configReader.getString(TO_ADDRESS_KEY);
        if (!StringUtils.hasText(toAddress)) {
            log.error("未配置收件人邮箱: {}", TO_ADDRESS_KEY);
            return;
        }

        EmailMessage message = EmailMessage.builder()
                .toAddress(toAddress)
                .subject(subject)
                .htmlBody(buildHtml(title, list, dateOf))
                .fromAlias(FROM_ALIAS)
                .build();

        notifyClient.sendEmail(message);
    }

    private String buildHtml(String title, List<TBirthday> list, Function<TBirthday, LocalDate> dateOf) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style=\"font-family:sans-serif;\"><h3>").append(title).append("</h3><ul>");
        for (TBirthday b : list) {
            sb.append("<li>").append(buildLine(b, dateOf.apply(b))).append("</li>");
        }
        sb.append("</ul></div>");
        return sb.toString();
    }

    /**
     * @param date 这个人这次生日对应的阳历日期
     */
    private String buildLine(TBirthday b, LocalDate date) {
        StringBuilder sb = new StringBuilder();
        sb.append(HtmlUtils.htmlEscape(b.getName()))
                .append("：").append(DATE_FMT.format(date));

        if (BirthdayConstants.LUNAR.equals(b.getBirthdayType())) {
            // 农历生日：括号里显示农历，如 冬月廿七
            sb.append("（").append(SolarBirthdayCalculator.lunarText(date)).append("）");

            // 本农历年有对应闰月：再跟一个括号，显示闰月生日的阳历日期
            SolarBirthdayCalculator.LeapBirthday leap =
                    SolarBirthdayCalculator.leapBirthday(date, b.getBirthdayMd());
            if (leap != null) {
                sb.append("（").append(leap.lunarText())
                        .append("，阳历 ").append(DATE_FMT.format(leap.solarDate())).append("）");
            }
        }

        return sb.toString();
    }

}
