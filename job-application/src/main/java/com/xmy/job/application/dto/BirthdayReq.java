package com.xmy.job.application.dto;

import com.xmy.framework.common.validation.ValuePool;
import com.xmy.job.core.code.BirthdayConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class BirthdayReq {
    @NotBlank(message = "姓名不能为空")
    private String name;

    @NotBlank(message = "生日类型不能为空")
    @ValuePool(value = BirthdayConstants.TYPE_POOL, message = "生日类型枚举错误")
    private String birthdayType;

    @NotBlank(message = "生日不能为空")
    @Pattern(regexp = "^(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])$",
            message = "生日格式应为MMdd，月份1-12，日期1-31")
    private String birthdayMD;
}
