package com.example.engine.agent;

import com.example.engine.api.ActivityAddRequest;
import com.example.engine.api.AgentDraftView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 闸门的四类结论：通过待确认、解析拒绝、金额拦截、识别不全。
 */
@SpringBootTest
class ActivityDraftGateTest {

    @Autowired
    private ActivityDraftGenerator generator;

    @Autowired
    private ActivityDraftGate gate;

    @Autowired
    private ActivityDraftService draftService;

    @Test
    @DisplayName("识别完整且配置合法：通过校验，试算出让利金额，等待确认")
    void shouldPassAndEstimate() {
        ActivityDraft draft = generator.generate("满100减20，发500张");
        ActivityAddRequest request = draft.getRequest();

        assertEquals(5001, request.getActivityType());
        assertEquals(0, new BigDecimal("100").compareTo(request.getThreshold()));
        assertEquals(20, request.getGiftNum());
        assertEquals(500, request.getTotalNum());
        assertFalse(draft.hasMissing());

        ActivityDraftGate.GateResult result = gate.check(request);
        assertTrue(result.isParsePassed());
        assertTrue(result.isPolicyPassed());
        assertFalse(result.isBlocked());
        assertEquals(0, new BigDecimal("10000").compareTo(result.getEstimate().getMaxCost()));
        assertTrue(result.isRequireConfirm(), "闸门通过也必须人工确认");
    }

    @Test
    @DisplayName("减免大于门槛：解析器直接拒绝，草稿不能落地")
    void shouldBlockWhenDiscountExceedsThreshold() {
        ActivityDraft draft = generator.generate("满100减200，发500张");
        ActivityDraftGate.GateResult result = gate.check(draft.getRequest());

        assertFalse(result.isParsePassed());
        assertTrue(result.isBlocked());
        assertTrue(result.getParseError().contains("减免金额必须小于门槛"),
                "实际报错：" + result.getParseError());
    }

    @Test
    @DisplayName("识别不出活动类型：标记缺失，且因为找不到解析器而被拦下")
    void shouldMarkMissingWhenTypeNotRecognized() {
        ActivityDraft draft = generator.generate("搞个活动，热闹一下");

        assertTrue(draft.hasMissing());
        assertTrue(draft.getMissing().get(0).contains("活动类型"));

        ActivityDraftGate.GateResult result = gate.check(draft.getRequest());
        assertFalse(result.isParsePassed());
        assertTrue(result.isBlocked());
    }

    @Test
    @DisplayName("格式合法但让利超上限：解析通过、风控拦截")
    void shouldBlockWhenCostOverLimit() {
        ActivityDraft draft = generator.generate("满100减50，发10000张");
        ActivityDraftGate.GateResult result = gate.check(draft.getRequest());

        assertTrue(result.isParsePassed(), "格式本身是合法的");
        assertFalse(result.isPolicyPassed());
        assertTrue(result.isBlocked());
        assertEquals(0, new BigDecimal("500000").compareTo(result.getEstimate().getMaxCost()));
        assertEquals("HIGH", result.getEstimate().getRiskLevel());
    }

    @Test
    @DisplayName("没有人工确认就不创建活动")
    void shouldRefuseWithoutConfirm() {
        AgentDraftView view = draftService.draft("满100减20，发50张");

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> draftService.confirm(view.getDraftId(), false));
        assertTrue(e.getMessage().contains("人工确认"));
    }

    @Test
    @DisplayName("确认后走正常创建链路，草稿随即作废")
    void shouldCreateAfterConfirm() {
        AgentDraftView view = draftService.draft("满100减20，发50张");
        AgentDraftView done = draftService.confirm(view.getDraftId(), true);

        assertNotNull(done.getCreated());
        assertEquals("DRAFT", done.getCreated().getActivity().getStatus());
        assertEquals(50, done.getCreated().getActivity().getSurplusNum());

        assertThrows(IllegalArgumentException.class,
                () -> draftService.confirm(view.getDraftId(), true), "同一份草稿不能确认两次");
    }
}
