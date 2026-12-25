package com.realestate.presentation.api;

import com.realestate.domain.enums.InquiryStatus;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.EngagementDtos.ConversationDetailView;
import com.realestate.presentation.dto.EngagementDtos.CreateInquiryRequest;
import com.realestate.presentation.dto.EngagementDtos.InquiryView;
import com.realestate.presentation.dto.EngagementDtos.MessageView;
import com.realestate.presentation.dto.EngagementDtos.SendMessageRequest;
import com.realestate.presentation.dto.EngagementDtos.UpdateInquiryStatusRequest;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.engagement.InquiryService;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class InquiryAndConversationApiController {

    private final InquiryService inquiryService;

    public InquiryAndConversationApiController(InquiryService inquiryService) {
        this.inquiryService = inquiryService;
    }

    @PostMapping("/inquiries")
    public ResponseEntity<ApiResponse<InquiryView>> createInquiry(
            @AuthenticationPrincipal AuthenticatedUser buyer,
            @Valid @RequestBody CreateInquiryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Inquiry created", inquiryService.createInquiry(buyer.getUserId(), request)));
    }

    @GetMapping("/inquiries/my")
    public ResponseEntity<ApiResponse<PagedResponse<InquiryView>>> myInquiries(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) InquiryStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Inquiries retrieved",
                inquiryService.listMine(user.getUserId(), status, page, size)));
    }

    @GetMapping("/inquiries/{inquiryId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<InquiryView>> getInquiry(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID inquiryId) {
        return ResponseEntity.ok(ApiResponse.ok("Inquiry retrieved",
                inquiryService.getPermittedInquiry(user.getUserId(), user.getPermissions(), inquiryId)));
    }

    @PatchMapping("/inquiries/{inquiryId:[0-9a-fA-F\\-]{36}}/status")
    public ResponseEntity<ApiResponse<InquiryView>> updateStatus(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID inquiryId,
            @Valid @RequestBody UpdateInquiryStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Inquiry status updated",
                inquiryService.updateStatus(user.getUserId(), inquiryId, request.inquiryStatus())));
    }

    @GetMapping("/conversations")
    public ResponseEntity<ApiResponse<PagedResponse<InquiryView>>> listConversations(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Conversations retrieved",
                inquiryService.listMine(user.getUserId(), null, page, size)));
    }

    @GetMapping("/conversations/{conversationId:[0-9a-fA-F\\-]{36}}")
    public ResponseEntity<ApiResponse<ConversationDetailView>> getConversation(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID conversationId) {
        return ResponseEntity.ok(ApiResponse.ok("Conversation retrieved",
                inquiryService.getConversationDetail(user.getUserId(), conversationId)));
    }

    @GetMapping("/conversations/{conversationId:[0-9a-fA-F\\-]{36}}/messages")
    public ResponseEntity<ApiResponse<List<MessageView>>> getMessages(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID conversationId) {
        return ResponseEntity.ok(ApiResponse.ok("Messages retrieved",
                inquiryService.getConversationDetail(user.getUserId(), conversationId).messages()));
    }

    @PostMapping("/conversations/{conversationId:[0-9a-fA-F\\-]{36}}/messages")
    public ResponseEntity<ApiResponse<MessageView>> sendMessage(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID conversationId,
            @Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Message sent",
                        inquiryService.sendMessage(user.getUserId(), conversationId, request.content())));
    }

    @PatchMapping("/conversations/{conversationId:[0-9a-fA-F\\-]{36}}/messages/{messageId:[0-9a-fA-F\\-]{36}}/read")
    public ResponseEntity<ApiResponse<Void>> markRead(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID conversationId,
            @PathVariable UUID messageId) {
        inquiryService.markMessageRead(user.getUserId(), conversationId, messageId);
        return ResponseEntity.ok(ApiResponse.ok("Message marked read", null));
    }
}
