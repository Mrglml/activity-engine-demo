package com.example.engine.hook;

import com.example.engine.hook.impl.DefaultReleaseActivityHook;
import com.example.engine.hook.impl.DefaultStopActivityHook;
import com.example.engine.hook.impl.FullAmountAddActivityHook;
import com.example.engine.hook.impl.RechargeReleaseActivityHook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 钩子解析：业务钩子命中 / 默认兜底，两条路径都要测。
 *
 * <p>「回退默认」这条最容易被漏测，因为它<b>不报错</b>——
 * 忘了写钩子、类名拼错，都是静默降级。
 */
@SpringBootTest
class ActivityHookFactoryTest {

    @Autowired
    private ActivityHookFactory hookFactory;

    @Test
    @DisplayName("配了业务钩子就走业务实现：满额减免 + 新增")
    void shouldHitBusinessHook() {
        ActivityHookFactory.ResolveInfo info = hookFactory.resolve(5001, HookType.ADD_ACTIVITY_HOOK);

        assertFalse(info.isFallback());
        assertTrue(info.getHook() instanceof FullAmountAddActivityHook);
        assertTrue("fullAmountAddActivityHook".equals(info.getBeanName()));
    }

    @Test
    @DisplayName("充值有礼 + 发布，命中预占名额的业务钩子")
    void shouldHitRechargeReleaseHook() {
        ActivityHookFactory.ResolveInfo info =
                hookFactory.resolve(6001, HookType.RELEASE_ACTIVITY_HOOK);

        assertFalse(info.isFallback());
        assertTrue(info.getHook() instanceof RechargeReleaseActivityHook);
    }

    @Test
    @DisplayName("没配业务钩子就回退默认：满次赠送 + 发布")
    void shouldFallbackToDefaultReleaseHook() {
        ActivityHookFactory.ResolveInfo info =
                hookFactory.resolve(5002, HookType.RELEASE_ACTIVITY_HOOK);

        assertTrue(info.isFallback());
        assertTrue(info.getHook() instanceof DefaultReleaseActivityHook);
        assertTrue("defaultReleaseActivityHook".equals(info.getBeanName()));
    }

    @Test
    @DisplayName("所有活动类型的停止节点都回退到同一个默认实现")
    void shouldFallbackForStop() {
        for (int type : new int[]{5001, 5002, 6001, 6002}) {
            ActivityHookFactory.ResolveInfo info = hookFactory.resolve(type, HookType.STOP_ACTIVITY_HOOK);
            assertTrue(info.isFallback(), "activityType=" + type + " 不应有业务钩子");
            assertTrue(info.getHook() instanceof DefaultStopActivityHook);
        }
    }
}
