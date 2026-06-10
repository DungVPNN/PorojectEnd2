package javaweb.project.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
@Slf4j
public class LoggingAspect {

    // ===== POINTCUTS =====

    @Pointcut("execution(* javaweb.project.service.impl.*.*(..))")
    public void serviceLayer() {}

    @Pointcut("execution(* javaweb.project.controller.*.*(..))")
    public void controllerLayer() {}

    // ===== AROUND: log execution time for all service methods =====

    @Around("serviceLayer()")
    public Object logServiceExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();
        String methodName = joinPoint.getSignature().toShortString();

        try {
            Object result = joinPoint.proceed();
            long elapsed = System.currentTimeMillis() - start;
            log.info("[SERVICE] {} executed in {}ms", methodName, elapsed);
            return result;
        } catch (Throwable ex) {
            long elapsed = System.currentTimeMillis() - start;
            log.error("[SERVICE] {} failed after {}ms with error: {}", methodName, elapsed, ex.getMessage());
            throw ex;
        }
    }

    // ===== AFTER RETURNING: Appointment created =====

    @AfterReturning(
            pointcut = "execution(* javaweb.project.service.impl.AppointmentServiceImpl.createAppointment(..))",
            returning = "result"
    )
    public void logAfterAppointmentCreated(JoinPoint joinPoint, Object result) {
        String currentUser = getCurrentUsername();
        log.info("[AUDIT] Patient '{}' created appointment. Result: {}", currentUser, result);
    }

    // ===== AFTER THROWING: Log all service exceptions =====

    @AfterThrowing(
            pointcut = "serviceLayer()",
            throwing = "ex"
    )
    public void logAfterThrowing(JoinPoint joinPoint, Throwable ex) {
        String currentUser = getCurrentUsername();
        log.error("[AUDIT] Exception in {} | User: {} | Args: {} | Error: {}",
                joinPoint.getSignature().toShortString(),
                currentUser,
                Arrays.toString(joinPoint.getArgs()),
                ex.getMessage());
    }

    // ===== BEFORE: Log incoming controller requests =====

    @Before("controllerLayer()")
    public void logControllerRequest(JoinPoint joinPoint) {
        String currentUser = getCurrentUsername();
        log.debug("[REQUEST] {} | User: {} | Args: {}",
                joinPoint.getSignature().toShortString(),
                currentUser,
                Arrays.toString(joinPoint.getArgs()));
    }

    // ===== AFTER RETURNING: Medical record uploaded =====

    @AfterReturning(
            pointcut = "execution(* javaweb.project.service.impl.MedicalRecordServiceImpl.uploadRecord(..))",
            returning = "result"
    )
    public void logAfterRecordUploaded(JoinPoint joinPoint, Object result) {
        String currentUser = getCurrentUsername();
        log.info("[AUDIT] Doctor '{}' uploaded medical record. Result: {}", currentUser, result);
    }

    // ===== AFTER RETURNING: Appointment status changed =====

    @AfterReturning(
            pointcut = "execution(* javaweb.project.service.impl.AppointmentServiceImpl.updateStatus(..))",
            returning = "result"
    )
    public void logAfterStatusChange(JoinPoint joinPoint, Object result) {
        String currentUser = getCurrentUsername();
        Object[] args = joinPoint.getArgs();
        log.info("[AUDIT] User '{}' changed appointment [ID: {}] status to '{}'",
                currentUser, args.length > 0 ? args[0] : "?", args.length > 1 ? args[1] : "?");
    }

    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "anonymous";
    }
}