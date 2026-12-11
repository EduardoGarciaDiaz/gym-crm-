package com.epam.gym_crm.mappers;

import com.epam.gym_crm.dtos.TraineeProfileResponse;
import com.epam.gym_crm.dtos.TrainerProfileResponse;
import com.epam.gym_crm.dtos.TraineeTrainingResponse;
import com.epam.gym_crm.dtos.TrainerTrainingResponse;
import com.epam.gym_crm.entities.Trainee;
import com.epam.gym_crm.entities.Trainer;
import com.epam.gym_crm.entities.Training;
import com.epam.gym_crm.entities.TrainingType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProfileMapperTest {

    private final ProfileMapper mapper = new ProfileMapper();

    private Trainer trainer() {
        TrainingType yoga = new TrainingType("Yoga");
        yoga.setId(3L);
        Trainer t = new Trainer();
        t.setFirstName("Ana");
        t.setLastName("Torres");
        t.setUsername("Ana.Torres");
        t.setPassword("secret");
        t.setIsActive(true);
        t.setSpecialization(yoga);
        return t;
    }

    private Trainee trainee() {
        Trainee t = new Trainee();
        t.setFirstName("John");
        t.setLastName("Smith");
        t.setUsername("John.Smith");
        t.setPassword("secret");
        t.setIsActive(false);
        t.setDateOfBirth(LocalDate.of(2000, 1, 15));
        t.setAddress("Calle 1");
        return t;
    }

    @Test
    void toTraineeProfile_copiesFieldsAndTrainers_withoutPassword() {
        TraineeProfileResponse profile = mapper.toTraineeProfile(trainee(), List.of(trainer()));

        assertThat(profile.username()).isEqualTo("John.Smith");
        assertThat(profile.firstName()).isEqualTo("John");
        assertThat(profile.lastName()).isEqualTo("Smith");
        assertThat(profile.dateOfBirth()).isEqualTo(LocalDate.of(2000, 1, 15));
        assertThat(profile.address()).isEqualTo("Calle 1");
        assertThat(profile.isActive()).isFalse();
        assertThat(profile.trainers()).hasSize(1);
        assertThat(profile.trainers().get(0).username()).isEqualTo("Ana.Torres");
        assertThat(profile.trainers().get(0).specialization().id()).isEqualTo(3L);
        assertThat(profile.trainers().get(0).specialization().name()).isEqualTo("Yoga");
        assertThat(profile.toString()).doesNotContain("secret");
    }

    @Test
    void toTraineeProfile_noTrainers_returnsEmptyList() {
        assertThat(mapper.toTraineeProfile(trainee(), List.of()).trainers()).isEmpty();
    }

    @Test
    void toTrainerProfile_copiesFieldsAndTrainees() {
        TrainerProfileResponse profile = mapper.toTrainerProfile(trainer(), List.of(trainee()));

        assertThat(profile.username()).isEqualTo("Ana.Torres");
        assertThat(profile.specialization().name()).isEqualTo("Yoga");
        assertThat(profile.isActive()).isTrue();
        assertThat(profile.trainees()).hasSize(1);
        assertThat(profile.trainees().get(0).username()).isEqualTo("John.Smith");
        assertThat(profile.trainees().get(0).firstName()).isEqualTo("John");
    }

    @Test
    void toTrainerSummary_withoutSpecialization_hasNullSpecialization() {
        Trainer t = trainer();
        t.setSpecialization(null);

        assertThat(mapper.toTrainerSummary(t).specialization()).isNull();
    }

    @Test
    void toTraineeTraining_usesTrainerFullName() {
        Training training = new Training();
        training.setTrainer(trainer());
        training.setTrainee(trainee());
        training.setTrainingName("Morning Yoga");
        training.setTrainingType(new TrainingType("Yoga"));
        training.setTrainingDate(LocalDate.of(2026, 12, 1));
        training.setTrainingDuration(60);

        TraineeTrainingResponse response = mapper.toTraineeTraining(training);

        assertThat(response).isEqualTo(
                new TraineeTrainingResponse("Morning Yoga", LocalDate.of(2026, 12, 1), "Yoga", 60, "Ana Torres"));
    }

    @Test
    void toTrainerTraining_usesTraineeFullName() {
        Training training = new Training();
        training.setTrainer(trainer());
        training.setTrainee(trainee());
        training.setTrainingName("Morning Yoga");
        training.setTrainingType(new TrainingType("Yoga"));
        training.setTrainingDate(LocalDate.of(2026, 12, 1));
        training.setTrainingDuration(60);

        TrainerTrainingResponse response = mapper.toTrainerTraining(training);

        assertThat(response).isEqualTo(
                new TrainerTrainingResponse("Morning Yoga", LocalDate.of(2026, 12, 1), "Yoga", 60, "John Smith"));
    }

    @Test
    void toTrainingTypeResponses_keepsIdAndName() {
        TrainingType yoga = new TrainingType("Yoga");
        yoga.setId(2L);

        assertThat(mapper.toTrainingTypeResponses(List.of(yoga))).extracting("id", "name").containsExactly(
                org.assertj.core.groups.Tuple.tuple(2L, "Yoga"));
    }
}
