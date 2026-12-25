package com.realestate.repository.landadmin;

import com.realestate.domain.entity.LandAdminCommunication;
import com.realestate.domain.enums.CommunicationChannel;
import com.realestate.domain.enums.CommunicationStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LandAdminCommunicationRepository {

    void insert(LandAdminCommunication communication);

    Optional<LandAdminCommunication> findById(UUID id);

    Optional<LandAdminCommunication> findByMessageIdHeader(String messageIdHeader);

    List<LandAdminCommunication> findByVerificationId(UUID verificationId,
                                                      String search,
                                                      CommunicationChannel channel,
                                                      CommunicationStatus status);

    List<LandAdminCommunication> findByThreadId(String threadId);
}
