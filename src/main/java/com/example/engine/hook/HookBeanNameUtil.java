package com.example.engine.hook;

import java.beans.Introspector;

/**
 * 钩子 bean 名拼装工具。
 *
 * <p>规则：{@code decapitalize(活动类型 uniqueName + 钩子节点后缀)}。
 * 例：{@code getHookBeanName("FullAmount", RELEASE_ACTIVITY_HOOK)} →
 * {@code fullAmountReleaseActivityHook}，
 * 与类 {@code FullAmountReleaseActivityHook} 的默认 bean 名完全一致。
 *
 * <p><b>这就是全部的「注册逻辑」</b>——没有注册表、没有扫描注解、没有配置文件。
 */
public final class HookBeanNameUtil {

    private HookBeanNameUtil() {
    }

    public static String getHookBeanName(String uniqueName, HookType hookType) {
        return Introspector.decapitalize(uniqueName + hookType.getHookBeanSuffix());
    }

    /** 默认兜底钩子的前缀 */
    public static final String DEFAULT_PREFIX = "default";
}
