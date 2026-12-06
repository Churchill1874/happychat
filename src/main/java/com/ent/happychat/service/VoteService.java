package com.ent.happychat.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ent.happychat.entity.Vote;
import com.ent.happychat.pojo.req.vote.VoteAddReq;
import com.ent.happychat.pojo.req.vote.VotePageReq;
import com.ent.happychat.pojo.req.vote.VoteSubmitReq;
import com.ent.happychat.pojo.req.vote.VoteUpdateReq;
import com.ent.happychat.pojo.resp.player.PlayerTokenResp;
import com.ent.happychat.pojo.resp.vote.VoteResp;

import java.util.List;
import java.util.Map;

public interface VoteService extends IService<Vote> {

    /**
     * 分页查询，每条记录带选项
     *
     * @param req
     * @param onlyVisible 是否只查展示状态的（前台用）
     */
    IPage<VoteResp> queryPage(VotePageReq req, boolean onlyVisible);

    /**
     * 查询详情（带选项）
     *
     * @param id
     * @param playerId 当前用户id，传入时会返回该用户已选的选项
     */
    VoteResp detail(Long id, Long playerId);

    void add(VoteAddReq req);

    void update(VoteUpdateReq req);

    /**
     * 删除投票、选项、投票记录、图片文件
     */
    void delete(Long id);

    /**
     * 前台查看详情并插入浏览记录
     */
    VoteResp findByIdAndInsertRecord(String ip, Long id, Long playerId, String playerName);

    /**
     * 投票：每人只能投一次，投过再提交会报错
     */
    VoteResp submit(VoteSubmitReq req, PlayerTokenResp player);

    /**
     * 机器人投票：已经投过返回 false，不做任何修改
     */
    boolean voteOnce(Long voteId, Long playerId, String playerName, List<Long> optionIds);

    /**
     * 是否已经投过票
     */
    boolean hasVoted(Long voteId, Long playerId);

    void increaseCommentsCount(Long id);

    void increaseViewsCount(String ip, Long id, String content, Long playerId, String playerName);

    Map<Long, Vote> mapByIds(List<Long> ids);

}
