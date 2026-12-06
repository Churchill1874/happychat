package com.ent.happychat.controller.manage;

import com.baomidou.mybatisplus.extension.api.R;
import com.ent.happychat.common.exception.DataException;
import com.ent.happychat.pojo.claude.BotVotePlanItem;
import com.ent.happychat.pojo.claude.ClaudeVoteReq;
import com.ent.happychat.service.BotVotePlanService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 给 Claude 定时任务调用的接口（不走管理员登录，靠请求体里的 key 校验）
 */
@Slf4j
@RestController
@RequestMapping("/manage/claudeApi")
@Api(tags = "Claude定时任务接口")
public class ClaudeApiController {

    @Value("${claude.api-key:}")
    private String apiKey;

    @Autowired
    private BotVotePlanService botVotePlanService;

    private void checkKey(String key) {
        if (StringUtils.isBlank(apiKey) || !apiKey.equals(key)) {
            throw new DataException("key错误");
        }
    }

    @PostMapping("/vote/candidates")
    @ApiOperation(value = "前3个进行中的投票")
    public R<List<Map<String, Object>>> candidates(@RequestBody ClaudeVoteReq.Key req) {
        checkKey(req.getKey());
        return R.ok(botVotePlanService.candidates());
    }

    @PostMapping("/vote/context")
    @ApiOperation(value = "投票详情+最近评论+随机机器人")
    public R<Map<String, Object>> context(@RequestBody ClaudeVoteReq.Context req) {
        checkKey(req.getKey());
        return R.ok(botVotePlanService.context(req));
    }

    @PostMapping("/vote/plan")
    @ApiOperation(value = "提交评论计划，随机北京时间08-24点执行")
    public R<List<BotVotePlanItem>> plan(@RequestBody ClaudeVoteReq.Plan req) {
        checkKey(req.getKey());
        return R.ok(botVotePlanService.plan(req));
    }

    @PostMapping("/vote/pending")
    @ApiOperation(value = "缓存里还没执行的计划")
    public R<List<BotVotePlanItem>> pending(@RequestBody ClaudeVoteReq.Key req) {
        checkKey(req.getKey());
        return R.ok(botVotePlanService.pending());
    }

}
