package com.example.engine.service;

import com.example.engine.api.ActivityAddRequest;
import com.example.engine.api.ActivityView;
import com.example.engine.domain.Activity;
import com.example.engine.hook.ActivityHookContext;
import com.example.engine.hook.ActivityHookFactory;
import com.example.engine.hook.HookType;
import com.example.engine.hook.IActivityHook;
import com.example.engine.parser.ActivityParserFactory;
import com.example.engine.parser.IActivityDataParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 活动主链路（Demo 用内存存储）。
 *
 * <p>一条主链路做三件事：<b>解析器翻译数据 → 钩子补差异 → 主链路推进状态</b>。
 * 主链路不认识任何具体活动类型，也不认识任何具体钩子。
 */
@Service
public class ActivityService {

    private static final Logger log = LoggerFactory.getLogger(ActivityService.class);
    private static final String RESOLVE_INFO = "resolveInfo";

    private final ActivityParserFactory parserFactory;
    private final ActivityHookFactory hookFactory;

    private final Map<Long, Activity> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1000L);

    public ActivityService(ActivityParserFactory parserFactory, ActivityHookFactory hookFactory) {
        this.parserFactory = parserFactory;
        this.hookFactory = hookFactory;
    }

    /** 新增活动：解析 + 新增钩子 */
    public ActivityView create(ActivityAddRequest request) {
        IActivityDataParser parser = parserFactory.getParser(
                (short) request.getActivityType(), (short) request.getActivitySubType());

        Activity activity = parser.parse(request);
        activity.setActivityId(idGenerator.incrementAndGet());

        ActivityHookContext context = new ActivityHookContext(activity, HookType.ADD_ACTIVITY_HOOK);
        context.trace("解析器命中：" + parser.getClass().getSimpleName());
        invokeHook(context);

        store.put(activity.getActivityId(), activity);
        log.info("活动新增成功 {}", activity);
        return toView(activity, context);
    }

    /** 发布活动：发布钩子 + 状态推进 */
    public ActivityView release(Long activityId) {
        Activity activity = require(activityId);
        if (!Activity.STATUS_DRAFT.equals(activity.getStatus())) {
            throw new IllegalStateException("只有草稿状态的活动可以发布，当前状态：" + activity.getStatus());
        }

        ActivityHookContext context = new ActivityHookContext(activity, HookType.RELEASE_ACTIVITY_HOOK);
        invokeHook(context);

        activity.setStatus(Activity.STATUS_RELEASED);
        context.trace("主链路：状态 DRAFT -> RELEASED");
        log.info("活动发布成功 {}", activity);
        return toView(activity, context);
    }

    /** 停止活动：Demo 里没有任何活动类型实现停止钩子，全部回退默认 */
    public ActivityView stop(Long activityId) {
        Activity activity = require(activityId);
        if (Activity.STATUS_STOPPED.equals(activity.getStatus())) {
            throw new IllegalStateException("活动已经是停止状态");
        }

        ActivityHookContext context = new ActivityHookContext(activity, HookType.STOP_ACTIVITY_HOOK);
        invokeHook(context);

        activity.setStatus(Activity.STATUS_STOPPED);
        context.trace("主链路：状态 " + Activity.STATUS_RELEASED + " -> STOPPED");
        log.info("活动停止成功 {}", activity);
        return toView(activity, context);
    }

    public ActivityView detail(Long activityId) {
        return toView(require(activityId), null);
    }

    public Collection<Activity> list() {
        return store.values();
    }

    /**
     * 执行钩子三段。三段的顺序不能改：doAfter 依赖 doHook 的产出。
     */
    private void invokeHook(ActivityHookContext context) {
        ActivityHookFactory.ResolveInfo info = hookFactory.resolve(
                context.getActivity().getActivityType(), context.getHookType());
        context.attach(RESOLVE_INFO, info);
        context.trace("钩子解析：" + info.getBeanName() + " -> " + info.getImplName()
                + (info.isFallback() ? "（默认兜底，无业务逻辑）" : "（业务实现）"));

        IActivityHook hook = info.getHook();
        hook.doBefore(context);
        hook.doHook(context);
        hook.doAfter(context);
    }

    private Activity require(Long activityId) {
        Activity activity = store.get(activityId);
        if (activity == null) {
            throw new IllegalArgumentException("活动不存在：" + activityId);
        }
        return activity;
    }

    private ActivityView toView(Activity activity, ActivityHookContext context) {
        ActivityView view = new ActivityView();
        view.setActivity(activity);
        if (context != null) {
            ActivityHookFactory.ResolveInfo info =
                    (ActivityHookFactory.ResolveInfo) context.getAttachment(RESOLVE_INFO);
            if (info != null) {
                view.setHookBeanName(info.getBeanName());
                view.setHookImpl(info.getImplName());
                view.setHookFallback(info.isFallback());
            }
            view.setTrace(new ArrayList<>(context.getTrace()));
        } else {
            view.setTrace(new ArrayList<String>());
        }
        return view;
    }
}
