package com.electrocorp.electrocorpplatform.iam.interfaces.rest.resources;

import com.electrocorp.electrocorpplatform.shared.contracts.iam.AccessPermission;

import java.util.Set;

public record AccessProfileResource(
        Long id,
        String name,
        String description,
        Set<AccessPermission> permissions
) {
}
