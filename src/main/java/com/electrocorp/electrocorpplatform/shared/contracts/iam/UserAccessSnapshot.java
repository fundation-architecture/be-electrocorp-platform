package com.electrocorp.electrocorpplatform.shared.contracts.iam;

import java.util.Set;

/**
 * Estado de acceso de un usuario que IAM publica a los demas servicios: si la cuenta esta activa,
 * su perfil de acceso y los permisos que ese perfil otorga.
 */
public record UserAccessSnapshot(
        Long userId,
        boolean active,
        String accessProfile,
        Set<AccessPermission> permissions
) {
    public boolean hasPermission(AccessPermission permission) {
        return permissions != null && permissions.contains(permission);
    }
}
