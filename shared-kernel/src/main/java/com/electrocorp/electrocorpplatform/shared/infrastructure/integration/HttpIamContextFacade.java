package com.electrocorp.electrocorpplatform.shared.infrastructure.integration;

import com.electrocorp.electrocorpplatform.shared.contracts.iam.IamContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.UserAccessSnapshot;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.UserEmailSnapshot;
import org.springframework.core.ParameterizedTypeReference;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Contrato de IAM resuelto por HTTP contra iam-service. El estado de acceso se guarda unos segundos en
 * memoria porque se consulta en cada peticion autenticada; un cambio de perfil se refleja al vencer ese plazo.
 */
public class HttpIamContextFacade implements IamContextFacade {

    private static final ParameterizedTypeReference<List<Long>> LONG_LIST = new ParameterizedTypeReference<>() {
    };

    private final InternalServiceClient client;
    private final Duration accessCacheTtl;
    private final Map<Long, CachedAccess> accessCache = new ConcurrentHashMap<>();

    public HttpIamContextFacade(InternalServiceClient client, Duration accessCacheTtl) {
        this.client = client;
        this.accessCacheTtl = accessCacheTtl;
    }

    @Override
    public Optional<UserAccessSnapshot> findUserAccess(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }
        CachedAccess cached = accessCache.get(userId);
        if (cached != null && cached.expiresAt().isAfter(Instant.now())) {
            return Optional.of(cached.access());
        }
        Optional<UserAccessSnapshot> access = client.find("/internal/v1/iam/users/{id}/access", UserAccessSnapshot.class, userId);
        access.ifPresentOrElse(
                value -> accessCache.put(userId, new CachedAccess(value, Instant.now().plus(accessCacheTtl))),
                () -> accessCache.remove(userId)
        );
        return access;
    }

    @Override
    public Optional<String> findUserEmail(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return client.find("/internal/v1/iam/users/{id}/email", UserEmailSnapshot.class, userId)
                .map(UserEmailSnapshot::email)
                .filter(email -> !email.isBlank());
    }

    @Override
    public List<Long> findActiveUserIds() {
        List<Long> ids = client.get("/internal/v1/iam/users/active-ids", LONG_LIST);
        return ids == null ? List.of() : ids;
    }

    private record CachedAccess(UserAccessSnapshot access, Instant expiresAt) {
    }
}
