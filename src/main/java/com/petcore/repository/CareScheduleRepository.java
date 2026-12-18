package com.petcore.repository;

import com.petcore.entity.CareSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface CareScheduleRepository extends JpaRepository<CareSchedule, Long> {
    List<CareSchedule> findByPetPetId(Long petId);
    List<CareSchedule> findByStatusAndScheduledDateBefore(String status, LocalDate date);
    List<CareSchedule> findByScheduledDateAndStatus(LocalDate date, String status);
}
