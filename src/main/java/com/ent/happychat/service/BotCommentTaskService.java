package com.ent.happychat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ent.happychat.entity.BotCommentTask;
import com.ent.happychat.pojo.req.vote.BotCampCommentSend;

import java.util.List;

/**
 * 阵营评论延时发送：后台提交先入表，随机延时 10-1800 分钟后由每分钟定时任务发送
 */
public interface BotCommentTaskService extends IService<BotCommentTask> {

    /** 校验阵营和账号后入表，返回入表的任务（含发送人和计划时间） */
    BotCommentTask addTask(BotCampCommentSend req);

    /** 某个投票下的任务，按计划时间倒序，最多 100 条 */
    List<BotCommentTask> listByVote(Long voteId);

    /** 取消一条待发送任务 */
    void cancel(Long id);

    /** 每分钟调用：发送到时间的任务 */
    void executeDue();
}
