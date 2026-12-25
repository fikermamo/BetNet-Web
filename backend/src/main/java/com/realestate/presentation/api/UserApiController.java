package com.realestate.presentation.api;

import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.AuthDtos.UserAccountView;
import com.realestate.presentation.dto.SellerDtos.SellerProfileRequest;
import com.realestate.presentation.dto.SellerDtos.SellerProfileView;
import com.realestate.presentation.dto.UserDtos.ChangePasswordRequest;
import com.realestate.presentation.dto.UserDtos.PublicUserView;
import com.realestate.presentation.dto.UserDtos.UpdateProfileRequest;
import com.realestate.security.AuthenticatedUser;
import com.realestate.security.MarketplaceUserDetailsService;
import com.realestate.service.seller.SellerService;
import com.realestate.service.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
public class UserApiController {

    private final UserService userService;
    private final SellerService sellerService;
    private final MarketplaceUserDetailsService userDetailsService;
    private final SecurityContextRepository securityContextRepository;

    public UserApiController(UserService userService,
                             SellerService sellerService,
                             MarketplaceUserDetailsService userDetailsService,
                             SecurityContextRepository securityContextRepository) {
        this.userService = userService;
        this.sellerService = sellerService;
        this.userDetailsService = userDetailsService;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserAccountView>> getMe(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("User profile retrieved", userService.getAccountView(user.getUserId())));
    }

    @PatchMapping("/me")
    public ResponseEntity<ApiResponse<UserAccountView>> updateMe(@AuthenticationPrincipal AuthenticatedUser user,
                                                                 @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", userService.updateProfile(user.getUserId(), request)));
    }

    @PostMapping("/me/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(@AuthenticationPrincipal AuthenticatedUser user,
                                                            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(user.getUserId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Password changed successfully"));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<PublicUserView>> getPublicUser(@PathVariable UUID userId) {
        return ResponseEntity.ok(ApiResponse.ok("Public profile", userService.getPublicProfile(userId)));
    }

    @PostMapping("/me/become-seller")
    public ResponseEntity<ApiResponse<UserAccountView>> becomeSeller(@AuthenticationPrincipal AuthenticatedUser user,
                                                                     HttpServletRequest request,
                                                                     HttpServletResponse response) {
        UserAccountView updated = userService.becomeSeller(user.getUserId());
        refreshSessionPrincipal(user, request, response);
        return ResponseEntity.ok(ApiResponse.ok("Seller role added to your account", updated));
    }

    @PostMapping("/me/seller-profile")
    public ResponseEntity<ApiResponse<SellerProfileView>> createSellerProfile(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody SellerProfileRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        SellerProfileView view = sellerService.createOrUpdateProfile(user.getUserId(), request);
        refreshSessionPrincipal(user, httpRequest, httpResponse);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Seller profile saved", view));
    }

    private void refreshSessionPrincipal(AuthenticatedUser current,
                                         HttpServletRequest request,
                                         HttpServletResponse response) {
        userDetailsService.refreshSessionPrincipal(current, securityContextRepository, request, response);
    }

    @GetMapping("/me/seller-profile")
    public ResponseEntity<ApiResponse<SellerProfileView>> getSellerProfile(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.ok("Seller profile retrieved", sellerService.getMyProfile(user.getUserId())));
    }

    @PatchMapping("/me/seller-profile")
    public ResponseEntity<ApiResponse<SellerProfileView>> updateSellerProfile(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody SellerProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Seller profile updated",
                sellerService.createOrUpdateProfile(user.getUserId(), request)));
    }
}
