package com.epam.gym_crm.repositories;

import com.epam.gym_crm.entities.Trainee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ITraineeRepository extends JpaRepository<Trainee, Long> {
    boolean existsByUsername(String username);

    Optional<Trainee> findByUsername(String username);

    long deleteByUsername(String username);

    /** Trainees que tienen asignado al trainer (tabla trainee_trainer). */
    @Query("""
            select te from Trainee te join te.trainers tr
            where tr.username = :username
            order by te.username
            """)
    List<Trainee> findTraineesOfTrainer(@Param("username") String username);
}
