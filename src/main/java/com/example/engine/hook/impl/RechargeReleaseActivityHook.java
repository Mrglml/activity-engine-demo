package com.example.engine.hook.impl;

import com.example.engine.domain.Activity;
import com.example.engine.hook.AbstractActivityHook;
import com.example.engine.hook.ActivityHookContext;
import org.springframework.stereotype.Component;

/**
 * 充值有礼 + 发布节点：演示「校验」与「占名额」分属两段，以及名额的<b>原子扣减</b>。
 *
 * <p>对照本系统原来的写法：{@code setSurplusNum(getSurplusNum() - n)} 是先查后改，
 * 并发下乐观锁冲突会静默丢更新、导致剩余数偏大。
 * 这里改成一次性判断 + 扣减（{@link Activity#tryDeduct(int)}），扣不动就直接拒绝发布。
 */
@Component
public class RechargeReleaseActivityHook extends AbstractActivityHook {

    /** 充值金额必须是 100 的整数倍 */
    private static final int RECHARGE_UNIT = 100;

    @Override
    public Object doBefore(ActivityHookContext context) {
        Activity activity = context.getActivity();
        int amount = activity.getThreshold() == null ? 0 : activity.getThreshold().intValue();
        if (amount <= 0 || amount % RECHARGE_UNIT != 0) {
            throw new IllegalArgumentException("充值金额必须是 " + RECHARGE_UNIT + " 的整数倍");
        }
        context.trace("doBefore：校验充值金额 " + amount + " 元是 " + RECHARGE_UNIT + " 的整数倍");
        return null;
    }

    @Override
    public Object doHook(ActivityHookContext context) {
        Activity activity = context.getActivity();
        int need = activity.getGiftNum();
        // 判断与扣减在同一步完成：扣得动就是抢到了，扣不动就是名额不足
        boolean deducted = activity.tryDeduct(need);
        if (!deducted) {
            throw new IllegalStateException("名额不足，发布失败：需要 " + need
                    + " 个，剩余 " + activity.getSurplusNum() + " 个");
        }
        activity.setRemark(activity.getRemark() + "｜已预占 " + need + " 个名额");
        context.trace("doHook：原子预占 " + need + " 个名额，剩余 " + activity.getSurplusNum() + " 个");
        return activity;
    }
}
