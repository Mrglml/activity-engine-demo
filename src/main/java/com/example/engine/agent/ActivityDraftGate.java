package com.example.engine.agent;

import com.example.engine.api.ActivityAddRequest;
import com.example.engine.domain.Activity;
import com.example.engine.parser.ActivityParserFactory;
import com.example.engine.parser.IActivityDataParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 闸门：草稿变成活动之前必须过的三关。
 *
 * <ol>
 *   <li><b>解析校验</b>：把草稿交给解析器，复用活动创建时那套校验，
 *       不为 Agent 另写一套规则。非法配置在这里就被拒，进不了主流程；</li>
 *   <li><b>金额试算</b>：按配置推算最坏情况下要让利多少，超过上限直接拦；</li>
 *   <li><b>人工确认</b>：前两关都过了也不自动执行，必须有人点确认。</li>
 * </ol>
 *
 * <p>第一关复用解析器是这个设计的要点：<b>Agent 不拥有任何绕过校验的路径</b>，
 * 它和手工配置走的是同一个入口。
 */
@Component
public class ActivityDraftGate {

    private static final Logger log = LoggerFactory.getLogger(ActivityDraftGate.class);

    /** 单个活动允许的最大让利，超过需要走审批 */
    private static final BigDecimal MAX_COST_LIMIT = new BigDecimal("100000");
    private static final BigDecimal HIGH_RISK_LINE = new BigDecimal("50000");
    private static final BigDecimal MEDIUM_RISK_LINE = new BigDecimal("10000");

    private final ActivityParserFactory parserFactory;

    public ActivityDraftGate(ActivityParserFactory parserFactory) {
        this.parserFactory = parserFactory;
    }

    public GateResult check(ActivityAddRequest request) {
        GateResult result = new GateResult();

        Activity parsed;
        try {
            IActivityDataParser parser = parserFactory.getParser(
                    (short) request.getActivityType(), (short) request.getActivitySubType());
            result.setParserName(parser.getClass().getSimpleName());
            parsed = parser.parse(request);
            result.setParsePassed(true);
            result.addTrace("第一关 解析校验：通过（" + result.getParserName() + "）");
        } catch (IllegalArgumentException e) {
            result.setParsePassed(false);
            result.setParseError(e.getMessage());
            result.addTrace("第一关 解析校验：拒绝（" + e.getMessage() + "）");
            result.addTrace("第二关 金额试算：未执行（第一关已拒绝）");
            log.warn("草稿未通过解析校验：{}", e.getMessage());
            return result;
        }

        Estimate estimate = estimate(parsed);
        result.setPolicyEvaluated(true);
        result.setEstimate(estimate);
        result.addTrace("第二关 金额试算：" + estimate.getSummary());

        if (estimate.getMaxCost() != null && estimate.getMaxCost().compareTo(MAX_COST_LIMIT) > 0) {
            result.setPolicyPassed(false);
            result.setPolicyError("预计最大让利 " + estimate.getMaxCost().stripTrailingZeros().toPlainString()
                    + " 元，超过单活动上限 " + MAX_COST_LIMIT.stripTrailingZeros().toPlainString() + " 元，需走审批");
            result.addTrace("第二关 金额试算：拦截（" + result.getPolicyError() + "）");
        } else {
            result.setPolicyPassed(true);
            result.addTrace("第二关 金额试算：通过（风险 " + estimate.getRiskLevel() + "）");
        }

        result.addTrace("第三关 人工确认：待确认，未确认不会创建活动");
        return result;
    }

    /**
     * 试算最坏情况下的让利。算不出来的类型如实说明，不编一个数出来。
     */
    private Estimate estimate(Activity activity) {
        Estimate e = new Estimate();
        e.setMaxIssueNum(activity.getTotalNum());
        e.setGiftPerUnit(activity.getGiftNum());

        int type = activity.getActivityType();
        if (type == 5001 || type == 6001) {
            BigDecimal maxCost = BigDecimal.valueOf(activity.getTotalNum())
                    .multiply(BigDecimal.valueOf(activity.getGiftNum()));
            e.setMaxCost(maxCost);
            e.setCostBasis("名额 " + activity.getTotalNum() + " × 每份 " + activity.getGiftNum() + " 元");
        } else if (type == 5002) {
            e.setCostBasis("满次活动赠的是实物或券，让利金额要按赠品成本另算，配置里没有这个数");
        } else if (type == 6002) {
            e.setCostBasis("折扣活动让利取决于客单价，配置里没有金额，无法从配置推算");
        } else {
            e.setCostBasis("该活动类型没有试算规则");
        }

        e.setRiskLevel(riskOf(e.getMaxCost()));
        return e;
    }

    private String riskOf(BigDecimal maxCost) {
        if (maxCost == null) {
            return "UNKNOWN";
        }
        if (maxCost.compareTo(HIGH_RISK_LINE) >= 0) {
            return "HIGH";
        }
        if (maxCost.compareTo(MEDIUM_RISK_LINE) >= 0) {
            return "MEDIUM";
        }
        return "LOW";
    }

    /** 闸门结论 */
    public static class GateResult {

        private boolean parsePassed;
        private String parserName;
        private String parseError;

        private boolean policyPassed;
        private String policyError;
        /** 第二关是否真的跑过：第一关被拒时试算不会执行，此时 policyPassed 无意义 */
        private boolean policyEvaluated;

        private Estimate estimate;
        private final java.util.List<String> trace = new java.util.ArrayList<>();

        /** 前两关都过了也不自动执行 */
        private final boolean requireConfirm = true;

        public boolean isBlocked() {
            return !parsePassed || !policyPassed;
        }

        public String blockReason() {
            if (!parsePassed) {
                return parseError;
            }
            if (!policyPassed) {
                return policyError;
            }
            return null;
        }

        void addTrace(String line) {
            trace.add(line);
        }

        public boolean isParsePassed() {
            return parsePassed;
        }

        public void setParsePassed(boolean parsePassed) {
            this.parsePassed = parsePassed;
        }

        public String getParserName() {
            return parserName;
        }

        public void setParserName(String parserName) {
            this.parserName = parserName;
        }

        public String getParseError() {
            return parseError;
        }

        public void setParseError(String parseError) {
            this.parseError = parseError;
        }

        public boolean isPolicyPassed() {
            return policyPassed;
        }

        public void setPolicyPassed(boolean policyPassed) {
            this.policyPassed = policyPassed;
        }

        public String getPolicyError() {
            return policyError;
        }

        public void setPolicyError(String policyError) {
            this.policyError = policyError;
        }

        public boolean isPolicyEvaluated() {
            return policyEvaluated;
        }

        public void setPolicyEvaluated(boolean policyEvaluated) {
            this.policyEvaluated = policyEvaluated;
        }

        public Estimate getEstimate() {
            return estimate;
        }

        public void setEstimate(Estimate estimate) {
            this.estimate = estimate;
        }

        public java.util.List<String> getTrace() {
            return trace;
        }

        public boolean isRequireConfirm() {
            return requireConfirm;
        }
    }

    /** 试算结果 */
    public static class Estimate {

        /** 最多发放多少份 */
        private int maxIssueNum;
        /** 每份让利 */
        private int giftPerUnit;
        /** 最坏情况总让利，算不出来时为 null */
        private BigDecimal maxCost;
        /** 这个数是怎么来的，或者为什么算不出来 */
        private String costBasis;
        private String riskLevel;

        public String getSummary() {
            if (maxCost == null) {
                return "无法试算（" + costBasis + "）";
            }
            return "最坏情况让利 " + maxCost.stripTrailingZeros().toPlainString()
                    + " 元（" + costBasis + "）";
        }

        public int getMaxIssueNum() {
            return maxIssueNum;
        }

        public void setMaxIssueNum(int maxIssueNum) {
            this.maxIssueNum = maxIssueNum;
        }

        public int getGiftPerUnit() {
            return giftPerUnit;
        }

        public void setGiftPerUnit(int giftPerUnit) {
            this.giftPerUnit = giftPerUnit;
        }

        public BigDecimal getMaxCost() {
            return maxCost;
        }

        public void setMaxCost(BigDecimal maxCost) {
            this.maxCost = maxCost;
        }

        public String getCostBasis() {
            return costBasis;
        }

        public void setCostBasis(String costBasis) {
            this.costBasis = costBasis;
        }

        public String getRiskLevel() {
            return riskLevel;
        }

        public void setRiskLevel(String riskLevel) {
            this.riskLevel = riskLevel;
        }
    }
}
