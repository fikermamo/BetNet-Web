package com.realestate.repository.landadmin;

import com.realestate.domain.entity.LandAdminOffice;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LandAdminOfficeRepository {

    void insert(LandAdminOffice office);

    void update(LandAdminOffice office);

    Optional<LandAdminOffice> findById(UUID id);

    List<LandAdminOffice> findAll(String search, boolean activeOnly);
}
