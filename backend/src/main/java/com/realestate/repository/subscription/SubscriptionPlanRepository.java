package com.realestate.repository.subscription;

import com.realestate.domain.entity.SubscriptionPlan;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionPlanRepository {

    List<SubscriptionPlan> findAllActive();

    List<SubscriptionPlan> findAll();

    Optional<SubscriptionPlan> findById(UUID id);

    Optional<SubscriptionPlan> findDefaultFreePlan();

    void insert(SubscriptionPlan plan);

    void update(SubscriptionPlan plan);
}
