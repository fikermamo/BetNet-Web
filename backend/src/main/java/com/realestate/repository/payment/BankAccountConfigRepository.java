package com.realestate.repository.payment;

import com.realestate.domain.entity.BankAccountConfig;

import java.util.Optional;

public interface BankAccountConfigRepository {

    Optional<BankAccountConfig> findLatest();

    Optional<BankAccountConfig> findActive();

    void upsert(BankAccountConfig config);
}
