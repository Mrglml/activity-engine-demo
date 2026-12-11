package com.example.engine.api;

import com.example.engine.domain.Activity;

import java.util.List;

/**
 * 操作结果视图：活动本身 + 这次命中了哪个钩子 + 三段分别做了什么。
 *
 * <p>Demo 里直接把 {@code trace} 返回出来，方便在浏览器里看到
 * 「解析器命中谁、钩子命中了谁、是不是走了默认兜底、后置段失败有没有影响主流程」。
 */
public class ActivityView {

    private Activity activity;
    private String hookBeanName;
    private String hookImpl;
    private boolean hookFallback;
    private List<String> trace;

    public Activity getActivity() {
        return activity;
    }

    public void setActivity(Activity activity) {
        this.activity = activity;
    }

    public String getHookBeanName() {
        return hookBeanName;
    }

    public void setHookBeanName(String hookBeanName) {
        this.hookBeanName = hookBeanName;
    }

    public String getHookImpl() {
        return hookImpl;
    }

    public void setHookImpl(String hookImpl) {
        this.hookImpl = hookImpl;
    }

    public boolean isHookFallback() {
        return hookFallback;
    }

    public void setHookFallback(boolean hookFallback) {
        this.hookFallback = hookFallback;
    }

    public List<String> getTrace() {
        return trace;
    }

    public void setTrace(List<String> trace) {
        this.trace = trace;
    }
}
