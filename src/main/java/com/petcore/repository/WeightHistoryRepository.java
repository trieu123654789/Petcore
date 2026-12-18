package com.petcore.repository;

import com.petcore.entity.WeightHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WeightHistoryRepository extends JpaRepository<WeightHistory, Long> {
    List<WeightHistory> findByPetPetIdOrderByRecordedAtAsc(Long petId);
}
