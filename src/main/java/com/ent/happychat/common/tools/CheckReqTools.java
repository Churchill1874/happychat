package com.ent.happychat.common.tools;

import com.ent.happychat.common.exception.DataException;

//校验工具类
public class CheckReqTools {

    public static void account(String account) {
        if (!account.matches("^[a-zA-Z0-9]+$")){
            throw new DataException("账号只能输入英文和数字");
        }
    }

    public static void name(String name) {
        if (!name.matches("^(?!.*[._-]{2})(?!.*([._-]).*\\1)[\\u4e00-\\u9fa5a-zA-Z0-9]+[._-]?[\\u4e00-\\u9fa5a-zA-Z0-9]*$")) {
            throw new DataException("昵称仅支持一位.或_或-的特殊符号");
        }
    }

    public static void password(String password) {
        if (!password.matches("^[a-zA-Z0-9]+$")){
            throw new DataException("密码只能输入英文和数字");
        }
    }

    /**
     * 头像编号校验：前端 public/assets/avatars/{编号}.jpg
     * 1-50 为男生头像，51 及以后为女生头像
     */
    public static void avatar(String avatarPath) {
        if (avatarPath == null || !avatarPath.matches("^[1-9][0-9]{0,2}$")) {
            throw new DataException("头像不正确");
        }
    }

    /** 是否女生头像（编号 >= 51） */
    public static boolean isFemaleAvatar(String avatarPath) {
        return avatarPath != null && avatarPath.matches("^[0-9]+$") && Integer.parseInt(avatarPath) >= 51;
    }

}
