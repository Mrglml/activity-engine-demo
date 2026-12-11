package com.example.engine.hook;

/**
 * 活动钩子：一个生命周期动作被拆成三个时间点，每段只允许特定类型的代码进入。
 *
 * <table border="1">
 *   <tr><th>段</th><th>允许做什么</th><th>不允许做什么</th></tr>
 *   <tr><td>doBefore</td><td>参数补全、前置校验、上下文准备</td><td>产生副作用（写库、调 RPC）</td></tr>
 *   <tr><td>doHook</td><td>核心业务：真正的新增 / 发布 / 停止</td><td>建海报、发通知这类附加动作</td></tr>
 *   <tr><td>doAfter</td><td>后置副作用：建海报、打标、发消息</td><td>抛异常影响主流程（必须容错）</td></tr>
 * </table>
 */
public interface IActivityHook {

    /** 前置：只读、只算，禁止写库。校验失败直接抛异常中断 */
    Object doBefore(ActivityHookContext context);

    /** 主逻辑：真正的业务动作 */
    Object doHook(ActivityHookContext context);

    /** 后置：附加动作，必须自行 try-catch，不能影响主流程 */
    Object doAfter(ActivityHookContext context);
}
