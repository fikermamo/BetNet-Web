package com.realestate.presentation.api;

import com.realestate.domain.entity.ContactMessage;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.engagement.ContactMessageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ContactApiController {

    public record ContactSubmitRequest(
            @NotBlank @Size(min = 2, max = 100) String name,
            @NotBlank @Size(max = 160) String email,
            @NotBlank @Size(min = 3, max = 140) String subject,
            @NotBlank @Size(min = 10, max = 2000) String message
    ) {
    }

    public record ContactAdminUpdateRequest(
            @NotBlank String status,
            @Size(max = 1000) String adminNote
    ) {
    }

    private final ContactMessageService contactMessageService;

    public ContactApiController(ContactMessageService contactMessageService) {
        this.contactMessageService = contactMessageService;
    }

    @PostMapping("/contact")
    public ResponseEntity<ApiResponse<ContactMessage>> submit(
            @AuthenticationPrincipal AuthenticatedUser viewer,
            @Valid @RequestBody ContactSubmitRequest req,
            HttpServletRequest httpRequest) {
        UUID userId = viewer == null ? null : viewer.getUserId();
        String clientIp = httpRequest.getRemoteAddr();
        String rateKey = (clientIp == null ? "unknown" : clientIp) + ":" + (req.email() == null ? "" : req.email().trim().toLowerCase());
        ContactMessage saved = contactMessageService.submit(
                userId, req.name(), req.email(), req.subject(), req.message(), rateKey);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Your message has been received. Our team will respond soon.", saved));
    }

    @GetMapping("/admin/contact-messages")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<ContactMessage>>> listForAdmin(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Contact messages retrieved",
                contactMessageService.listForAdmin(status, page, size)));
    }

    @PatchMapping("/admin/contact-messages/{id:[0-9a-fA-F\\-]{36}}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ContactMessage>> updateStatus(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID id,
            @Valid @RequestBody ContactAdminUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Contact message updated",
                contactMessageService.updateStatus(id, req.status(), req.adminNote(), admin.getUserId())));
    }
}
