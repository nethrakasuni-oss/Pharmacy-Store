package com.pharmacy.pharmacy.Service.Impl;

import com.pharmacy.pharmacy.Entity.User;
import com.pharmacy.pharmacy.Repository.UserRepository;
import com.pharmacy.pharmacy.Service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

// Service implementation for managing user-related business logic
@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    @Autowired
    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public User saveUser(User user) {

        if (user.getId() == null) {
            if (userRepository.findByUsername(user.getUsername()).isPresent()) {
                throw new IllegalStateException("Username '" + user.getUsername() + "' is already taken.");
            }
            if (userRepository.findByEmail(user.getEmail()).isPresent()) {
                throw new IllegalStateException("Email '" + user.getEmail() + "' is already in use.");
            }
        } else {
            userRepository.findByUsername(user.getUsername())
                    .filter(existingUser -> !existingUser.getId().equals(user.getId()))
                    .ifPresent(existingUser -> {
                        throw new IllegalStateException("Username '" + user.getUsername() + "' is already taken by another user.");
                    });
            userRepository.findByEmail(user.getEmail())
                    .filter(existingUser -> !existingUser.getId().equals(user.getId()))
                    .ifPresent(existingUser -> {
                        throw new IllegalStateException("Email '" + user.getEmail() + "' is already in use by another user.");
                    });
        }

        return userRepository.save(user);
    }






    @Override
    public Optional<User> findUserById(Integer id) {
        return userRepository.findById(id);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    @Override
    public List<User> findAllUsers() {
        return userRepository.findAll();
    }






    @Override
    public void deleteUser(Integer id) {
        userRepository.deleteById(id);
    }


    @Override
    @Transactional // Make this method transactional
    public void updateUserProfile(Integer userId, String newUsername, String newEmail, String newFirstName, String newLastName, String newPassword, String confirmPassword) {
        // 1. Fetch the existing user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));

        // 2. Validate and Update Username (if changed)
        if (newUsername != null && !newUsername.isBlank() && !newUsername.equals(user.getUsername())) {
            // Check for uniqueness conflict with *other* users
            userRepository.findByUsername(newUsername)
                    .filter(existingUser -> !existingUser.getId().equals(userId))
                    .ifPresent(existingUser -> {
                        throw new IllegalStateException("Username '" + newUsername + "' is already taken by another user.");
                    });
            user.setUsername(newUsername);
        }

        // 3. Validate and Update Email (if changed)
        if (newEmail != null && !newEmail.isBlank() && !newEmail.equals(user.getEmail())) {
            // Check for uniqueness conflict with *other* users
            userRepository.findByEmail(newEmail)
                    .filter(existingUser -> !existingUser.getId().equals(userId))
                    .ifPresent(existingUser -> {
                        throw new IllegalStateException("Email '" + newEmail + "' is already in use by another user.");
                    });
            user.setEmail(newEmail);
        }

        // 4. Update Names (simple update)
        if (newFirstName != null && !newFirstName.isBlank()) {
            user.setFirstName(newFirstName);
        }
        if (newLastName != null && !newLastName.isBlank()) {
            user.setLastName(newLastName);
        }

        // 5. Handle Password Update (if provided)
        boolean passwordProvided = newPassword != null && !newPassword.isBlank();
        boolean confirmationProvided = confirmPassword != null && !confirmPassword.isBlank();

        if (passwordProvided || confirmationProvided) {
            // If one is provided, the other must be too
            if (!passwordProvided) {
                throw new IllegalArgumentException("New password is required when confirming.");
            }
            if (!confirmationProvided) {
                throw new IllegalArgumentException("Password confirmation is required when setting a new password.");
            }
            // Check if passwords match
            if (!newPassword.equals(confirmPassword)) {
                throw new IllegalArgumentException("New password and confirmation password do not match.");
            }
            // Optional: Add password strength validation (length, complexity)
            if (newPassword.length() < 8) { // Example: minimum length
                throw new IllegalArgumentException("Password must be at least 8 characters long.");
            }


            user.setPassword(newPassword); // Saving plain text as per existing code
        }


        userRepository.save(user);
    }
}