package com.godmonth.status2.test.sample.machine.record;

import com.godmonth.status2.executor.intf.OrderExecutor;
import com.godmonth.status2.test.sample.db2.RepoConfig2;
import com.godmonth.status2.test.sample.db3.RepoConfig3;
import com.godmonth.status2.test.sample.domain.SampleModel;
import com.godmonth.status2.test.sample.domain.SampleStatus;
import com.godmonth.status2.test.sample.machine.trigger.SampleTrigger;
import com.godmonth.status2.test.sample.repo.SampleModelRepository;
import com.godmonth.status2.test.sample.repo.SampleTransitionLogRepository;
import com.godmonth.status2.transitor.tx.intf.TriggerBehavior;
import com.godmonth.status2.transitor.tx.intf.TxStatusTransitor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionOperations;

/**
 * <p>entityManagerRef指向EntityManagerFactory时,模型和跃迁记录也必须在同一个事务内</p>
 *
 * @author shenyue
 */
@SpringBootTest(classes = {RepoConfig2.class, RepoConfig3.class, TransitionRecordConfig2.class, SampleTransitionRecordMerger.class})
@EnableAutoConfiguration(exclude = {DataSourceAutoConfiguration.class})
public class TransitionRecordEntityManagerFactoryTest {

    @Autowired
    private OrderExecutor<SampleModel, Object> orderExecutor;

    @Autowired
    private SampleModelRepository sampleModelRepository;

    @Autowired
    private SampleTransitionLogRepository sampleTransitionLogRepository;

    @Autowired
    @Qualifier("tt2")
    private TransactionOperations transactionOperations;

    @Test
    void modelAndRecordCommitTogether() {
        SampleModel saved = saveModel();

        transit(saved);

        assertState(saved.getId(), SampleStatus.PAID, 1);
    }

    @Test
    void modelAndRecordShareOneTransaction() {
        SampleModel saved = saveModel();

        transactionOperations.executeWithoutResult(status -> {
            transit(saved);
            //还没提交,同一个事务内模型和记录都能看到
            assertState(saved.getId(), SampleStatus.PAID, 1);
            status.setRollbackOnly();
        });

        assertState(saved.getId(), SampleStatus.CREATED, 0);
    }

    private SampleModel saveModel() {
        SampleModel sampleModel = new SampleModel();
        sampleModel.setStatus(SampleStatus.CREATED);
        sampleModel.setType("test");
        return sampleModelRepository.save(sampleModel);
    }

    private void transit(SampleModel sampleModel) {
        TxStatusTransitor<SampleModel, SampleTrigger> transitor = orderExecutor.getTxStatusTransitor();
        transitor.transit(sampleModel, new TriggerBehavior<>(SampleTrigger.PAY));
    }

    private void assertState(Long modelId, SampleStatus expectedStatus, int expectedRecords) {
        Assertions.assertEquals(expectedStatus, sampleModelRepository.findById(modelId).orElseThrow().getStatus());
        Assertions.assertEquals(expectedRecords, sampleTransitionLogRepository.findByModelIdOrderById(modelId.toString()).size());
    }
}
