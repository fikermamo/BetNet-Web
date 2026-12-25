package com.realestate.presentation.api;

import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.EngagementDtos.NotificationView;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.engagement.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationApiController {

    private final NotificationService notificationService;

    public NotificationApiController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<NotificationView>>> listMine(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Notifications retrieved",
                notificationService.listMine(user.getUserId(), unreadOnly, page, size)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("Unread notification count retrieved",
                Map.of("unreadCount", notificationService.countUnread(user.getUserId()))));
    }

    @PatchMapping("/{notificationId:[0-9a-fA-F\\-]{36}}/read")
    public ResponseEntity<ApiResponse<Void>> markRead(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID notificationId) {
        notificationService.markRead(user.getUserId(), notificationId);
        return ResponseEntity.ok(ApiResponse.ok("Notification marked read", null));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllRead(
            @AuthenticationPrincipal AuthenticatedUser user) {
        notificationService.markAllRead(user.getUserId());
        return ResponseEntity.ok(ApiResponse.ok("All notifications marked read", null));
    }
}
