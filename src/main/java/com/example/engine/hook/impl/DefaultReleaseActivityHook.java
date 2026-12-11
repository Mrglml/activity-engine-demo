package com.example.engine.hook.impl;

import com.example.engine.hook.AbstractActivityHook;
import org.springframework.stereotype.Component;

/**
 * 发布活动的默认钩子：三段全空，活动「发布」本身由主链路完成，不需要额外动作。
 */
@Component
public class DefaultReleaseActivityHook extends AbstractActivityHook {
}
