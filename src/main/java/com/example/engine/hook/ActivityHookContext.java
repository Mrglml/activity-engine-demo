package com.example.engine.hook;

import com.example.engine.domain.Activity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 钩子上下文：一次活动操作的全量信息。
 *
 * <p>{@code trace} 是 Demo 特意加的，用来把「三段分别做了什么」回显给调用方；
 * 生产环境这一层用日志或链路追踪代替。
 */
public class ActivityHookContext {

    private final Activity activity;
    private final HookType hookType;
    private final Map<String, Object> attachments = new HashMap<>();
    private final List<String> trace = new ArrayList<>();

    public ActivityHookContext(Activity activity, HookType hookType) {
        this.activity = activity;
        this.hookType = hookType;
    }

    public Activity getActivity() {
        return activity;
    }

    public HookType getHookType() {
        return hookType;
    }

    /** 段间传值：doBefore 算出来的东西可以放这里，给 doHook / doAfter 用 */
    public void attach(String key, Object value) {
        attachments.put(key, value);
    }

    public Object getAttachment(String key) {
        return attachments.get(key);
    }

    public void trace(String message) {
        trace.add(message);
    }

    public List<String> getTrace() {
        return trace;
    }
}
