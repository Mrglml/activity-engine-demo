package com.example.engine.parser.impl;

import com.example.engine.api.ActivityAddRequest;
import com.example.engine.domain.Activity;
import com.example.engine.domain.ActivityType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 满次赠送（5002）：消费满 threshold 次，送 giftNum 份礼品。
 *
 * <p>按「活动类型」注册，路由 key = {@code parser:5002}。
 */
@Component
public class FullTimesParser extends AbstractActivityParser {

    @Override
    public short activityType() {
        return (short) ActivityType.FULL_TIMES.getTypeCode();
    }

    @Override
    public Activity parse(ActivityAddRequest request) {
        requireText(request.getName(), "活动名称");
        require(request.getThreshold() != null && request.getThreshold().compareTo(BigDecimal.ZERO) > 0,
                "满次次数必须大于 0");
        require(request.getThreshold().stripTrailingZeros().scale() <= 0,
                "满次次数必须是整数");
        require(request.getGiftNum() > 0, "赠送数量必须大于 0");

        Activity activity = baseOf(request);
        activity.setRemark("满 " + request.getThreshold().intValue() + " 次送 " + request.getGiftNum() + " 份");
        return activity;
    }
}
