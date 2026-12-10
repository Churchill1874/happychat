package com.ent.happychat.service.serviceimpl;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ent.happychat.common.constant.enums.CampEnum;
import com.ent.happychat.common.constant.enums.InfoEnum;
import com.ent.happychat.common.exception.DataException;
import com.ent.happychat.common.tools.TokenTools;
import com.ent.happychat.entity.BotCommentTask;
import com.ent.happychat.entity.Comment;
import com.ent.happychat.entity.PlayerInfo;
import com.ent.happychat.entity.Vote;
import com.ent.happychat.mapper.BotCommentTaskMapper;
import com.ent.happychat.pojo.req.vote.BotCampCommentSend;
import com.ent.happychat.service.BotCommentTaskService;
import com.ent.happychat.service.CommentService;
import com.ent.happychat.service.PlayerInfoService;
import com.ent.happychat.service.VoteService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class BotCommentTaskServiceImpl extends ServiceImpl<BotCommentTaskMapper, BotCommentTask> implements BotCommentTaskService {

    /** 延时范围（分钟），含两端 */
    private static final int MIN_DELAY_MINUTES = 10;
    private static final int MAX_DELAY_MINUTES = 1800;
    private static final int MAX_CONTENT_LENGTH = 200;
    /** 每分钟最多处理多少条，防止积压时一次发太多 */
    private static final int BATCH_LIMIT = 50;

    @Autowired
    private VoteService voteService;
    @Autowired
    private PlayerInfoService playerInfoService;
    @Autowired
    private CommentService commentService;

    @Override
    public BotCommentTask addTask(BotCampCommentSend req) {
        CampEnum camp = req.getCamp() == null ? null : req.getCamp() == 1 ? CampEnum.RED : req.getCamp() == 2 ? CampEnum.BLUE : null;
        if (camp == null) {
            throw new DataException("阵营只能是1红营或2蓝营");
        }
        String content = StringUtils.trimToEmpty(req.getContent());
        if (content.isEmpty() || content.length() > MAX_CONTENT_LENGTH) {
            throw new DataException("评论内容为空或超过" + MAX_CONTENT_LENGTH + "字");
        }
        Vote vote = voteService.getById(req.getId());
        if (vote == null) {
            throw new DataException("投票不存在");
        }

        List<PlayerInfo> campBots = new ArrayList<>();
        for (PlayerInfo bot : playerInfoService.allListBot()) {
            if (bot.getCampType() == camp) {
                campBots.add(bot);
            }
        }
        if (campBots.isEmpty()) {
            throw new DataException(camp.getName() + "没有可用的机器人账号");
        }

        PlayerInfo sender;
        if (req.getPlayerId() != null) {
            sender = campBots.stream().filter(b -> b.getId().equals(req.getPlayerId())).findFirst().orElse(null);
            if (sender == null) {
                throw new DataException("该账号不是" + camp.getName() + "的机器人");
            }
        } else {
            sender = campBots.get(RandomUtil.randomInt(0, campBots.size()));
        }

        LocalDateTime now = LocalDateTime.now();
        BotCommentTask task = new BotCommentTask();
        task.setVoteId(vote.getId());
        task.setPlayerId(sender.getId());
        task.setPlayerName(sender.getName());
        task.setCampType(camp);
        task.setContent(content);
        task.setExecuteTime(now.plusMinutes(RandomUtil.randomInt(MIN_DELAY_MINUTES, MAX_DELAY_MINUTES + 1)));
        task.setStatus(BotCommentTask.STATUS_PENDING);
        task.setCreateTime(now);
        task.setCreateName(TokenTools.getAdminName());
        save(task);
        log.info("阵营评论入表 id={} voteId={} 账号={} 计划发送={}", task.getId(), vote.getId(), sender.getName(), task.getExecuteTime());
        return task;
    }

    @Override
    public List<BotCommentTask> listByVote(Long voteId) {
        return list(new LambdaQueryWrapper<BotCommentTask>()
            .eq(BotCommentTask::getVoteId, voteId)
            .orderByDesc(BotCommentTask::getExecuteTime)
            .last("limit 100"));
    }

    @Override
    public void cancel(Long id) {
        boolean ok = update(new LambdaUpdateWrapper<BotCommentTask>()
            .eq(BotCommentTask::getId, id)
            .eq(BotCommentTask::getStatus, BotCommentTask.STATUS_PENDING)
            .set(BotCommentTask::getStatus, BotCommentTask.STATUS_CANCELED));
        if (!ok) {
            throw new DataException("任务不存在或已不是待发送状态");
        }
    }

    @Override
    public void executeDue() {
        List<BotCommentTask> due = list(new LambdaQueryWrapper<BotCommentTask>()
            .eq(BotCommentTask::getStatus, BotCommentTask.STATUS_PENDING)
            .le(BotCommentTask::getExecuteTime, LocalDateTime.now())
            .orderByAsc(BotCommentTask::getExecuteTime)
            .last("limit " + BATCH_LIMIT));
        for (BotCommentTask task : due) {
            // 先把状态从待发送抢占为已发送，抢不到说明被取消或别的实例处理了
            boolean claimed = update(new LambdaUpdateWrapper<BotCommentTask>()
                .eq(BotCommentTask::getId, task.getId())
                .eq(BotCommentTask::getStatus, BotCommentTask.STATUS_PENDING)
                .set(BotCommentTask::getStatus, BotCommentTask.STATUS_SENT)
                .set(BotCommentTask::getSendTime, LocalDateTime.now()));
            if (!claimed) {
                continue;
            }
            try {
                Long commentId = send(task);
                update(new LambdaUpdateWrapper<BotCommentTask>()
                    .eq(BotCommentTask::getId, task.getId())
                    .set(BotCommentTask::getCommentId, commentId));
            } catch (Exception e) {
                log.warn("阵营评论发送失败 id={} 原因:{}", task.getId(), e.getMessage());
                String reason = StringUtils.abbreviate(StringUtils.defaultString(e.getMessage(), e.getClass().getSimpleName()), 255);
                update(new LambdaUpdateWrapper<BotCommentTask>()
                    .eq(BotCommentTask::getId, task.getId())
                    .set(BotCommentTask::getStatus, BotCommentTask.STATUS_FAILED)
                    .set(BotCommentTask::getFailReason, reason));
            }
        }
    }

    private Long send(BotCommentTask task) {
        PlayerInfo bot = playerInfoService.getById(task.getPlayerId());
        if (bot == null || !Boolean.TRUE.equals(bot.getIsBot())) {
            throw new DataException("机器人账号不存在");
        }
        Vote vote = voteService.getById(task.getVoteId());
        if (vote == null || !Boolean.TRUE.equals(vote.getStatus())) {
            throw new DataException("投票已删除或下架");
        }
        Comment comment = new Comment();
        comment.setNewsId(vote.getId());
        comment.setPlayerId(bot.getId());
        comment.setContent(task.getContent());
        comment.setInfoType(InfoEnum.VOTE);
        comment.setLikesCount(0);
        comment.setCommentsCount(0);
        comment.setReadStatus(false);
        comment.setCreateTime(LocalDateTime.now());
        comment.setCreateName(bot.getName());
        // sendComment 内部会给投票评论数 +1
        commentService.sendComment(comment);
        return comment.getId();
    }
}
