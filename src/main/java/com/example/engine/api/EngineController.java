package com.example.engine.api;

import com.example.engine.domain.ActivityType;
import com.example.engine.hook.ActivityHookFactory;
import com.example.engine.hook.HookType;
import com.example.engine.parser.ActivityParserFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 引擎自省接口：把「解析器路由表」和「钩子解析矩阵」直接暴露出来。
 *
 * <p>面试时可以打开这个页面说：<b>这套设计的好处是「路由关系可观测」</b>——
 * 哪种活动走哪个解析器、哪个节点走哪个钩子、哪些在走默认兜底，一眼能看全，
 * 不需要翻代码猜。
 */
@RestController
@RequestMapping("/api/engine")
public class EngineController {

    private final ActivityParserFactory parserFactory;
    private final ActivityHookFactory hookFactory;

    public EngineController(ActivityParserFactory parserFactory, ActivityHookFactory hookFactory) {
        this.parserFactory = parserFactory;
        this.hookFactory = hookFactory;
    }

    /** 解析器路由表：key -> 实现类 */
    @GetMapping("/parsers")
    public Result<Map<String, String>> parsers() {
        return Result.ok(parserFactory.snapshot());
    }

    /** 钩子解析矩阵：活动类型 × 钩子节点 -> 命中实现（含是否回退默认） */
    @GetMapping("/hooks")
    public Result<List<Map<String, Object>>> hooks() {
        List<Map<String, Object>> matrix = new ArrayList<>();
        for (ActivityType type : ActivityType.values()) {
            for (HookType hookType : HookType.values()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("activityType", type.getTypeCode());
                row.put("activityName", type.getDesc());
                row.put("hookType", hookType.name());
                try {
                    ActivityHookFactory.ResolveInfo info = hookFactory.resolve(type.getTypeCode(), hookType);
                    row.put("beanName", info.getBeanName());
                    row.put("impl", info.getImplName());
                    row.put("fallback", info.isFallback());
                    row.put("missing", false);
                } catch (IllegalStateException e) {
                    // 单个组合缺失不应该让整张矩阵挂掉——观测接口本身必须比被测系统更稳
                    row.put("beanName", null);
                    row.put("impl", "MISSING");
                    row.put("fallback", false);
                    row.put("missing", true);
                    row.put("error", e.getMessage());
                }
                matrix.add(row);
            }
        }
        return Result.ok(matrix);
    }
}
