package com.ent.happychat.controller.manage;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.api.R;
import com.ent.happychat.common.annotation.AdminLoginCheck;
import com.ent.happychat.common.constant.enums.InfoEnum;
import com.ent.happychat.entity.BotCommentTask;
import com.ent.happychat.entity.Comment;
import com.ent.happychat.entity.PlayerInfo;
import com.ent.happychat.entity.Vote;
import com.ent.happychat.pojo.req.IdBase;
import com.ent.happychat.pojo.req.comment.BotCommentSend;
import com.ent.happychat.common.constant.enums.CampEnum;
import com.ent.happychat.pojo.req.vote.BotCampCommentSend;
import com.ent.happychat.pojo.req.vote.BotVoteSend;
import com.ent.happychat.pojo.req.vote.VoteAddReq;
import com.ent.happychat.pojo.req.vote.VotePageReq;
import com.ent.happychat.pojo.req.vote.VoteUpdateReq;
import com.ent.happychat.pojo.resp.vote.VoteResp;
import com.ent.happychat.service.BotCommentTaskService;
import com.ent.happychat.service.BotVotePlanService;
import com.ent.happychat.service.CommentService;
import com.ent.happychat.service.PlayerInfoService;
import com.ent.happychat.service.VoteService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@Api(tags = "投票管理")
@RequestMapping("/manage/vote")
public class VoteController {

    @Autowired
    private VoteService voteService;
    @Autowired
    private PlayerInfoService playerInfoService;
    @Autowired
    private CommentService commentService;
    @Autowired
    private BotVotePlanService botVotePlanService;
    @Autowired
    private BotCommentTaskService botCommentTaskService;

    @AdminLoginCheck
    @PostMapping("/queryPage")
    @ApiOperation(value = "分页", notes = "分页")
    public R<IPage<VoteResp>> queryPage(@RequestBody VotePageReq req) {
        return R.ok(voteService.queryPage(req, false));
    }

    @AdminLoginCheck
    @PostMapping("/findById")
    @ApiOperation(value = "查看详情（含选项和票数）", notes = "查看详情")
    public R<VoteResp> findById(@RequestBody @Valid IdBase req) {
        return R.ok(voteService.detail(req.getId(), null));
    }

    @AdminLoginCheck
    @PostMapping("/add")
    @ApiOperation(value = "新增投票", notes = "新增投票")
    public R add(@RequestBody @Valid VoteAddReq req) {
        voteService.add(req);
        return R.ok(null);
    }

    @AdminLoginCheck
    @PostMapping("/update")
    @ApiOperation(value = "修改投票", notes = "选项带id为修改，不带id为新增，未传入的原有选项会被删除")
    public R update(@RequestBody @Valid VoteUpdateReq req) {
        voteService.update(req);
        return R.ok(null);
    }

    @AdminLoginCheck
    @PostMapping("/delete")
    @ApiOperation(value = "删除", notes = "删除投票、选项和投票记录")
    public R delete(@RequestBody @Valid IdBase req) {
        voteService.delete(req.getId());
        return R.ok(null);
    }

    @AdminLoginCheck
    @PostMapping("/sendBotComments")
    @ApiOperation(value = "发送机器评论", notes = "发送机器评论")
    public R sendBotComments(@RequestBody @Valid BotCommentSend req) {
        if (CollectionUtils.isEmpty(req.getContentList())) {
            return R.failed("评论内容不能为空");
        }
        Vote vote = voteService.getById(req.getId());
        if (vote == null) {
            return R.failed("投票不存在");
        }
        List<PlayerInfo> playerInfoList = playerInfoService.allListBot();
        if (CollectionUtils.isEmpty(playerInfoList)) {
            return R.ok(null);
        }

        // 评论时间随机往前推，但不能早于投票的创建时间
        LocalDateTime now = LocalDateTime.now();
        long maxBackSeconds = 3600L * 6;
        if (vote.getCreateTime() != null) {
            maxBackSeconds = Math.max(0, Math.min(maxBackSeconds, Duration.between(vote.getCreateTime(), now).getSeconds()));
        }

        List<Comment> commentList = new ArrayList<>();
        for (String content : req.getContentList()) {
            PlayerInfo playerInfo = playerInfoList.get(RandomUtil.randomInt(0, playerInfoList.size()));
            Comment comment = new Comment();
            comment.setNewsId(req.getId());
            comment.setPlayerId(playerInfo.getId());
            comment.setContent(content);
            comment.setInfoType(InfoEnum.VOTE);
            comment.setLikesCount(0);
            comment.setCommentsCount(0);
            comment.setReadStatus(false);
            comment.setCreateTime(now.minusSeconds(maxBackSeconds > 0 ? RandomUtil.randomLong(0, maxBackSeconds) : 0));
            comment.setCreateName(playerInfo.getName());
            commentList.add(comment);
        }
        commentService.saveBatch(commentList);

        Vote update = new Vote();
        update.setId(vote.getId());
        update.setCommentsCount((vote.getCommentsCount() == null ? 0 : vote.getCommentsCount()) + commentList.size());
        voteService.updateById(update);
        return R.ok(null);
    }

    @AdminLoginCheck
    @PostMapping("/campBots")
    @ApiOperation(value = "红营/蓝营机器人账号列表", notes = "返回 red、blue 两组")
    public R<Map<String, List<Map<String, Object>>>> campBots() {
        Map<String, List<Map<String, Object>>> result = new LinkedHashMap<>();
        result.put("red", new ArrayList<>());
        result.put("blue", new ArrayList<>());
        for (PlayerInfo bot : playerInfoService.allListBot()) {
            String key = bot.getCampType() == CampEnum.RED ? "red" : bot.getCampType() == CampEnum.BLUE ? "blue" : null;
            if (key == null) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", String.valueOf(bot.getId()));
            m.put("name", bot.getName());
            m.put("avatarPath", bot.getAvatarPath());
            m.put("city", bot.getCity());
            m.put("gender", bot.getGender() == null ? null : bot.getGender().getName());
            result.get(key).add(m);
        }
        result.values().forEach(list -> list.sort(Comparator.comparing(m -> String.valueOf(m.get("name")))));
        return R.ok(result);
    }

    @AdminLoginCheck
    @PostMapping("/sendCampBotComment")
    @ApiOperation(value = "阵营评论入延时队列", notes = "传 playerId 用该账号发，不传则在该阵营随机选一个；随机延时10-1800分钟后发送")
    public R<BotCommentTask> sendCampBotComment(@RequestBody @Valid BotCampCommentSend req) {
        return R.ok(botCommentTaskService.addTask(req));
    }

    @AdminLoginCheck
    @PostMapping("/campCommentTasks")
    @ApiOperation(value = "某个投票的阵营评论任务", notes = "id=投票id，按计划时间倒序，最多100条")
    public R<List<BotCommentTask>> campCommentTasks(@RequestBody @Valid IdBase req) {
        return R.ok(botCommentTaskService.listByVote(req.getId()));
    }

    @AdminLoginCheck
    @PostMapping("/cancelCampCommentTask")
    @ApiOperation(value = "取消一条待发送的阵营评论", notes = "id=任务id")
    public R cancelCampCommentTask(@RequestBody @Valid IdBase req) {
        botCommentTaskService.cancel(req.getId());
        return R.ok(null);
    }

    @AdminLoginCheck
    @PostMapping("/sendBotVotes")
    @ApiOperation(value = "机器人随机投票", notes = "随机抽 机器人总数/2 到 机器人总数 个机器人随机投票，已投过的跳过")
    public R<Map<String, Object>> sendBotVotes(@RequestBody @Valid BotVoteSend req) {
        return R.ok(botVotePlanService.randomBotVotes(req.getId(), Boolean.TRUE.equals(req.getImmediate())));
    }

}
