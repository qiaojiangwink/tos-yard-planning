package com.wink.back.dto;

import lombok.Data;

@Data
public class YardBayDTO {
    private String yardName;
    private Integer bayNo;
    private Integer rows;
    private Integer cols;
    private Integer tiers;
}