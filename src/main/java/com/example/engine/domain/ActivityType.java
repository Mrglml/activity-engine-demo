package com.example.engine.domain;

/**
 * 活动类型枚举。
 *
 * <p>{@code uniqueName} 是「钩子类名前缀」，也是隐式的路由 key：
 * 类名 {@code FullAmountReleaseActivityHook} 去掉首字母大写后正好是
 * {@code fullAmountReleaseActivityHook}，与
 * {@code HookBeanNameUtil.getHookBeanName("FullAmount", RELEASE_ACTIVITY_HOOK)} 拼出来的 key 完全一致。
 * 这条约定省掉了一整张手工注册表。
 */
public enum ActivityType {

    FULL_AMOUNT(5001, "FullAmount", "满额减免"),
    FULL_TIMES(5002, "FullTimes", "满次赠送"),
    RECHARGE(6001, "Recharge", "充值有礼"),
    COMBO(6002, "Combo", "组合优惠");

    /** 子类型 0 表示「不区分子类型」，解析器按活动类型注册。 */
    public static final short NO_SUB_TYPE = 0;

    private final int typeCode;
    private final String uniqueName;
    private final String desc;

    ActivityType(int typeCode, String uniqueName, String desc) {
        this.typeCode = typeCode;
        this.uniqueName = uniqueName;
        this.desc = desc;
    }

    public int getTypeCode() {
        return typeCode;
    }

    public String getUniqueName() {
        return uniqueName;
    }

    public String getDesc() {
        return desc;
    }

    public static ActivityType of(int typeCode) {
        for (ActivityType t : values()) {
            if (t.typeCode == typeCode) {
                return t;
            }
        }
        throw new IllegalArgumentException("未知活动类型: " + typeCode);
    }
}
