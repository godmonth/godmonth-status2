package com.godmonth.status2.test.sample.repo;

import com.godmonth.status2.test.sample.domain.SampleTransitionLog;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SampleTransitionLogRepository extends CrudRepository<SampleTransitionLog, Long> {

    List<SampleTransitionLog> findByModelIdOrderById(String modelId);

}
