package com.ent.happychat.service;

import com.ent.happychat.pojo.claude.BotVotePlanItem;
import com.ent.happychat.pojo.claude.ClaudeVoteReq;

import java.util.List;
import java.util.Map;

/**
 * 机器人投票评论：给 Claude 定时任务提供数据，接收评论计划放入缓存，每分钟到点执行
 */
public interface BotVotePlanService {

    /** 前 3 个进行中的投票 */
    List<Map<String, Object>> candidates();

    /** 投票详情 + 最近评论 + 随机机器人（带阵营、躁动值、本次心情） */
    Map<String, Object> context(ClaudeVoteReq.Context req);

    /** 校验后放入缓存，随机分配北京时间 08:00-24:00 的执行时间 */
    List<BotVotePlanItem> plan(ClaudeVoteReq.Plan req);

    /** 缓存里还没执行的计划 */
    List<BotVotePlanItem> pending();

    /** 每分钟调用：执行到时间的计划 */
    void executeDue();
}
