package com.example.engine.hook.impl;

import com.example.engine.hook.AbstractActivityHook;
import org.springframework.stereotype.Component;

/**
 * 新增活动的默认钩子：三段全空。
 *
 * <p>bean 名 {@code defaultAddActivityHook} = decapitalize("default" + "AddActivityHook")，
 * 与工厂回退时拼出来的 key 一致。<b>没有一行注册代码</b>。
 */
@Component
public class DefaultAddActivityHook extends AbstractActivityHook {
}
