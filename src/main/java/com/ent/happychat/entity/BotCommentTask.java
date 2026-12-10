package com.ent.happychat.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ent.happychat.common.constant.enums.CampEnum;
import com.ent.happychat.entity.base.BaseInfo;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@ApiModel("阵营评论延时发送任务")
@TableName("bot_comment_task")
public class BotCommentTask extends BaseInfo implements Serializable {
    private static final long serialVersionUID = 1618033988749894848L;

    public static final int STATUS_PENDING = 0;
    public static final int STATUS_SENT = 1;
    public static final int STATUS_FAILED = 2;
    public static final int STATUS_CANCELED = 3;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty("投票id")
    private Long voteId;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty("发评论的机器人id")
    private Long playerId;

    @ApiModelProperty("机器人昵称")
    private String playerName;

    @ApiModelProperty("阵营")
    private CampEnum campType;

    @ApiModelProperty("评论内容")
    private String content;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @ApiModelProperty("计划发送时间")
    private LocalDateTime executeTime;

    @ApiModelProperty("0待发送 1已发送 2发送失败 3已取消")
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @ApiModelProperty("实际发送时间")
    private LocalDateTime sendTime;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty("发送成功后的评论id")
    private Long commentId;

    @ApiModelProperty("失败原因")
    private String failReason;
}
