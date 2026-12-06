package com.ent.happychat.pojo.req.player;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

import com.ent.happychat.common.constant.enums.CampEnum;
import com.ent.happychat.common.constant.enums.GenderEnum;
import com.ent.happychat.common.constant.enums.LevelEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class PlayerInfoUpdateReq implements Serializable {
    private static final long serialVersionUID = -6961664538129832125L;

    @NotNull(message = "id不能为空")
    @ApiModelProperty(value = "id", required = true)
    private Long id;

    @NotBlank(message = "昵称不能为空")
    @Length(min = 1, max = 15, message = "昵称长度请设置1-15位之间")
    @ApiModelProperty(value = "昵称", required = true)
    private String name;

    @ApiModelProperty(value = "手机号", required = false)
    private String phone;

    @ApiModelProperty(value = "邮箱", required = false)
    private String email;

    @ApiModelProperty(value = "性别 1男 0女", required = false)
    private GenderEnum gender;

    @ApiModelProperty(value = "城市", required = false)
    private String city;

    @ApiModelProperty(value = "生日", required = false)
    private LocalDate birth;

    @ApiModelProperty(value = "等级", required = false)
    private LevelEnum level;

    @ApiModelProperty(value = "自我介绍", required = false)
    private String selfIntroduction;

    @ApiModelProperty(value = "头像路径", required = false)
    private String avatarPath;

    @ApiModelProperty(value = "余额", required = false)
    private BigDecimal balance;

    @ApiModelProperty("阵营")
    private CampEnum campType;

    @ApiModelProperty("躁动值1-100（机器人）")
    @Min(value = 1, message = "躁动值最小为1")
    @Max(value = 100, message = "躁动值最大为100")
    private Integer temper;

    @ApiModelProperty("小飞机")
    private String tg;


}
