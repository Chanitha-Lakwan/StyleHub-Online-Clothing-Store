package org.example.stylehub.profile;

import org.example.stylehub.user.User;
import org.example.stylehub.user.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/profile")
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/details")
    public ProfileResponse updateDetails(@Valid @RequestBody ProfileDetailsRequest request, HttpSession session) {
        Long userId = requireUserId(session);
        User updated = userService.updateProfile(userId, request.getFullName(), request.getEmail(), request.getPhoneNumber());
        return new ProfileResponse("Profile updated successfully.", UserProfileView.from(updated));
    }

    @PostMapping("/password")
    public ProfileResponse updatePassword(@Valid @RequestBody PasswordUpdateRequest request, HttpSession session) {
        Long userId = requireUserId(session);
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("New password and confirmation do not match.");
        }
        userService.updatePassword(userId, request.getCurrentPassword(), request.getNewPassword());
        return new ProfileResponse("Password updated successfully.", null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProfileResponse> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(new ProfileResponse(exception.getMessage(), null));
    }

    private Long requireUserId(HttpSession session) {
        Long userId = (Long) session.getAttribute("currentUserId");
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        }
        return userId;
    }
}


