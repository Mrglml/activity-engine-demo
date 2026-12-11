package com.example.engine.hook.impl;

import com.example.engine.hook.AbstractActivityHook;
import org.springframework.stereotype.Component;

/**
 * 修改活动的默认钩子：三段全空。
 *
 * <p>「每个生命周期节点都必须有一个默认兜底」是这套设计的前提——
 * 只要漏掉任意一个节点的 default 实现，工厂回退时就会抛
 * {@code 钩子缺失：xxx 既没有业务实现，也没有默认实现}。
 * 这类问题在启动阶段就该暴露，而不是等到线上真的去修改活动时才报错。
 *
 * <p>bean 名 {@code defaultModifyActivityHook} = decapitalize("default" + "ModifyActivityHook")。
 */
@Component
public class DefaultModifyActivityHook extends AbstractActivityHook {
}
