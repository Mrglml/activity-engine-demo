package com.example.engine.parser.impl;

import com.example.engine.api.ActivityAddRequest;
import com.example.engine.domain.Activity;
import com.example.engine.domain.ActivityType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 满额减免（5001）：消费满 threshold 元，减 giftNum 元。
 *
 * <p>按「活动类型」注册（不区分子类型），路由 key = {@code parser:5001}。
 */
@Component
public class FullAmountParser extends AbstractActivityParser {

    @Override
    public short activityType() {
        return (short) ActivityType.FULL_AMOUNT.getTypeCode();
    }

    @Override
    public Activity parse(ActivityAddRequest request) {
        requireText(request.getName(), "活动名称");
        require(request.getThreshold() != null && request.getThreshold().compareTo(BigDecimal.ZERO) > 0,
                "满额门槛必须大于 0");
        require(request.getGiftNum() > 0, "减免金额必须大于 0");
        require(request.getGiftNum() < request.getThreshold().intValue(),
                "减免金额必须小于门槛金额，否则会亏");

        Activity activity = baseOf(request);
        activity.setRemark("满 " + request.getThreshold().stripTrailingZeros().toPlainString()
                + " 元减 " + request.getGiftNum() + " 元");
        return activity;
    }
}
