package com.example.engine.api;

import com.example.engine.agent.ActivityDraftGate;

import java.util.List;

/**
 * 草稿视图：把「怎么理解的」「闸门怎么判的」「下一步做什么」放在一起。
 */
public class AgentDraftView {

    private String draftId;
    private String text;
    /** 理解出来的配置 */
    private ActivityAddRequest understood;
    /** 命中的识别规则 */
    private List<String> hitRules;
    /** 没识别出来的字段 */
    private List<String> missing;
    /** 识别置信度，只做提示，不作为放行依据 */
    private int confidence;
    /** 闸门结论 */
    private ActivityDraftGate.GateResult gate;
    /** 确认成功后才有值 */
    private ActivityView created;
    /** 下一步该做什么 */
    private String nextStep;

    public String getDraftId() {
        return draftId;
    }

    public void setDraftId(String draftId) {
        this.draftId = draftId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public ActivityAddRequest getUnderstood() {
        return understood;
    }

    public void setUnderstood(ActivityAddRequest understood) {
        this.understood = understood;
    }

    public List<String> getHitRules() {
        return hitRules;
    }

    public void setHitRules(List<String> hitRules) {
        this.hitRules = hitRules;
    }

    public List<String> getMissing() {
        return missing;
    }

    public void setMissing(List<String> missing) {
        this.missing = missing;
    }

    public int getConfidence() {
        return confidence;
    }

    public void setConfidence(int confidence) {
        this.confidence = confidence;
    }

    public ActivityDraftGate.GateResult getGate() {
        return gate;
    }

    public void setGate(ActivityDraftGate.GateResult gate) {
        this.gate = gate;
    }

    public ActivityView getCreated() {
        return created;
    }

    public void setCreated(ActivityView created) {
        this.created = created;
    }

    public String getNextStep() {
        return nextStep;
    }

    public void setNextStep(String nextStep) {
        this.nextStep = nextStep;
    }
}
