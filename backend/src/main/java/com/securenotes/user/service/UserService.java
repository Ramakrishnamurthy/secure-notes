package com.securenotes.user.service;

import com.securenotes.common.exception.EmailAlreadyExistsException;
import com.securenotes.common.exception.ResourceNotFoundException;
import com.securenotes.user.entity.UserEntity;
import com.securenotes.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public UserEntity register(String email, String password) {
        email = normalizeEmail(email);

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException("Email already registered");
        }

        String hash = passwordEncoder.encode(password);

        try {
            return userRepository.saveAndFlush(new UserEntity(email, hash));
        } catch (DataIntegrityViolationException ex) {
            throw new EmailAlreadyExistsException("Email already registered");
        }
    }

    @Transactional(readOnly = true)
    public UserEntity authenticate(String email, String password) {
        email = normalizeEmail(email);

        UserEntity user = userRepository.findByEmail(email)
            .orElseThrow(() ->
                new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        return user;
    }

    @Transactional(readOnly = true)
    public UserEntity findById(UUID id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
