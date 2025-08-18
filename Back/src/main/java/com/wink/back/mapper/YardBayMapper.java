package com.wink.back.mapper;

import com.wink.back.entity.YardBay;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface YardBayMapper {
    List<YardBay> selectByYard(@Param("yardName") String yardName);
    int insert(YardBay record);
    int update(YardBay record);
    int deleteByYard(@Param("yardName") String yardName);
}