package com.xmy.job.core.tools;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

public class UnixTimeUtils {

    /** 默认时区：UTC（即格林威治时间） */
    public static final ZoneId DEFAULT_ZONE = ZoneOffset.UTC;

    /** 北京时间 */
    public static final ZoneId ZONE_SHANGHAI = ZoneId.of("Asia/Shanghai");

    /** 小于该值视为秒级时间戳，否则视为毫秒级（约对应公元 5138 年的秒数） */
    private static final long MILLIS_THRESHOLD = 100_000_000_000L;

    private UnixTimeUtils() {
        throw new AssertionError("工具类不允许实例化");
    }

    // ---------------------- 秒级时间戳 -> LocalDateTime ----------------------

    /** 秒级时间戳转 LocalDateTime（UTC） */
    public static LocalDateTime fromSeconds(long epochSeconds) {
        return fromSeconds(epochSeconds, DEFAULT_ZONE);
    }

    /** 秒级时间戳转 LocalDateTime（指定时区） */
    public static LocalDateTime fromSeconds(long epochSeconds, ZoneId zone) {
        return LocalDateTime.ofInstant(Instant.ofEpochSecond(epochSeconds), zone);
    }

    // ---------------------- 毫秒级时间戳 -> LocalDateTime ----------------------

    /** 毫秒级时间戳转 LocalDateTime（UTC） */
    public static LocalDateTime fromMillis(long epochMillis) {
        return fromMillis(epochMillis, DEFAULT_ZONE);
    }

    /** 毫秒级时间戳转 LocalDateTime（指定时区） */
    public static LocalDateTime fromMillis(long epochMillis, ZoneId zone) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zone);
    }

    // ---------------------- 自动识别秒 / 毫秒 ----------------------

    /** 自动识别秒级或毫秒级时间戳并转换（UTC） */
    public static LocalDateTime fromTimestamp(long timestamp) {
        return fromTimestamp(timestamp, DEFAULT_ZONE);
    }

    /** 自动识别秒级或毫秒级时间戳并转换（指定时区） */
    public static LocalDateTime fromTimestamp(long timestamp, ZoneId zone) {
        return Math.abs(timestamp) < MILLIS_THRESHOLD
                ? fromSeconds(timestamp, zone)
                : fromMillis(timestamp, zone);
    }

    // ---------------------- LocalDateTime -> 时间戳（反向转换） ----------------------

    /** LocalDateTime 转秒级时间戳（按 UTC 解释） */
    public static long toSeconds(LocalDateTime dateTime) {
        return toSeconds(dateTime, DEFAULT_ZONE);
    }

    /** LocalDateTime 转秒级时间戳（按指定时区解释） */
    public static long toSeconds(LocalDateTime dateTime, ZoneId zone) {
        return dateTime.atZone(zone).toEpochSecond();
    }

    /** LocalDateTime 转毫秒级时间戳（按 UTC 解释） */
    public static long toMillis(LocalDateTime dateTime) {
        return toMillis(dateTime, DEFAULT_ZONE);
    }

    /** LocalDateTime 转毫秒级时间戳（按指定时区解释） */
    public static long toMillis(LocalDateTime dateTime, ZoneId zone) {
        return dateTime.atZone(zone).toInstant().toEpochMilli();
    }

    public static void main(String[] args) {
        System.out.println(fromSeconds(1791617328, ZONE_SHANGHAI));
    }
}
