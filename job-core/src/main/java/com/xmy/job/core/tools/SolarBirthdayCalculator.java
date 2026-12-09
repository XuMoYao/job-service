package com.xmy.job.core.tools;

import com.nlf.calendar.Lunar;
import com.nlf.calendar.LunarMonth;
import com.nlf.calendar.LunarYear;
import com.nlf.calendar.Solar;
import com.xmy.job.core.code.BirthdayConstants;

import java.time.LocalDate;
import java.time.YearMonth;

public final class SolarBirthdayCalculator {

    public static LocalDate nextBirthday(String type, String md) {
        return nextBirthday(type, md, LocalDate.now());
    }

    /** today 单独传入，方便测试 */
    public static LocalDate nextBirthday(String type, String md, LocalDate today) {
        if (md == null || !md.matches("\\d{4}")) {
            throw new IllegalArgumentException("birthday_md 格式应为 MMdd: " + md);
        }
        int month = Integer.parseInt(md.substring(0, 2));
        int day = Integer.parseInt(md.substring(2));

        if (BirthdayConstants.SOLAR.equals(type)) {
            return nextSolar(month, day, today);
        } else if (BirthdayConstants.LUNAR.equals(type)) {
            return nextLunar(month, day, today);
        }
        throw new IllegalArgumentException("未知的生日类型: " + type);
    }

    private static LocalDate nextSolar(int month, int day, LocalDate today) {
        // 2月29日最多隔8年（如2096 -> 2104），所以向后找8年
        for (int y = today.getYear(); y <= today.getYear() + 8; y++) {
            if (!YearMonth.of(y, month).isValidDay(day)) {
                continue; // 非闰年的 2/29
            }
            LocalDate date = LocalDate.of(y, month, day);
            if (!date.isBefore(today)) {
                return date;
            }
        }
        throw new IllegalArgumentException("无效的阳历生日: " + month + "-" + day);
    }

    private static LocalDate nextLunar(int month, int day, LocalDate today) {
        int year = today.getYear();
        // 从前一年开始往后找：前一年的腊月等可能落在今年的阳历里。
        // 同一个农历月日，农历年份越大阳历日期越靠后，所以第一个"未过"的就是最小的
        for (int y = year - 1; y <= year + 10; y++) {
            int dayCount = LunarMonth.fromYm(y, month).getDayCount();
            if (day > dayCount) {
                // 那年该月是小月，没有三十，跳过
                continue;
            }
            Solar s = Lunar.fromYmd(y, month, day).getSolar();
            LocalDate date = LocalDate.of(s.getYear(), s.getMonth(), s.getDay());
            if (!date.isBefore(today)) {
                return date;
            }
        }
        throw new IllegalStateException("未找到下一次农历生日: " + month + "-" + day);
    }




    /** 闰月生日：农历文字（如 闰四月初八）和对应的阳历日期 */
    public record LeapBirthday(String lunarText, LocalDate solarDate) {
    }

    /** 某天对应的农历日期文字，如 "冬月廿七" */
    public static String lunarText(LocalDate date) {
        Lunar lunar = Solar.fromYmd(date.getYear(), date.getMonthValue(), date.getDayOfMonth()).getLunar();
        return lunar.getMonthInChinese() + "月" + lunar.getDayInChinese();
    }

    /**
     * 查找 date 所在农历年里，生日月份对应的闰月生日。
     *
     * @return 该农历年没有对应闰月，或闰月里没有这一天（如三十）时返回 null
     */
    public static LeapBirthday leapBirthday(LocalDate date, String md) {
        int month = Integer.parseInt(md.substring(0, 2));
        int day = Integer.parseInt(md.substring(2));

        Lunar today = Solar.fromYmd(date.getYear(), date.getMonthValue(), date.getDayOfMonth()).getLunar();
        int lunarYear = today.getYear();

        // 该农历年的闰月不是生日所在月，没有闰月生日
        if (LunarYear.fromYear(lunarYear).getLeapMonth() != month) {
            return null;
        }
        // 闰月是小月且生日是三十，同样视为没有
        if (day > LunarMonth.fromYm(lunarYear, -month).getDayCount()) {
            return null;
        }
        Lunar leap = Lunar.fromYmd(lunarYear, -month, day);
        Solar solar = leap.getSolar();
        return new LeapBirthday(
                leap.getMonthInChinese() + "月" + leap.getDayInChinese(),
                LocalDate.of(solar.getYear(), solar.getMonth(), solar.getDay()));
    }
}
