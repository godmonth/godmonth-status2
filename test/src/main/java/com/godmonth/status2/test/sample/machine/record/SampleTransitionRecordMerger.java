package com.godmonth.status2.test.sample.machine.record;

import com.godmonth.status2.test.sample.domain.SampleTransitionLog;
import com.godmonth.status2.test.sample.repo.SampleTransitionLogRepository;
import com.godmonth.status2.transitor.tx.impl.Merger;
import com.godmonth.status2.transitor.tx.intf.TransitionRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * <p>把跃迁记录适配成业务方自己的实体并保存</p>
 *
 * @author shenyue
 */
@Component("transitionRecordMerger")
public class SampleTransitionRecordMerger implements Merger<TransitionRecord<Long>> {

    @Autowired
    private SampleTransitionLogRepository sampleTransitionLogRepository;

    @Override
    public TransitionRecord<Long> mergeInTx(TransitionRecord<Long> record) {
        SampleTransitionLog log = new SampleTransitionLog();
        log.setTypeRef(record.typeRef());
        log.setModelId(record.modelId());
        log.setPreviousStatus(record.previousStatus());
        log.setTriggerName(record.triggerName());
        log.setNextStatus(record.nextStatus());
        log.setRemark(record.remark());
        log.setCreateTime(record.createTime());
        sampleTransitionLogRepository.save(log);
        return record;
    }
}
