package com.wink.back.mapper;

import com.wink.back.entity.YardDesignLayout;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface YardDesignLayoutMapper {
    
    /**
     * 查询所有设计布局
     */
    List<YardDesignLayout> selectAll();
    
    /**
     * 根据ID查询设计布局
     */
    YardDesignLayout selectById(@Param("id") Long id);
    
    /**
     * 根据设计名称查询设计布局
     */
    YardDesignLayout selectByName(@Param("designName") String designName);
    
    /**
     * 插入新的设计布局
     */
    int insert(YardDesignLayout layout);
    
    /**
     * 更新设计布局
     */
    int update(YardDesignLayout layout);
    
    /**
     * 删除设计布局
     */
    int deleteById(@Param("id") Long id);
    
    /**
     * 根据名称删除设计布局
     */
    int deleteByName(@Param("designName") String designName);
    
    /**
     * 重命名设计布局
     */
    int rename(@Param("oldName") String oldName, @Param("newName") String newName);
}