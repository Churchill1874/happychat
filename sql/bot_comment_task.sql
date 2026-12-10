-- 阵营评论延时发送任务表（后台“阵营评论”提交后先入此表，到 execute_time 由每分钟定时任务发送）
CREATE TABLE IF NOT EXISTS `bot_comment_task` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `vote_id`      BIGINT       NOT NULL COMMENT '投票id',
  `player_id`    BIGINT       NOT NULL COMMENT '发评论的机器人id',
  `player_name`  VARCHAR(64)  DEFAULT NULL COMMENT '机器人昵称（入表时）',
  `camp_type`    TINYINT      NOT NULL COMMENT '阵营 1红营 2蓝营',
  `content`      VARCHAR(500) NOT NULL COMMENT '评论内容',
  `execute_time` DATETIME     NOT NULL COMMENT '计划发送时间',
  `status`       TINYINT      NOT NULL DEFAULT 0 COMMENT '0待发送 1已发送 2发送失败 3已取消',
  `send_time`    DATETIME     DEFAULT NULL COMMENT '实际发送时间',
  `comment_id`   BIGINT       DEFAULT NULL COMMENT '发送成功后的评论id',
  `fail_reason`  VARCHAR(255) DEFAULT NULL COMMENT '失败原因',
  `create_time`  DATETIME     DEFAULT NULL COMMENT '创建时间',
  `create_name`  VARCHAR(64)  DEFAULT NULL COMMENT '创建人（后台管理员）',
  PRIMARY KEY (`id`),
  KEY `idx_status_execute_time` (`status`, `execute_time`),
  KEY `idx_vote_id` (`vote_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阵营评论延时发送任务';
