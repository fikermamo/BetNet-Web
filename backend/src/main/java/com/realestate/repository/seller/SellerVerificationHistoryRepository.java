package com.realestate.repository.seller;

import com.realestate.domain.entity.SellerVerificationHistory;
import com.realestate.presentation.dto.SellerDtos.SellerVerificationHistoryView;

import java.util.List;
import java.util.UUID;

public interface SellerVerificationHistoryRepository {

    void insert(SellerVerificationHistory entry);

    List<SellerVerificationHistoryView> findBySellerId(UUID sellerId);
}
