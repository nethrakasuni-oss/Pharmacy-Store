package com.pharmacy.pharmacy.Controller;

import com.pharmacy.pharmacy.Entity.Enums.Role;
import com.pharmacy.pharmacy.Entity.User;
import com.pharmacy.pharmacy.Service.UserService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

// Handles user registration, login, logout, and admin-level user management
@Controller
public class UserController {

    private final UserService userService;

    @Autowired
    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Route for the main landing page
    @GetMapping("/")
    public String showLandingPage() {
        return "index";
    }

    // Handles user registration

    @GetMapping("/register")
    public String showRegistrationForm(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }



    @PostMapping("/api/register")
    @ResponseBody
    public String registerUserApi(@RequestBody User user) {
        try {
            if (user.getRole() == null) {
                user.setRole(Role.CUSTOMER);
            }
            userService.saveUser(user);
            return "User registered successfully: " + user.getUsername();
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    @PostMapping("/register")
    public String registerUser(@ModelAttribute("user") User user, Model model) {
        try {
            user.setRole(Role.CUSTOMER);

            userService.saveUser(user);
            return "redirect:/login?registered";
        } catch (IllegalStateException e) {
            model.addAttribute("registrationError", e.getMessage());
            model.addAttribute("user", user);
            return "register";
        }
    }


    // Handles manual user login

    @GetMapping("/login")
    public String showLoginForm() {
        return "login";
    }



    @PostMapping("/login")
    public String manualLogin(@RequestParam("username") String username,
                              @RequestParam("password") String password,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {

        User user = userService.findByUsername(username).orElse(null);

        if (user != null && user.getPassword().equals(password)) {

            session.setAttribute("loggedInUserId", user.getId());
            session.setAttribute("loggedInUserRole", user.getRole().name());
            session.removeAttribute("loggedInUser");


            switch (user.getRole()) {
                case DELIVERY_PERSONAL:
                    return "redirect:/delivery/queue";
                case DOCTOR:
                case PHARMACIST:
                case CUSTOMER:
                default:
                    return "redirect:/products/list";
            }

        } else {
            redirectAttributes.addFlashAttribute("loginError", "Invalid username or password.");
            return "redirect:/login";
        }
    }

    // Handles manual user logout

    @PostMapping("/logout")
    public String manualLogout(HttpSession session) {

        session.invalidate();

        return "redirect:/login?logout";
    }

    // Handles admin-specific user registration
    @GetMapping("/admin/register")
    public String showAdminRegistrationForm(Model model) {

        if (!model.containsAttribute("user")) {
            model.addAttribute("user", new User());
        }

        model.addAttribute("allRoles", Role.values());
        return "admin/register-form";
    }




    @PostMapping("/admin/register")
    public String adminRegisterUser(@ModelAttribute("user") User user,
                                    RedirectAttributes redirectAttributes) {
        try {

            userService.saveUser(user);
            redirectAttributes.addFlashAttribute("successMessage", "User '" + user.getUsername() + "' created successfully with role: " + user.getRole());
            return "redirect:/admin/register";

        } catch (IllegalStateException e) {

            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("user", user);
            return "redirect:/admin/register";
        } catch (Exception e) {

            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred: " + e.getMessage());
            redirectAttributes.addFlashAttribute("user", user);
            return "redirect:/admin/register";
        }
    }


    // Handles admin-level user management (list, edit, update)
    private User getCurrentUser(HttpSession session) {
        Object userIdAttribute = session.getAttribute("loggedInUserId");
        if (userIdAttribute == null || !(userIdAttribute instanceof Integer)) {
            throw new RuntimeException("User not authenticated.");
        }
        Integer userId = (Integer) userIdAttribute;
        return userService.findUserById(userId)
                .orElseThrow(() -> new RuntimeException("Logged-in user is missing from database."));
    }


    private void checkAdminAccess(HttpSession session) throws AccessDeniedException {
        User currentUser = getCurrentUser(session);
        if (currentUser.getRole() != Role.DOCTOR) {
            throw new AccessDeniedException("Access denied. Admin role required.");
        }
    }


    @GetMapping("/admin/users")
    public String listUsers(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        try {
            checkAdminAccess(session);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/login";
        }

        List<User> users = userService.findAllUsers();
        model.addAttribute("users", users);
        return "admin/user-list";
    }


    @GetMapping("/admin/users/edit/{id}")
    public String showEditUserForm(@PathVariable Integer id, Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        try {
            checkAdminAccess(session);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/login";
        }

        User user = userService.findUserById(id)
                .orElse(null);

        if (user == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "User not found with ID: " + id);
            return "redirect:/admin/users";
        }

        model.addAttribute("user", user);
        model.addAttribute("allRoles", Role.values());
        return "admin/user-edit-form";
    }


    @PostMapping("/admin/users/update")
    public String updateUser(@ModelAttribute("user") User userFormData,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        try {
            checkAdminAccess(session);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/login";
        }

        try {

            User existingUser = userService.findUserById(userFormData.getId())
                    .orElseThrow(() -> new RuntimeException("User not found for update."));


            existingUser.setUsername(userFormData.getUsername());
            existingUser.setEmail(userFormData.getEmail());
            existingUser.setFirstName(userFormData.getFirstName());
            existingUser.setLastName(userFormData.getLastName());
            existingUser.setRole(userFormData.getRole());


            userService.saveUser(existingUser);
            redirectAttributes.addFlashAttribute("successMessage", "User '" + existingUser.getUsername() + "' updated successfully.");

        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/users/edit/" + userFormData.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating user: " + e.getMessage());
            return "redirect:/admin/users/edit/" + userFormData.getId();
        }

        return "redirect:/admin/users";
    }
}