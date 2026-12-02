package com.electrocorp.electrocorpplatform.iam.application.internal.facades;

import com.electrocorp.electrocorpplatform.iam.domain.model.aggregates.User;
import com.electrocorp.electrocorpplatform.iam.domain.repositories.UserRepository;
import com.electrocorp.electrocorpplatform.iam.domain.services.AccessProfilePolicyService;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.IamContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.UserAccessSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Implementacion local del contrato de IAM: resuelve el acceso y el correo de los usuarios contra iam_db.
 */
@Service
@RequiredArgsConstructor
public class IamContextFacadeImpl implements IamContextFacade {

    private final UserRepository userRepository;
    private final AccessProfilePolicyService accessProfilePolicyService;

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccessSnapshot> findUserAccess(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return userRepository.findById(userId).map(this::toSnapshot);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> findUserEmail(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return userRepository.findById(userId)
                .map(User::getEmail)
                .filter(email -> !email.isBlank());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> findActiveUserIds() {
        return userRepository.findAll().stream()
                .filter(User::isActive)
                .map(User::getId)
                .toList();
    }

    private UserAccessSnapshot toSnapshot(User user) {
        String profileName = user.getAccessProfile() != null ? user.getAccessProfile().getName() : null;
        return new UserAccessSnapshot(
                user.getId(),
                user.isActive(),
                profileName,
                accessProfilePolicyService.resolvePermissions(user.getAccessProfile())
        );
    }
}
