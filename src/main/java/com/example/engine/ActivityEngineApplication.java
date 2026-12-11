package com.example.engine;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 轻量活动引擎 Demo 启动类。
 *
 * <p>演示两件事：
 * <ol>
 *   <li>解析器工厂：按「子类型优先、活动类型兜底」做 O(1) 路由，启动时自动扫描实现注册；</li>
 *   <li>三段式钩子：doBefore / doHook / doAfter 三个时间点各自限权，默认实现兜底，扩展变成可选项。</li>
 * </ol>
 */
@SpringBootApplication
public class ActivityEngineApplication {

    public static void main(String[] args) {
        SpringApplication.run(ActivityEngineApplication.class, args);
    }
}
