package com.example.engine.support;

import com.example.engine.domain.Activity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 模拟「海报生成」这类下游附加能力。
 *
 * <p>活动名称里带「海报失败」四个字时故意抛异常，
 * 用来演示 <b>doAfter 段失败必须被吞掉、不能影响主流程</b>。
 */
@Component
public class PosterService {

    private static final Logger log = LoggerFactory.getLogger(PosterService.class);

    public void createPoster(Activity activity) {
        if (activity.getName() != null && activity.getName().contains("海报失败")) {
            throw new IllegalStateException("海报服务调用超时（模拟）");
        }
        log.info("海报生成成功, activityId={}", activity.getActivityId());
    }
}
