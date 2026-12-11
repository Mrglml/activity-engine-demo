package com.example.engine.hook;

import com.example.engine.domain.ActivityType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.BeanNotOfRequiredTypeException;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

/**
 * 钩子工厂：按「活动类型 + 钩子节点」拼 bean 名去容器里取，取不到就回退默认实现。
 *
 * <p>关键在 {@link #findQuietly(String)}：<b>捕获 {@link NoSuchBeanDefinitionException} 而不是往外抛</b>，
 * 这才是「扩展可选」成立的原因。调用方永远能拿到一个非空钩子，不需要到处判空。
 *
 * <p>代价也要说清：本该有逻辑却忘了写、或者类名拼错导致 bean 名对不上，
 * 都会静默走默认实现——功能缺失但不报错，是最难查的一类 bug。
 * 所以生产环境应该再加一道「启动时按白名单校验必须存在哪些钩子」。
 */
@Component
public class ActivityHookFactory {

    private static final Logger log = LoggerFactory.getLogger(ActivityHookFactory.class);

    private final ApplicationContext applicationContext;

    public ActivityHookFactory(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    public IActivityHook getHook(int activityType, HookType hookType) {
        return resolve(activityType, hookType).getHook();
    }

    public ResolveInfo resolve(int activityType, HookType hookType) {
        String uniqueName = ActivityType.of(activityType).getUniqueName();

        String beanName = HookBeanNameUtil.getHookBeanName(uniqueName, hookType);
        IActivityHook hook = findQuietly(beanName);
        if (hook != null) {
            return new ResolveInfo(beanName, hook, false);
        }

        String defaultBeanName = HookBeanNameUtil.getHookBeanName(HookBeanNameUtil.DEFAULT_PREFIX, hookType);
        hook = findQuietly(defaultBeanName);
        if (hook == null) {
            throw new IllegalStateException("钩子缺失：" + hookType.getDesc()
                    + " 既没有业务实现，也没有默认实现（应存在 " + defaultBeanName + "）");
        }
        return new ResolveInfo(defaultBeanName, hook, true);
    }

    private IActivityHook findQuietly(String beanName) {
        try {
            return applicationContext.getBean(beanName, IActivityHook.class);
        } catch (NoSuchBeanDefinitionException e) {
            log.warn("钩子 bean 不存在，回退默认实现：{}", beanName);
        } catch (BeanNotOfRequiredTypeException e) {
            log.warn("钩子 bean 类型不符，回退默认实现：{}", beanName);
        }
        return null;
    }

    /** 解析结果：命中了谁、是否走了默认兜底 */
    public static class ResolveInfo {

        private final String beanName;
        private final IActivityHook hook;
        private final boolean fallback;

        public ResolveInfo(String beanName, IActivityHook hook, boolean fallback) {
            this.beanName = beanName;
            this.hook = hook;
            this.fallback = fallback;
        }

        public String getBeanName() {
            return beanName;
        }

        public IActivityHook getHook() {
            return hook;
        }

        public boolean isFallback() {
            return fallback;
        }

        public String getImplName() {
            return hook.getClass().getSimpleName();
        }
    }
}
