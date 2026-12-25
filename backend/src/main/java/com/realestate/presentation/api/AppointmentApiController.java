package com.realestate.presentation.api;

import com.realestate.domain.enums.AppointmentStatus;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.EngagementDtos.AppointmentView;
import com.realestate.presentation.dto.EngagementDtos.CreateAppointmentRequest;
import com.realestate.presentation.dto.EngagementDtos.RespondAppointmentRequest;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.engagement.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/v1/appointments")
public class AppointmentApiController {

    private final AppointmentService appointmentService;

    public AppointmentApiController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AppointmentView>> requestViewing(
            @AuthenticationPrincipal AuthenticatedUser buyer,
            @Valid @RequestBody CreateAppointmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Viewing appointment requested",
                        appointmentService.requestViewing(buyer.getUserId(), request)));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<PagedResponse<AppointmentView>>> myAppointments(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Appointments retrieved",
                appointmentService.listMine(user.getUserId(), status, page, size)));
    }

    @GetMapping("/{appointmentId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<AppointmentView>> getOne(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID appointmentId) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment retrieved",
                appointmentService.getPermitted(user.getUserId(), user.getPermissions(), appointmentId)));
    }

    @PatchMapping("/{appointmentId:[0-9a-fA-F\\-]{36}}/respond")
    public ResponseEntity<ApiResponse<AppointmentView>> respond(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID appointmentId,
            @Valid @RequestBody RespondAppointmentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment response saved",
                appointmentService.respond(seller.getUserId(), appointmentId, request)));
    }

    @PatchMapping("/{appointmentId:[0-9a-fA-F\\-]{36}}/cancel")
    public ResponseEntity<ApiResponse<AppointmentView>> cancel(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID appointmentId) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment cancelled",
                appointmentService.cancel(actor.getUserId(), appointmentId)));
    }

    @PatchMapping("/{appointmentId:[0-9a-fA-F\\-]{36}}/complete")
    public ResponseEntity<ApiResponse<AppointmentView>> complete(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @PathVariable UUID appointmentId) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment marked completed",
                appointmentService.complete(actor.getUserId(), appointmentId)));
    }
}
