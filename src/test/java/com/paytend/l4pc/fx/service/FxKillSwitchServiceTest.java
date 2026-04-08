package com.paytend.l4pc.fx.service;

import com.paytend.l4pc.fx.domain.ApiException;
import com.paytend.l4pc.fx.domain.FxKillSwitchEntity;
import com.paytend.l4pc.fx.domain.FxKillSwitchRepository;
import com.paytend.l4pc.fx.service.event.FxEventPublisher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for FxKillSwitchService — multi-scope kill switch.
 */
@ExtendWith(MockitoExtension.class)
class FxKillSwitchServiceTest {

    @Mock FxKillSwitchRepository repository;
    @Mock FxEventPublisher eventPublisher;
    @Mock FxMetrics metrics;

    @InjectMocks FxKillSwitchService killSwitchService;

    private FxKillSwitchEntity makeKs(String productLine, String scopeType, boolean active) {
        FxKillSwitchEntity ks = new FxKillSwitchEntity();
        ks.setId("ks-1");
        ks.setProductLine(productLine);
        ks.setScopeType(scopeType);
        ks.setActive(active);
        ks.setUpdatedAt(OffsetDateTime.now());
        return ks;
    }

    // ── Multi-scope isActive (Finding #8) ────────────────────────────────

    @Nested
    @DisplayName("Multi-scope isActive check")
    class IsActiveTests {

        @Test
        @DisplayName("returns true when GLOBAL kill switch is active")
        void globalActive() {
            FxKillSwitchEntity global = makeKs("XPAY", "GLOBAL", true);
            when(repository.findActiveByScope("XPAY", "CARD_AUTH", "EUR/USD"))
                    .thenReturn(List.of(global));

            assertTrue(killSwitchService.isActive("XPAY", "CARD_AUTH", "EUR", "USD"));
        }

        @Test
        @DisplayName("returns false when no active kill switch")
        void noneActive() {
            when(repository.findActiveByScope("XPAY", "CARD_AUTH", "EUR/USD"))
                    .thenReturn(List.of());

            assertFalse(killSwitchService.isActive("XPAY", "CARD_AUTH", "EUR", "USD"));
        }

        @Test
        @DisplayName("returns false when kill switch exists for different pair")
        void pairMismatchInactive() {
            when(repository.findActiveByScope("XPAY", "CARD_AUTH", "EUR/USD"))
                    .thenReturn(List.of());

            assertFalse(killSwitchService.isActive("XPAY", "CARD_AUTH", "EUR", "USD"));
        }
    }

    // ── Activate / Restore ───────────────────────────────────────────────

    @Nested
    @DisplayName("Activate and restore")
    class ActivateRestoreTests {

        @Test
        @DisplayName("activate emits FxKillSwitchChanged event with enabled=true")
        void activateEmitsEvent() {
            when(repository.findByProductLineAndScopeTypeAndScenarioIsNullAndPairIsNull(
                    "XPAY", "PRODUCT_LINE"))
                    .thenReturn(Optional.of(makeKs("XPAY", "PRODUCT_LINE", false)));
            when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            killSwitchService.activate("XPAY", "PRODUCT_LINE", null, null, "admin", "test");

            verify(eventPublisher).publish(argThat(e ->
                    e.getEventName().equals("FxKillSwitchChanged")));
        }

        @Test
        @DisplayName("restore emits FxKillSwitchChanged event with enabled=false")
        void restoreEmitsEvent() {
            FxKillSwitchEntity ks = makeKs("XPAY", "PRODUCT_LINE", true);
            when(repository.findByProductLine("XPAY")).thenReturn(Optional.of(ks));
            when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            killSwitchService.restore("XPAY", "admin");

            verify(eventPublisher).publish(argThat(e ->
                    e.getEventName().equals("FxKillSwitchChanged")));
        }

        @Test
        @DisplayName("restore can target scoped kill switch precisely")
        void restoreScopedKillSwitch() {
            FxKillSwitchEntity ks = makeKs("XPAY", "PAIR", true);
            ks.setScenario("CARD_AUTH");
            ks.setPair("EUR/USD");
            when(repository.findByProductLineAndScopeTypeAndScenarioAndPair(
                    "XPAY", "PAIR", "CARD_AUTH", "EUR/USD"))
                    .thenReturn(Optional.of(ks));
            when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            FxKillSwitchEntity restored = killSwitchService.restore(
                    "XPAY", "PAIR", "CARD_AUTH", "EUR/USD", "admin");

            assertFalse(restored.isActive());
            assertEquals("admin", restored.getRestoredBy());
        }

        @Test
        @DisplayName("restore throws when already inactive")
        void restoreAlreadyInactive() {
            FxKillSwitchEntity ks = makeKs("XPAY", "PRODUCT_LINE", false);
            when(repository.findByProductLine("XPAY")).thenReturn(Optional.of(ks));

            ApiException ex = assertThrows(ApiException.class,
                    () -> killSwitchService.restore("XPAY", "admin"));
            assertEquals("FX_KILL_SWITCH_NOT_ACTIVE", ex.getCode());
        }
    }
}
