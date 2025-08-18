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
    private String active;  // JSON 数组字符串
    private String blocked; // JSON 数组字符串
}