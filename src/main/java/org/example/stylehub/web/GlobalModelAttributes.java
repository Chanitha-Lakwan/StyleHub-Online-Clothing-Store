package org.example.stylehub.web;

import org.example.stylehub.user.User;
import org.example.stylehub.user.UserService;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import jakarta.servlet.http.HttpSession;

@ControllerAdvice(assignableTypes = {PageController.class})
@Component
public class GlobalModelAttributes {

    private final UserService userService;

    public GlobalModelAttributes(UserService userService) {
        this.userService = userService;
    }

    @ModelAttribute("currentUser")
    public User populateCurrentUser(HttpSession session) {
        Long userId = (Long) session.getAttribute("currentUserId");
        if (userId == null) {
            return null;
        }
        return userService.findById(userId).orElse(null);
    }
}


