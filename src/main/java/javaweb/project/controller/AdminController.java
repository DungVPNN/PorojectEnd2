package javaweb.project.controller;

import jakarta.validation.Valid;
import javaweb.project.dto.request.UpdateUserRequest;
import javaweb.project.dto.response.ApiResponse;
import javaweb.project.dto.response.AppointmentResponse;
import javaweb.project.dto.response.UserResponse;
import javaweb.project.enums.AppointmentStatus;
import javaweb.project.enums.RoleEnum;
import javaweb.project.service.impl.AppointmentServiceImpl;
import javaweb.project.service.impl.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final AppointmentServiceImpl appointmentService;

    // ===== FR-05: User management =====

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<Page<UserResponse>>> getAllUsers(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
                ApiResponse.success("Users retrieved", userService.getAllUsers(search, page, size)));
    }

    @GetMapping("/users/role/{role}")
    public ResponseEntity<ApiResponse<Page<UserResponse>>> getUsersByRole(
            @PathVariable RoleEnum role,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
                ApiResponse.success("Users retrieved", userService.getUsersByRole(role, search, page, size)));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("User retrieved", userService.getUserById(id)));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(ApiResponse.success("User updated", userService.updateUser(id, request)));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<ApiResponse<Void>> deactivateUser(@PathVariable Long id) {
        userService.deactivateUser(id);
        return ResponseEntity.ok(ApiResponse.success("User deactivated"));
    }

    // ===== FR-08: Appointment management =====

    @GetMapping("/appointments")
    public ResponseEntity<ApiResponse<Page<AppointmentResponse>>> getAllAppointments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
                ApiResponse.success("Appointments retrieved", appointmentService.getAllAppointments(page, size)));
    }

    @PutMapping("/appointments/{id}/approve")
    public ResponseEntity<ApiResponse<AppointmentResponse>> approveAppointment(@PathVariable Long id) {
        return ResponseEntity.ok(
                ApiResponse.success("Appointment approved",
                        appointmentService.updateStatus(id, AppointmentStatus.APPROVED)));
    }

    @PutMapping("/appointments/{id}/reject")
    public ResponseEntity<ApiResponse<AppointmentResponse>> rejectAppointment(@PathVariable Long id) {
        return ResponseEntity.ok(
                ApiResponse.success("Appointment cancelled",
                        appointmentService.updateStatus(id, AppointmentStatus.CANCELLED)));
    }

    @PutMapping("/appointments/{id}/complete")
    public ResponseEntity<ApiResponse<AppointmentResponse>> completeAppointment(@PathVariable Long id) {
        return ResponseEntity.ok(
                ApiResponse.success("Appointment completed",
                        appointmentService.updateStatus(id, AppointmentStatus.COMPLETED)));
    }
}