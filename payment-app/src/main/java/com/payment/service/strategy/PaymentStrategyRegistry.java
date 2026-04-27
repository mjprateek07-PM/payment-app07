package com.payment.service.strategy;

import com.payment.entity.Transaction.PaymentMethod;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * COMPOSITION (Strategy Registry)
 * ────────────────────────────────
 * This class COMPOSES multiple PaymentStrategy implementations into a
 * single lookup map, keyed by PaymentMethod enum.
 *
 * Spring auto-injects ALL beans implementing PaymentStrategy into the
 * List<PaymentStrategy> constructor parameter — zero manual wiring.
 *
 * Instead of:
 *   if (method == UPI) new UpiStrategy().execute(...)
 *   else if (method == CARD) new CardStrategy().execute(...)
 *   ...
 *
 * We get:
 *   registry.get(method).execute(transaction)   ← O(1), open/closed
 *
 * Adding a new payment method = add a new @Component class. Done.
 */
@Slf4j
@Component
public class PaymentStrategyRegistry {

    private final Map<PaymentMethod, PaymentStrategy> strategyMap;

    public PaymentStrategyRegistry(List<PaymentStrategy> strategies) {
        strategyMap = new EnumMap<>(PaymentMethod.class);

        for (PaymentStrategy strategy : strategies) {
            PaymentMethod method = PaymentMethod.valueOf(strategy.getMethodName().toUpperCase());
            strategyMap.put(method, strategy);
            log.info("Registered payment strategy: {} → {}", method, strategy.getClass().getSimpleName());
        }
    }

    /**
     * Returns the strategy for the given payment method.
     *
     * @throws IllegalArgumentException if no strategy is registered
     */
    public PaymentStrategy getStrategy(PaymentMethod method) {
        PaymentStrategy strategy = strategyMap.get(method);
        if (strategy == null) {
            throw new IllegalArgumentException(
                    "No payment strategy registered for method: " + method);
        }
        return strategy;
    }
}
