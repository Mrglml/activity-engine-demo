package com.example.engine.api;

import java.math.BigDecimal;

/**
 * 新增活动的入参。解析器负责把这份「原始数据」翻译成引擎认识的活动对象，
 * 翻译失败即视为活动配置不合法，在解析阶段就拦掉。
 */
public class ActivityAddRequest {

    private int activityType;
    private int activitySubType;
    private String name;
    private BigDecimal threshold;
    private int giftNum;
    private int totalNum;

    public int getActivityType() {
        return activityType;
    }

    public void setActivityType(int activityType) {
        this.activityType = activityType;
    }

    public int getActivitySubType() {
        return activitySubType;
    }

    public void setActivitySubType(int activitySubType) {
        this.activitySubType = activitySubType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getThreshold() {
        return threshold;
    }

    public void setThreshold(BigDecimal threshold) {
        this.threshold = threshold;
    }

    public int getGiftNum() {
        return giftNum;
    }

    public void setGiftNum(int giftNum) {
        this.giftNum = giftNum;
    }

    public int getTotalNum() {
        return totalNum;
    }

    public void setTotalNum(int totalNum) {
        this.totalNum = totalNum;
    }
}
