package com.epam.gym_crm.repositories;

import com.epam.gym_crm.entities.Trainer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ITrainerRepository extends JpaRepository<Trainer, Long> {
    boolean existsByUsername(String username);

    Optional<Trainer> findByUsername(String username);

    List<Trainer> findByUsernameIn(Collection<String> usernames);

    /** Trainers asignados al trainee (tabla trainee_trainer). */
    @Query("""
            select tr from Trainee te join te.trainers tr
            where te.username = :username
            order by tr.username
            """)
    List<Trainer> findTrainersOfTrainee(@Param("username") String username);

    /** Trainers activos que todavía no están asignados al trainee. */
    @Query("""
            select t from Trainer t
            where t.isActive = true
              and t.id not in (
                  select tr.id from Trainee te join te.trainers tr where te.username = :username
              )
            order by t.username
            """)
    List<Trainer> findActiveNotAssignedToTrainee(@Param("username") String username);
}
