package com.ent.happychat.pojo.claude;

import lombok.Data;

import java.util.List;

/**
 * Claude 定时任务调用投票机器人接口的请求体
 */
public class ClaudeVoteReq {

    /** 只传 key */
    @Data
    public static class Key {
        private String key;
    }

    /** 查询某个投票的上下文 */
    @Data
    public static class Context {
        private String key;
        private Long voteId;
        /** 抽取的机器人数量，不传就随机 1-5 */
        private Integer botCount;
    }

    /** 提交评论计划（不会立即执行，后端随机分配北京时间 08:00-24:00 的执行时间） */
    @Data
    public static class Plan {
        private String key;
        private Long voteId;
        /** 测试模式：1-3 分钟内执行，方便看效果 */
        private Boolean testMode;
        private List<Action> actions;
        private List<Reply> replies;
    }

    /** 某个机器人：投票（没投过才会投）+ 评论 */
    @Data
    public static class Action {
        private Long playerId;
        /** 要投的选项，已投过的机器人不用传 */
        private List<Long> optionIds;
        /** 评论内容，可空 */
        private String comment;
    }

    /** 机器人回复某条已有评论 */
    @Data
    public static class Reply {
        private Long playerId;
        /** 顶层评论id */
        private Long topId;
        /** 回复的是顶层评论下的某条回复时传这个；直接回复顶层评论就不传 */
        private Long replyId;
        private String content;
    }

}
