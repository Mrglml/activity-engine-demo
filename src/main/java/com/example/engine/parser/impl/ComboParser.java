package com.example.engine.parser.impl;

import com.example.engine.api.ActivityAddRequest;
import com.example.engine.domain.Activity;
import com.example.engine.domain.ActivityType;
import org.springframework.stereotype.Component;

/**
 * 组合优惠（6002）的默认实现：不区分子类型，按「活动类型」注册，路由 key = {@code parser:6002}。
 *
 * <p>它是兜底角色：子类型 1（基础组合）走这里；子类型 2（组合折扣）由
 * {@link ComboDiscountParser} 接管，因为子类型 key 优先命中。
 */
@Component
public class ComboParser extends AbstractActivityParser {

    @Override
    public short activityType() {
        return (short) ActivityType.COMBO.getTypeCode();
    }

    @Override
    public Activity parse(ActivityAddRequest request) {
        requireText(request.getName(), "活动名称");
        require(request.getTotalNum() > 0, "组合活动总名额必须大于 0");

        Activity activity = baseOf(request);
        activity.setRemark("组合优惠（基础组合）");
        return activity;
    }
}
