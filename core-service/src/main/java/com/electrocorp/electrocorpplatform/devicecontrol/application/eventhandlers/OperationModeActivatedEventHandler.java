package com.electrocorp.electrocorpplatform.devicecontrol.application.eventhandlers;

import com.electrocorp.electrocorpplatform.devicecontrol.domain.model.events.OperationModeActivatedEvent;
import com.electrocorp.electrocorpplatform.shared.contracts.events.OperationModeActivatedIntegrationEvent;
import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class OperationModeActivatedEventHandler {

    private final IntegrationEventPublisher integrationEventPublisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(OperationModeActivatedEvent event) {
        integrationEventPublisher.publish(toIntegrationEvent(event));
    }

    private static OperationModeActivatedIntegrationEvent toIntegrationEvent(OperationModeActivatedEvent event) {
        return new OperationModeActivatedIntegrationEvent(
                event.userId(),
                event.modeId(),
                event.modeName(),
                event.evidence(),
                event.explanation(),
                event.recommendedAction(),
                event.occurredOn()
        );
    }
}
