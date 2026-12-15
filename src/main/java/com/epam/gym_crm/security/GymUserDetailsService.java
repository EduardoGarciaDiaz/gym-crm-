package com.epam.gym_crm.security;

import com.epam.gym_crm.entities.User;
import com.epam.gym_crm.repositories.ITraineeRepository;
import com.epam.gym_crm.repositories.IUserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Le dice a Spring Security cómo cargar un usuario (contraseña con hash y rol) desde la base de datos. */
@Service
public class GymUserDetailsService implements UserDetailsService {

    private final IUserRepository userRepository;
    private final ITraineeRepository traineeRepository;

    public GymUserDetailsService(IUserRepository userRepository, ITraineeRepository traineeRepository) {
        this.userRepository = userRepository;
        this.traineeRepository = traineeRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        Role role = traineeRepository.findByUsername(username).isPresent() ? Role.TRAINEE : Role.TRAINER;
        return org.springframework.security.core.userdetails.User.withUsername(user.getUsername())
                .password(user.getPassword())
                .authorities(role.authority())
                .build();
    }
}
