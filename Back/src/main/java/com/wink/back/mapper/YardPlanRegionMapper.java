package com.wink.back.mapper;

import com.wink.back.entity.YardPlanRegion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface YardPlanRegionMapper {
    int insert(YardPlanRegion region);
    int update(YardPlanRegion region);
    int delete(@Param("id") Long id);
    List<YardPlanRegion> listByDesign(@Param("designId") String designId);
}