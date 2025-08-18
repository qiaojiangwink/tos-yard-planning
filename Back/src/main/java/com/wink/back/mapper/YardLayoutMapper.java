package com.wink.back.mapper;

import com.wink.back.entity.YardLayout;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface YardLayoutMapper {
    YardLayout selectByName(@Param("yardName") String yardName);
    List<YardLayout> selectAll();
    int insert(YardLayout layout);
    int updateByName(YardLayout layout);
}