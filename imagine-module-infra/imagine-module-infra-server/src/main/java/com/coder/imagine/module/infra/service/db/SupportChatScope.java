package com.coder.imagine.module.infra.service.db;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 从管理员填写的范围文本生成预置工具权限和授权业务项。 */
record SupportChatScope(int personalScope, List<String> businessScopes) {

    static SupportChatScope resolve(String text) {
        if (text == null || text.isBlank()) {
            return new SupportChatScope(0, List.of());
        }
        int scope = 0;
        Set<String> business = new LinkedHashSet<>();
        for (String part : text.split("[,，、;；\r\n]+")) {
            String label = part.strip();
            switch (label) {
                case "" -> { }
                case "关闭", "0" -> {
                    // 关闭优先，避免“关闭、订单”一类输入意外开放业务数据。
                    return new SupportChatScope(0, List.of());
                }
                case "本人资料", "个人资料", "资料", "1" -> scope |= 1;
                case "本人站内信", "站内信", "2" -> scope |= 2;
                case "本人资料和站内信", "本人资料和本人站内信", "个人资料和站内信", "资料和站内信", "两者", "3" -> scope |= 3;
                default -> business.add(label);
            }
        }
        return new SupportChatScope(scope, List.copyOf(business));
    }

    boolean enabled() {
        return personalScope != 0 || !businessScopes.isEmpty();
    }
}
