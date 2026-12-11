package com.example.engine.hook.impl;

import com.example.engine.domain.Activity;
import com.example.engine.hook.AbstractActivityHook;
import com.example.engine.hook.ActivityHookContext;
import com.example.engine.support.PosterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 满额减免 + 新增节点：<b>三段全部用上</b>的完整例子。
 *
 * <p>bean 名 {@code fullAmountAddActivityHook}
 * = decapitalize("FullAmount" + "AddActivityHook")，与工厂拼出来的 key 一致。
 */
@Component
public class FullAmountAddActivityHook extends AbstractActivityHook {

    private static final Logger log = LoggerFactory.getLogger(FullAmountAddActivityHook.class);

    private final PosterService posterService;

    public FullAmountAddActivityHook(PosterService posterService) {
        this.posterService = posterService;
    }

    @Override
    public Object doBefore(ActivityHookContext context) {
        Activity activity = context.getActivity();
        if (activity.getThreshold() == null
                || activity.getThreshold().compareTo(BigDecimal.TEN) < 0) {
            throw new IllegalArgumentException("满额减免的门槛不能低于 10 元");
        }
        // 只读、只算：这里绝不允许写库，否则校验失败时副作用已经产生
        context.attach("threshold", activity.getThreshold());
        context.trace("doBefore：校验门槛不低于 10 元（只读，未产生任何写入）");
        return null;
    }

    @Override
    public Object doHook(ActivityHookContext context) {
        Activity activity = context.getActivity();
        activity.setRemark(activity.getRemark() + "｜下单立减");
        context.trace("doHook：补全活动备注为「" + activity.getRemark() + "」");
        return activity;
    }

    @Override
    public Object doAfter(ActivityHookContext context) {
        Activity activity = context.getActivity();
        try {
            posterService.createPoster(activity);
            context.trace("doAfter：海报生成成功");
        } catch (Exception e) {
            // 关键：后置段的失败只记日志，绝不往外抛
            log.warn("海报生成失败，已忽略，不影响活动新增。activityId={}", activity.getActivityId(), e);
            context.trace("doAfter：海报生成失败（" + e.getMessage() + "），已忽略，活动仍新增成功");
        }
        return null;
    }
}
