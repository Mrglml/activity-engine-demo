package com.example.engine.agent;

import com.example.engine.api.ActivityView;
import com.example.engine.api.AgentDraftView;
import com.example.engine.service.ActivityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 草稿流程：理解 → 过闸门 → 人工确认 → 走正常创建链路。
 *
 * <p>确认之后调的是 {@link ActivityService#create}，和手工配置完全同一条路。
 * Agent 在这里没有任何特权路径。
 */
@Service
public class ActivityDraftService {

    private static final Logger log = LoggerFactory.getLogger(ActivityDraftService.class);

    private final ActivityDraftGenerator generator;
    private final ActivityDraftGate gate;
    private final ActivityDraftStore store;
    private final ActivityService activityService;

    public ActivityDraftService(ActivityDraftGenerator generator,
                                ActivityDraftGate gate,
                                ActivityDraftStore store,
                                ActivityService activityService) {
        this.generator = generator;
        this.gate = gate;
        this.store = store;
        this.activityService = activityService;
    }

    /** 生成草稿并过闸门，只返回结论，不创建活动 */
    public AgentDraftView draft(String text) {
        ActivityDraft draft = generator.generate(text);
        store.put(draft);

        ActivityDraftGate.GateResult result = gate.check(draft.getRequest());
        return toView(draft, result, null);
    }

    /**
     * 人工确认后落地。
     *
     * <p>这里<b>重新过一遍闸门</b>，不复用生成草稿时的结论：草稿最多能放 10 分钟，
     * 期间配置可能被改、规则可能变，用旧结论放行等于跳过校验。
     */
    public AgentDraftView confirm(String draftId, boolean confirmed) {
        ActivityDraft draft = store.get(draftId);

        ActivityDraftGate.GateResult result = gate.check(draft.getRequest());
        if (result.isBlocked()) {
            throw new IllegalStateException("闸门未通过，不能创建活动：" + result.blockReason());
        }
        if (!confirmed) {
            throw new IllegalStateException("这是草稿，需要人工确认后才能创建活动（confirmed=true）");
        }

        ActivityView created = activityService.create(draft.getRequest());
        store.remove(draftId);
        log.info("草稿 {} 经确认后创建活动 {}", draftId, created.getActivity().getActivityId());
        return toView(draft, result, created);
    }

    public AgentDraftView detail(String draftId) {
        ActivityDraft draft = store.get(draftId);
        return toView(draft, gate.check(draft.getRequest()), null);
    }

    private AgentDraftView toView(ActivityDraft draft,
                                  ActivityDraftGate.GateResult result,
                                  ActivityView created) {
        AgentDraftView view = new AgentDraftView();
        view.setDraftId(draft.getDraftId());
        view.setText(draft.getText());
        view.setUnderstood(draft.getRequest());
        view.setHitRules(draft.getHitRules());
        view.setMissing(draft.getMissing());
        view.setConfidence(draft.getConfidence());
        view.setGate(result);
        view.setCreated(created);
        view.setNextStep(nextStep(draft, result, created));
        return view;
    }

    /** 把闸门结论翻译成一句人话，省得调用方自己拼判断 */
    private String nextStep(ActivityDraft draft,
                            ActivityDraftGate.GateResult result,
                            ActivityView created) {
        if (created != null) {
            return "已创建，活动 ID " + created.getActivity().getActivityId() + "，草稿已作废";
        }
        if (!result.isParsePassed()) {
            return "已拦截：" + result.getParseError() + "。请改配置，或转人工配置页";
        }
        if (result.isPolicyEvaluated() && !result.isPolicyPassed()) {
            return "已拦截：" + result.getPolicyError();
        }
        if (draft.hasMissing()) {
            return "配置能建，但有字段是按默认值补的，建议人工核对后再确认";
        }
        return "等待人工确认：POST /api/agent/draft/" + draft.getDraftId() + "/confirm";
    }
}
