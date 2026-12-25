package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Firestore;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.RoleName;
import com.realestate.repository.user.RoleRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestoreRoleRepository implements RoleRepository {

    private final Firestore firestore;

    public FirestoreRoleRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Set<RoleName> findRolesByUserId(UUID userId) {
        DocumentSnapshot doc = FirestoreSupport.await(
                firestore.collection(FirestoreUserRepository.COLLECTION).document(userId.toString()).get());
        if (!doc.exists()) {
            return EnumSet.noneOf(RoleName.class);
        }
        List<String> raw = (List<String>) doc.get("roles");
        Set<RoleName> result = EnumSet.noneOf(RoleName.class);
        if (raw != null) {
            for (String r : raw) {
                result.add(RoleName.valueOf(r));
            }
        }
        return result;
    }

    @Override
    public Set<AdminPermissionCode> findPermissionsByUserId(UUID userId) {
        Set<RoleName> roles = findRolesByUserId(userId);
        if (roles.contains(RoleName.ADMIN)) {
            return EnumSet.allOf(AdminPermissionCode.class);
        }
        return EnumSet.noneOf(AdminPermissionCode.class);
    }

    @Override
    public void assignRole(UUID userId, RoleName roleName, Instant assignedAt) {
        DocumentReference ref = firestore.collection(FirestoreUserRepository.COLLECTION).document(userId.toString());
        FirestoreSupport.await(ref.update("roles", FieldValue.arrayUnion(roleName.name())));
    }

    @Override
    public int removeRole(UUID userId, RoleName roleName) {
        DocumentReference ref = firestore.collection(FirestoreUserRepository.COLLECTION).document(userId.toString());
        Set<RoleName> current = findRolesByUserId(userId);
        if (!current.contains(roleName)) {
            return 0;
        }
        FirestoreSupport.await(ref.update("roles", FieldValue.arrayRemove(roleName.name())));
        return 1;
    }
}
