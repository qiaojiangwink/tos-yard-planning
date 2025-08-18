package com.wink.back.entity;

import lombok.Data;

@Data
public class YardBay {
    private Integer id;
    private String yardName;
    private Integer bayNo;
    private Integer rows;
    private Integer cols;
    private Integer tiers;
}