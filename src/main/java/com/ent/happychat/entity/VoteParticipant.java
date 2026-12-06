package com.ent.happychat.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ent.happychat.entity.base.BaseInfo;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 投票参与记录：(vote_id, player_id) 唯一，保证每人每个投票只能投一次
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("投票参与记录")
@TableName("vote_participant")
public class VoteParticipant extends BaseInfo implements Serializable {
    private static final long serialVersionUID = 3141592653589793238L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty("投票id")
    private Long voteId;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty("投票用户id")
    private Long playerId;

}
