package com.ent.happychat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ent.happychat.entity.VoteParticipant;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

public interface VoteParticipantMapper extends BaseMapper<VoteParticipant> {

    /**
     * 删除已经没有任何投票记录的参与记录（后台删除选项后调用）
     */
    @Delete("DELETE FROM vote_participant WHERE vote_id = #{voteId} " +
        "AND player_id NOT IN (SELECT r.player_id FROM vote_record r WHERE r.vote_id = #{voteId})")
    void deleteWithoutRecord(@Param("voteId") Long voteId);

}
