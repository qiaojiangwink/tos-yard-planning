package com.wink.back.dto;

import lombok.Data;
import java.util.List;

@Data
public class YardLayoutDTO {
    private String yardName;
    private Integer rows;
    private Integer cols;
    private Integer tiers;
    private Integer cellSize;
    private String viewMode;
    private List<String> active;  // 选中单元 key 列表
    private List<String> blocked; // 禁用单元 key 列表
}