package com.xmy.job.core.code;

public class BirthdayConstants {

    private BirthdayConstants() {
    }

    /** 阳历生日 */
    public static final String SOLAR = "S";
    /** 农历生日 */
    public static final String LUNAR = "L";

    /** 生日类型枚举池，供 @ValuePool 使用 */
    public static final String TYPE_POOL = "阳历:" + SOLAR + ",阴历:" + LUNAR;
}
