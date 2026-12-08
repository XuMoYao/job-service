package com.xmy.job.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xmy.job.core.entity.TBirthday;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface BirthdayMapper extends BaseMapper<TBirthday> {

    int batchUpdateSolarBirthday(@Param("list") List<TBirthday> list);

}
