package com.srms.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.srms.auth.security.AppUserDetails;
import com.srms.auth.security.CustomUserDetailsService;
import com.srms.auth.service.AdminSeeder;
import com.srms.config.SecurityProperties;
import com.srms.employee.dto.EmployeeForm;
import com.srms.employee.entity.Department;
import com.srms.employee.repository.DepartmentRepository;
import com.srms.employee.service.EmployeeService;
import com.srms.user.entity.Role;
import com.srms.user.entity.RoleName;
import com.srms.user.entity.User;
import com.srms.user.repository.GuestRepository;
import com.srms.user.repository.RoleRepository;
import com.srms.user.repository.UserRepository;
import com.srms.user.service.UserService;

@SpringBootTest(properties = "spring.profiles.active=test")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class AuthFlowTest {

    private static final String PASSWORD = "Secret123";
    private static final String NEW_PASSWORD = "NewSecret456";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GuestRepository guestRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @BeforeEach
    void seedRoles() {
        for (RoleName roleName : RoleName.values()) {
            if (roleRepository.findByName(roleName.name()).isEmpty()) {
                roleRepository.save(new Role(roleName));
            }
        }
    }

    private User createUser(String email, RoleName role, boolean passwordChangeRequired) {
        return userService.createUser(
                "Test " + role.getLabel(),
                email,
                PASSWORD,
                role,
                passwordChangeRequired
        );
    }

    @Test
    void publicPagesAreAccessible() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
    }

    @Test
    void anonymousUserIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/guest/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mockMvc.perform(get("/account/password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void eachRoleSeesOnlyItsOwnDashboard() throws Exception {
        createUser("a@example.com", RoleName.ADMIN, false);
        createUser("g@example.com", RoleName.GUEST, false);

        Department department = departmentRepository.save(
                new Department("Test Department", "Department for dashboard tests"));

        EmployeeForm managerForm = new EmployeeForm();
        managerForm.setFullName("Test Manager");
        managerForm.setEmail("m@example.com");
        managerForm.setPassword(PASSWORD);
        managerForm.setRole(RoleName.MANAGER);
        managerForm.setDepartmentId(department.getId());
        managerForm.setJobTitle("Department Manager");
        managerForm.setHireDate(LocalDate.now());

        employeeService.create(managerForm);

        EmployeeForm employeeForm = new EmployeeForm();
        employeeForm.setFullName("Test Employee");
        employeeForm.setEmail("e@example.com");
        employeeForm.setPassword(PASSWORD);
        employeeForm.setRole(RoleName.EMPLOYEE);
        employeeForm.setDepartmentId(department.getId());
        employeeForm.setJobTitle("Resort Employee");
        employeeForm.setHireDate(LocalDate.now());

        employeeService.create(employeeForm);

        // These are test-only accounts. They should access dashboards directly.
        User managerUser = userRepository.findByEmailIgnoreCase("m@example.com").orElseThrow();
        managerUser.setPasswordChangeRequired(false);
        userRepository.save(managerUser);

        User employeeUser = userRepository.findByEmailIgnoreCase("e@example.com").orElseThrow();
        employeeUser.setPasswordChangeRequired(false);
        userRepository.save(employeeUser);

        AppUserDetails admin = userDetailsService.loadAppUser("a@example.com");
        AppUserDetails manager = userDetailsService.loadAppUser("m@example.com");
        AppUserDetails employee = userDetailsService.loadAppUser("e@example.com");
        AppUserDetails guest = userDetailsService.loadAppUser("g@example.com");

        mockMvc.perform(get("/admin/dashboard").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Admin dashboard")));

        mockMvc.perform(get("/manager/dashboard").with(user(manager)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/employee/dashboard").with(user(employee)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/guest/dashboard").with(user(guest)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/dashboard").with(user(guest)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/manager/dashboard").with(user(admin)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/guest/dashboard").with(user(employee)))
                .andExpect(status().isForbidden());
    }

    @Test
    void guestCanRegisterAndPasswordIsHashed() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "Amina Rahman")
                        .param("email", "Amina@Example.com")
                        .param("phone", "+880 1700 000000")
                        .param("password", PASSWORD)
                        .param("confirmPassword", PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        User saved = userRepository.findByEmailIgnoreCase("amina@example.com").orElseThrow();
        assertThat(saved.getRole().getName()).isEqualTo("GUEST");
        assertThat(saved.getEmail()).isEqualTo("amina@example.com");
        assertThat(saved.getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, saved.getPasswordHash())).isTrue();
        assertThat(guestRepository.findByUser_Id(saved.getId())).isPresent();
    }

    @Test
    void registrationCannotChooseARole() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "Sneaky User")
                        .param("email", "sneaky@example.com")
                        .param("phone", "01700000000")
                        .param("password", PASSWORD)
                        .param("confirmPassword", PASSWORD)
                        .param("role", "ADMIN")
                        .param("roleName", "ADMIN"))
                .andExpect(status().is3xxRedirection());

        User saved = userRepository.findByEmailIgnoreCase("sneaky@example.com").orElseThrow();
        assertThat(saved.getRole().getName()).isEqualTo("GUEST");
    }

    @Test
    void registrationWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/register")
                        .param("fullName", "No Token")
                        .param("email", "notoken@example.com")
                        .param("phone", "01700000000")
                        .param("password", PASSWORD)
                        .param("confirmPassword", PASSWORD))
                .andExpect(status().isForbidden());

        assertThat(userRepository.existsByEmailIgnoreCase("notoken@example.com")).isFalse();
    }

    @Test
    void weakPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "Weak Pass")
                        .param("email", "weak@example.com")
                        .param("phone", "01700000000")
                        .param("password", "short")
                        .param("confirmPassword", "short"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registrationForm", "password"));

        assertThat(userRepository.existsByEmailIgnoreCase("weak@example.com")).isFalse();
    }

    @Test
    void mismatchedConfirmationIsRejected() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "Mismatch User")
                        .param("email", "mismatch@example.com")
                        .param("phone", "01700000000")
                        .param("password", PASSWORD)
                        .param("confirmPassword", PASSWORD + "x"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registrationForm", "confirmPassword"));
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        createUser("taken@example.com", RoleName.GUEST, false);

        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "Second Person")
                        .param("email", "TAKEN@example.com")
                        .param("phone", "01700000000")
                        .param("password", PASSWORD)
                        .param("confirmPassword", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registrationForm", "email"));
    }

    @Test
    void loginRedirectsEachRoleToItsDashboard() throws Exception {
        createUser("guest@example.com", RoleName.GUEST, false);
        createUser("admin@example.com", RoleName.ADMIN, false);

        mockMvc.perform(formLogin("/login").user("email", "guest@example.com").password("password", PASSWORD))
                .andExpect(redirectedUrl("/guest/dashboard"));

        mockMvc.perform(formLogin("/login").user("email", "admin@example.com").password("password", PASSWORD))
                .andExpect(redirectedUrl("/admin/dashboard"));
    }

    @Test
    void loginIsCaseInsensitiveForEmail() throws Exception {
        createUser("guest@example.com", RoleName.GUEST, false);

        mockMvc.perform(formLogin("/login").user("email", "GUEST@Example.com").password("password", PASSWORD))
                .andExpect(redirectedUrl("/guest/dashboard"));
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameMessage() throws Exception {
        createUser("guest@example.com", RoleName.GUEST, false);

        mockMvc.perform(formLogin("/login").user("email", "guest@example.com").password("password", "Wrong1234"))
                .andExpect(redirectedUrl("/login?error"));

        mockMvc.perform(formLogin("/login").user("email", "nobody@example.com").password("password", "Wrong1234"))
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void accountIsLockedAfterFiveFailedAttempts() throws Exception {
        createUser("guest@example.com", RoleName.GUEST, false);

        for (int i = 0; i < 4; i++) {
            mockMvc.perform(formLogin("/login").user("email", "guest@example.com").password("password", "Wrong1234"))
                    .andExpect(redirectedUrl("/login?error"));
        }

        mockMvc.perform(formLogin("/login").user("email", "guest@example.com").password("password", "Wrong1234"))
                .andExpect(redirectedUrl("/login?locked"));

        mockMvc.perform(formLogin("/login").user("email", "guest@example.com").password("password", PASSWORD))
                .andExpect(redirectedUrl("/login?locked"));

        User locked = userRepository.findByEmailIgnoreCase("guest@example.com").orElseThrow();
        assertThat(locked.isLocked(LocalDateTime.now())).isTrue();
    }

    @Test
    void logoutRequiresPostAndRedirectsToLogin() throws Exception {
        mockMvc.perform(post("/logout").with(csrf()).with(user("g@example.com").roles("GUEST")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    void forcedPasswordChangeBlocksOtherPagesUntilDone() throws Exception {
        createUser("admin@example.com", RoleName.ADMIN, true);

        mockMvc.perform(formLogin("/login").user("email", "admin@example.com").password("password", PASSWORD))
                .andExpect(redirectedUrl("/account/password"));

        AppUserDetails admin = userDetailsService.loadAppUser("admin@example.com");

        mockMvc.perform(get("/admin/dashboard").with(user(admin)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account/password"));

        mockMvc.perform(get("/account/password").with(user(admin)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/account/password").with(csrf()).with(user(admin))
                        .param("currentPassword", PASSWORD)
                        .param("newPassword", NEW_PASSWORD)
                        .param("confirmPassword", NEW_PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));

        User updated = userRepository.findByEmailIgnoreCase("admin@example.com").orElseThrow();
        assertThat(updated.isPasswordChangeRequired()).isFalse();
        assertThat(passwordEncoder.matches(NEW_PASSWORD, updated.getPasswordHash())).isTrue();
    }

    @Test
    void passwordChangeRejectsWrongCurrentPassword() throws Exception {
        createUser("guest@example.com", RoleName.GUEST, false);
        AppUserDetails guest = userDetailsService.loadAppUser("guest@example.com");

        mockMvc.perform(post("/account/password").with(csrf()).with(user(guest))
                        .param("currentPassword", "NotMyPassword1")
                        .param("newPassword", NEW_PASSWORD)
                        .param("confirmPassword", NEW_PASSWORD))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("changePasswordForm", "currentPassword"));

        User unchanged = userRepository.findByEmailIgnoreCase("guest@example.com").orElseThrow();
        assertThat(passwordEncoder.matches(PASSWORD, unchanged.getPasswordHash())).isTrue();
    }

    @Test
    void adminSeederCreatesOneAdminWhoMustChangePassword() {
        SecurityProperties properties = new SecurityProperties(
                5, 15, new SecurityProperties.Admin("seed-admin@example.com", "SeedAdmin123", "Seed Admin"));

        AdminSeeder seeder = new AdminSeeder(userService, properties);
        seeder.run(null);
        seeder.run(null);

        List<User> admins = userRepository.findAll().stream()
                .filter(u -> u.getRole().getName().equals("ADMIN"))
                .toList();

        assertThat(admins).hasSize(1);
        assertThat(admins.get(0).isPasswordChangeRequired()).isTrue();
        assertThat(admins.get(0).getFullName()).isEqualTo("Seed Admin");
    }

    @Test
    void adminSeederDoesNothingWithoutConfiguration() {
        SecurityProperties properties = new SecurityProperties(
                5, 15, new SecurityProperties.Admin("", "", "Administrator"));

        new AdminSeeder(userService, properties).run(null);

        assertThat(userService.adminExists()).isFalse();
    }
}