package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BloodthirstyAdversary.class, CounselOfTheSoratami.class, Shock.class, GrizzlyBears.class})
class BloodthirstyAdversaryTest extends BaseCardTest {

    @Test
    @DisplayName("The number of payments limits the graveyard targets and the +1/+1 counters")
    void paymentCountLimitsGraveyardTargetsAndAddsCounters() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        Shock shock = new Shock();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(counsel, shock, bears));
        harness.setHand(player1, List.of(new BloodthirstyAdversary()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 2);

        PendingInteraction.MultiGraveyardChoice choice = gd.interaction.activeInteraction(
                PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(2);
        assertThat(choice.validCardIds()).containsExactly(counsel.getId(), shock.getId())
                .doesNotContain(bears.getId());

        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId(), shock.getId()));
        harness.passBothPriorities();
        PendingInteraction.ImprovisationCapstoneCastChoice copies =
                gd.interaction.activeInteraction(PendingInteraction.ImprovisationCapstoneCastChoice.class);
        assertThat(copies.validCardIds()).hasSize(2);
        assertThat(copies.maxCount()).isEqualTo(2);
        harness.handleMultipleCardsChosen(player1, List.of());

        Permanent adversary = findPermanent(player1, "Bloodthirsty Adversary");
        assertThat(adversary.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bears);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(counsel, shock);
    }

    @Test
    @DisplayName("A chosen copy is cast without paying its mana cost")
    void castsASelectedCopyWithoutPayingItsManaCost() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));
        harness.setHand(player1, List.of(new BloodthirstyAdversary()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 1);
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));
        harness.passBothPriorities();

        PendingInteraction.ImprovisationCapstoneCastChoice copies =
                gd.interaction.activeInteraction(PendingInteraction.ImprovisationCapstoneCastChoice.class);
        harness.handleMultipleCardsChosen(player1, copies.validCardIds());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(counsel.getId()));
    }

    @Test
    @DisplayName("The counters are put on only as the reflexive ability resolves")
    void countersAreAddedOnlyWhenTheReflexiveTriggerResolves() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));
        harness.setHand(player1, List.of(new BloodthirstyAdversary()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 1);
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));

        Permanent adversary = findPermanent(player1, "Bloodthirsty Adversary");
        assertThat(adversary.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(counsel);

        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(adversary.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(counsel);
    }

    @Test
    @DisplayName("Paying nothing exiles nothing and puts no counters")
    void decliningPaymentLeavesTheGraveyardUntouchedAndAddsNoCounters() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));
        harness.setHand(player1, List.of(new BloodthirstyAdversary()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 0);

        assertThat(findPermanent(player1, "Bloodthirsty Adversary")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(counsel);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Paying with no graveyard target still puts the counters")
    void payingCanChooseNoGraveyardTargetsAndStillAddsCounters() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));
        harness.setHand(player1, List.of(new BloodthirstyAdversary()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 1);
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Bloodthirsty Adversary")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(counsel);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Killing the Adversary in response does not stop the copy")
    void opponentCanKillAdversaryInResponseToPaymentWithoutPreventingTheCopy() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));
        harness.setHand(player1, List.of(new BloodthirstyAdversary()));
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 1);
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));
        harness.castAndResolveInstant(player2, 0,
                harness.getPermanentId(player1, "Bloodthirsty Adversary"));

        harness.assertNotOnBattlefield(player1, "Bloodthirsty Adversary");
        harness.assertInGraveyard(player1, "Bloodthirsty Adversary");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, gd.interaction
                .activeInteraction(PendingInteraction.ImprovisationCapstoneCastChoice.class).validCardIds());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(counsel);
    }
}
