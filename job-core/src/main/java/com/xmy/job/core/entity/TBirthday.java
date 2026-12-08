package com.xmy.job.core.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("t_birthday")
public class TBirthday {
    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 姓名
     */
    @TableField("name")
    private String name;

    /**
     * 生日类型(S:阳历, L:农历)
     */
    @TableField("birthday_type")
    private String birthdayType;

    /**
     * 生日月日(MMDD)
     */
    @TableField("birthday_md")
    private String birthdayMd;

    /**
     * 本年度阳历生日
     */
    @TableField("solar_birthday")
    private LocalDate solarBirthday;

    @TableField(value = "create_time", insertStrategy = FieldStrategy.NOT_NULL)
    private LocalDateTime createTime;

    @TableField(value = "update_time", insertStrategy = FieldStrategy.NOT_NULL)
    private LocalDateTime updateTime;
}
