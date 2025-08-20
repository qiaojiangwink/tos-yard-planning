package com.wink.back.entity;

import lombok.Data;

@Data
public class YardLayout {
    private Long id;
    private String yardName;
    private Integer rows;
    private Integer cols;
    private Integer tiers;
    private Integer cellSize;
    private String viewMode;
    // orientation 字段已移除，方向由设计方案管理
    private String active;  // JSON 数组字符串
    private String blocked; // JSON 数组字符串
}