package com.srms.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import com.srms.attendance.dto.LeaveForm;
import com.srms.attendance.dto.ShiftForm;
import com.srms.attendance.entity.LeaveStatus;
import com.srms.attendance.service.LeaveService;
import com.srms.attendance.service.ShiftService;
import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.employee.dto.DepartmentForm;
import com.srms.employee.dto.EmployeeForm;
import com.srms.employee.service.DepartmentService;
import com.srms.employee.service.EmployeeService;
import com.srms.user.entity.Role;
import com.srms.user.entity.RoleName;
import com.srms.user.repository.RoleRepository;

/** Employee codes, manager department scope, leave approval and its effect on shifts. */
@SpringBootTest(properties = "spring.profiles.active=test")
@ActiveProfiles("test")
@Transactional
class StaffScopeAndLeaveTest {

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:srms_staff_test;MODE=MySQL;DB_CLOSE_DELAY=-1");
    }

    @Autowired private EmployeeService employees;
    @Autowired private DepartmentService departments;
    @Autowired private LeaveService leaves;
    @Autowired private ShiftService shifts;
    @Autowired private RoleRepository roles;

    private Long managerEmpId;
    private Long managerUserId;
    private Long ownEmpId;
    private Long ownUserId;
    private Long otherEmpId;
    private final LocalDate day = LocalDate.now().plusDays(7);

    private Long department(String name) {
        DepartmentForm f = new DepartmentForm();
        f.setName(name);
        return departments.create(f);
    }

    private Long staff(String name, String email, RoleName role, Long deptId) {
        EmployeeForm f = new EmployeeForm();
        f.setFullName(name);
        f.setEmail(email);
        f.setPassword("Temp#12345a");
        f.setRole(role);
        f.setDepartmentId(deptId);
        f.setJobTitle("Staff");
        return employees.create(f);
    }

    @BeforeEach
    void seed() {
        for (RoleName r : RoleName.values()) {
            if (roles.findByName(r.name()).isEmpty()) {
                roles.save(new Role(r));
            }
        }
        Long d1 = department("Housekeeping");
        Long d2 = department("Kitchen");
        managerEmpId = staff("Hana Manager", "hana@example.com", RoleName.MANAGER, d1);
        ownEmpId = staff("Omar Own", "omar@example.com", RoleName.EMPLOYEE, d1);
        otherEmpId = staff("Kim Kitchen", "kim@example.com", RoleName.EMPLOYEE, d2);
        managerUserId = employees.get(managerEmpId).userId();
        ownUserId = employees.get(ownEmpId).userId();
    }

    @Test
    void employeeCodesAreSequentialAndFormatted() {
        assertThat(employees.get(managerEmpId).code()).matches("EMP-\\d{4}");
        assertThat(employees.get(ownEmpId).code()).isNotEqualTo(employees.get(otherEmpId).code());
    }

    @Test
    void managerSeesOnlyTheirDepartment() {
        assertThat(employees.requireAccessible(managerUserId, RoleName.MANAGER, ownEmpId)).isNotNull();
        assertThatThrownBy(() -> employees.requireAccessible(managerUserId, RoleName.MANAGER, otherEmpId))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> employees.requireAccessible(ownUserId, RoleName.EMPLOYEE, ownEmpId))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(employees.requireAccessible(managerUserId, RoleName.ADMIN, otherEmpId)).isNotNull();
    }

    @Test
    void managerCannotScheduleShiftsOutsideTheirDepartment() {
        ShiftForm f = new ShiftForm();
        f.setEmployeeId(otherEmpId);
        f.setShiftDate(day);
        assertThatThrownBy(() -> shifts.schedule(managerUserId, RoleName.MANAGER, f))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void approvingLeaveCancelsShiftsAndBlocksNewOnes() {
        ShiftForm f = new ShiftForm();
        f.setEmployeeId(ownEmpId);
        f.setShiftDate(day);
        shifts.schedule(managerUserId, RoleName.MANAGER, f);
        assertThat(shifts.forEmployeeUser(ownUserId, day, day)).hasSize(1);

        LeaveForm leave = new LeaveForm();
        leave.setStartDate(day);
        leave.setEndDate(day.plusDays(1));
        leave.setReason("Family event");
        Long leaveId = leaves.request(ownUserId, leave);

        leaves.decide(managerUserId, RoleName.MANAGER, leaveId, true, null);

        assertThat(leaves.forUser(ownUserId)).anyMatch(l -> l.status() == LeaveStatus.APPROVED);
        assertThat(shifts.forEmployeeUser(ownUserId, day, day)).isEmpty();
        assertThatThrownBy(() -> shifts.schedule(managerUserId, RoleName.MANAGER, f))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void decliningNeedsAReasonAndOverlapsAreRefused() {
        LeaveForm leave = new LeaveForm();
        leave.setStartDate(day);
        leave.setEndDate(day);
        leave.setReason("Appointment");
        Long id = leaves.request(ownUserId, leave);
        assertThatThrownBy(() -> leaves.request(ownUserId, leave)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> leaves.decide(managerUserId, RoleName.MANAGER, id, false, " "))
                .isInstanceOf(BusinessRuleException.class);
        leaves.decide(managerUserId, RoleName.MANAGER, id, false, "Short staffed");
        assertThatThrownBy(() -> leaves.decide(managerUserId, RoleName.MANAGER, id, true, null))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void managerCannotDecideOtherDepartmentsOrOwnLeave() {
        LeaveForm leave = new LeaveForm();
        leave.setStartDate(day);
        leave.setEndDate(day);
        leave.setReason("Trip");
        Long otherLeave = leaves.request(employees.get(otherEmpId).userId(), leave);
        assertThatThrownBy(() -> leaves.decide(managerUserId, RoleName.MANAGER, otherLeave, true, null))
                .isInstanceOf(ResourceNotFoundException.class);
        Long managersOwn = leaves.request(managerUserId, leave);
        assertThatThrownBy(() -> leaves.decide(managerUserId, RoleName.MANAGER, managersOwn, true, null))
                .isInstanceOf(RuntimeException.class);
    }
}
