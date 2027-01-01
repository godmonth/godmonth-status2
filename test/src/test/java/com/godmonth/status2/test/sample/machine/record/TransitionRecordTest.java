package com.godmonth.status2.test.sample.machine.record;

import com.godmonth.status2.analysis.intf.StateMachineAnalysis;
import com.godmonth.status2.executor.intf.ExecutionRequest;
import com.godmonth.status2.executor.intf.OrderExecutor;
import com.godmonth.status2.test.sample.db1.RepoConfig;
import com.godmonth.status2.test.sample.domain.SampleModel;
import com.godmonth.status2.test.sample.domain.SampleStatus;
import com.godmonth.status2.test.sample.domain.SampleTransitionLog;
import com.godmonth.status2.test.sample.executor.SampleConfigMap;
import com.godmonth.status2.test.sample.machine.inst.SampleInstruction;
import com.godmonth.status2.test.sample.machine.trigger.SampleTrigger;
import com.godmonth.status2.test.sample.repo.SampleModelRepository;
import com.godmonth.status2.test.sample.repo.SampleTransitionLogRepository;
import com.godmonth.status2.transitor.core.impl.SimpleStatusTransitor;
import com.godmonth.status2.transitor.tx.impl.TxStatusTransitorImpl;
import com.godmonth.status2.transitor.tx.intf.TriggerBehavior;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.orm.jpa.AutoConfigureDataJpa;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionOperations;

import java.util.Arrays;
import java.util.List;

/**
 * <p>跃迁记录落库测试,使用默认的EntityManager</p>
 *
 * @author shenyue
 */
@AutoConfigureDataJpa
@SpringBootTest(classes = {RepoConfig.class, TransitionRecordConfig.class, SampleTransitionRecordMerger.class})
@EnableAutoConfiguration
public class TransitionRecordTest {

    @Autowired
    private OrderExecutor<SampleModel, Object> orderExecutor;

    @Autowired
    private SampleModelRepository sampleModelRepository;

    @Autowired
    private SampleTransitionLogRepository sampleTransitionLogRepository;

    @Autowired
    private StateMachineAnalysis<SampleModel> stateMachineAnalysis;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private TransactionOperations transactionOperations;

    /**
     * 模型没有提前入库,第一条记录的id来自merge之后的模型
     */
    @Test
    void recordsEveryTransition() {
        SampleModel sampleModel = new SampleModel();
        sampleModel.setStatus(SampleStatus.CREATED);
        sampleModel.setType("test");

        sampleModel = execute(sampleModel, "pay", "balance");
        sampleModel = execute(sampleModel, SampleInstruction.DELIVER, "yunda");
        sampleModel = execute(sampleModel, SampleInstruction.EVALUATE, "5");
        Assertions.assertEquals(SampleStatus.EVALUATED, sampleModel.getStatus());

        List<SampleTransitionLog> logs = sampleTransitionLogRepository.findByModelIdOrderById(sampleModel.getId().toString());
        Assertions.assertEquals(List.of("CREATED-PAY->PAID", "PAID-DELIVER->DELIVERED", "DELIVERED-EVALUATE->EVALUATED"),
                logs.stream().map(log -> log.getPreviousStatus() + "-" + log.getTriggerName() + "->" + log.getNextStatus()).toList());
        Assertions.assertEquals(Arrays.asList(null, "express:yunda", null), logs.stream().map(SampleTransitionLog::getRemark).toList());
        for (SampleTransitionLog log : logs) {
            Assertions.assertEquals(SampleModel.class.getName(), log.getTypeRef());
            Assertions.assertNotNull(log.getCreateTime());
        }
    }

    /**
     * 保存记录失败,状态跟着回滚
     */
    @Test
    void failingRecordRollsBackTransition() {
        SampleModel sampleModel = new SampleModel();
        sampleModel.setStatus(SampleStatus.CREATED);
        sampleModel.setType("test");
        SampleModel saved = sampleModelRepository.save(sampleModel);

        TxStatusTransitorImpl<SampleModel, SampleStatus, SampleTrigger> transitor = new TxStatusTransitorImpl<>();
        transitor.setModelAnalysis(stateMachineAnalysis.getModelAnalysis());
        transitor.setStatusTransitor(new SimpleStatusTransitor<>(SampleConfigMap.INSTANCE));
        transitor.setTransactionOperations(transactionOperations);
        transitor.setModelMerger(entityManager::merge);
        transitor.setModelIdFunction(SampleModel::getId);
        transitor.setTransitionRecordMerger(record -> {
            entityManager.flush();
            throw new IllegalStateException("expected failure");
        });

        IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class, () -> transitor.transit(saved, new TriggerBehavior<>(SampleTrigger.PAY)));
        Assertions.assertEquals("expected failure", exception.getMessage());
        Assertions.assertEquals(SampleStatus.CREATED, sampleModelRepository.findById(saved.getId()).orElseThrow().getStatus());
    }

    private SampleModel execute(SampleModel sampleModel, Object instruction, Object message) {
        return orderExecutor.execute(ExecutionRequest.<SampleModel, Object>builder().model(sampleModel).instruction(instruction).message(message).build()).getModel();
    }
}
