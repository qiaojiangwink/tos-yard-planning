package com.wink.back.entity;

import java.time.LocalDateTime;

public class YardPlanRegion {
    private Long id;
    private String designId;
    private String yardName;
    
    // 区域坐标和尺寸
    private Integer x;
    private Integer y;
    private Integer width;
    private Integer height;
    
    // 堆场位置范围
    private String startBay;
    private String endBay;
    private Integer startRow;
    private Integer endRow;
    private Integer startTier;
    private Integer endTier;
    
    // 业务规则字段
    private String tradeType;     // 内外贸
    private String company;       // 箱公司
    private String weightType;    // 空重
    private String sizeType;      // 箱尺寸
    private String containerType; // 箱型
    private String workRule;      // 作业规则
    private String rule;          // 作业规则（与前端字段一致）
    private String autoDelete;    // 自动删箱
    
    // 显示属性
    private String color;

    // 新增：规划区域可选方向（覆盖设计器或堆场设计方向）0-3，允许为 null
    private Integer yardOrientation;
    
    // 时间戳
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public YardPlanRegion() {}
    
    public YardPlanRegion(String designId, String yardName, Integer x, Integer y, 
                         Integer width, Integer height, String color) {
        this.designId = designId;
        this.yardName = yardName;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.color = color;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDesignId() { return designId; }
    public void setDesignId(String designId) { this.designId = designId; }

    public String getYardName() { return yardName; }
    public void setYardName(String yardName) { this.yardName = yardName; }

    public Integer getX() { return x; }
    public void setX(Integer x) { this.x = x; }

    public Integer getY() { return y; }
    public void setY(Integer y) { this.y = y; }

    public Integer getWidth() { return width; }
    public void setWidth(Integer width) { this.width = width; }

    public Integer getHeight() { return height; }
    public void setHeight(Integer height) { this.height = height; }

    public String getStartBay() { return startBay; }
    public void setStartBay(String startBay) { this.startBay = startBay; }

    public String getEndBay() { return endBay; }
    public void setEndBay(String endBay) { this.endBay = endBay; }

    public Integer getStartRow() { return startRow; }
    public void setStartRow(Integer startRow) { this.startRow = startRow; }

    public Integer getEndRow() { return endRow; }
    public void setEndRow(Integer endRow) { this.endRow = endRow; }

    public Integer getStartTier() { return startTier; }
    public void setStartTier(Integer startTier) { this.startTier = startTier; }

    public Integer getEndTier() { return endTier; }
    public void setEndTier(Integer endTier) { this.endTier = endTier; }

    public String getTradeType() { return tradeType; }
    public void setTradeType(String tradeType) { this.tradeType = tradeType; }

    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }

    public String getWeightType() { return weightType; }
    public void setWeightType(String weightType) { this.weightType = weightType; }

    public String getSizeType() { return sizeType; }
    public void setSizeType(String sizeType) { this.sizeType = sizeType; }

    public String getContainerType() { return containerType; }
    public void setContainerType(String containerType) { this.containerType = containerType; }

    public String getWorkRule() { return workRule; }
    public void setWorkRule(String workRule) { this.workRule = workRule; }

    public String getRule() { return rule; }
    public void setRule(String rule) { this.rule = rule; }

    public String getAutoDelete() { return autoDelete; }
    public void setAutoDelete(String autoDelete) { this.autoDelete = autoDelete; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public Integer getYardOrientation() { return yardOrientation; }
    public void setYardOrientation(Integer yardOrientation) { this.yardOrientation = yardOrientation; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}