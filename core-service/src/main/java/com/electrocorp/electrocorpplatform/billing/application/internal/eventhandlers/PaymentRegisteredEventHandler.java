package com.electrocorp.electrocorpplatform.billing.application.internal.eventhandlers;

import com.electrocorp.electrocorpplatform.billing.domain.model.events.PaymentRegisteredEvent;
import com.electrocorp.electrocorpplatform.shared.contracts.events.PaymentRegisteredIntegrationEvent;
import com.electrocorp.electrocorpplatform.shared.application.events.IntegrationEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class PaymentRegisteredEventHandler {

    private final IntegrationEventPublisher integrationEventPublisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(PaymentRegisteredEvent event) {
        integrationEventPublisher.publish(toIntegrationEvent(event));
    }

    private static PaymentRegisteredIntegrationEvent toIntegrationEvent(PaymentRegisteredEvent event) {
        return new PaymentRegisteredIntegrationEvent(
                event.userId(),
                event.paymentId(),
                event.amount(),
                event.occurredOn()
        );
    }
}
