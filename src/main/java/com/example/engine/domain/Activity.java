package com.example.engine.domain;

import java.math.BigDecimal;

/**
 * 活动实体（Demo 用内存对象，真实系统对应 activity_client 主表）。
 */
public class Activity {

    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_RELEASED = "RELEASED";
    public static final String STATUS_STOPPED = "STOPPED";

    private Long activityId;
    private int activityType;
    private int activitySubType;
    private String name;
    /** 门槛：满额活动是金额，满次活动是次数 */
    private BigDecimal threshold;
    /** 赠送数量 / 折扣力度 */
    private int giftNum;
    /** 总名额 */
    private int totalNum;
    /** 剩余名额 */
    private int surplusNum;
    private String status;
    private String remark;

    /**
     * 原子扣减名额。
     *
     * <p>对应生产环境那条 SQL：
     * {@code update activity_client set surplus_num = surplus_num - #{n}
     * where id = #{id} and surplus_num >= #{n}}，
     * 影响行数为 0 即说明抢完了。<b>「判断够不够」和「扣减」必须在同一步完成</b>，
     * 先查后改（get 出来减再 set 回去）在并发下会静默丢更新。
     */
    public synchronized boolean tryDeduct(int num) {
        if (num <= 0) {
            throw new IllegalArgumentException("扣减数量必须大于 0");
        }
        if (surplusNum < num) {
            return false;
        }
        surplusNum -= num;
        return true;
    }

    public Long getActivityId() {
        return activityId;
    }

    public void setActivityId(Long activityId) {
        this.activityId = activityId;
    }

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

    public int getSurplusNum() {
        return surplusNum;
    }

    public void setSurplusNum(int surplusNum) {
        this.surplusNum = surplusNum;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    @Override
    public String toString() {
        return "Activity{id=" + activityId + ", type=" + activityType + ", subType=" + activitySubType
                + ", name='" + name + "', status='" + status + "', surplusNum=" + surplusNum + "}";
    }
}
