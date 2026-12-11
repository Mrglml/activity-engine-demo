package com.example.engine.agent;

import com.example.engine.api.ActivityAddRequest;

import java.util.ArrayList;
import java.util.List;

/**
 * 活动配置草稿：对一句自然语言的理解结果。
 *
 * <p><b>草稿不是活动。</b>它只表示「这句话被理解成了什么」，必须过
 * {@link ActivityDraftGate} 才能变成真正的活动。把这两件事分开，
 * 是因为理解错了和人看错了是同一类错误，而活动一旦建出来就已经在跑了。
 */
public class ActivityDraft {

    private String draftId;
    /** 原始输入 */
    private String text;
    /** 理解结果，字段和手工配置用的是同一个入参对象 */
    private ActivityAddRequest request;
    /** 命中的识别规则，用来解释「为什么这么理解」 */
    private List<String> hitRules = new ArrayList<>();
    /** 没识别出来、需要人工补的字段 */
    private List<String> missing = new ArrayList<>();
    /** 识别置信度 0-100，只用来提示，不作为放行依据 */
    private int confidence;
    private long createdAt;

    public void hit(String rule) {
        hitRules.add(rule);
    }

    public void missing(String field) {
        missing.add(field);
    }

    /** 有字段没识别出来，说明这句话不足以直接生成配置 */
    public boolean hasMissing() {
        return !missing.isEmpty();
    }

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

    public ActivityAddRequest getRequest() {
        return request;
    }

    public void setRequest(ActivityAddRequest request) {
        this.request = request;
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

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
