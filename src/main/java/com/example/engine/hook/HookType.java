package com.example.engine.hook;

/**
 * 钩子节点（生命周期动作）。
 *
 * <p>{@code hookBeanSuffix} 就是对应类名的后缀：
 * {@code ADD_ACTIVITY_HOOK("AddActivityHook")} 对应 {@code XxxAddActivityHook}。
 * 靠这条后缀 + Spring 默认 bean 命名（类名首字母小写），
 * 「类名 = bean 名 = 路由 key」三者天然一致，不需要任何注册代码。
 */
public enum HookType {

    ADD_ACTIVITY_HOOK("AddActivityHook", "新增活动"),
    MODIFY_ACTIVITY_HOOK("ModifyActivityHook", "修改活动"),
    RELEASE_ACTIVITY_HOOK("ReleaseActivityHook", "发布活动"),
    STOP_ACTIVITY_HOOK("StopActivityHook", "停止活动");

    private final String hookBeanSuffix;
    private final String desc;

    HookType(String hookBeanSuffix, String desc) {
        this.hookBeanSuffix = hookBeanSuffix;
        this.desc = desc;
    }

    public String getHookBeanSuffix() {
        return hookBeanSuffix;
    }

    public String getDesc() {
        return desc;
    }
}
