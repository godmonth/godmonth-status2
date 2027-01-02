package com.godmonth.status2.builder.executor;

import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * <p></p >
 *
 * @author shenyue
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import({OrderExecutorBeanDefinitionRegistrar.class})
@Order
public @interface OrderExecutor {

    String beanName();

    /**
     * 默认下根据类型获得
     *
     * @return
     */
    String stateMachineAnalysisRef() default "";

    /**
     * 默认同级package下
     *
     * @return
     */
    String[] advancerBasePackages() default {};

    /**
     * 默认同级package下
     *
     * @return
     */
    String[] entryBasePackages() default {};

    /**
     * 默认根据类型获得
     *
     * @return
     */
    String transactionOperationsRef() default "";

    /**
     * EntityManager或者EntityManagerFactory的beanName,默认根据类型获得.
     * 必须和transactionOperationsRef属于同一个数据源
     *
     * @return
     */
    String entityManagerRef() default "";

    /**
     * 保存跃迁记录的beanName,类型是Merger&lt;TransitionRecord&lt;ID&gt;&gt;,和跃迁在同一个事务内执行.
     * ID必须和模型的主键类型一致,不一致时启动不报错,第一次跃迁才抛异常并回滚.
     * 默认不记录
     *
     * @return
     */
    String transitionRecordMergerRef() default "";

    /**
     * 状态机器定义资源路径
     *
     * @return
     */
    String stateMachineDefinitionResource();

    /**
     * 线程池beanName
     *
     * @return
     */
    String threadPoolRef() default "";
}
