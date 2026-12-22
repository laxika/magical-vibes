package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CopperLonglegs;
import com.github.laxika.magicalvibes.cards.h.HexgoldSlash;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AdaptiveSporesinger.class, CopperLonglegs.class, HexgoldSlash.class, Plains.class})
class AdaptiveSporesingerTest extends BaseCardTest {

    private static final String BOOST = "Target creature gets +2/+2 and gains vigilance until end of turn";
    private static final String PROLIFERATE = "Proliferate";

    @Test
    @DisplayName("Target creature gets +2/+2 and vigilance until end of turn")
    void boostsAndGrantsVigilance() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new CopperLonglegs());

        enterSporesinger();
        chooseBoost(target.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, target, Keyword.VIGILANCE)).isTrue();

        harness.passUntil(TurnStep.CLEANUP);

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, target, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("The boost mode only targets creatures")
    void boostModeRejectsNonCreatureTarget() {
        UUID plainsId = harness.addToBattlefieldAndReturn(player2, new Plains()).getId();

        enterSporesinger();
        harness.handleListChoice(player1, BOOST);

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, plainsId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The proliferate mode adds a counter to a chosen permanent")
    void proliferates() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new CopperLonglegs());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        resolveProliferateMode();
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("The entering creature can be the target of its own boost mode")
    void canChooseTheEnteringCreatureAsTheBoostTarget() {
        enterSporesinger();
        UUID sporesingerId = harness.getPermanentId(player1, "Adaptive Sporesinger");
        chooseBoost(sporesingerId);
        harness.passBothPriorities();

        Permanent sporesinger = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getId().equals(sporesingerId))
                .findFirst().orElseThrow();
        assertThat(gqs.getEffectivePower(gd, sporesinger)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, sporesinger)).isEqualTo(4);
    }

    @Test
    @DisplayName("Proliferate can choose no permanents or players")
    void proliferateCanChooseNoPermanentsOrPlayers() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new CopperLonglegs());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.playerPoisonCounters.put(player2.getId(), 1);

        resolveProliferateMode();
        harness.handleMultiplePermanentsChosen(player1, List.of());

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerPoisonCounters.get(player2.getId())).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Proliferate adds one counter of every kind to each chosen permanent and player")
    void proliferateAddsEveryCounterKindToChosenPermanentsAndPlayers() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new CopperLonglegs());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        target.setCounterCount(CounterType.OIL, 2);
        gd.playerPoisonCounters.put(player2.getId(), 1);

        resolveProliferateMode();
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId(), player2.getId()));

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(target.getCounterCount(CounterType.OIL)).isEqualTo(3);
        assertThat(gd.playerPoisonCounters.get(player2.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Proliferate can choose a player who has only energy counters")
    void proliferateCanChooseAPlayerWithOnlyEnergyCounters() {
        gd.setPlayerEnergyCounters(player2.getId(), 2);

        resolveProliferateMode();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validPlayerIds()).contains(player2.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId()));

        assertThat(gd.playerEnergyCounters.get(player2.getId())).isEqualTo(3);
    }

    @Test
    @DisplayName("Proliferate with no counters in play finishes without a choice")
    void proliferateWithNoCountersFinishesWithoutASelection() {
        resolveProliferateMode();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Adaptive Sporesinger");
    }

    @Test
    @DisplayName("The boost still resolves after Adaptive Sporesinger dies in response")
    void boostResolvesAfterSourceDies() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new CopperLonglegs());
        enterSporesinger();
        chooseBoost(target.getId());

        slashSporesingerInResponse();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, target, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("The boost does nothing when its target dies in response")
    void boostDoesNothingWhenTargetDies() {
        Permanent other = harness.addToBattlefieldAndReturn(player1, new CopperLonglegs());
        enterSporesinger();
        chooseBoost(harness.getPermanentId(player1, "Adaptive Sporesinger"));

        slashSporesingerInResponse();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, other, Keyword.VIGILANCE)).isFalse();
    }

    private void slashSporesingerInResponse() {
        harness.setHand(player2, List.of(new HexgoldSlash()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, harness.getPermanentId(player1, "Adaptive Sporesinger"));
        harness.assertInGraveyard(player1, "Adaptive Sporesinger");
        assertThat(gd.stack).hasSize(1);
    }

    private void enterSporesinger() {
        harness.castFromHand(player1, new AdaptiveSporesinger(), "{2}{G}");
        harness.passBothPriorities();
    }

    private void chooseBoost(UUID targetId) {
        harness.handleListChoice(player1, BOOST);
        harness.handlePermanentChosen(player1, targetId);
    }

    private void resolveProliferateMode() {
        enterSporesinger();
        harness.handleListChoice(player1, PROLIFERATE);
        harness.passBothPriorities();
    }
}
