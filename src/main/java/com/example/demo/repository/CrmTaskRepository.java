
package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.demo.entity.CrmTask;

@Repository
public interface CrmTaskRepository extends JpaRepository<CrmTask, Long> {

    List<CrmTask> findByAssignedTo_IdOrderByDueDateAsc(Long userId);

    List<CrmTask> findByLead_IdOrderByDueDateAsc(Long leadId);

    List<CrmTask> findByStatusOrderByDueDateAsc(String status);
    long deleteByLead_Id(Long leadId);

}
