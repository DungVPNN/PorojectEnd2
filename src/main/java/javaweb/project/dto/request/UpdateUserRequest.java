package javaweb.project.dto.request;

import jakarta.validation.constraints.Email;
import javaweb.project.enums.RoleEnum;
import lombok.Data;

@Data
public class UpdateUserRequest {
    private String fullName;

    @Email(message = "Email invalid format")
    private String email;

    private String phone;

    private RoleEnum role;

    private Boolean isActive;
}