package com.ent.happychat.pojo.req.vote;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

@Data
public class BotCampCommentSend implements Serializable {
    private static final long serialVersionUID = 2718281828459045235L;

    @NotNull(message = "id不能为空")
    @ApiModelProperty("投票id")
    private Long id;

    @NotNull(message = "阵营不能为空")
    @ApiModelProperty("阵营 1红营 2蓝营")
    private Integer camp;

    @ApiModelProperty("指定发评论的机器人id，不传则在该阵营里随机")
    private Long playerId;

    @NotBlank(message = "评论内容不能为空")
    @ApiModelProperty("评论内容")
    private String content;
}
