package com.example.engine.hook.impl;

import com.example.engine.hook.AbstractActivityHook;
import org.springframework.stereotype.Component;

/**
 * 停止活动的默认钩子：三段全空。
 *
 * <p>Demo 里故意不给任何活动类型写「停止」钩子，
 * 用来演示 <b>4 种活动类型 × 停止节点 = 全部回退到这一个默认实现</b>，
 * 调用方却不用改一行代码。
 */
@Component
public class DefaultStopActivityHook extends AbstractActivityHook {
}
