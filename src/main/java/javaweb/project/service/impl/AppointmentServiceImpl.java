package javaweb.project.service.impl;

import javaweb.project.dto.request.AppointmentRequest;
import javaweb.project.dto.response.AppointmentResponse;
import javaweb.project.entity.Appointment;
import javaweb.project.entity.User;
import javaweb.project.enums.AppointmentStatus;
import javaweb.project.enums.RoleEnum;
import javaweb.project.exception.ConflictException;
import javaweb.project.exception.ResourceNotFoundException;
import javaweb.project.repository.AppointmentRepository;
import javaweb.project.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentServiceImpl {

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;

    // ===== FR-06: Create appointment (AOP logs this via @AfterReturning) =====
    @Transactional
    public AppointmentResponse createAppointment(String patientUsername, AppointmentRequest request) {
        User patient = userRepository.findByUsername(patientUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        User doctor = userRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        if (doctor.getRole() != RoleEnum.DOCTOR) {
            throw new IllegalStateException("Selected user is not a doctor");
        }

        boolean conflict = appointmentRepository.existsConflict(
                doctor.getId(), request.getDate(), request.getTimeSlot(),
                List.of(AppointmentStatus.CANCELLED)
        );
        if (conflict) {
            throw new ConflictException("Doctor already has an appointment at this time slot");
        }

        Appointment appointment = Appointment.builder()
                .patient(patient)
                .doctor(doctor)
                .date(request.getDate())
                .timeSlot(request.getTimeSlot())
                .symptomDescription(request.getSymptomDescription())
                .status(AppointmentStatus.PENDING)
                .build();

        return mapToResponse(appointmentRepository.save(appointment));
    }

    // ===== FR-07: Patient view own appointments =====
    public Page<AppointmentResponse> getPatientAppointments(String username, int page, int size) {
        User patient = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return appointmentRepository.findByPatientId(patient.getId(), pageable)
                .map(this::mapToResponse);   // Stream API
    }

    // Doctor view appointments
    public Page<AppointmentResponse> getDoctorAppointments(String username, int page, int size) {
        User doctor = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return appointmentRepository.findByDoctorId(doctor.getId(), pageable)
                .map(this::mapToResponse);   // Stream API
    }

    // Admin view all
    public Page<AppointmentResponse> getAllAppointments(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return appointmentRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(this::mapToResponse);   // Stream API
    }

    // ===== FR-08: Approve / Reject (AOP logs this via @AfterReturning on updateStatus) =====
    @Transactional
    public AppointmentResponse updateStatus(Long appointmentId, AppointmentStatus newStatus) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found: " + appointmentId));

        validateStatusTransition(appointment.getStatus(), newStatus);
        appointment.setStatus(newStatus);
        return mapToResponse(appointmentRepository.save(appointment));
    }

    // ===== Patient cancel =====
    @Transactional
    public AppointmentResponse cancelAppointment(Long appointmentId, String patientUsername) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found: " + appointmentId));

        if (!appointment.getPatient().getUsername().equals(patientUsername)) {
            throw new IllegalStateException("Not authorized to cancel this appointment");
        }

        validateStatusTransition(appointment.getStatus(), AppointmentStatus.CANCELLED);
        appointment.setStatus(AppointmentStatus.CANCELLED);
        return mapToResponse(appointmentRepository.save(appointment));
    }

    private void validateStatusTransition(AppointmentStatus current, AppointmentStatus next) {
        switch (current) {
            case PENDING -> {
                if (next != AppointmentStatus.APPROVED && next != AppointmentStatus.CANCELLED)
                    throw new IllegalStateException("Invalid status transition: PENDING -> " + next);
            }
            case APPROVED -> {
                if (next != AppointmentStatus.COMPLETED && next != AppointmentStatus.CANCELLED)
                    throw new IllegalStateException("Invalid status transition: APPROVED -> " + next);
            }
            default -> throw new IllegalStateException("Cannot change status from: " + current);
        }
    }

    private AppointmentResponse mapToResponse(Appointment a) {
        return AppointmentResponse.builder()
                .id(a.getId())
                .patientId(a.getPatient().getId())
                .patientName(a.getPatient().getFullName())
                .doctorId(a.getDoctor().getId())
                .doctorName(a.getDoctor().getFullName())
                .date(a.getDate())
                .timeSlot(a.getTimeSlot())
                .status(a.getStatus())
                .symptomDescription(a.getSymptomDescription())
                .createdAt(a.getCreatedAt())
                .build();
    }
}