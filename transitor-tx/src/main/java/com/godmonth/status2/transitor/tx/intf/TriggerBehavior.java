package com.godmonth.status2.transitor.tx.intf;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * 跃迁参数
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class TriggerBehavior<TRIGGER, MODEL> {

    private TRIGGER trigger;

    private TransitionCallback<MODEL, ?> transitionCallback;

    /**
     * 本次跃迁的备注，写入跃迁记录 {@link TransitionRecord}，可以为空
     */
    private String remark;

    /**
     * @param trigger
     */
    public TriggerBehavior(TRIGGER trigger) {
        this.trigger = trigger;
    }

    /**
     * @param trigger
     * @param transitionCallback
     */
    public TriggerBehavior(TRIGGER trigger, TransitionCallback<MODEL, ?> transitionCallback) {
        this.trigger = trigger;
        this.transitionCallback = transitionCallback;
    }

}
