-- 东南亚新闻：Claude 定时任务入库所需字段
ALTER TABLE southeast_asia
  ADD COLUMN source_url   VARCHAR(512) NULL COMMENT '原文链接' AFTER title,
  ADD COLUMN publish_time DATETIME     NULL COMMENT '原文发布时间' AFTER source_url,
  ADD UNIQUE INDEX uk_source_url (source_url);
