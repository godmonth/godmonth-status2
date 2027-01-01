package com.godmonth.status2.transitor.tx.intf;

import java.time.Instant;

/**
 * 跃迁记录。框架在跃迁事务内生成，交给业务方提供的 Merger 适配成自己的实体并保存
 *
 * @param typeRef        对象类型，见 {@link com.godmonth.status2.annotations.TypeRefProvider}
 * @param modelId        对象id
 * @param previousStatus 跃迁前状态，枚举取name()
 * @param triggerName    触发器，枚举取name()
 * @param nextStatus     跃迁后状态，枚举取name()
 * @param remark         备注，取自 {@link TriggerBehavior}的remark，没有填写时为null
 * @param createTime     创建时间
 * @author shenyue
 */
public record TransitionRecord(String typeRef, String modelId, String previousStatus, String triggerName,
                               String nextStatus, String remark, Instant createTime) {
}
