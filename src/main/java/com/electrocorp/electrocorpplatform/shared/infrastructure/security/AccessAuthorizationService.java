package com.electrocorp.electrocorpplatform.shared.infrastructure.security;

import com.electrocorp.electrocorpplatform.shared.contracts.iam.AccessPermission;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.IamContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.UserAccessSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

/**
 * Autoriza la peticion actual con el estado de acceso que publica IAM (cuenta activa y permisos del perfil).
 * Cada servicio lo usa en sus controladores; el estado se obtiene con {@link IamContextFacade}.
 */
@Service
@RequiredArgsConstructor
public class AccessAuthorizationService {

    private final CurrentUserProvider currentUserProvider;
    private final IamContextFacade iamContextFacade;

    public Long requireActiveUser() {
        Long userId = currentUserProvider.getCurrentUserId();
        findActiveCurrentUser(userId);
        return userId;
    }

    public Long requirePermission(AccessPermission permission) {
        Long userId = currentUserProvider.getCurrentUserId();
        UserAccessSnapshot user = findActiveCurrentUser(userId);

        if (!user.hasPermission(permission)) {
            throw new AccessDeniedException("Current user does not have permission: " + permission.name());
        }

        return userId;
    }

    public Long requireSelfOrPermission(Long targetUserId, AccessPermission permission) {
        Long userId = currentUserProvider.getCurrentUserId();
        UserAccessSnapshot user = findActiveCurrentUser(userId);

        if (userId.equals(targetUserId)) {
            return userId;
        }

        if (!user.hasPermission(permission)) {
            throw new AccessDeniedException("Current user cannot access another user account.");
        }

        return userId;
    }

    private UserAccessSnapshot findActiveCurrentUser(Long userId) {
        UserAccessSnapshot user = iamContextFacade.findUserAccess(userId)
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found."));

        if (!user.active()) {
            throw new AccessDeniedException("Authenticated user is inactive.");
        }

        return user;
    }
}
