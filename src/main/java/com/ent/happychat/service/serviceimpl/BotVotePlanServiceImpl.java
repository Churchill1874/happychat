package com.ent.happychat.service.serviceimpl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.ent.happychat.common.constant.enums.InfoEnum;
import com.ent.happychat.common.exception.DataException;
import com.ent.happychat.entity.Comment;
import com.ent.happychat.entity.PlayerInfo;
import com.ent.happychat.entity.Vote;
import com.ent.happychat.entity.VoteOption;
import com.ent.happychat.pojo.claude.BotVotePlanItem;
import com.ent.happychat.pojo.claude.ClaudeVoteReq;
import com.ent.happychat.pojo.resp.vote.VoteResp;
import com.ent.happychat.service.BotVotePlanService;
import com.ent.happychat.service.CommentService;
import com.ent.happychat.service.EhcacheService;
import com.ent.happychat.service.PlayerInfoService;
import com.ent.happychat.service.VoteService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.ehcache.Cache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class BotVotePlanServiceImpl implements BotVotePlanService {

    /** 评论时间窗口按北京时间算 */
    private static final ZoneId BEIJING = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int WINDOW_START_HOUR = 8;
    private static final int MAX_CONTENT_LENGTH = 200;
    /** 没设置躁动值的机器人按这个算 */
    private static final int DEFAULT_TEMPER = 10;

    @Autowired
    private VoteService voteService;
    @Autowired
    private CommentService commentService;
    @Autowired
    private PlayerInfoService playerInfoService;
    @Autowired
    private EhcacheService ehcacheService;

    // ===================== 给 Claude 的数据 =====================

    @Override
    public List<Map<String, Object>> candidates() {
        LambdaQueryWrapper<Vote> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Vote::getStatus, true)
            .gt(Vote::getDeadline, LocalDateTime.now())
            .orderByDesc(Vote::getIsTop)
            .orderByDesc(Vote::getCreateTime)
            .last("limit 3");
        List<Map<String, Object>> list = new ArrayList<>();
        for (Vote vote : voteService.list(wrapper)) {
            list.add(voteToMap(voteService.detail(vote.getId(), null)));
        }
        return list;
    }

    @Override
    public Map<String, Object> context(ClaudeVoteReq.Context req) {
        if (req.getVoteId() == null) {
            throw new DataException("voteId不能为空");
        }
        VoteResp vote = voteService.detail(req.getVoteId(), null);
        if (vote == null) {
            throw new DataException("投票不存在");
        }

        // 最近 30 条评论（含回复）
        LambdaQueryWrapper<Comment> commentWrapper = new LambdaQueryWrapper<>();
        commentWrapper.eq(Comment::getNewsId, vote.getId())
            .eq(Comment::getInfoType, InfoEnum.VOTE)
            .orderByDesc(Comment::getCreateTime)
            .last("limit 30");
        List<Comment> comments = commentService.list(commentWrapper);

        Set<Long> playerIds = comments.stream().map(Comment::getPlayerId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, PlayerInfo> playerMap = playerIds.isEmpty() ? new HashMap<>()
            : playerInfoService.listByIds(playerIds).stream().collect(Collectors.toMap(PlayerInfo::getId, p -> p, (a, b) -> a));

        List<Map<String, Object>> commentList = new ArrayList<>();
        for (Comment c : comments) {
            PlayerInfo p = playerMap.get(c.getPlayerId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("topId", c.getTopId());
            m.put("replyId", c.getReplyId());
            m.put("playerId", c.getPlayerId());
            m.put("nickname", c.getCreateName());
            m.put("isBot", p != null && Boolean.TRUE.equals(p.getIsBot()));
            m.put("camp", p != null && p.getCampType() != null ? p.getCampType().getName() : "无");
            m.put("content", c.getContent());
            m.put("commentsCount", c.getCommentsCount());
            m.put("createTime", c.getCreateTime() == null ? null : c.getCreateTime().format(FMT));
            commentList.add(m);
        }

        // 随机抽机器人
        List<PlayerInfo> bots = new ArrayList<>(playerInfoService.allListBot());
        Collections.shuffle(bots);
        int count = req.getBotCount() != null ? req.getBotCount() : RandomUtil.randomInt(1, 6);
        count = Math.max(1, Math.min(count, Math.min(5, bots.size())));

        List<Map<String, Object>> botList = new ArrayList<>();
        for (PlayerInfo bot : bots.subList(0, Math.min(count, bots.size()))) {
            int temper = bot.getTemper() == null ? DEFAULT_TEMPER : Math.max(1, Math.min(100, bot.getTemper()));
            int roll = RandomUtil.randomInt(1, 101);
            VoteResp mine = voteService.detail(vote.getId(), bot.getId());

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("playerId", bot.getId());
            m.put("nickname", bot.getName());
            m.put("gender", bot.getGender() == null ? null : bot.getGender().getName());
            m.put("age", bot.getBirth() == null ? null : Period.between(bot.getBirth(), LocalDate.now()).getYears());
            m.put("city", bot.getCity());
            m.put("camp", bot.getCampType() == null ? "无" : bot.getCampType().getName());
            m.put("temper", temper);
            // 规则：1-100 随机，小于等于躁动值就发飙
            m.put("mood", roll <= temper ? "暴躁" : "理性");
            m.put("votedOptionIds", mine.getMyOptionIds() == null ? new ArrayList<>() : mine.getMyOptionIds());
            botList.add(m);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("vote", voteToMap(vote));
        result.put("comments", commentList);
        result.put("bots", botList);
        return result;
    }

    private Map<String, Object> voteToMap(VoteResp vote) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", vote.getId());
        m.put("title", vote.getTitle());
        m.put("description", vote.getDescription());
        m.put("multiSelect", vote.getMultiSelect());
        m.put("deadline", vote.getDeadline() == null ? null : vote.getDeadline().format(FMT));
        m.put("voterCount", vote.getVoterCount());
        m.put("commentsCount", vote.getCommentsCount());
        List<Map<String, Object>> options = new ArrayList<>();
        if (vote.getOptions() != null) {
            for (VoteOption o : vote.getOptions()) {
                Map<String, Object> om = new LinkedHashMap<>();
                om.put("id", o.getId());
                om.put("content", o.getContent());
                om.put("voteCount", o.getVoteCount());
                options.add(om);
            }
        }
        m.put("options", options);
        return m;
    }

    // ===================== 接收计划 =====================

    @Override
    public List<BotVotePlanItem> plan(ClaudeVoteReq.Plan req) {
        if (req.getVoteId() == null) {
            throw new DataException("voteId不能为空");
        }
        VoteResp vote = voteService.detail(req.getVoteId(), null);
        if (vote == null || !Boolean.TRUE.equals(vote.getStatus())) {
            throw new DataException("投票不存在或已下架");
        }
        Set<Long> optionIds = vote.getOptions() == null ? new HashSet<>()
            : vote.getOptions().stream().map(VoteOption::getId).collect(Collectors.toSet());
        Map<Long, PlayerInfo> botMap = playerInfoService.allListBot().stream()
            .collect(Collectors.toMap(PlayerInfo::getId, p -> p, (a, b) -> a));
        boolean testMode = Boolean.TRUE.equals(req.getTestMode());

        List<BotVotePlanItem> items = new ArrayList<>();

        if (req.getActions() != null) {
            for (ClaudeVoteReq.Action action : req.getActions()) {
                if (action.getPlayerId() == null || !botMap.containsKey(action.getPlayerId())) {
                    throw new DataException("不是机器人账号:" + action.getPlayerId());
                }
                ArrayList<Long> ids = new ArrayList<>();
                if (CollectionUtils.isNotEmpty(action.getOptionIds())
                    && !voteService.hasVoted(vote.getId(), action.getPlayerId())) {
                    ids.addAll(new LinkedHashSet<>(action.getOptionIds()));
                    ids.remove(null);
                    if (!optionIds.containsAll(ids)) {
                        throw new DataException("选项不属于这个投票:" + ids);
                    }
                    if (!Boolean.TRUE.equals(vote.getMultiSelect()) && ids.size() > 1) {
                        throw new DataException("单选投票只能选一个选项");
                    }
                }
                String content = cleanContent(action.getComment());
                if (ids.isEmpty() && content == null) {
                    continue;
                }
                BotVotePlanItem item = newItem(BotVotePlanItem.TYPE_ACTION, vote.getId(), action.getPlayerId(), testMode);
                item.setOptionIds(ids);
                item.setContent(content);
                items.add(item);
            }
        }

        if (req.getReplies() != null) {
            for (ClaudeVoteReq.Reply reply : req.getReplies()) {
                if (reply.getPlayerId() == null || !botMap.containsKey(reply.getPlayerId())) {
                    throw new DataException("不是机器人账号:" + reply.getPlayerId());
                }
                String content = cleanContent(reply.getContent());
                if (content == null) {
                    throw new DataException("回复内容不能为空");
                }
                Comment target = checkReplyTarget(vote.getId(), reply.getTopId(), reply.getReplyId());
                if (reply.getPlayerId().equals(target.getPlayerId())) {
                    throw new DataException("机器人不能回复自己的评论:" + target.getId());
                }
                BotVotePlanItem item = newItem(BotVotePlanItem.TYPE_REPLY, vote.getId(), reply.getPlayerId(), testMode);
                item.setTopId(reply.getTopId());
                item.setReplyId(reply.getReplyId());
                item.setContent(content);
                items.add(item);
            }
        }

        Cache<String, BotVotePlanItem> cache = ehcacheService.botVotePlanCache();
        items.forEach(item -> cache.put(item.getId(), item));
        items.sort(Comparator.comparing(BotVotePlanItem::getExecuteAt));
        log.info("机器人投票评论计划入缓存:{}条, voteId={}", items.size(), vote.getId());
        return items;
    }

    /** 回复目标必须是这个投票下的评论：topId 是顶层评论，replyId（可空）是它下面的回复 */
    private Comment checkReplyTarget(Long voteId, Long topId, Long replyId) {
        if (topId == null) {
            throw new DataException("回复必须传topId");
        }
        Comment top = commentService.getById(topId);
        if (top == null || !voteId.equals(top.getNewsId()) || top.getInfoType() != InfoEnum.VOTE || top.getTopId() != null) {
            throw new DataException("topId不是这个投票下的顶层评论:" + topId);
        }
        if (replyId == null) {
            return top;
        }
        Comment inner = commentService.getById(replyId);
        if (inner == null || !topId.equals(inner.getTopId())) {
            throw new DataException("replyId不在这个顶层评论下:" + replyId);
        }
        return inner;
    }

    private String cleanContent(String content) {
        if (StringUtils.isBlank(content)) {
            return null;
        }
        String c = content.trim();
        return c.length() > MAX_CONTENT_LENGTH ? c.substring(0, MAX_CONTENT_LENGTH) : c;
    }

    private BotVotePlanItem newItem(String type, Long voteId, Long playerId, boolean testMode) {
        ZonedDateTime at = randomExecuteTime(testMode);
        BotVotePlanItem item = new BotVotePlanItem();
        item.setId(IdUtil.fastSimpleUUID());
        item.setType(type);
        item.setVoteId(voteId);
        item.setPlayerId(playerId);
        item.setExecuteAt(at.toInstant().toEpochMilli());
        item.setExecuteAtText(at.format(FMT));
        return item;
    }

    /**
     * 随机执行时间：北京时间当天 08:00-24:00。
     * 已经过了 23 点就排到第二天；当天已过 8 点则从现在 2 分钟后开始。测试模式 1-3 分钟内执行。
     */
    private ZonedDateTime randomExecuteTime(boolean testMode) {
        ZonedDateTime now = ZonedDateTime.now(BEIJING);
        if (testMode) {
            return now.plusSeconds(RandomUtil.randomInt(60, 181));
        }
        LocalDate day = now.getHour() >= 23 ? now.toLocalDate().plusDays(1) : now.toLocalDate();
        ZonedDateTime start = day.atTime(WINDOW_START_HOUR, 0).atZone(BEIJING);
        ZonedDateTime end = day.plusDays(1).atStartOfDay(BEIJING).minusMinutes(1);
        ZonedDateTime earliest = now.plusMinutes(2);
        if (earliest.isAfter(start)) {
            start = earliest;
        }
        long startMs = start.toInstant().toEpochMilli();
        long endMs = end.toInstant().toEpochMilli();
        long at = endMs > startMs ? RandomUtil.randomLong(startMs, endMs) : startMs;
        return ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(at), BEIJING);
    }

    // ===================== 后台手动随机投票 =====================

    @Override
    public Map<String, Object> randomBotVotes(Long voteId, boolean immediate) {
        VoteResp vote = voteService.detail(voteId, null);
        if (vote == null || !Boolean.TRUE.equals(vote.getStatus())) {
            throw new DataException("投票不存在或已下架");
        }
        if (vote.getDeadline() == null || !vote.getDeadline().isAfter(LocalDateTime.now())) {
            throw new DataException("投票已截止");
        }
        List<VoteOption> options = vote.getOptions() == null ? new ArrayList<>() : vote.getOptions();
        if (options.isEmpty()) {
            throw new DataException("投票没有选项");
        }

        List<PlayerInfo> bots = new ArrayList<>(playerInfoService.allListBot());
        if (bots.isEmpty()) {
            throw new DataException("没有机器人账号");
        }
        int total = bots.size();
        int min = (total + 1) / 2;
        int selected = RandomUtil.randomInt(min, total + 1);
        Collections.shuffle(bots);

        // 每次随机给选项定权重（1-100），平方后差距更明显，避免票数平均
        int[] weights = new int[options.size()];
        for (int i = 0; i < weights.length; i++) {
            int w = RandomUtil.randomInt(1, 11);
            weights[i] = w * w;
        }
        boolean multi = Boolean.TRUE.equals(vote.getMultiSelect());

        Cache<String, BotVotePlanItem> cache = ehcacheService.botVotePlanCache();
        int voted = 0;
        int skipped = 0;
        for (PlayerInfo bot : bots.subList(0, selected)) {
            if (voteService.hasVoted(vote.getId(), bot.getId())) {
                skipped++;
                continue;
            }
            int pickCount = multi && options.size() > 1 && RandomUtil.randomInt(0, 100) < 35 ? 2 : 1;
            ArrayList<Long> ids = pickWeighted(options, weights, pickCount);
            if (immediate) {
                try {
                    if (voteService.voteOnce(vote.getId(), bot.getId(), bot.getName(), ids)) {
                        voted++;
                    } else {
                        skipped++;
                    }
                } catch (DataException e) {
                    log.info("机器人随机投票跳过:{} voteId={} 原因:{}", bot.getName(), vote.getId(), e.getMessage());
                    skipped++;
                }
            } else {
                BotVotePlanItem item = newItem(BotVotePlanItem.TYPE_ACTION, vote.getId(), bot.getId(), false);
                item.setOptionIds(ids);
                cache.put(item.getId(), item);
                voted++;
            }
        }
        log.info("后台机器人随机投票 voteId={} 抽中{}人 投票/计划{}人 跳过{}人 立即={}", vote.getId(), selected, voted, skipped, immediate);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("botTotal", total);
        result.put("selected", selected);
        result.put("voted", voted);
        result.put("skipped", skipped);
        result.put("immediate", immediate);
        return result;
    }

    /** 按权重不重复地抽 count 个选项 */
    private ArrayList<Long> pickWeighted(List<VoteOption> options, int[] weights, int count) {
        List<Integer> pool = new ArrayList<>();
        for (int i = 0; i < options.size(); i++) {
            pool.add(i);
        }
        ArrayList<Long> ids = new ArrayList<>();
        while (ids.size() < count && !pool.isEmpty()) {
            int sum = 0;
            for (int idx : pool) {
                sum += weights[idx];
            }
            int r = RandomUtil.randomInt(0, sum);
            for (Iterator<Integer> it = pool.iterator(); it.hasNext(); ) {
                int idx = it.next();
                r -= weights[idx];
                if (r < 0) {
                    ids.add(options.get(idx).getId());
                    it.remove();
                    break;
                }
            }
        }
        return ids;
    }

    // ===================== 执行 =====================

    @Override
    public List<BotVotePlanItem> pending() {
        List<BotVotePlanItem> list = new ArrayList<>();
        for (Cache.Entry<String, BotVotePlanItem> entry : ehcacheService.botVotePlanCache()) {
            list.add(entry.getValue());
        }
        list.sort(Comparator.comparing(BotVotePlanItem::getExecuteAt));
        return list;
    }

    @Override
    public void executeDue() {
        Cache<String, BotVotePlanItem> cache = ehcacheService.botVotePlanCache();
        long now = System.currentTimeMillis();
        List<BotVotePlanItem> due = new ArrayList<>();
        for (Cache.Entry<String, BotVotePlanItem> entry : cache) {
            BotVotePlanItem item = entry.getValue();
            if (item != null && item.getExecuteAt() != null && item.getExecuteAt() <= now) {
                due.add(item);
            }
        }
        for (BotVotePlanItem item : due) {
            // 先删再执行，避免失败后每分钟重复执行
            cache.remove(item.getId());
            try {
                execute(item);
            } catch (Exception e) {
                log.warn("机器人投票评论计划执行失败:{}, 原因:{}", item, e.getMessage());
            }
        }
    }

    private void execute(BotVotePlanItem item) {
        PlayerInfo bot = playerInfoService.getById(item.getPlayerId());
        if (bot == null || !Boolean.TRUE.equals(bot.getIsBot())) {
            log.warn("机器人不存在，跳过:{}", item.getPlayerId());
            return;
        }
        Vote vote = voteService.getById(item.getVoteId());
        if (vote == null || !Boolean.TRUE.equals(vote.getStatus())) {
            log.info("投票已删除或下架，跳过:{}", item.getVoteId());
            return;
        }

        if (BotVotePlanItem.TYPE_ACTION.equals(item.getType())) {
            if (CollectionUtils.isNotEmpty(item.getOptionIds())) {
                try {
                    boolean voted = voteService.voteOnce(item.getVoteId(), bot.getId(), bot.getName(), item.getOptionIds());
                    if (!voted) {
                        log.info("机器人已投过票，跳过投票:{} voteId={}", bot.getName(), item.getVoteId());
                    }
                } catch (DataException e) {
                    // 投票失败（比如已截止）不影响评论
                    log.info("机器人投票跳过:{} voteId={} 原因:{}", bot.getName(), item.getVoteId(), e.getMessage());
                }
            }
            if (item.getContent() != null) {
                Comment comment = newComment(item, bot);
                commentService.sendComment(comment);
            }
            return;
        }

        if (BotVotePlanItem.TYPE_REPLY.equals(item.getType())) {
            // 执行时再确认一次目标评论还在
            checkReplyTarget(item.getVoteId(), item.getTopId(), item.getReplyId());
            Comment comment = newComment(item, bot);
            comment.setTopId(item.getTopId());
            comment.setReplyId(item.getReplyId());
            commentService.sendComment(comment);
        }
    }

    private Comment newComment(BotVotePlanItem item, PlayerInfo bot) {
        Comment comment = new Comment();
        comment.setNewsId(item.getVoteId());
        comment.setPlayerId(bot.getId());
        comment.setInfoType(InfoEnum.VOTE);
        comment.setContent(item.getContent());
        comment.setLikesCount(0);
        comment.setCommentsCount(0);
        comment.setReadStatus(false);
        comment.setCreateTime(LocalDateTime.now());
        comment.setCreateName(bot.getName());
        return comment;
    }
}
