package com.ent.happychat.pojo.claude;

import lombok.Data;

import java.util.List;

/**
 * Claude 定时任务新增东南亚新闻的请求体
 */
public class ClaudeNewsReq {

    /** 查询最近N天已入库的新闻（去重用） */
    @Data
    public static class Recent {
        private String key;
        /** 最近几天，默认3，最大7 */
        private Integer days;
    }

    /** 批量新增 */
    @Data
    public static class BatchAdd {
        private String key;
        /** 最多20条 */
        private List<Item> list;
    }

    @Data
    public static class Item {
        /** 标题，最长50字 */
        private String title;
        /** 正文（中文改写稿） */
        private String content;
        /** 来源媒体名 */
        private String source;
        /** 原文链接，唯一，用来去重 */
        private String sourceUrl;
        /** 区域：菲律宾/柬埔寨/缅甸/老挝/越南/泰国/马来西亚/印尼/阿联酋/格鲁吉亚/其他 */
        private String area;
        /** 原图URL，多张用 || 分隔，可空 */
        private String imagePath;
        /** 原文发布时间 yyyy-MM-dd HH:mm:ss，可空 */
        private String publishTime;
    }

}
