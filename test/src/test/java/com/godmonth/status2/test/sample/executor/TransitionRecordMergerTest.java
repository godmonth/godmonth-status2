package com.godmonth.status2.test.sample.executor;

import com.godmonth.status2.analysis.impl.SimpleBeanModelAnalysis;
import com.godmonth.status2.annotations.TypeRefProvider;
import com.godmonth.status2.test.sample.domain.SampleModel;
import com.godmonth.status2.test.sample.domain.SampleStatus;
import com.godmonth.status2.test.sample.machine.trigger.SampleTrigger;
import com.godmonth.status2.transitor.core.impl.SimpleStatusTransitor;
import com.godmonth.status2.transitor.tx.impl.Merger;
import com.godmonth.status2.transitor.tx.impl.TxStatusTransitorImpl;
import com.godmonth.status2.transitor.tx.intf.TransitionRecord;
import com.godmonth.status2.transitor.tx.intf.TriggerBehavior;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * <p>跃迁记录手动装配测试</p>
 *
 * @author shenyue
 */
public class TransitionRecordMergerTest {

    private List<TransitionRecord<Long>> records;

    private final Merger<TransitionRecord<Long>> recordMerger = record -> {
        records.add(record);
        return record;
    };

    @BeforeEach
    public void prepare() {
        records = new ArrayList<>();
    }

    @Test
    public void recordUsesClassNameByDefault() {
        TxStatusTransitorImpl<SampleModel, SampleStatus, SampleTrigger> transitor = createTransitor();
        transitor.setTransitionRecordMerger(recordMerger);
        transitor.setModelIdFunction(SampleModel::getId);

        Instant start = Instant.now();
        transitor.transit(init(new SampleModel()), new TriggerBehavior<>(SampleTrigger.PAY));

        Assertions.assertEquals(1, records.size());
        TransitionRecord<Long> record = records.get(0);
        Assertions.assertEquals(new TransitionRecord<>(SampleModel.class.getName(), 7L, "CREATED", "PAY", "PAID", null, record.createTime()), record);
        Assertions.assertFalse(record.createTime().isBefore(start));
    }

    @Test
    public void recordUsesTypeRefProvider() {
        TxStatusTransitorImpl<SampleModel, SampleStatus, SampleTrigger> transitor = createTransitor();
        transitor.setTransitionRecordMerger(recordMerger);
        transitor.setModelIdFunction(SampleModel::getId);

        transitor.transit(init(new TypeRefModel()), new TriggerBehavior<>(SampleTrigger.PAY));

        Assertions.assertEquals("SAMPLE", records.get(0).typeRef());
    }

    @Test
    public void recordCarriesRemark() {
        TxStatusTransitorImpl<SampleModel, SampleStatus, SampleTrigger> transitor = createTransitor();
        transitor.setTransitionRecordMerger(recordMerger);
        transitor.setModelIdFunction(SampleModel::getId);

        transitor.transit(init(new SampleModel()), new TriggerBehavior<>(SampleTrigger.PAY, null, "constructor"));
        transitor.transit(init(new SampleModel()), TriggerBehavior.<SampleTrigger, SampleModel>builder().trigger(SampleTrigger.PAY).remark("builder").build());
        transitor.transit(init(new SampleModel()), new TriggerBehavior<>(SampleTrigger.PAY, model -> null));

        Assertions.assertEquals(Arrays.asList("constructor", "builder", null), records.stream().map(TransitionRecord::remark).toList());
    }

    @Test
    public void nothingRecordedWithoutMerger() {
        SampleModel transited = createTransitor().transit(init(new SampleModel()), new TriggerBehavior<>(SampleTrigger.PAY));

        Assertions.assertEquals(SampleStatus.PAID, transited.getStatus());
    }

    @Test
    public void modelIdFunctionIsRequired() {
        TxStatusTransitorImpl<SampleModel, SampleStatus, SampleTrigger> transitor = createTransitor();
        transitor.setTransitionRecordMerger(recordMerger);

        NullPointerException exception = Assertions.assertThrows(NullPointerException.class, () -> transitor.transit(init(new SampleModel()), new TriggerBehavior<>(SampleTrigger.PAY)));
        Assertions.assertTrue(exception.getMessage().contains("modelIdFunction"));
    }

    /**
     * 主键类型不同的状态机共用一个Merger时,不声明具体的id类型
     */
    @Test
    public void mergerCanAcceptAnyIdType() {
        List<Object> modelIds = new ArrayList<>();
        Merger<TransitionRecord<?>> anyIdMerger = record -> {
            modelIds.add(record.modelId());
            return record;
        };
        TxStatusTransitorImpl<SampleModel, SampleStatus, SampleTrigger> transitor = createTransitor();
        transitor.setTransitionRecordMerger(anyIdMerger);

        transitor.setModelIdFunction(SampleModel::getId);
        transitor.transit(init(new SampleModel()), new TriggerBehavior<>(SampleTrigger.PAY));
        transitor.setModelIdFunction(model -> "id-" + model.getId());
        transitor.transit(init(new SampleModel()), new TriggerBehavior<>(SampleTrigger.PAY));

        Assertions.assertEquals(List.of(7L, "id-7"), modelIds);
    }

    /**
     * Merger声明的id类型和实际主键不一致,编译和装配都发现不了,跃迁时才失败
     */
    @Test
    public void mismatchedIdTypeFailsTransition() {
        List<String> modelIds = new ArrayList<>();
        Merger<TransitionRecord<String>> stringIdMerger = record -> {
            String modelId = record.modelId();
            modelIds.add(modelId);
            return record;
        };
        TxStatusTransitorImpl<SampleModel, SampleStatus, SampleTrigger> transitor = createTransitor();
        transitor.setTransitionRecordMerger(stringIdMerger);
        transitor.setModelIdFunction(SampleModel::getId);

        Assertions.assertThrows(ClassCastException.class, () -> transitor.transit(init(new SampleModel()), new TriggerBehavior<>(SampleTrigger.PAY)));
        Assertions.assertTrue(modelIds.isEmpty());
    }

    private static SampleModel init(SampleModel sampleModel) {
        sampleModel.setId(7L);
        sampleModel.setStatus(SampleStatus.CREATED);
        return sampleModel;
    }

    /**
     * 用原来的5参构造函数,保证它仍然可用
     */
    private static TxStatusTransitorImpl<SampleModel, SampleStatus, SampleTrigger> createTransitor() {
        SimpleBeanModelAnalysis<SampleModel> modelAnalysis = SimpleBeanModelAnalysis.<SampleModel>builder().modelClass(SampleModel.class).statusPropertyName("status").statusClass(SampleStatus.class).triggerClass(SampleTrigger.class).build();
        return new TxStatusTransitorImpl<>(modelAnalysis, new SimpleStatusTransitor<>(SampleConfigMap.INSTANCE), null, TransactionOperations.withoutTransaction(), model -> model);
    }

    private static class TypeRefModel extends SampleModel implements TypeRefProvider {
        @Override
        public String getTypeRef() {
            return "SAMPLE";
        }
    }
}
