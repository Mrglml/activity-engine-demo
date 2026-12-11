package com.example.engine.agent;

import com.example.engine.api.ActivityAddRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 把一句自然语言解析成活动配置草稿。
 *
 * <p>这里用正则代替模型，是因为这个项目要演示的是<b>闸门</b>而不是模型能力：
 * 换成真正的大模型，替换的只是这个类的实现，后面的校验链路一行都不用改。
 * 用正则还有一个好处——识别错了能一眼看出来是哪条规则错了。
 *
 * <p>识别不出来的字段不猜，直接记进 {@link ActivityDraft#getMissing()}，
 * 由调用方决定是转人工还是补参数。
 */
@Component
public class ActivityDraftGenerator {

    private static final Logger log = LoggerFactory.getLogger(ActivityDraftGenerator.class);

    /** 没识别到名额时的默认值 */
    private static final int DEFAULT_TOTAL_NUM = 100;
    private static final int NAME_MAX_LENGTH = 24;

    private static final Pattern RECHARGE = Pattern.compile(
            "充\\s*(\\d+(?:\\.\\d+)?)\\s*元?\\s*(?:送|赠)\\s*(\\d+(?:\\.\\d+)?)");
    private static final Pattern FULL_AMOUNT = Pattern.compile(
            "满\\s*(\\d+(?:\\.\\d+)?)\\s*元?\\s*减\\s*(\\d+(?:\\.\\d+)?)");
    private static final Pattern FULL_TIMES = Pattern.compile(
            "满\\s*(\\d+)\\s*次\\s*(?:送|赠)\\s*(\\d+)");
    private static final Pattern DISCOUNT = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*折");
    private static final Pattern QUOTA = Pattern.compile(
            "(?:名额|限量|共|发|投放)\\s*(\\d+)\\s*[张份个]?");

    /**
     * 生成草稿。任何输入都返回草稿，不抛异常——识别不出来是正常情况，
     * 由 missing 字段说明缺什么，而不是让调用方去 catch。
     */
    public ActivityDraft generate(String text) {
        String input = text == null ? "" : text.trim();

        ActivityDraft draft = new ActivityDraft();
        draft.setDraftId(UUID.randomUUID().toString().replace("-", "").substring(0, 8));
        draft.setText(input);
        draft.setCreatedAt(System.currentTimeMillis());

        ActivityAddRequest request = new ActivityAddRequest();
        request.setName(buildName(input));

        int score = 0;
        score += fillActivityType(draft, request, input);
        score += fillQuota(draft, request, input);

        draft.setRequest(request);
        draft.setConfidence(score);

        log.info("生成草稿 {}：type={}, subType={}, threshold={}, giftNum={}, totalNum={}, confidence={}",
                draft.getDraftId(), request.getActivityType(), request.getActivitySubType(),
                request.getThreshold(), request.getGiftNum(), request.getTotalNum(), score);
        return draft;
    }

    /** 识别活动类型和对应的两个数值，返回置信度分值 */
    private int fillActivityType(ActivityDraft draft, ActivityAddRequest request, String input) {
        Matcher m;

        if ((m = RECHARGE.matcher(input)).find()) {
            request.setActivityType(6001);
            request.setThreshold(new BigDecimal(m.group(1)));
            request.setGiftNum(new BigDecimal(m.group(2)).intValue());
            draft.hit("「充 X 送 Y」→ 充值有礼 6001，充值 " + m.group(1) + " 元送 " + m.group(2) + " 元");
            return 90;
        }
        if ((m = FULL_AMOUNT.matcher(input)).find()) {
            request.setActivityType(5001);
            request.setThreshold(new BigDecimal(m.group(1)));
            request.setGiftNum(new BigDecimal(m.group(2)).intValue());
            draft.hit("「满 X 减 Y」→ 满额减免 5001，门槛 " + m.group(1) + " 元减 " + m.group(2) + " 元");
            return 90;
        }
        if ((m = FULL_TIMES.matcher(input)).find()) {
            request.setActivityType(5002);
            request.setThreshold(new BigDecimal(m.group(1)));
            request.setGiftNum(Integer.parseInt(m.group(2)));
            draft.hit("「满 X 次送 Y」→ 满次赠送 5002，满 " + m.group(1) + " 次送 " + m.group(2) + " 份");
            return 90;
        }
        if ((m = DISCOUNT.matcher(input)).find()) {
            request.setActivityType(6002);
            request.setActivitySubType(2);
            request.setThreshold(BigDecimal.ZERO);
            request.setGiftNum(new BigDecimal(m.group(1)).intValue());
            draft.hit("「X 折」→ 组合折扣 6002 / 子类型 2，" + m.group(1) + " 折");
            return 90;
        }

        draft.missing("活动类型：没识别到满减、满次、充值、折扣任一关键词");
        return 0;
    }

    /** 识别名额，返回置信度分值 */
    private int fillQuota(ActivityDraft draft, ActivityAddRequest request, String input) {
        Matcher m = QUOTA.matcher(input);
        if (m.find()) {
            request.setTotalNum(Integer.parseInt(m.group(1)));
            draft.hit("「名额 X」→ 总名额 " + m.group(1));
            return 10;
        }
        request.setTotalNum(DEFAULT_TOTAL_NUM);
        draft.missing("名额：没识别到数量，按默认 " + DEFAULT_TOTAL_NUM + " 处理");
        return 0;
    }

    /**
     * 活动名直接用原文，截断到 24 字。
     * 真实场景里这一步会交给模型起名，这里不额外加工，避免看不出草稿和原文的对应关系。
     */
    private String buildName(String input) {
        if (input.isEmpty()) {
            return "";
        }
        return input.length() > NAME_MAX_LENGTH ? input.substring(0, NAME_MAX_LENGTH) : input;
    }
}
