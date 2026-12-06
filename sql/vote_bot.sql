-- =========================================================
-- 投票：每人只能投一次 + 机器人阵营 / 躁动值
-- 按顺序执行一次即可
-- =========================================================

-- 1. 投票参与表：(vote_id, player_id) 唯一，保证每个账号对一个投票只能投一次（单选/多选都适用）
CREATE TABLE IF NOT EXISTS `vote_participant` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT,
  `vote_id`     BIGINT      NOT NULL COMMENT '投票id',
  `player_id`   BIGINT      NOT NULL COMMENT '投票用户id',
  `create_time` DATETIME             COMMENT '投票时间',
  `create_name` VARCHAR(50)          COMMENT '投票用户名',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vote_player` (`vote_id`, `player_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '投票参与记录（每人每个投票一条）';

-- 2. 用已有投票记录回填参与表
INSERT IGNORE INTO `vote_participant` (`vote_id`, `player_id`, `create_time`, `create_name`)
SELECT `vote_id`, `player_id`, MIN(`create_time`), MAX(`create_name`)
FROM `vote_record`
GROUP BY `vote_id`, `player_id`;

-- 3. 机器人阵营：只改机器人、且还没有阵营的账号。约 45% 红营(1)、45% 蓝营(2)、10% 无(0)
UPDATE `player_info`
SET `camp_type` = ELT(INTERVAL(FLOOR(RAND() * 100), 45, 90) + 1, 1, 2, 0)
WHERE `is_bot` = 1 AND (`camp_type` IS NULL OR `camp_type` = 0);

-- 4. 躁动值字段（1-100，只对机器人生效；100=喷子，1=很理智）
ALTER TABLE `player_info` ADD COLUMN `temper` INT NULL COMMENT '躁动值1-100（机器人评论性格）';

-- 5. 给机器人随机躁动值：约 60% 在 1-30，30% 在 31-70，10% 在 71-100
UPDATE `player_info`
SET `temper` = CASE INTERVAL(FLOOR(RAND() * 100), 60, 90)
                 WHEN 0 THEN 1 + FLOOR(RAND() * 30)
                 WHEN 1 THEN 31 + FLOOR(RAND() * 40)
                 ELSE 71 + FLOOR(RAND() * 30)
               END
WHERE `is_bot` = 1 AND `temper` IS NULL;

-- 查看结果
SELECT `id`, `name`, `camp_type`, `temper` FROM `player_info` WHERE `is_bot` = 1 ORDER BY `temper` DESC;
