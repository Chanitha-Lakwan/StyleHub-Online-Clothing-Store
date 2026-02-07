package org.example.stylehub.auth;

import org.example.stylehub.user.User;
import org.example.stylehub.user.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String loginPage(Model model) {
        if (!model.containsAttribute("signinForm")) {
            model.addAttribute("signinForm", new SigninRequest());
        }
        if (!model.containsAttribute("signupForm")) {
            model.addAttribute("signupForm", new SignupRequest());
        }
        return "login";
    }

    @PostMapping("/signin")
    public String signin(@Valid @ModelAttribute("signinForm") SigninRequest request,
                         BindingResult bindingResult,
                         RedirectAttributes redirectAttributes,
                         HttpSession session) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("signinForm", request);
            redirectAttributes.addFlashAttribute("signinErrors", bindingResult);
            redirectAttributes.addFlashAttribute("activeTab", "signin");
            return "redirect:/auth/login";
        }

        User user = userService.authenticate(request.getEmail(), request.getPassword());
        if (user == null) {
            redirectAttributes.addFlashAttribute("signinErrorMessage", "Invalid email or password.");
            redirectAttributes.addFlashAttribute("activeTab", "signin");
            return "redirect:/auth/login";
        }

        session.setAttribute("currentUserId", user.getId());
        redirectAttributes.addFlashAttribute("successMessage", "Welcome back, " + user.getFullName() + "!");
        redirectAttributes.addFlashAttribute("activeTab", "signin");
        boolean isAdminEmail = user.getEmail() != null && user.getEmail().toLowerCase().contains("stylehub.com");
        return isAdminEmail ? "redirect:/admin/dashboard" : "redirect:/";
    }

    @PostMapping("/logout")
    @ResponseBody
    public ResponseEntity<Void> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok().build();
    }

    @PostMapping("/signup")
    public String signup(@Valid @ModelAttribute("signupForm") SignupRequest request,
                         BindingResult bindingResult,
                         RedirectAttributes redirectAttributes) {

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match.");
        }

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("signupForm", request);
            redirectAttributes.addFlashAttribute("signupErrors", bindingResult);
            redirectAttributes.addFlashAttribute("activeTab", "signup");
            return "redirect:/auth/login";
        }

        try {
            userService.registerUser(request.getFullName(), request.getEmail(), request.getPassword());
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("signupErrorMessage", ex.getMessage());
            redirectAttributes.addFlashAttribute("signupForm", request);
            redirectAttributes.addFlashAttribute("activeTab", "signup");
            return "redirect:/auth/login";
        }

        redirectAttributes.addFlashAttribute("successMessage", "Account created! Please sign in.");
        redirectAttributes.addFlashAttribute("activeTab", "signin");
        return "redirect:/auth/login";
    }
}

