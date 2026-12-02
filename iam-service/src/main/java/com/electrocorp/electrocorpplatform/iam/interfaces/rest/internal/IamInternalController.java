package com.electrocorp.electrocorpplatform.iam.interfaces.rest.internal;

import com.electrocorp.electrocorpplatform.shared.contracts.iam.IamContextFacade;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.UserAccessSnapshot;
import com.electrocorp.electrocorpplatform.shared.contracts.iam.UserEmailSnapshot;
import com.electrocorp.electrocorpplatform.shared.domain.exceptions.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API interna de IAM para los demas servicios. Solo es accesible dentro de la red de Docker:
 * el API Gateway no enruta /internal/**.
 */
@Hidden
@RestController
@RequestMapping("/internal/v1/iam/users")
@RequiredArgsConstructor
public class IamInternalController {

    private final IamContextFacade iamContextFacade;

    @GetMapping("/{userId}/access")
    public UserAccessSnapshot access(@PathVariable Long userId) {
        return iamContextFacade.findUserAccess(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    @GetMapping("/{userId}/email")
    public UserEmailSnapshot email(@PathVariable Long userId) {
        return iamContextFacade.findUserEmail(userId)
                .map(email -> new UserEmailSnapshot(userId, email))
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    @GetMapping("/active-ids")
    public List<Long> activeUserIds() {
        return iamContextFacade.findActiveUserIds();
    }
}
