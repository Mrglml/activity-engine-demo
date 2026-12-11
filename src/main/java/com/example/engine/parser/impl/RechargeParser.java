package com.example.engine.parser.impl;

import com.example.engine.api.ActivityAddRequest;
import com.example.engine.domain.Activity;
import com.example.engine.domain.ActivityType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 充值有礼（6001）：充 threshold 元，送 giftNum 元权益。
 *
 * <p>按「活动类型」注册，路由 key = {@code parser:6001}。
 * 它的发布节点有业务钩子 {@code RechargeReleaseActivityHook}，用于校验金额并预占名额。
 */
@Component
public class RechargeParser extends AbstractActivityParser {

    @Override
    public short activityType() {
        return (short) ActivityType.RECHARGE.getTypeCode();
    }

    @Override
    public Activity parse(ActivityAddRequest request) {
        requireText(request.getName(), "活动名称");
        require(request.getThreshold() != null
                        && request.getThreshold().compareTo(BigDecimal.ZERO) > 0,
                "充值金额必须大于 0");
        require(request.getGiftNum() > 0, "赠送金额必须大于 0");
        require(request.getTotalNum() > 0, "活动总名额必须大于 0");

        Activity activity = baseOf(request);
        activity.setRemark("充 " + request.getThreshold().stripTrailingZeros().toPlainString()
                + " 元送 " + request.getGiftNum() + " 元");
        return activity;
    }
}
