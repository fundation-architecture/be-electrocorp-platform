package com.electrocorp.electrocorpplatform.shared.contracts.iam;

import java.util.List;
import java.util.Optional;

/**
 * Contrato de IAM para los demas servicios. Dentro de iam-service se resuelve contra la base iam_db;
 * en los otros servicios se resuelve por HTTP contra la API interna de iam-service.
 */
public interface IamContextFacade {

    Optional<UserAccessSnapshot> findUserAccess(Long userId);

    Optional<String> findUserEmail(Long userId);

    List<Long> findActiveUserIds();
}
