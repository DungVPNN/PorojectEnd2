package javaweb.project.controller;

import javaweb.project.dto.response.ApiResponse;
import javaweb.project.dto.response.AppointmentResponse;
import javaweb.project.dto.response.MedicalRecordResponse;
import javaweb.project.enums.AppointmentStatus;
import javaweb.project.service.impl.AppointmentServiceImpl;
import javaweb.project.service.impl.MedicalRecordServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/doctor")
@PreAuthorize("hasRole('DOCTOR')")
@RequiredArgsConstructor
public class DoctorController {

    private final AppointmentServiceImpl appointmentService;
    private final MedicalRecordServiceImpl medicalRecordService;

    // View own appointments
    @GetMapping("/appointments")
    public ResponseEntity<ApiResponse<Page<AppointmentResponse>>> getMyAppointments(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Appointments retrieved",
                appointmentService.getDoctorAppointments(userDetails.getUsername(), page, size)));
    }

    // FR-08: Doctor approve / complete
    @PutMapping("/appointments/{id}/approve")
    public ResponseEntity<ApiResponse<AppointmentResponse>> approveAppointment(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Appointment approved",
                appointmentService.updateStatus(id, AppointmentStatus.APPROVED)));
    }

    @PutMapping("/appointments/{id}/complete")
    public ResponseEntity<ApiResponse<AppointmentResponse>> completeAppointment(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Appointment completed",
                appointmentService.updateStatus(id, AppointmentStatus.COMPLETED)));
    }

    // FR-09: Upload medical record to Cloudinary
    @PostMapping(value = "/records/upload", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<MedicalRecordResponse>> uploadRecord(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam Long patientId,
            @RequestParam(required = false) Long appointmentId,
            @RequestParam(required = false) String diagnosis,
            @RequestParam(required = false) String prescription,
            @RequestPart("file") MultipartFile file) {

        MedicalRecordResponse response = medicalRecordService.uploadRecord(
                userDetails.getUsername(), patientId, appointmentId,
                diagnosis, prescription, file);

        return ResponseEntity.ok(ApiResponse.success("Medical record uploaded", response));
    }

    // View patient records
    @GetMapping("/records/{patientId}")
    public ResponseEntity<ApiResponse<Page<MedicalRecordResponse>>> getPatientRecords(
            @PathVariable Long patientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Records retrieved",
                medicalRecordService.getRecordsByPatient(patientId, page, size)));
    }
}