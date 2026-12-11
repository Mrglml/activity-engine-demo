package com.example.engine.parser.impl;

import com.example.engine.api.ActivityAddRequest;
import com.example.engine.domain.Activity;
import com.example.engine.parser.IActivityDataParser;

/**
 * 解析器基类：只负责把公共字段装进活动对象，具体校验和差异化处理留给子类。
 */
public abstract class AbstractActivityParser implements IActivityDataParser {

    protected Activity baseOf(ActivityAddRequest request) {
        Activity activity = new Activity();
        activity.setActivityType(request.getActivityType());
        activity.setActivitySubType(request.getActivitySubType());
        activity.setName(request.getName());
        activity.setThreshold(request.getThreshold());
        activity.setGiftNum(request.getGiftNum());
        activity.setTotalNum(request.getTotalNum());
        activity.setSurplusNum(request.getTotalNum());
        activity.setStatus(Activity.STATUS_DRAFT);
        return activity;
    }

    protected void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }

    protected void requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " 不能为空");
        }
    }
}
