package com.example.engine.parser;

import com.example.engine.api.ActivityAddRequest;
import com.example.engine.domain.Activity;

/**
 * 活动数据解析器：把「前端提交的原始配置」翻译成引擎可直接执行的活动对象。
 *
 * <p>两个约定：
 * <ul>
 *   <li>{@link #activitySubType()} 返回 0 表示按活动类型注册，否则按子类型注册；</li>
 *   <li>解析器<b>只做数据翻译</b>，不做业务动作（不写库、不调 RPC），否则解析阶段就有了副作用。</li>
 * </ul>
 */
public interface IActivityDataParser {

    /** 归属的活动类型 */
    short activityType();

    /** 归属的子类型，0 表示不区分子类型 */
    default short activitySubType() {
        return 0;
    }

    /** 翻译并做基础校验，不合法直接抛 IllegalArgumentException */
    Activity parse(ActivityAddRequest request);
}
