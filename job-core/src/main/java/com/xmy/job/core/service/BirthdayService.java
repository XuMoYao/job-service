package com.xmy.job.core.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xmy.framework.common.model.Response;
import com.xmy.job.core.entity.TBirthday;
import com.xmy.job.core.mapper.BirthdayMapper;
import com.xmy.job.core.tools.SolarBirthdayCalculator;
import com.xmy.notify.api.client.NotifyClient;
import com.xmy.notify.api.dto.EmailMessage;
import com.xmy.notify.api.dto.SendResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class BirthdayService {
    /**
     * 生日类型：农历
     */
    private static final String TYPE_LUNAR = "L";

    private static final String[] LUNAR_MONTHS = {"", "正月", "二月", "三月", "四月", "五月", "六月",
            "七月", "八月", "九月", "十月", "冬月", "腊月"};

    private static final String[] LUNAR_DAYS = {"",
            "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
            "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
            "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"};

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy年M月d日");

    private final BirthdayMapper birthdayMapper;

    private final NotifyClient notifyClient;

    public void addBirthday(String name, String type, String birthdayMd) {
        TBirthday birthday = new TBirthday();
        birthday.setName(name);
        birthday.setBirthdayType(type);
        birthday.setBirthdayMd(birthdayMd);

        boolean lunar = TYPE_LUNAR.equals(type);
        int year = LocalDate.now().getYear();
        SolarBirthdayCalculator.calculate(birthdayMd, lunar, year)
                .ifPresentOrElse(
                        birthday::setSolarBirthday,
                        () -> log.warn("无法计算本年度生日，solarBirthday 先留空: name={}, birthdayMd={}",
                                name, birthdayMd));

        birthdayMapper.insert(birthday);
    }

    @Transactional(rollbackFor = Exception.class)
    public void refreshThisYearBirthdays() {
        int year = LocalDate.now().getYear();

        List<TBirthday> birthdays = birthdayMapper.selectList(
                Wrappers.<TBirthday>lambdaQuery().select(
                        TBirthday::getId, TBirthday::getName, TBirthday::getBirthdayMd,
                        TBirthday::getBirthdayType, TBirthday::getSolarBirthday));

        List<TBirthday> toUpdate = new ArrayList<>();
        int invalidCount = 0;
        for (TBirthday birthday : birthdays) {
            boolean lunar = TYPE_LUNAR.equals(birthday.getBirthdayType());
            Optional<LocalDate> solar =
                    SolarBirthdayCalculator.calculate(birthday.getBirthdayMd(), lunar, year);

            if (solar.isEmpty()) {
                invalidCount++;
                log.warn("生日无法计算，跳过刷新: id={}, name={}, birthdayMd={}",
                        birthday.getId(), birthday.getName(), birthday.getBirthdayMd());
                continue;
            }
            if (Objects.equals(solar.get(), birthday.getSolarBirthday())) {
                continue;
            }
            TBirthday patch = new TBirthday();
            patch.setId(birthday.getId());
            patch.setSolarBirthday(solar.get());
            toUpdate.add(patch);
        }

        if (!toUpdate.isEmpty()) {
            birthdayMapper.batchUpdateSolarBirthday(toUpdate);
        }
        log.info("刷新本年度生日完成, 年份={}, 总数={}, 更新={}, 无法计算={}",
                year, birthdays.size(), toUpdate.size(), invalidCount);
    }

    /**
     * 查询今天过生日的人员（只按平月 solar_birthday 判断）。
     */
    private List<TBirthday> listTodayBirthdays() {
        return birthdayMapper.selectList(
                Wrappers.<TBirthday>lambdaQuery()
                        .eq(TBirthday::getSolarBirthday, LocalDate.now()));
    }

    /**
     * 查询下个月过生日的所有人员（只按平月判断），按生日日期升序。
     */
    private List<TBirthday> listNextMonthBirthdays() {
        YearMonth nextMonth = YearMonth.now().plusMonths(1);

        // 下个月仍在本年度内：直接按 solar_birthday 范围查询
        if (nextMonth.getYear() == LocalDate.now().getYear()) {
            return birthdayMapper.selectList(
                    Wrappers.<TBirthday>lambdaQuery()
                            .between(TBirthday::getSolarBirthday,
                                    nextMonth.atDay(1), nextMonth.atEndOfMonth())
                            .orderByAsc(TBirthday::getSolarBirthday));
        }

        // 12 月查下个月（明年 1 月）：库里存的是今年的日期，不能直接查，需按明年重新计算
        int targetYear = nextMonth.getYear();
        List<TBirthday> result = new ArrayList<>();
        for (TBirthday birthday : birthdayMapper.selectList(null)) {
            boolean lunar = TYPE_LUNAR.equals(birthday.getBirthdayType());
            SolarBirthdayCalculator.calculate(birthday.getBirthdayMd(), lunar, targetYear)
                    .filter(date -> YearMonth.from(date).equals(nextMonth))
                    .ifPresent(date -> {
                        birthday.setSolarBirthday(date);
                        result.add(birthday);
                    });
        }
        result.sort(Comparator.comparing(TBirthday::getSolarBirthday));
        return result;
    }

    public void pushToday() {
        List<TBirthday> list = listTodayBirthdays();
        if (list.isEmpty()) {
            log.info("今日无人过生日");
            return;
        }

        sendBirthdayEmail("今日小寿星", "今天过生日的有：", list);
        log.info("今日生日推送完成, 人数={}", list.size());
    }

    public void pushNextMonth() {
        List<TBirthday> list = listNextMonthBirthdays();
        if (list.isEmpty()) {
            log.info("下个月无人过生日");
            return;
        }
        sendBirthdayEmail("下月小寿星", "下个月过生日的有：", list);
        log.info("下月生日推送完成, 人数={}", list.size());
    }

    private void sendBirthdayEmail(String subject, String intro, List<TBirthday> list) {
        EmailMessage message = new EmailMessage();
        message.setToAddress("2429286356@qq.com");
        message.setSubject(subject);
        message.setHtmlBody(buildHtmlBody(intro, list));
        message.setFromAlias("Momo生日小助手");

        notifyClient.sendEmail(message);
    }

    private String buildHtmlBody(String intro, List<TBirthday> list) {
        StringBuilder sb = new StringBuilder("<p>").append(intro).append("</p><ul>");
        for (TBirthday b : list) {
            sb.append("<li>")
                    .append(HtmlUtils.htmlEscape(b.getName()))
                    .append("：")
                    .append(b.getSolarBirthday().format(DATE_FORMAT))
                    .append("（").append(describeBirthday(b, false)).append("）");
            // 农历生日：现算当年有没有闰月，有就补在后面，格式与前面一致
            // 年份取平月阳历生日所在的年份，12 月推送明年 1 月时也是明年
            if (TYPE_LUNAR.equals(b.getBirthdayType())) {
                SolarBirthdayCalculator.calculateLeap(b.getBirthdayMd(), b.getSolarBirthday().getYear())
                        .ifPresent(leapDate -> sb.append("，")
                                .append(leapDate.format(DATE_FORMAT))
                                .append("（").append(describeBirthday(b, true)).append("）"));
            }
            sb.append("</li>");
        }
        return sb.append("</ul>").toString();
    }

    /**
     * 阳历："阳历8月20日"；农历："农历七月初八"；农历闰月："农历闰七月初八"。
     */
    private String describeBirthday(TBirthday birthday, boolean leap) {
        int month = Integer.parseInt(birthday.getBirthdayMd().substring(0, 2));
        int day = Integer.parseInt(birthday.getBirthdayMd().substring(2));
        if (TYPE_LUNAR.equals(birthday.getBirthdayType())) {
            return "农历" + (leap ? "闰" : "") + LUNAR_MONTHS[month] + LUNAR_DAYS[day];
        }
        return "阳历" + month + "月" + day + "日";
    }


}
