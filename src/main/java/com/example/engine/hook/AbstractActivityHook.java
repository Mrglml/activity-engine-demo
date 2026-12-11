package com.example.engine.hook;

/**
 * 钩子模板基类：三段全部给空实现，子类只覆盖自己关心的那一段。
 *
 * <p>这一步是「扩展变成可选项」的前提：没有差异的活动不写钩子，
 * 由 Default 兜底类继承本类即可。
 */
public abstract class AbstractActivityHook implements IActivityHook {

    @Override
    public Object doBefore(ActivityHookContext context) {
        return null;
    }

    @Override
    public Object doHook(ActivityHookContext context) {
        return null;
    }

    @Override
    public Object doAfter(ActivityHookContext context) {
        return null;
    }
}
