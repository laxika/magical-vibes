package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BlindWithAnger;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AkkiAvalanchers.class, BlindWithAnger.class, Forest.class})
class AkkiAvalanchersTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing a land gives +2/+0")
    void sacrificeLandBoosts() {
        Permanent akki = harness.addToBattlefieldAndReturn(player1, new AkkiAvalanchers());
        harness.addToBattlefield(player1, new Forest());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Forest");
        assertThat(gqs.getEffectivePower(gd, akki)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, akki)).isEqualTo(1);
    }

    @Test
    @DisplayName("Controller chooses which land to sacrifice")
    void choosesLandToSacrifice() {
        Permanent akki = harness.addToBattlefieldAndReturn(player1, new AkkiAvalanchers());
        Permanent firstForest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent secondForest = harness.addToBattlefieldAndReturn(player1, new Forest());

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, secondForest.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getId)
                .containsExactlyInAnyOrder(akki.getId(), firstForest.getId());
        assertThat(gqs.getEffectivePower(gd, akki)).isEqualTo(3);
    }

    @Test
    @DisplayName("Boost wears off at end of turn")
    void boostWearsOff() {
        Permanent akki = harness.addToBattlefieldAndReturn(player1, new AkkiAvalanchers());
        harness.addToBattlefield(player1, new Forest());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, akki)).isEqualTo(0);
    }

    @Test
    @DisplayName("Can only be activated once each turn")
    void onlyOncePerTurn() {
        harness.addToBattlefieldAndReturn(player1, new AkkiAvalanchers());
        harness.addToBattlefield(player1, new Forest());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.addToBattlefield(player1, new Forest());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot be activated without a land to sacrifice")
    void requiresLand() {
        harness.addToBattlefieldAndReturn(player1, new AkkiAvalanchers());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot sacrifice an opponent's land")
    void cannotSacrificeOpponentsLand() {
        harness.addToBattlefieldAndReturn(player1, new AkkiAvalanchers());
        Permanent opponentForest = harness.addToBattlefieldAndReturn(player2, new Forest());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(Permanent::getId)
                .containsExactly(opponentForest.getId());
    }

    @Test
    @DisplayName("Land is sacrificed as a cost before the boost resolves")
    void sacrificeIsPaidBeforeResolution() {
        Permanent akki = harness.addToBattlefieldAndReturn(player1, new AkkiAvalanchers());
        harness.addToBattlefield(player1, new Forest());

        harness.activateAbility(player1, 0, null, null);

        harness.assertInGraveyard(player1, "Forest");
        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(gqs.getEffectivePower(gd, akki)).isEqualTo(1);

        harness.addToBattlefield(player1, new Forest());
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player1, "Forest");

        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, akki)).isEqualTo(3);
    }

    @Test
    @DisplayName("Each copy can activate once in the same turn")
    void copiesHaveIndependentActivationLimits() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AkkiAvalanchers());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AkkiAvalanchers());
        harness.addToBattlefield(player1, new Forest());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(1);

        harness.addToBattlefield(player1, new Forest());
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(3);
    }

    @Test
    @CardUsed({AkkiAvalanchers.class, BlindWithAnger.class, Forest.class})
    @DisplayName("Activation limit still applies after another player gains control of it")
    void activationLimitSurvivesControlChange() {
        Permanent akki = harness.addToBattlefieldAndReturn(player2, new AkkiAvalanchers());
        harness.addToBattlefield(player2, new Forest());
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, akki)).isEqualTo(3);

        harness.setHand(player1, List.of(new BlindWithAnger()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castAndResolveInstant(player1, 0, akki.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(akki);
        harness.addToBattlefield(player1, new Forest());

        assertThatThrownBy(() -> harness.activateAbilityOfPermanent(player1, akki, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once each turn");
        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gqs.getEffectivePower(gd, akki)).isEqualTo(3);
    }

    @Test
    @DisplayName("Activation limit resets on the opponent's turn")
    void canActivateAgainOnOpponentsTurn() {
        Permanent akki = harness.addToBattlefieldAndReturn(player1, new AkkiAvalanchers());
        harness.addToBattlefield(player1, new Forest());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.passUntil(player2, TurnStep.UPKEEP);
        assertThat(gqs.getEffectivePower(gd, akki)).isEqualTo(1);
        harness.addToBattlefield(player1, new Forest());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, akki)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, akki)).isEqualTo(1);
    }
}
