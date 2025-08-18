-- 确保数据库存在（需确保已在 SQL Server 上创建数据库 TOS_YARD 或具有创建权限）
-- USE TOS_YARD;

-- 创建表：堆场布局主表
IF NOT EXISTS (SELECT * FROM sys.objects WHERE object_id = OBJECT_ID(N'[dbo].[tos_yard]') AND type in (N'U'))
BEGIN
    CREATE TABLE dbo.tos_yard (
        id bigint IDENTITY(1,1) PRIMARY KEY,
        yard_name nvarchar(100) NOT NULL,
        rows int NOT NULL DEFAULT 8,
        cols int NOT NULL DEFAULT 16,
        tiers int NOT NULL DEFAULT 6,
        cell_size int NOT NULL DEFAULT 42,
        view_mode nvarchar(20) DEFAULT 'plan',
        active ntext,
        blocked ntext
    );
    CREATE UNIQUE NONCLUSTERED INDEX idx_tos_yard_name ON dbo.tos_yard (yard_name);
END;

-- 创建表：堆场-贝位配置（可按贝位编号单独覆盖配置，便于以后做更细粒度配置）
IF NOT EXISTS (SELECT * FROM sys.objects WHERE object_id = OBJECT_ID(N'[dbo].[tos_yard_bay]') AND type in (N'U'))
BEGIN
    CREATE TABLE dbo.tos_yard_bay (
        id bigint IDENTITY(1,1) PRIMARY KEY,
        yard_name nvarchar(100) NOT NULL,
        bay_no nvarchar(50) NOT NULL, -- 例如 01、02、... 或者字母数字
        rows int NULL,
        cols int NULL,
        tiers int NULL,
        CONSTRAINT uk_yard_bay UNIQUE (yard_name, bay_no)
    );
END;