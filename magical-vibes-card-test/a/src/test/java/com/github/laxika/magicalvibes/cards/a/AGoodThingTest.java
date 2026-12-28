package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.s.ShimatsuTheBloodcloaked;
import com.github.laxika.magicalvibes.model.rules.SacrificeHistory;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.f.FracturingGust;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.cards.s.SelectiveObliteration;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AGoodThing.class, Disenchant.class, FracturingGust.class, AbzanAdvantage.class, GroundSeal.class,
        SelectiveObliteration.class, ShimatsuTheBloodcloaked.class})
class AGoodThingTest extends BaseCardTest {

    @Test
    @DisplayName("At the beginning of your upkeep, your life total is doubled")
    void doublesControllerLifeAtUpkeep() {
        harness.addToBattlefield(player1, new AGoodThing());
        harness.setLife(player1, 20);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.assertLife(player1, 40);
    }

    @Test
    @DisplayName("The controller loses after doubling to at least 1,000 life")
    void losesAtLifeThreshold() {
        harness.addToBattlefield(player1, new AGoodThing());
        harness.setLife(player1, 600);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.winnerPlayerId).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("The upkeep ability does not trigger during an opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        harness.addToBattlefield(player1, new AGoodThing());
        harness.setLife(player1, 20);

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("The controller's spells cannot target A Good Thing")
    void ownSpellCannotTargetIt() {
        var goodThing = harness.addToBattlefieldAndReturn(player1, new AGoodThing());
        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, goodThing.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be targeted");
    }

    @Test
    @DisplayName("An opponent's spell can target A Good Thing")
    void opponentSpellCanTargetIt() {
        var goodThing = harness.addToBattlefieldAndReturn(player1, new AGoodThing());
        harness.setHand(player2, List.of(new Disenchant()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player2, 0, goodThing.getId());

        harness.assertInGraveyard(player1, "A Good Thing");
    }

    @Test
    @DisplayName("Doubling to exactly 1,000 life causes the controller to lose")
    void losesAtExactlyOneThousandLife() {
        harness.addToBattlefield(player1, new AGoodThing());
        harness.setLife(player1, 500);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.winnerPlayerId).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Doubling to fewer than 1,000 life does not cause a loss")
    void survivesJustBelowThreshold() {
        harness.addToBattlefield(player1, new AGoodThing());
        harness.setLife(player1, 499);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.assertLife(player1, 998);
        assertThat(gd.winnerPlayerId).isNull();
    }

    @Test
    @DisplayName("The controller's untargeted enchantment destruction cannot destroy A Good Thing")
    void survivesOwnUntargetedDestruction() {
        harness.addToBattlefield(player1, new AGoodThing());
        harness.addToBattlefield(player2, new AGoodThing());
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new FracturingGust()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castAndResolveInstant(player1, 0);

        harness.assertOnBattlefield(player1, "A Good Thing");
        harness.assertInGraveyard(player2, "A Good Thing");
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("The controller's untargeted destruction doesn't log A Good Thing as destroyed")
    void ownUntargetedDestructionDoesNotLogItDestroyed() {
        harness.addToBattlefield(player1, new AGoodThing());
        harness.addToBattlefield(player2, new AGoodThing());
        harness.setHand(player1, List.of(new FracturingGust()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.gameLog).filteredOn(entry -> entry.plainText().contains("A Good Thing is destroyed"))
                .hasSize(1);
    }

    @Test
    @DisplayName("A sacrifice the controller's own spell can't make isn't logged as a sacrifice")
    void ownSacrificeEffectDoesNotSacrificeOrLogIt() {
        harness.addToBattlefield(player1, new AGoodThing());
        harness.setHand(player1, List.of(new AbzanAdvantage()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castInstant(player1, 0, player1.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "A Good Thing");
        assertThat(gameLogContains("sacrifices A Good Thing")).isFalse();
        assertThat(SacrificeHistory.sacrificesBy(gd.turnHistory(), player1.getId()).findAny().isPresent()).isFalse();
    }

    @Test
    @DisplayName("An opponent's spell can cause its controller to sacrifice A Good Thing")
    void opponentSpellCanCauseSacrifice() {
        harness.addToBattlefield(player1, new AGoodThing());
        harness.setHand(player2, List.of(new AbzanAdvantage()));
        harness.addMana(player2, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player2, 0, player1.getId());

        harness.assertInGraveyard(player1, "A Good Thing");
    }

    @Test
    @DisplayName("The controller's own sacrifice spell takes another enchantment, as A Good Thing can't be chosen")
    void ownSacrificeSpellMustTakeAnotherEnchantment() {
        harness.addToBattlefield(player1, new AGoodThing());
        harness.addToBattlefield(player1, new GroundSeal());
        harness.setHand(player1, List.of(new AbzanAdvantage()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, player1.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "A Good Thing");
        harness.assertInGraveyard(player1, "Ground Seal");
    }

    @Test
    @DisplayName("The controller's own spell can't exile A Good Thing after players made choices during its resolution")
    void survivesOwnExileAfterChoiceDuringResolution() {
        harness.addToBattlefield(player1, new AGoodThing());
        harness.addToBattlefield(player2, new AGoodThing());
        harness.setHand(player1, List.of(new SelectiveObliteration()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleListChoice(player1, "WHITE");
        harness.handleListChoice(player2, "WHITE");

        harness.assertNotOnBattlefield(player2, "A Good Thing");
        harness.assertOnBattlefield(player1, "A Good Thing");
    }

    @Test
    @DisplayName("An \"as this enters, sacrifice any number of permanents\" of its controller's permanent doesn't offer it")
    void ownEntryReplacementDoesNotOfferIt() {
        harness.addToBattlefield(player1, new AGoodThing());
        var seal = harness.addToBattlefieldAndReturn(player1, new GroundSeal());

        harness.castFromHand(player1, new ShimatsuTheBloodcloaked(), "{3}{R}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .containsExactly(seal.getId());
    }
}
