package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.l.LiveFast;
import com.github.laxika.magicalvibes.cards.s.Solemnity;
import com.github.laxika.magicalvibes.cards.w.WindingConstrictor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AetherRefinery.class, Forest.class, LiveFast.class, Solemnity.class, WindingConstrictor.class})
class AetherRefineryTest extends BaseCardTest {

    @Test
    @DisplayName("Doubles the energy from another source")
    void doublesEnergyFromAnotherSource() {
        harness.addToBattlefield(player1, new AetherRefinery());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

        harness.castFromHand(player1, new LiveFast(), "{2}{B}");
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
    }

    @Test
    @DisplayName("Gives only one energy if it left the battlefield before its ability resolves")
    void doesNotDoubleAfterLeavingTheBattlefield() {
        harness.addToBattlefield(player1, new AetherRefinery());

        harness.activateAbility(player1, 0, null, null);
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        harness.handleXValueChosen(player1, 1);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        Permanent token = findPermanent(player1, "Aetherborn");
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
    }

    @Test
    @DisplayName("Stored energy can still be paid when players can't get counters")
    void canPayStoredEnergyWhenCountersCannotBeGained() {
        harness.addToBattlefield(player1, new AetherRefinery());
        harness.addToBattlefield(player2, new Solemnity());
        gd.setPlayerEnergyCounters(player1.getId(), 3);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(3);
        harness.handleXValueChosen(player1, 3);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        Permanent token = findPermanent(player1, "Aetherborn");
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(3);
    }

    @Test
    @DisplayName("The player getting energy chooses the order of Aether Refinery and Winding Constrictor")
    void playerChoosesEnergyReplacementOrder() {
        harness.addToBattlefield(player1, new AetherRefinery());
        harness.addToBattlefield(player1, new WindingConstrictor());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
        assertThat(gd.interaction.activeInteraction()).isNotNull()
                .isNotInstanceOf(PendingInteraction.XValueChoice.class);

        // The options are numbered in battlefield order: Winding Constrictor is the second.
        harness.handleListChoice(player1, "2");

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
        harness.handleXValueChosen(player1, 4);
        assertThat(gqs.getEffectivePower(gd, findPermanent(player1, "Aetherborn"))).isEqualTo(4);
    }

    @Test
    @DisplayName("Doubles its own energy, then creates a token as large as the energy paid")
    void doublesEnergyThenCreatesTokenFromPaidEnergy() {
        harness.addToBattlefield(player1, new AetherRefinery());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);

        harness.handleXValueChosen(player1, 2);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
    }

    @Test
    @DisplayName("Paying no energy keeps it and creates no token")
    void mayDeclineEnergyPayment() {
        harness.addToBattlefield(player1, new AetherRefinery());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 0);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("Previously stored energy can be paid along with the new energy")
    void canPayPreviouslyStoredEnergyAlongWithNewEnergy() {
        harness.addToBattlefield(player1, new AetherRefinery());
        gd.setPlayerEnergyCounters(player1.getId(), 3);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(5);
        harness.handleXValueChosen(player1, 5);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .singleElement().satisfies(token -> {
                    assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(5);
                    assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(5);
                });
    }

    @Test
    @DisplayName("Only part of the energy can be paid")
    void canPayOnlyOneEnergyAndKeepTheRest() {
        harness.addToBattlefield(player1, new AetherRefinery());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 1);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .singleElement().satisfies(token -> {
                    assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
                    assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
                });
    }

    @Test
    @DisplayName("Two Refineries quadruple energy, and an opponent's Refinery doesn't apply")
    void multipleRefineriesMultiplyEnergyWithoutUsingOpponentsRefinery() {
        harness.addToBattlefield(player1, new AetherRefinery());
        harness.addToBattlefield(player1, new AetherRefinery());
        harness.addToBattlefield(player2, new AetherRefinery());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
        harness.handleXValueChosen(player1, 4);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .singleElement().satisfies(token -> {
                    assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
                    assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
                });
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }
}
