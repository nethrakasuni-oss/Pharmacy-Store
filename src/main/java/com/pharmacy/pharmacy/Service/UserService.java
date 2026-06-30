package com.pharmacy.pharmacy.Service;

import com.pharmacy.pharmacy.Entity.User;
import java.util.List;
import java.util.Optional;

// Defines the contract for managing user accounts
public interface UserService {

    User saveUser(User user);


    Optional<User> findUserById(Integer id);

    Optional<User> findByUsername(String username);

    List<User> findAllUsers();


    void deleteUser(Integer id);

    void updateUserProfile(Integer userId, String newUsername, String newEmail, String newFirstName, String newLastName, String newPassword, String confirmPassword);
}