package com.wink.back.entity;

public class YardDesignLayout {
    private Long id;
    private String designName;
    private String description;
    private String layoutData; // JSON格式存储布局数据
    private String createdBy;
    private java.time.LocalDateTime createdTime;
    private java.time.LocalDateTime updatedTime;
    
    public YardDesignLayout() {}
    
    public YardDesignLayout(String designName, String description, String layoutData, String createdBy) {
        this.designName = designName;
        this.description = description;
        this.layoutData = layoutData;
        this.createdBy = createdBy;
        this.createdTime = java.time.LocalDateTime.now();
        this.updatedTime = java.time.LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDesignName() { return designName; }
    public void setDesignName(String designName) { this.designName = designName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLayoutData() { return layoutData; }
    public void setLayoutData(String layoutData) { this.layoutData = layoutData; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public java.time.LocalDateTime getCreatedTime() { return createdTime; }
    public void setCreatedTime(java.time.LocalDateTime createdTime) { this.createdTime = createdTime; }

    public java.time.LocalDateTime getUpdatedTime() { return updatedTime; }
    public void setUpdatedTime(java.time.LocalDateTime updatedTime) { this.updatedTime = updatedTime; }
}