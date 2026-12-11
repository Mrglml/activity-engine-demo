package com.example.engine.parser.impl;

import com.example.engine.api.ActivityAddRequest;
import com.example.engine.domain.Activity;
import com.example.engine.domain.ActivityType;
import org.springframework.stereotype.Component;

/**
 * 组合折扣（活动类型 6002 / 子类型 2）：声明了子类型，所以按「子类型」注册，路由 key = {@code parser:2}。
 *
 * <p>这就是「子类型优先」的用法：同一个活动类型下，某个子类型要特殊处理时，
 * 不需要改动 {@link ComboParser} 的主逻辑，加一个子类型解析器即可。
 */
@Component
public class ComboDiscountParser extends AbstractActivityParser {

    /** 子类型 2 = 组合折扣 */
    private static final short SUB_TYPE = 2;

    @Override
    public short activityType() {
        return (short) ActivityType.COMBO.getTypeCode();
    }

    @Override
    public short activitySubType() {
        return SUB_TYPE;
    }

    @Override
    public Activity parse(ActivityAddRequest request) {
        requireText(request.getName(), "活动名称");
        require(request.getGiftNum() >= 1 && request.getGiftNum() <= 9,
                "组合折扣力度需在 1~9 折之间");

        Activity activity = baseOf(request);
        activity.setRemark("组合优惠（" + request.getGiftNum() + " 折）");
        return activity;
    }
}
