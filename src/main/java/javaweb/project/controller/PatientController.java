package javaweb.project.controller;

import jakarta.validation.Valid;
import javaweb.project.dto.request.AppointmentRequest;
import javaweb.project.dto.response.ApiResponse;
import javaweb.project.dto.response.AppointmentResponse;
import javaweb.project.dto.response.MedicalRecordResponse;
import javaweb.project.service.impl.AppointmentServiceImpl;
import javaweb.project.service.impl.MedicalRecordServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/patient")
@PreAuthorize("hasRole('PATIENT')")
@RequiredArgsConstructor
public class PatientController {

    private final AppointmentServiceImpl appointmentService;
    private final MedicalRecordServiceImpl medicalRecordService;

    // FR-06: Book appointment
    @PostMapping("/appointments")
    public ResponseEntity<ApiResponse<AppointmentResponse>> createAppointment(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody AppointmentRequest request) {
        AppointmentResponse response = appointmentService.createAppointment(
                userDetails.getUsername(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Appointment created", response));
    }

    // FR-07: View own appointment history
    @GetMapping("/appointments")
    public ResponseEntity<ApiResponse<Page<AppointmentResponse>>> getMyAppointments(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Appointments retrieved",
                appointmentService.getPatientAppointments(userDetails.getUsername(), page, size)));
    }

    // Cancel appointment
    @PutMapping("/appointments/{id}/cancel")
    public ResponseEntity<ApiResponse<AppointmentResponse>> cancelAppointment(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Appointment cancelled",
                appointmentService.cancelAppointment(id, userDetails.getUsername())));
    }

    // View own medical records
    @GetMapping("/records")
    public ResponseEntity<ApiResponse<Page<MedicalRecordResponse>>> getMyRecords(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Records retrieved",
                medicalRecordService.getMyRecords(userDetails.getUsername(), page, size)));
    }
}