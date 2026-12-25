package com.realestate.repository.agreement;

import com.realestate.domain.entity.AgreementAcceptance;
import com.realestate.domain.entity.CommissionAgreement;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AgreementRepository {

    void saveAgreement(CommissionAgreement agreement);

    Optional<CommissionAgreement> findAgreementById(UUID id);

    Optional<CommissionAgreement> findCurrentPublishedByType(String agreementType);

    List<CommissionAgreement> findVersionsByType(String agreementType);

    void saveAcceptance(AgreementAcceptance acceptance);

    Optional<AgreementAcceptance> findAcceptance(UUID userId, String agreementType, String agreementVersion);

    List<AgreementAcceptance> findAcceptancesByUser(UUID userId);

    List<AgreementAcceptance> findAcceptancesByType(String agreementType);
}
