package com.ent.happychat.controller.manage;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.api.R;
import com.ent.happychat.common.annotation.HomeDataClean;
import com.ent.happychat.entity.SoutheastAsia;
import com.ent.happychat.pojo.claude.ClaudeNewsReq;
import com.ent.happychat.service.SoutheastAsiaService;
import org.springframework.dao.DuplicateKeyException;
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

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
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

    @Autowired
    private SoutheastAsiaService southeastAsiaService;

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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


    // ==================== 东南亚新闻 ====================

    @PostMapping("/southeastAsia/recent")
    @ApiOperation(value = "最近N天已入库的东南亚新闻（标题+原文链接），去重用")
    public R<List<Map<String, Object>>> southeastAsiaRecent(@RequestBody ClaudeNewsReq.Recent req) {
        checkKey(req.getKey());
        int days = req.getDays() == null ? 3 : Math.max(1, Math.min(req.getDays(), 7));

        LambdaQueryWrapper<SoutheastAsia> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(SoutheastAsia::getId, SoutheastAsia::getTitle, SoutheastAsia::getSourceUrl,
                        SoutheastAsia::getArea, SoutheastAsia::getCreateTime)
                .ge(SoutheastAsia::getCreateTime, LocalDateTime.now().minusDays(days))
                .orderByDesc(SoutheastAsia::getCreateTime);

        List<Map<String, Object>> result = new ArrayList<>();
        for (SoutheastAsia item : southeastAsiaService.list(wrapper)) {
            Map<String, Object> map = new HashMap<>();
            map.put("title", item.getTitle());
            map.put("sourceUrl", item.getSourceUrl());
            map.put("area", item.getArea());
            map.put("createTime", item.getCreateTime() == null ? null : item.getCreateTime().format(DTF));
            result.add(map);
        }
        return R.ok(result);
    }

    @PostMapping("/southeastAsia/batchAdd")
    @HomeDataClean
    @ApiOperation(value = "批量新增东南亚新闻（按原文链接去重，直接上线）")
    public R<Map<String, Object>> southeastAsiaBatchAdd(@RequestBody ClaudeNewsReq.BatchAdd req) {
        checkKey(req.getKey());
        if (req.getList() == null || req.getList().isEmpty()) {
            throw new DataException("list不能为空");
        }
        if (req.getList().size() > 20) {
            throw new DataException("一次最多20条");
        }

        int success = 0;
        List<String> duplicate = new ArrayList<>();
        List<String> failed = new ArrayList<>();

        for (ClaudeNewsReq.Item item : req.getList()) {
            String url = StringUtils.trimToNull(item.getSourceUrl());
            String title = StringUtils.trimToNull(item.getTitle());
            if (url == null || url.length() > 512) {
                failed.add(title + "：原文链接为空或超过512字符");
                continue;
            }
            if (title == null || title.length() > 50) {
                failed.add(url + "：标题为空或超过50字");
                continue;
            }

            int exists = southeastAsiaService.count(new LambdaQueryWrapper<SoutheastAsia>()
                    .eq(SoutheastAsia::getSourceUrl, url));
            if (exists > 0) {
                duplicate.add(url);
                continue;
            }

            SoutheastAsia news = new SoutheastAsia();
            news.setTitle(title);
            news.setContent(StringUtils.trim(item.getContent()));
            news.setSource(StringUtils.trim(item.getSource()));
            news.setSourceUrl(url);
            news.setArea(StringUtils.trim(item.getArea()));
            news.setImagePath(StringUtils.trimToNull(item.getImagePath()));
            news.setViewCount(0);
            news.setCommentsCount(0);
            news.setIsTop(false);
            news.setIsHot(false);
            news.setStatus(true);
            news.setCreateName("系统");
            if (StringUtils.isNotBlank(item.getPublishTime())) {
                try {
                    news.setPublishTime(LocalDateTime.parse(item.getPublishTime().trim(), DTF));
                } catch (Exception ignored) {
                    // 时间格式不对就不存，不影响入库
                }
            }

            try {
                southeastAsiaService.add(news);
                success++;
            } catch (DuplicateKeyException e) {
                duplicate.add(url);
            } catch (DataException e) {
                failed.add(url + "：" + e.getMessage());
            } catch (Exception e) {
                log.error("Claude新增东南亚新闻失败:{}", url, e);
                failed.add(url + "：" + e.getMessage());
            }
        }

        log.info("Claude新增东南亚新闻 成功:{} 重复:{} 失败:{}", success, duplicate.size(), failed.size());
        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        result.put("duplicate", duplicate);
        result.put("failed", failed);
        return R.ok(result);
    }

}
