-- =====================================================
-- 头像编号迁移：女生头像 11-15 -> 51-55
-- 规则：1-50 男生头像，51 及以后女生头像
-- 只执行一次！执行完重启后端（清掉 ehcache 里缓存的旧头像编号）
-- =====================================================

-- 执行前先看看有多少条会被改
SELECT 'player_info'   AS tbl, COUNT(*) AS cnt FROM player_info   WHERE avatar_path   IN ('11','12','13','14','15')
UNION ALL
SELECT 'bet_order.player_avatar', COUNT(*) FROM bet_order WHERE player_avatar IN ('11','12','13','14','15')
UNION ALL
SELECT 'bet_order.dealer_avatar', COUNT(*) FROM bet_order WHERE dealer_avatar IN ('11','12','13','14','15')
UNION ALL
SELECT 'tieba',          COUNT(*) FROM tieba          WHERE avatar IN ('11','12','13','14','15')
UNION ALL
SELECT 'tieba_comment',  COUNT(*) FROM tieba_comment  WHERE avatar IN ('11','12','13','14','15');

START TRANSACTION;

-- 用户 / 机器人
UPDATE player_info
SET avatar_path = CAST(CAST(avatar_path AS UNSIGNED) + 40 AS CHAR)
WHERE avatar_path IN ('11','12','13','14','15');

-- 下注记录里存的头像快照
UPDATE bet_order
SET player_avatar = CAST(CAST(player_avatar AS UNSIGNED) + 40 AS CHAR)
WHERE player_avatar IN ('11','12','13','14','15');

UPDATE bet_order
SET dealer_avatar = CAST(CAST(dealer_avatar AS UNSIGNED) + 40 AS CHAR)
WHERE dealer_avatar IN ('11','12','13','14','15');

-- 贴吧 / 贴吧评论里存的头像快照
UPDATE tieba
SET avatar = CAST(CAST(avatar AS UNSIGNED) + 40 AS CHAR)
WHERE avatar IN ('11','12','13','14','15');

UPDATE tieba_comment
SET avatar = CAST(CAST(avatar AS UNSIGNED) + 40 AS CHAR)
WHERE avatar IN ('11','12','13','14','15');

COMMIT;
