package com.example.engine.api;

import com.example.engine.agent.ActivityDraftService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 自然语言生成活动配置的入口。
 *
 * <p>两个接口分工明确：{@code /draft} 只理解不落地，{@code /confirm} 才真正创建活动。
 * 中间那道闸门和人工确认由服务层强制，调用方绕不过去。
 */
@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final ActivityDraftService draftService;

    public AgentController(ActivityDraftService draftService) {
        this.draftService = draftService;
    }

    /** 一句话 → 配置草稿 + 闸门结论，不创建活动 */
    @PostMapping("/draft")
    public Result<AgentDraftView> draft(@RequestBody DraftRequest request) {
        return Result.ok(draftService.draft(request.getText()));
    }

    /** 人工确认后落地 */
    @PostMapping("/draft/{draftId}/confirm")
    public Result<AgentDraftView> confirm(@PathVariable String draftId,
                                          @RequestBody(required = false) ConfirmRequest request) {
        boolean confirmed = request != null && request.isConfirmed();
        return Result.ok(draftService.confirm(draftId, confirmed));
    }

    @GetMapping("/draft/{draftId}")
    public Result<AgentDraftView> detail(@PathVariable String draftId) {
        return Result.ok(draftService.detail(draftId));
    }

    public static class DraftRequest {

        private String text;

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = text;
        }
    }

    public static class ConfirmRequest {

        private boolean confirmed;

        public boolean isConfirmed() {
            return confirmed;
        }

        public void setConfirmed(boolean confirmed) {
            this.confirmed = confirmed;
        }
    }
}
