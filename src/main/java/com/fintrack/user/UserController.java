package com.fintrack.user;

import com.fintrack.user.dto.ProfileUpdateRequest;
import com.fintrack.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService service;

    public UserController(UserService service) { this.service = service; }

    @PutMapping("/me")
    public UserResponse update(@Valid @RequestBody ProfileUpdateRequest request) {
        return service.update(request);
    }
}
