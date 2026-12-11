package com.example.engine.api;

import com.example.engine.domain.Activity;
import com.example.engine.service.ActivityService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collection;

/**
 * 活动接口：新增 / 详情 / 发布 / 停止 / 列表。
 *
 * <p>注意这几个接口里<b>没有任何 if (activityType == xxx)</b>，
 * 活动差异全部在解析器和钩子里。
 */
@RestController
@RequestMapping("/api/activity")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @PostMapping
    public Result<ActivityView> create(@RequestBody ActivityAddRequest request) {
        return Result.ok(activityService.create(request));
    }

    @GetMapping("/{activityId}")
    public Result<ActivityView> detail(@PathVariable Long activityId) {
        return Result.ok(activityService.detail(activityId));
    }

    @PostMapping("/{activityId}/release")
    public Result<ActivityView> release(@PathVariable Long activityId) {
        return Result.ok(activityService.release(activityId));
    }

    @PostMapping("/{activityId}/stop")
    public Result<ActivityView> stop(@PathVariable Long activityId) {
        return Result.ok(activityService.stop(activityId));
    }

    @GetMapping
    public Result<Collection<Activity>> list() {
        return Result.ok(activityService.list());
    }
}
