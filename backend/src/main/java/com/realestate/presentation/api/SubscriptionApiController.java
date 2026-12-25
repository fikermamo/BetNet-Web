package com.realestate.presentation.api;

import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.CreateSubscriptionRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PlanView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.SubscriptionView;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.subscription.SubscriptionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/subscriptions")
public class SubscriptionApiController {

    private final SubscriptionService subscriptionService;

    public SubscriptionApiController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping("/plans")
    public ResponseEntity<ApiResponse<List<PlanView>>> listPlans() {
        return ResponseEntity.ok(ApiResponse.ok("Subscription plans retrieved", subscriptionService.listActivePlans()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SubscriptionView>> createSubscription(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @Valid @RequestBody CreateSubscriptionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Subscription request recorded",
                        subscriptionService.createSubscription(seller.getUserId(), request)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<SubscriptionView>> getCurrent(
            @AuthenticationPrincipal AuthenticatedUser seller) {
        return ResponseEntity.ok(ApiResponse.ok("Current subscription retrieved",
                subscriptionService.getCurrentSubscription(seller.getUserId())));
    }

    @GetMapping("/me/history")
    public ResponseEntity<ApiResponse<PagedResponse<SubscriptionView>>> getHistory(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Subscription history retrieved",
                subscriptionService.getMyHistory(seller.getUserId(), page, size)));
    }

    @PostMapping("/{subscriptionId:[0-9a-fA-F\\-]{36}}/renew")
    public ResponseEntity<ApiResponse<SubscriptionView>> renew(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID subscriptionId) {
        return ResponseEntity.ok(ApiResponse.ok("Renewal subscription initiated",
                subscriptionService.requestRenewal(seller.getUserId(), subscriptionId)));
    }

    @PostMapping("/{subscriptionId:[0-9a-fA-F\\-]{36}}/cancel")
    public ResponseEntity<ApiResponse<SubscriptionView>> cancel(
            @AuthenticationPrincipal AuthenticatedUser seller,
            @PathVariable UUID subscriptionId) {
        return ResponseEntity.ok(ApiResponse.ok("Subscription cancelled",
                subscriptionService.cancelSubscription(seller.getUserId(), subscriptionId)));
    }
}
