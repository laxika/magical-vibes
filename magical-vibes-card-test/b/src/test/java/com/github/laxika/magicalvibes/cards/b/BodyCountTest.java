package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.e.EvolutionSage;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BodyCount.class, Forest.class, EvolutionSage.class})
class BodyCountTest extends BaseCardTest {

    @Test
    @DisplayName("Draws one card for each creature that died under your control this turn")
    void drawsForControllerCreatureDeaths() {
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 2);
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of(new BodyCount()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore - 1 + 2);
    }

    @Test
    @DisplayName("Does not draw for creatures that died under an opponent's control")
    void onlyCountsControllerCreatureDeaths() {
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 3);
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of(new BodyCount()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore - 1);
    }

    @Test
    @DisplayName("Spectacle casts Body Count for {B} after an opponent loses life")
    void spectacleUsesAlternateCost() {
        LifeHistoryFixtures.lostLife(gd, player2.getId(), 1);
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 1);
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of(new BodyCount()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Spectacle is unavailable when no opponent has lost life")
    void spectacleRequiresOpponentLifeLoss() {
        harness.setHand(player1, List.of(new BodyCount()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Counts creatures that die after casting but before resolution")
    void countsDeathsAtResolution() {
        var creature = harness.addToBattlefieldAndReturn(player1, new EvolutionSage());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of(new BodyCount()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castInstant(player1, 0);
        creature.setMarkedDamage(2);
        harness.runStateBasedActions();
        harness.assertInGraveyard(player1, "Evolution Sage");
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Losing life yourself does not enable spectacle")
    void controllerLifeLossDoesNotEnableSpectacle() {
        LifeHistoryFixtures.lostLife(gd, player1.getId(), 3);
        harness.setHand(player1, List.of(new BodyCount()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can pay the normal cost even when spectacle is available")
    void normalCostRemainsOptionalWithSpectacle() {
        LifeHistoryFixtures.lostLife(gd, player2.getId(), 1);
        harness.setHand(player1, List.of(new BodyCount()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.assertInGraveyard(player1, "Body Count");
    }
}
