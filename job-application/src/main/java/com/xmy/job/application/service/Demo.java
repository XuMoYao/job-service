package com.xmy.job.application.service;

import com.nlf.calendar.Lunar;
import com.nlf.calendar.Solar;

import java.time.LocalDate;

public class Demo {

    public static void main(String[] args) {


        // 示例：查询今年的农历正月初一（1月1日）对应的公历日期
        Lunar lunar = Lunar.fromYmd(2027, 2, 26);
        Solar solar = lunar.getSolar();

        LocalDate solarDate = LocalDate.of(solar.getYear(), solar.getMonth(), solar.getDay());
        System.out.println("公历日期：" + solarDate);
        System.out.println("农历全称：" + lunar.toFullString());
    }
}
