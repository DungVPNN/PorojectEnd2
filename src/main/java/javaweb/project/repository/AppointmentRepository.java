package javaweb.project.repository;

import javaweb.project.entity.Appointment;
import javaweb.project.enums.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    Page<Appointment> findByPatientId(Long patientId, Pageable pageable);

    Page<Appointment> findByDoctorId(Long doctorId, Pageable pageable);

    @Query("SELECT COUNT(a) > 0 FROM Appointment a " +
            "WHERE a.doctor.id = :doctorId AND a.date = :date " +
            "AND a.timeSlot = :timeSlot " +
            "AND a.status NOT IN (:excludedStatuses)")
    boolean existsConflict(@Param("doctorId") Long doctorId,
                           @Param("date") LocalDate date,
                           @Param("timeSlot") String timeSlot,
                           @Param("excludedStatuses") List<AppointmentStatus> excludedStatuses);

    Page<Appointment> findAllByOrderByCreatedAtDesc(Pageable pageable);
}