package javaweb.project.service.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import javaweb.project.dto.response.MedicalRecordResponse;
import javaweb.project.entity.Appointment;
import javaweb.project.entity.MedicalRecord;
import javaweb.project.entity.User;
import javaweb.project.exception.ResourceNotFoundException;
import javaweb.project.repository.AppointmentRepository;
import javaweb.project.repository.MedicalRecordRepository;
import javaweb.project.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class MedicalRecordServiceImpl {

    private final MedicalRecordRepository medicalRecordRepository;
    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final Cloudinary cloudinary;

    // ===== FR-09: Upload Medical Record (AOP logs this via @AfterReturning) =====
    @Transactional
    public MedicalRecordResponse uploadRecord(
            String doctorUsername,
            Long patientId,
            Long appointmentId,
            String diagnosis,
            String prescription,
            MultipartFile file
    ) {
        // Validate file
        if (file == null || file.isEmpty()) {
            throw new IllegalStateException("File is required");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new IllegalStateException("File size exceeds 10MB limit");
        }

        User doctor = userRepository.findByUsername(doctorUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        User patient = userRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + patientId));

        Appointment appointment = appointmentId != null
                ? appointmentRepository.findById(appointmentId).orElse(null)
                : null;

        // Upload to Cloudinary
        String secureUrl;
        try {
            Map uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                    "folder", "hospital/medical-records",
                    "resource_type", "auto"
            ));
            secureUrl = (String) uploadResult.get("secure_url");
        } catch (IOException e) {
            log.error("Cloudinary upload failed: {}", e.getMessage());
            throw new RuntimeException("Cloud storage service unavailable: " + e.getMessage());
        }

        MedicalRecord record = MedicalRecord.builder()
                .doctor(doctor)
                .patient(patient)
                .appointment(appointment)
                .fileUrl(secureUrl)
                .fileName(file.getOriginalFilename())
                .diagnosis(diagnosis)
                .prescription(prescription)
                .build();

        return mapToResponse(medicalRecordRepository.save(record));
    }

    // ===== Get records by patient (Doctor / Admin) =====
    public Page<MedicalRecordResponse> getRecordsByPatient(Long patientId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return medicalRecordRepository.findByPatientId(patientId, pageable)
                .map(this::mapToResponse);   // Stream API
    }

    // ===== Patient view own records =====
    public Page<MedicalRecordResponse> getMyRecords(String username, int page, int size) {
        User patient = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return medicalRecordRepository.findByPatientId(patient.getId(), pageable)
                .map(this::mapToResponse);   // Stream API
    }

    private MedicalRecordResponse mapToResponse(MedicalRecord r) {
        return MedicalRecordResponse.builder()
                .id(r.getId())
                .patientId(r.getPatient().getId())
                .patientName(r.getPatient().getFullName())
                .doctorId(r.getDoctor().getId())
                .doctorName(r.getDoctor().getFullName())
                .fileUrl(r.getFileUrl())
                .fileName(r.getFileName())
                .diagnosis(r.getDiagnosis())
                .prescription(r.getPrescription())
                .createdAt(r.getCreatedAt())
                .build();
    }
}