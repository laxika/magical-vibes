package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ActivatedAbilityTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 101})
    @DisplayName("An exact-X target count survives copies of the ability")
    void exactXTargetCountSurvivesAbilityCopies(int x) {
        ActivatedAbility ability = new ActivatedAbility(true, "{X}{U}",
                List.of(ReturnToHandEffect.target()), "Return X target creatures to their owners' hands.",
                TargetFilters.creature()).withExactXTargets();

        for (ActivatedAbility copy : List.of(ability, ability.withGrantSource(UUID.randomUUID()),
                ability.withMaxActivationsPerTurn(1))) {
            assertThat(copy.isXScaledTargets()).isTrue();
            assertThat(copy.getEffectiveMinTargets(x)).isEqualTo(x);
            assertThat(copy.getEffectiveMaxTargets(x)).isEqualTo(x);
        }
    }

    @Nested
    @DisplayName("permitsActivator — who may activate an ability")
    class PermitsActivator {

        private final UUID controller = UUID.randomUUID();
        private final UUID opponent = UUID.randomUUID();

        private ActivatedAbility ability() {
            return new ActivatedAbility(false, "{1}", List.of(), "{1}: ability");
        }

        @Test
        @DisplayName("An ability that says nothing lets only its source's controller activate it")
        void controllerOnlyByDefault() {
            assertThat(ability().permitsActivator(controller, controller, controller, null)).isTrue();
            assertThat(ability().permitsActivator(opponent, controller, controller, null)).isFalse();
        }

        @Test
        @DisplayName("An ability any player may activate lets every player activate it")
        void anyPlayer() {
            ActivatedAbility ability = ability().withActivatableByAnyPlayer();

            assertThat(ability.permitsActivator(controller, controller, controller, null)).isTrue();
            assertThat(ability.permitsActivator(opponent, controller, controller, null)).isTrue();
        }

        @Test
        @DisplayName("An ability only opponents may activate is barred to its source's controller")
        void onlyOpponents() {
            ActivatedAbility ability = ability().withActivatableByAnyPlayer().withActivatableOnlyByOpponents();

            assertThat(ability.permitsActivator(controller, controller, controller, null)).isFalse();
            assertThat(ability.permitsActivator(opponent, controller, controller, null)).isTrue();
        }

        @Test
        @DisplayName("An ability only the owner may activate follows ownership, not control")
        void onlyOwner() {
            ActivatedAbility ability = ability().withActivatableOnlyByOwner();

            assertThat(ability.permitsActivator(controller, controller, opponent, null)).isFalse();
            assertThat(ability.permitsActivator(opponent, controller, opponent, null)).isTrue();
        }

        @Test
        @DisplayName("An ability only the enchanted permanent's controller may activate is barred to everyone else")
        void onlyEnchantedPermanentController() {
            ActivatedAbility ability = ability().withActivatableByAnyPlayer()
                    .withActivatableOnlyByEnchantedPermanentController();

            assertThat(ability.permitsActivator(controller, controller, controller, opponent)).isFalse();
            assertThat(ability.permitsActivator(opponent, controller, controller, opponent)).isTrue();
            assertThat(ability.permitsActivator(opponent, controller, controller, null)).isFalse();
        }

        @Test
        @DisplayName("An ability only its granting player may activate is barred to everyone else")
        void onlyGrantingPlayer() {
            ActivatedAbility ability = ability().withActivatableOnlyByGrantingPlayer().withGrantingPlayer(opponent);

            assertThat(ability.permitsActivator(controller, controller, controller, null)).isFalse();
            assertThat(ability.permitsActivator(opponent, controller, controller, null)).isTrue();
        }
    }
}
