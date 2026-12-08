package com.xmy.job.core.tools;


import com.nlf.calendar.Lunar;
import com.nlf.calendar.LunarMonth;
import com.nlf.calendar.LunarYear;
import com.nlf.calendar.Solar;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;
import java.util.regex.Pattern;

public final class SolarBirthdayCalculator {

    private static final Pattern MD_PATTERN = Pattern.compile("\\d{4}");

    private SolarBirthdayCalculator() {
    }

    /**
     * 计算指定年度的阳历生日。
     *
     * @param birthdayMd 生日月日，格式 MMdd
     * @param lunar      是否农历生日
     * @return 生日日期；格式非法或该年度不存在这一天时返回 empty
     */
    public static Optional<LocalDate> calculate(String birthdayMd, boolean lunar, int year) {
        return calculateInternal(birthdayMd, lunar, false, year);
    }

    /** 阳历：本年度没有这一天（如非闰年 2 月 29 日）时返回 empty。 */
    private static Optional<LocalDate> solarToSolar(int year, int month, int day) {
        if (day > YearMonth.of(year, month).lengthOfMonth()) {
            return Optional.empty();
        }
        return Optional.of(LocalDate.of(year, month, day));
    }

    /**
     * 农历：腊月等年末生日可能落到下一个阳历年，或本农历年为小月时上一年大月三十仍落在本阳历年内，
     * 因此本农历年结果为空或跨入下一年时，改查上一农历年，并确保结果落在本阳历年内。
     */
    private static Optional<LocalDate> resolveLunarInYear(int year, int month, int day, boolean leap) {
        Optional<Solar> solar = leap ? toLeapSolar(year, month, day) : toSolar(year, month, day);
        if (solar.isEmpty() || solar.get().getYear() > year) {
            solar = leap ? toLeapSolar(year - 1, month, day) : toSolar(year - 1, month, day);
        }
        return solar
                .filter(s -> s.getYear() == year)
                .map(s -> LocalDate.of(s.getYear(), s.getMonth(), s.getDay()));
    }

    /** 该农历月没有这一天（如小月三十）时返回 empty。 */
    private static Optional<Solar> toSolar(int lunarYear, int month, int day) {
        LunarMonth lunarMonth = LunarYear.fromYear(lunarYear).getMonth(month);
        if (lunarMonth == null || day > lunarMonth.getDayCount()) {
            return Optional.empty();
        }
        return Optional.of(new Lunar(lunarYear, month, day).getSolar());
    }

    /**
     * 计算指定年度的闰月阳历生日，仅农历生日有意义。
     * 当年没有对应闰月、或闰月没有这一天时返回 empty。
     */
    public static Optional<LocalDate> calculateLeap(String birthdayMd, int year) {
        return calculateInternal(birthdayMd, true, true, year);
    }

    private static Optional<LocalDate> calculateInternal(String birthdayMd, boolean lunar, boolean leap, int year) {
        if (birthdayMd == null || !MD_PATTERN.matcher(birthdayMd).matches()) {
            return Optional.empty();
        }
        int month = Integer.parseInt(birthdayMd.substring(0, 2));
        int day = Integer.parseInt(birthdayMd.substring(2));
        if (month < 1 || month > 12 || day < 1) {
            return Optional.empty();
        }
        return lunar ? resolveLunarInYear(year, month, day, leap) : solarToSolar(year, month, day);
    }

    private static Optional<Solar> toLeapSolar(int lunarYear, int month, int day) {
        LunarYear ly = LunarYear.fromYear(lunarYear);
        if (ly.getLeapMonth() != month) {
            return Optional.empty();
        }
        LunarMonth leapMonth = ly.getMonth(-month);
        if (leapMonth == null || day > leapMonth.getDayCount()) {
            return Optional.empty();
        }
        return Optional.of(new Lunar(lunarYear, -month, day).getSolar());
    }

}
