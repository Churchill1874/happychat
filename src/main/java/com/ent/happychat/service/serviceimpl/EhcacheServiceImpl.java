package com.ent.happychat.service.serviceimpl;

import com.ent.happychat.common.constant.CacheKeyConstant;
import com.ent.happychat.common.exception.DataException;
import com.ent.happychat.common.exception.IpException;
import com.ent.happychat.common.tools.GenerateTools;
import com.ent.happychat.common.tools.HttpTools;
import com.ent.happychat.entity.Blacklist;
import com.ent.happychat.pojo.resp.admin.AdminTokenResp;
import com.ent.happychat.pojo.resp.news.HomeResp;
import com.ent.happychat.pojo.resp.player.PlayerInfoResp;
import com.ent.happychat.pojo.resp.player.PlayerTokenResp;
import com.ent.happychat.service.BlacklistService;
import com.ent.happychat.service.EhcacheService;
import lombok.extern.slf4j.Slf4j;
import org.ehcache.Cache;
import org.ehcache.CacheManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 该类对ehcache.xml配置文件里面已经配置的缓存容器进行实现获取，方便使用
 */
@Slf4j
@Service
public class EhcacheServiceImpl implements EhcacheService {

    @Autowired
    private BlacklistService blacklistService;
    @Autowired
    private CacheManager cacheManager;

    @Override
    public void checkIp3SecondsClick(Integer limitCount, String remarks) {
        String ip = HttpTools.getIp();
        Cache<String, Integer> cache = lock3SecondCache();
        Integer reqCount =  cache.get(ip);

        if (reqCount != null) {
            if (reqCount >= limitCount) {
                //如果ip存在黑名单就更新时间
                Blacklist blacklist = blacklistService.findByIp(ip);
                if (blacklist != null) {
                    blacklist.setUpdateTime(LocalDateTime.now());
                    blacklist.setUpdateName("系统");
                    blacklistService.updateById(blacklist);
                } else { //否则就新增
                    blacklist = new Blacklist();
                    blacklist.setIp(ip);
                    blacklist.setRemarks(remarks);
                    blacklist.setCreateName("系统");
                    blacklistService.insert(blacklist);
                }
                throw new IpException(ip);
            } else {
                cache.put(ip, reqCount + 1);
            }
        } else {
            cache.put(ip, 1);
        }
    }

    @Override
    public Cache<String, Integer> lock3SecondCache() {
        return cacheManager.getCache(CacheKeyConstant.LOCK_3_SECOND, String.class, Integer.class);
    }

    @Override
    public void verification3SecondsRequest(String key) {
        Integer value = lock3SecondCache().get(key);
        if (value != null){
            throw new DataException("操作过快,请稍后继续");
        }
        lock3SecondCache().put(key, 1);
    }

    @Override
    public Cache<String, String> verificationCache() {
        return cacheManager.getCache(CacheKeyConstant.VERIFICATION_CODE, String.class, String.class);
    }

    @Override
    public Cache<String, AdminTokenResp> adminTokenCache() {
        return cacheManager.getCache(CacheKeyConstant.ADMIN_TOKEN, String.class, AdminTokenResp.class);
    }

    @Override
    public Cache<String, PlayerTokenResp> playerTokenCache() {
        return cacheManager.getCache(CacheKeyConstant.PLAYER_TOKEN, String.class, PlayerTokenResp.class);
    }

    @Override
    public Cache<String, PlayerInfoResp> playerInfoCache() {
        return cacheManager.getCache(CacheKeyConstant.PLAYER_INFO, String.class, PlayerInfoResp.class);
    }

    @Override
    public Cache<String, PlayerTokenResp> onlineCountCache() {
        return cacheManager.getCache(CacheKeyConstant.ONLINE_COUNT, String.class, PlayerTokenResp.class);
    }

    @Override
    public Cache<String, Integer> playerOnlineCount() {
        return cacheManager.getCache(CacheKeyConstant.PLAYER_ONLINE_COUNT, String.class, Integer.class);
    }

    @Override
    public Cache<String, HomeResp> homeCache() {
        return cacheManager.getCache(CacheKeyConstant.HOME_DATA, String.class, HomeResp.class);
    }

    @Override
    public Cache<String, com.ent.happychat.pojo.claude.BotVotePlanItem> botVotePlanCache() {
        return cacheManager.getCache(CacheKeyConstant.BOT_VOTE_PLAN, String.class, com.ent.happychat.pojo.claude.BotVotePlanItem.class);
    }

/*    @Override
    public Cache<String, HomeNewsResp> homeNewsCache() {
        return cacheManager.getCache(CacheKeyConstant.HOME_NEWS, String.class, HomeNewsResp.class);
    }*/

    @Override
    public String getVC(String key, Integer limitCount, String remarks) {
        //添加频繁点击校验 3秒内点击超过30次 检查警告日志 如果该ip已经存在警告则拉黑 不存在则新加警告日志
        this.checkIp3SecondsClick(limitCount, remarks);

        //获取验证码
        String codeImageStream = null;
        String code = null;
        try {
            code = GenerateTools.getCaptchaText(5);
            codeImageStream = GenerateTools.getCaptchaImage(code);
        } catch (IOException e) {
            log.error("生成验证码异常:{}", e.getMessage());
            throw new DataException(e.getMessage());
        }

        verificationCache().put(key, code);
        return codeImageStream;
    }

    @Override
    public Set<String> getBlacklistIpSetCache() {
        Cache<String, Set<String>> cache = cacheManager.getCache(CacheKeyConstant.BLACKLIST, String.class, (Class<Set<String>>)(Class<?>)Set.class);
        return cache.get(CacheKeyConstant.BLACKLIST_SET_KEY);
    }

    @Override
    public void setBlacklistIpSetCache(Set<String> blacklistIpSet) {
        cacheManager.getCache(CacheKeyConstant.BLACKLIST, String.class, (Class<Set<String>>)(Class<?>)Set.class)
                .put(CacheKeyConstant.BLACKLIST_SET_KEY, blacklistIpSet);
    }

    @Override
    public List<String> scrollingTextCache() {
        Cache<String, List<String>> cache = cacheManager.getCache(CacheKeyConstant.SCROLLING_TEXT, String.class, (Class<List<String>>)(Class<?>)List.class);
        return cache.get(CacheKeyConstant.SCROLLING_TEXT_LIST);
    }

    @Override
    public void setScrollingTextCache(List<String> list) {
        Cache<String, List<String>> cache = cacheManager.getCache(CacheKeyConstant.SCROLLING_TEXT, String.class, (Class<List<String>>)(Class<?>)List.class);
        cache.put(CacheKeyConstant.SCROLLING_TEXT_LIST, list);
    }

}
