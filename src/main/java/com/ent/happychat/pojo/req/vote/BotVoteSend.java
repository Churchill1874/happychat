package com.ent.happychat.pojo.req.vote;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

@Data
public class BotVoteSend implements Serializable {
    private static final long serialVersionUID = 3141592653589793238L;

    @NotNull(message = "id不能为空")
    @ApiModelProperty("投票id")
    private Long id;

    @ApiModelProperty("true=立即投票；false或不传=随机分散到北京时间今天08:00-24:00执行")
    private Boolean immediate;
}
