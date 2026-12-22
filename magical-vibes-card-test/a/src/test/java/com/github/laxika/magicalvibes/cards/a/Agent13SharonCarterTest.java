package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.ErdwalIlluminator;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Agent13SharonCarter.class, GrizzlyBears.class, ErdwalIlluminator.class})
class Agent13SharonCarterTest extends BaseCardTest {

    @Test
    @DisplayName("Investigates when another creature you control attacks alone")
    void investigatesWhenACreatureAttacksAlone() {
        addCreatureReady(player1, new Agent13SharonCarter());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(1));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Clue")).hasSize(1);
    }

    @Test
    @DisplayName("Does not investigate when two creatures attack together")
    void doesNotInvestigateWhenMultipleCreaturesAttack() {
        addCreatureReady(player1, new Agent13SharonCarter());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Clue")).isEmpty();
    }

    @Test
    @DisplayName("Investigates when Sharon Carter attacks alone")
    void investigatesWhenSharonAttacksAlone() {
        addCreatureReady(player1, new Agent13SharonCarter());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Clue")).hasSize(1);
        assertThat(findPermanents(player2, "Clue")).isEmpty();
    }

    @Test
    @DisplayName("Does not investigate when an opponent's creature attacks alone")
    void doesNotInvestigateWhenOpponentAttacksAlone() {
        addCreatureReady(player1, new Agent13SharonCarter());
        addCreatureReady(player2, new Agent13SharonCarter());

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Clue")).isEmpty();
        assertThat(findPermanents(player2, "Clue")).hasSize(1);
    }

    @Test
    @DisplayName("Does not investigate when no creature attacks")
    void doesNotInvestigateWhenNoCreatureAttacks() {
        addCreatureReady(player1, new Agent13SharonCarter());

        declareAttackers(player1, List.of());
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Clue")).isEmpty();
    }

    @Test
    @DisplayName("Still investigates if the lone attacker leaves the battlefield before the ability resolves")
    void investigatesEvenIfTheAttackerLeavesBeforeResolution() {
        Permanent sharon = addCreatureReady(player1, new Agent13SharonCarter());

        declareAttackers(player1, List.of(0));
        assertThat(gd.stack).hasSize(1);
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToGraveyard(gd, sharon));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Clue")).hasSize(1);
    }

    @Test
    @DisplayName("Creating the Clue counts as investigating for abilities that trigger on it")
    void creatingTheClueCountsAsInvestigating() {
        addCreatureReady(player1, new Agent13SharonCarter());
        addCreatureReady(player1, new ErdwalIlluminator());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Clue")).hasSize(2);
    }

    @Test
    @DisplayName("The Clue can be sacrificed for two mana to draw a card")
    void createdClueCanBeSacrificedForTwoManaToDrawACard() {
        addCreatureReady(player1, new Agent13SharonCarter());
        Agent13SharonCarter drawnCard = new Agent13SharonCarter();
        harness.setLibrary(player1, List.of(drawnCard));

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();
        Permanent clue = findPermanent(player1, "Clue");
        int clueIndex = gd.playerBattlefields.get(player1.getId()).indexOf(clue);
        int handBefore = gd.playerHands.get(player1.getId()).size();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, clueIndex, null, null);
        harness.assertNotOnBattlefield(player1, "Clue");
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1).contains(drawnCard);
    }
}
