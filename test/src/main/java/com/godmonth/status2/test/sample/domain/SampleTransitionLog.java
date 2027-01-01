package com.godmonth.status2.test.sample.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;

/**
 * <p>业务方自己的跃迁记录表</p>
 *
 * @author shenyue
 */
@Setter
@Getter
@ToString
@Entity
public class SampleTransitionLog {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    private String typeRef;

    private String modelId;

    private String previousStatus;

    private String triggerName;

    private String nextStatus;

    private String remark;

    private Instant createTime;
}
