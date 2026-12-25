package com.realestate.presentation.api;

import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.AuthDtos.ForgotPasswordRequest;
import com.realestate.presentation.dto.AuthDtos.LoginRequest;
import com.realestate.presentation.dto.AuthDtos.RegisterRequest;
import com.realestate.presentation.dto.AuthDtos.RegistrationResultView;
import com.realestate.presentation.dto.AuthDtos.ResendVerificationRequest;
import com.realestate.presentation.dto.AuthDtos.ResetPasswordRequest;
import com.realestate.presentation.dto.AuthDtos.UserAccountView;
import com.realestate.presentation.dto.AuthDtos.VerifyEmailRequest;
import com.realestate.security.AuthRateLimiter;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.auth.AuthService;
import com.realestate.service.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthApiController {

    private final AuthService authService;
    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final AuthRateLimiter rateLimiter;

    public AuthApiController(AuthService authService,
                             UserService userService,
                             AuthenticationManager authenticationManager,
                             SecurityContextRepository securityContextRepository,
                             AuthRateLimiter rateLimiter) {
        this.authService = authService;
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.rateLimiter = rateLimiter;
    }

    @GetMapping("/csrf")
    public ResponseEntity<ApiResponse<Map<String, String>>> csrf(CsrfToken token) {
        return ResponseEntity.ok(ApiResponse.ok("CSRF token issued",
                Map.of("headerName", token.getHeaderName(), "token", token.getToken())));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegistrationResultView>> register(@Valid @RequestBody RegisterRequest request,
                                                                        HttpServletRequest httpRequest) {
        rateLimiter.checkAndRecord("register", httpRequest.getRemoteAddr(), 10, Duration.ofMinutes(15));
        RegistrationResultView created = authService.registerWithVerification(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Account created. Verify your email address to activate sign-in.", created));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<UserAccountView>> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        UserAccountView verified = authService.verifyEmail(request.token());
        return ResponseEntity.ok(ApiResponse.ok("Email verified. You may now sign in.", verified));
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<ApiResponse<Map<String, String>>> resendVerification(
            @Valid @RequestBody ResendVerificationRequest request,
            HttpServletRequest httpRequest) {
        rateLimiter.checkAndRecord("resend-verify", httpRequest.getRemoteAddr(), 8, Duration.ofMinutes(15));
        String devToken = authService.resendEmailVerification(request.identifier());
        Map<String, String> data = devToken != null ? Map.of("devVerificationToken", devToken) : Map.of();
        return ResponseEntity.ok(ApiResponse.ok(
                "If that account awaits verification, a fresh verification token has been issued.", data));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<UserAccountView>> login(@Valid @RequestBody LoginRequest request,
                                                              HttpServletRequest httpRequest,
                                                              HttpServletResponse httpResponse) {
        String key = httpRequest.getRemoteAddr() + "|" + request.identifier().trim().toLowerCase();
        rateLimiter.checkAndRecord("login", key, 10, Duration.ofMinutes(5));

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.identifier().trim(), request.password()));

        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
        return ResponseEntity.ok(ApiResponse.ok("Authenticated", userService.getAccountView(principal.getUserId())));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok(ApiResponse.ok("Logged out successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserAccountView>> me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(ApiResponse.ok("Authenticated account", userService.getAccountView(principal.getUserId())));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request,
                                                            HttpServletRequest httpRequest) {
        rateLimiter.checkAndRecord("forgot-password", httpRequest.getRemoteAddr(), 8, Duration.ofMinutes(15));
        authService.requestPasswordReset(request.identifier());
        return ResponseEntity.ok(ApiResponse.ok(
                "If an account matches that identifier, password reset instructions have been issued."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.token(), request.newPassword());
        return ResponseEntity.ok(ApiResponse.ok("Password updated successfully"));
    }
}
