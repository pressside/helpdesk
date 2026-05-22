package com.helpdesk.ui;

import com.helpdesk.domain.entity.AppUser;
import com.helpdesk.domain.repository.AppUserRepository;
import com.helpdesk.security.JwtUtils;
import com.helpdesk.security.Role;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthUiController {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    public AuthUiController(AppUserRepository appUserRepository,
                            PasswordEncoder passwordEncoder,
                            JwtUtils jwtUtils) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email,
                        @RequestParam String password,
                        HttpServletResponse response,
                        RedirectAttributes redirectAttributes) {
        AppUser user = appUserRepository.findByEmail(email).orElse(null);

        if (user == null || user.getPassword() == null
                || !passwordEncoder.matches(password, user.getPassword())) {
            redirectAttributes.addFlashAttribute("error", "Невірний email або пароль");
            return "redirect:/login";
        }

        setJwtCookie(response, jwtUtils.generateToken(email, user.getRole().name()));
        return "redirect:/dashboard";
    }

    @PostMapping("/register")
    public String register(@RequestParam String email,
                           @RequestParam String password,
                           @RequestParam String confirmPassword,
                           HttpServletResponse response,
                           RedirectAttributes redirectAttributes) {
        if (!password.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("error", "Паролі не співпадають");
            return "redirect:/register";
        }
        if (password.length() < 6) {
            redirectAttributes.addFlashAttribute("error", "Пароль має бути не менше 6 символів");
            return "redirect:/register";
        }
        if (appUserRepository.findByEmail(email).isPresent()) {
            redirectAttributes.addFlashAttribute("error", "Email вже зайнятий");
            return "redirect:/register";
        }

        AppUser user = new AppUser(email, Role.USER);
        user.setPassword(passwordEncoder.encode(password));
        appUserRepository.save(user);

        setJwtCookie(response, jwtUtils.generateToken(email, Role.USER.name()));
        return "redirect:/dashboard";
    }

    @PostMapping("/logout")
    public String logout(HttpServletResponse response) {
        Cookie cookie = new Cookie("jwt", "");
        cookie.setMaxAge(0);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        response.addCookie(cookie);
        return "redirect:/login?logout";
    }

    private void setJwtCookie(HttpServletResponse response, String token) {
        Cookie cookie = new Cookie("jwt", token);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge((int) (jwtUtils.getExpirationMs() / 1000));
        response.addCookie(cookie);
    }
}
