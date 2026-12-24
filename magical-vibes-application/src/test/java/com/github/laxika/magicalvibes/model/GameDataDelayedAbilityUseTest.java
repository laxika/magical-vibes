package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GameDataDelayedAbilityUseTest {

    private static final TriggeredAbility END_STEP_GAIN =
            new TriggeredAbility(Triggers.endStep(ActivePlayer.YOU), new GainLifeEffect(5));

    private UUID playerId;
    private GameData gameData;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test", playerId, "Player 1");
    }

    @Test
    @DisplayName("Using a one-time boon ends it; a two-time boon stays with one use left")
    void useEndsTheLastUseAndCountsDownTheOthers() {
        TemporaryGlobalTriggeredAbility oneTime = gameData.addDelayedAbility(boon(1));
        TemporaryGlobalTriggeredAbility twoTime = gameData.addDelayedAbility(boon(2));

        gameData.useDelayedAbility(oneTime);
        gameData.useDelayedAbility(twoTime);

        assertThat(gameData.temporaryGlobalTriggeredAbilities).singleElement()
                .extracting(TemporaryGlobalTriggeredAbility::uses).isEqualTo(1);
    }

    @Test
    @DisplayName("Abilities triggering together still see a delayed ability used meanwhile, which ends once all have")
    void triggeringTogetherHoldsUsesUntilAllHaveTriggered() {
        TemporaryGlobalTriggeredAbility boon = gameData.addDelayedAbility(boon(1));

        gameData.triggeringTogether(() -> {
            gameData.useDelayedAbility(boon);
            assertThat(gameData.temporaryGlobalTriggeredAbilities).containsExactly(boon);
        });

        assertThat(gameData.temporaryGlobalTriggeredAbilities).isEmpty();
    }

    @Test
    @DisplayName("A use held inside nested triggering waits for the outermost to finish")
    void nestedTriggeringTogetherHoldsUsesForTheOutermost() {
        TemporaryGlobalTriggeredAbility boon = gameData.addDelayedAbility(boon(1));

        gameData.triggeringTogether(() -> {
            gameData.triggeringTogether(() -> gameData.useDelayedAbility(boon));
            assertThat(gameData.temporaryGlobalTriggeredAbilities).containsExactly(boon);
        });

        assertThat(gameData.temporaryGlobalTriggeredAbilities).isEmpty();
    }

    @Test
    @DisplayName("Held uses still apply when triggering stops with an exception")
    void heldUsesApplyWhenTriggeringFails() {
        TemporaryGlobalTriggeredAbility boon = gameData.addDelayedAbility(boon(1));

        assertThatThrownBy(() -> gameData.triggeringTogether(() -> {
            gameData.useDelayedAbility(boon);
            throw new IllegalStateException("stop");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(gameData.temporaryGlobalTriggeredAbilities).isEmpty();
        TemporaryGlobalTriggeredAbility later = gameData.addDelayedAbility(boon(1));
        gameData.useDelayedAbility(later);
        assertThat(gameData.temporaryGlobalTriggeredAbilities).isEmpty();
    }

    private TemporaryGlobalTriggeredAbility boon(int uses) {
        return TemporaryGlobalTriggeredAbility.boon(playerId, new Card(), END_STEP_GAIN, null, uses);
    }
}
