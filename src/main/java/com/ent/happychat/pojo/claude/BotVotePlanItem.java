package com.ent.happychat.pojo.claude;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;

/**
 * 缓存里的一条机器人待执行任务（投票+评论，或回复）
 */
@Data
public class BotVotePlanItem implements Serializable {
    private static final long serialVersionUID = 7071067811865475244L;

    public static final String TYPE_ACTION = "ACTION";
    public static final String TYPE_REPLY = "REPLY";

    private String id;
    private String type;
    private Long voteId;
    private Long playerId;
    /** ACTION：要投的选项（为空就只评论） */
    private ArrayList<Long> optionIds;
    /** ACTION 的评论 / REPLY 的回复内容 */
    private String content;
    /** REPLY：顶层评论id */
    private Long topId;
    /** REPLY：被回复的内嵌评论id，可空 */
    private Long replyId;
    /** 执行时间（毫秒时间戳） */
    private Long executeAt;
    /** 执行时间（北京时间，方便查看） */
    private String executeAtText;
}
