-- ============================================
-- TOS 堆场管理系统 - SQL Server 数据库初始化脚本
-- 可重复执行版本 (支持 DROP/CREATE 模式)
-- 适用于 SQL Server 2016+ 
-- ============================================

-- 设置数据库上下文 (根据实际数据库名调整)
-- USE [TOS_YARD_DB];
-- GO

PRINT '开始初始化 TOS 堆场管理系统数据库...';

-- ============================================
-- 删除现有外键约束 (如果存在)
-- ============================================
IF EXISTS (SELECT * FROM sys.foreign_keys WHERE name = 'FK_plan_region__yard')
    ALTER TABLE dbo.tos_yard_plan_region DROP CONSTRAINT FK_plan_region__yard;

IF EXISTS (SELECT * FROM sys.foreign_keys WHERE name = 'FK_plan_region__design')
    ALTER TABLE dbo.tos_yard_plan_region DROP CONSTRAINT FK_plan_region__design;

IF EXISTS (SELECT * FROM sys.foreign_keys WHERE name = 'FK_yard_bay__yard')
    ALTER TABLE dbo.tos_yard_bay DROP CONSTRAINT FK_yard_bay__yard;

-- ============================================
-- 删除现有表 (按依赖关系逆序删除)
-- ============================================
IF EXISTS (SELECT * FROM sys.objects WHERE object_id = OBJECT_ID(N'dbo.tos_yard_plan_region') AND type = 'U')
BEGIN
    PRINT '删除现有表: tos_yard_plan_region';
    DROP TABLE dbo.tos_yard_plan_region;
END

IF EXISTS (SELECT * FROM sys.objects WHERE object_id = OBJECT_ID(N'dbo.tos_yard_bay') AND type = 'U')
BEGIN
    PRINT '删除现有表: tos_yard_bay';
    DROP TABLE dbo.tos_yard_bay;
END

IF EXISTS (SELECT * FROM sys.objects WHERE object_id = OBJECT_ID(N'dbo.tos_yard_design') AND type = 'U')
BEGIN
    PRINT '删除现有表: tos_yard_design';
    DROP TABLE dbo.tos_yard_design;
END

IF EXISTS (SELECT * FROM sys.objects WHERE object_id = OBJECT_ID(N'dbo.tos_yard') AND type = 'U')
BEGIN
    PRINT '删除现有表: tos_yard';
    DROP TABLE dbo.tos_yard;
END

-- ============================================
-- 1) 创建堆场布局主表：tos_yard
-- ============================================
PRINT '创建表: tos_yard (堆场布局主表)';
CREATE TABLE dbo.tos_yard (
    id BIGINT IDENTITY(1,1) NOT NULL,            -- 主键，自增ID
    yard_name NVARCHAR(100) NOT NULL,            -- 堆场名称（业务主键）
    rows INT NOT NULL,                            -- 排数
    cols INT NOT NULL,                            -- 列数
    tiers INT NOT NULL,                           -- 层数
    cell_size INT NOT NULL,                       -- 单元格像素尺寸（前端渲染用）
    view_mode NVARCHAR(20) NULL,                  -- 视图模式（如 plan/elevation）
    active NVARCHAR(MAX) NULL,                    -- 选中单元JSON（字符串）
    blocked NVARCHAR(MAX) NULL,                   -- 禁用单元JSON（字符串）
    CONSTRAINT PK_tos_yard PRIMARY KEY CLUSTERED (id),
    CONSTRAINT UQ_tos_yard_yard_name UNIQUE (yard_name) -- 堆场名称唯一
);

-- ============================================
-- 2) 创建堆场贝位配置表：tos_yard_bay
-- ============================================
PRINT '创建表: tos_yard_bay (贝位配置表)';
CREATE TABLE dbo.tos_yard_bay (
    id BIGINT IDENTITY(1,1) NOT NULL,            -- 主键，自增ID
    yard_name NVARCHAR(100) NOT NULL,            -- 所属堆场名称（参照 tos_yard.yard_name）
    bay_no NVARCHAR(50) NOT NULL,                -- 贝位编号（如 01/02/...）
    rows INT NULL,                                -- 覆盖默认排数（NULL=沿用堆场）
    cols INT NULL,                                -- 覆盖默认列数（NULL=沿用堆场）
    tiers INT NULL,                               -- 覆盖默认层数（NULL=沿用堆场）
    CONSTRAINT PK_tos_yard_bay PRIMARY KEY CLUSTERED (id),
    CONSTRAINT UQ_tos_yard_bay UNIQUE (yard_name, bay_no) -- 同一堆场下贝位唯一
);

-- 创建索引：按堆场名称查询贝位
CREATE NONCLUSTERED INDEX IX_tos_yard_bay_yard_name ON dbo.tos_yard_bay (yard_name);

-- ============================================
-- 3) 创建堆场设计方案表：tos_yard_design
-- ============================================
PRINT '创建表: tos_yard_design (设计方案表)';
CREATE TABLE dbo.tos_yard_design (
    id BIGINT IDENTITY(1,1) NOT NULL,            -- 主键，自增ID
    design_name NVARCHAR(200) NOT NULL,          -- 方案名称（业务主键）
    description NVARCHAR(500) NULL,              -- 方案描述
    layout_data NVARCHAR(MAX) NULL,              -- 布局数据JSON
    created_by NVARCHAR(100) NULL,               -- 创建者
    created_time DATETIME2 NOT NULL CONSTRAINT DF_tos_yard_design_created_time DEFAULT (GETDATE()),  -- 创建时间（默认当前时间）
    updated_time DATETIME2 NOT NULL CONSTRAINT DF_tos_yard_design_updated_time DEFAULT (GETDATE()),  -- 更新时间（默认当前时间）
    CONSTRAINT PK_tos_yard_design PRIMARY KEY CLUSTERED (id),
    CONSTRAINT UQ_tos_yard_design_name UNIQUE (design_name) -- 名称唯一
);

-- 创建索引：按创建者和创建时间查询
CREATE NONCLUSTERED INDEX IX_tos_yard_design_created_by ON dbo.tos_yard_design (created_by);
CREATE NONCLUSTERED INDEX IX_tos_yard_design_created_time ON dbo.tos_yard_design (created_time);

-- ============================================
-- 4) 创建堆场规划区域表：tos_yard_plan_region
-- ============================================
PRINT '创建表: tos_yard_plan_region (规划区域表)';
CREATE TABLE dbo.tos_yard_plan_region (
    id BIGINT IDENTITY(1,1) NOT NULL,            -- 主键，自增ID
    design_id NVARCHAR(200) NOT NULL,            -- 设计方案ID/名称（参照 tos_yard_design.design_name）
    yard_name NVARCHAR(100) NULL,                -- 关联堆场名称（可为空）
    x INT NOT NULL,                               -- 区域X坐标（像素）
    y INT NOT NULL,                               -- 区域Y坐标（像素）
    width INT NOT NULL,                           -- 区域宽度（像素）
    height INT NOT NULL,                          -- 区域高度（像素）
    start_bay NVARCHAR(10) NULL,                  -- 起始贝位
    end_bay NVARCHAR(10) NULL,                    -- 结束贝位
    start_row INT NULL,                           -- 起始排
    end_row INT NULL,                             -- 结束排
    start_tier INT NULL,                          -- 起始层
    end_tier INT NULL,                            -- 结束层
    trade_type NVARCHAR(20) NULL,                 -- 内外贸
    company NVARCHAR(100) NULL,                   -- 箱公司
    weight_type NVARCHAR(20) NULL,                -- 空重
    size_type NVARCHAR(20) NULL,                  -- 尺寸（20/40/45等）
    container_type NVARCHAR(50) NULL,             -- 箱型（普通/冷藏/危品等）
    work_rule NVARCHAR(50) NULL,                  -- 作业规则（与实体字段 workRule/rule 对应）
    auto_delete NVARCHAR(10) NULL,                -- 自动删箱（是/否）
    color NVARCHAR(50) NULL,                      -- 区域颜色（前端渲染用）
    yard_orientation TINYINT NULL,                -- 区域方向（0-3，可空）
    created_at DATETIME2 NOT NULL CONSTRAINT DF_tos_yard_plan_region_created_at DEFAULT (GETDATE()), -- 创建时间（默认当前时间，后端可覆盖）
    updated_at DATETIME2 NOT NULL CONSTRAINT DF_tos_yard_plan_region_updated_at DEFAULT (GETDATE()), -- 更新时间（默认当前时间，后端可覆盖）
    CONSTRAINT PK_tos_yard_plan_region PRIMARY KEY CLUSTERED (id),
    CONSTRAINT CHK_plan_region_orientation CHECK (yard_orientation IS NULL OR yard_orientation IN (0,1,2,3)),
    CONSTRAINT CHK_plan_region_box CHECK (x >= 0 AND y >= 0 AND width > 0 AND height > 0)
);

-- 创建索引：按设计方案和堆场名称查询
CREATE NONCLUSTERED INDEX IX_plan_region_design_id ON dbo.tos_yard_plan_region (design_id);
CREATE NONCLUSTERED INDEX IX_plan_region_yard_name ON dbo.tos_yard_plan_region (yard_name);

-- ============================================
-- 创建外键约束（可选，确保数据完整性）
-- ============================================
PRINT '创建外键约束...';

-- 贝位表关联堆场表
ALTER TABLE dbo.tos_yard_bay
    WITH CHECK ADD CONSTRAINT FK_yard_bay__yard
    FOREIGN KEY (yard_name) REFERENCES dbo.tos_yard (yard_name)
    ON UPDATE NO ACTION ON DELETE CASCADE;        -- 删除堆场时级联删除贝位

-- 规划区域表关联设计方案表
ALTER TABLE dbo.tos_yard_plan_region
    WITH CHECK ADD CONSTRAINT FK_plan_region__design
    FOREIGN KEY (design_id) REFERENCES dbo.tos_yard_design (design_name)
    ON UPDATE NO ACTION ON DELETE CASCADE;        -- 删除设计方案时级联删除关联区域

-- 规划区域表关联堆场表（可选，因为yard_name可为NULL）
ALTER TABLE dbo.tos_yard_plan_region
    WITH CHECK ADD CONSTRAINT FK_plan_region__yard
    FOREIGN KEY (yard_name) REFERENCES dbo.tos_yard (yard_name)
    ON UPDATE NO ACTION ON DELETE SET NULL;       -- 删除堆场时区域 yard_name 置空

-- ============================================
-- 插入测试数据（可选）
-- ============================================
-- 如果需要初始测试数据，取消下面的注释：

/*
PRINT '插入测试数据...';

-- 插入测试堆场
INSERT INTO dbo.tos_yard (yard_name, rows, cols, tiers, cell_size, view_mode, active, blocked)
VALUES 
    ('YardA', 8, 16, 6, 42, 'plan', '[]', '[]'),
    ('YardB', 10, 20, 8, 42, 'plan', '[]', '[]');

-- 插入测试设计方案
INSERT INTO dbo.tos_yard_design (design_name, description, layout_data, created_by)
VALUES 
    ('默认布局', '系统默认堆场布局方案', '{"scale":1.0,"showGrid":true,"yards":[]}', 'system');

PRINT '测试数据插入完成';
*/

-- ============================================
-- 初始化完成提示
-- ============================================
PRINT '=== TOS 堆场管理系统数据库初始化完成 ===';
PRINT '已创建数据表：';
PRINT '  - tos_yard (堆场布局主表)';
PRINT '  - tos_yard_bay (堆场贝位配置表)';
PRINT '  - tos_yard_design (堆场设计方案表)';
PRINT '  - tos_yard_plan_region (堆场规划区域表)';
PRINT '所有约束、索引和检查条件已正确设置';
PRINT '数据库已准备就绪，可以开始使用系统功能';

-- ============================================
-- 方向枚举说明
-- ============================================
/*
方向字段 (yard_orientation) 值含义：
- 0: 上贝左排 - 贝位从上到下标注(01,02,03...), 排从左到右标注(A,B,C...)
- 1: 上排左贝 - 排从上到下标注(A,B,C...), 贝位从左到右标注(01,02,03...)  
- 2: 上贝右到左 - 贝位从上到下标注(01,02,03...), 排从右到左标注(A,B,C...)
- 3: 上排倒序左贝 - 排从上到下倒序标注(Z,Y,X...), 贝位从左到右标注(01,02,03...)

布局数据(layout_data)JSON格式示例：
{
  "scale": 1.0,
  "showGrid": true,
  "yards": [
    {
      "id": 1234567890,
      "yard": {
        "yardName": "YardA",
        "rows": 8,
        "cols": 16,
        "tiers": 6,
        "cellSize": 42,
        "viewMode": "plan",
        "active": ["R1-C1", "R1-C2"],
        "blocked": ["R8-C16"]
      },
      "x": 100,
      "y": 200,
      "width": 544,
      "height": 202,
      "yardOrientation": 0
    }
  ]
}
*/