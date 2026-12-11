package com.example.engine.agent;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 草稿暂存。真实场景会放 Redis，这里用内存 Map 加 10 分钟过期。
 *
 * <p>草稿要暂存而不是让前端把参数再传一遍，是为了保证<b>人确认的就是当时看到的那份内容</b>：
 * 如果确认时重新提交参数，中间被改过也发现不了。
 */
@Component
public class ActivityDraftStore {

    private static final long TTL_MILLIS = 10 * 60 * 1000L;

    private final Map<String, ActivityDraft> store = new ConcurrentHashMap<>();

    public void put(ActivityDraft draft) {
        evictExpired();
        store.put(draft.getDraftId(), draft);
    }

    /** 取草稿，不存在或过期都抛 IllegalArgumentException */
    public ActivityDraft get(String draftId) {
        ActivityDraft draft = store.get(draftId);
        if (draft == null) {
            throw new IllegalArgumentException("草稿不存在或已过期：" + draftId);
        }
        if (System.currentTimeMillis() - draft.getCreatedAt() > TTL_MILLIS) {
            store.remove(draftId);
            throw new IllegalArgumentException("草稿已过期：" + draftId);
        }
        return draft;
    }

    /** 确认后立刻移除，保证一个草稿只能落地一次 */
    public void remove(String draftId) {
        store.remove(draftId);
    }

    public int size() {
        return store.size();
    }

    private void evictExpired() {
        long now = System.currentTimeMillis();
        store.entrySet().removeIf(e -> now - e.getValue().getCreatedAt() > TTL_MILLIS);
    }
}
