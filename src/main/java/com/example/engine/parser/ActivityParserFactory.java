package com.example.engine.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 解析器工厂：启动时扫描所有 {@link IActivityDataParser} 实现，建成一张路由表。
 *
 * <p>路由规则：<b>子类型优先、活动类型兜底</b>。
 * 一个解析器声明了子类型就按子类型注册，没声明就按活动类型注册，
 * 这样同一套机制同时覆盖「粗粒度（整类活动一套逻辑）」和
 * 「细粒度（某类下的某个子类型要特殊处理）」两种需求。
 *
 * <p>与原系统相比多做了一步：<b>注册时检查 key 冲突并直接启动失败</b>。
 * 原实现是 Map.put 静默覆盖，谁盖掉谁要等线上发现功能不对才知道。
 */
@Component
public class ActivityParserFactory implements InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(ActivityParserFactory.class);
    private static final String KEY_PREFIX = "parser:";

    private final Map<String, IActivityDataParser> parserMap = new LinkedHashMap<>();

    private final ApplicationContext applicationContext;

    public ActivityParserFactory(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    @Override
    public void afterPropertiesSet() {
        Map<String, IActivityDataParser> beans = applicationContext.getBeansOfType(IActivityDataParser.class);
        for (IActivityDataParser parser : beans.values()) {
            String key = parser.activitySubType() > 0
                    ? KEY_PREFIX + parser.activitySubType()
                    : KEY_PREFIX + parser.activityType();

            IActivityDataParser exists = parserMap.put(key, parser);
            if (exists != null) {
                throw new IllegalStateException(String.format(
                        "解析器路由冲突，key=%s 已注册 %s，又来了 %s",
                        key, exists.getClass().getSimpleName(), parser.getClass().getSimpleName()));
            }
            log.info("注册解析器 key={} -> {}", key, parser.getClass().getSimpleName());
        }
        log.info("解析器路由表构建完成，共 {} 条", parserMap.size());
    }

    /**
     * 取解析器：先按子类型找，找不到再退回活动类型。
     */
    public IActivityDataParser getParser(short activityType, short activitySubType) {
        IActivityDataParser parser = null;
        if (activitySubType > 0) {
            parser = parserMap.get(KEY_PREFIX + activitySubType);
        }
        if (parser == null) {
            parser = parserMap.get(KEY_PREFIX + activityType);
        }
        if (parser == null) {
            throw new IllegalArgumentException("未找到解析器: activityType=" + activityType
                    + ", activitySubType=" + activitySubType);
        }
        return parser;
    }

    /** 供 /api/engine/parsers 展示路由表用 */
    public Map<String, String> snapshot() {
        Map<String, String> view = new LinkedHashMap<>();
        for (Map.Entry<String, IActivityDataParser> e : parserMap.entrySet()) {
            view.put(e.getKey(), e.getValue().getClass().getSimpleName());
        }
        return view;
    }
}
