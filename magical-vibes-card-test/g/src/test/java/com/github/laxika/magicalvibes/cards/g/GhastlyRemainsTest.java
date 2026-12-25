package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.w.WitheredWretch;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.InteractionState;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GhastlyRemains.class, GempalmPolluter.class, GoblinTurncoat.class, WitheredWretch.class})
class GhastlyRemainsTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with a +1/+1 counter for each revealed Zombie card")
    void entersWithCountersForRevealedZombieCards() {
        GhastlyRemains card = new GhastlyRemains();
        GempalmPolluter firstZombie = new GempalmPolluter();
        GempalmPolluter secondZombie = new GempalmPolluter();
        harness.setHand(player1, List.of(card, firstZombie, secondZombie, new GoblinTurncoat()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(firstZombie.getId(), secondZombie.getId());

        harness.handleMultipleCardsChosen(player1, List.of(firstZombie.getId(), secondZombie.getId()));
        harness.passBothPriorities();

        Permanent remains = findPermanent(player1, "Ghastly Remains");
        assertThat(remains.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Lets its controller choose how many Zombie cards to reveal for Amplify")
    void choosesHowManyZombieCardsToReveal() {
        GhastlyRemains card = new GhastlyRemains();
        GempalmPolluter firstZombie = new GempalmPolluter();
        GempalmPolluter secondZombie = new GempalmPolluter();
        harness.setHand(player1, List.of(card, firstZombie, secondZombie, new GoblinTurncoat()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(firstZombie.getId(), secondZombie.getId());

        harness.handleMultipleCardsChosen(player1, List.of(firstZombie.getId()));
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Ghastly Remains")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("May pay {B}{B}{B} during your upkeep to return it from your graveyard to your hand")
    void paysToReturnFromGraveyardToHand() {
        GhastlyRemains card = new GhastlyRemains();
        harness.setGraveyard(player1, List.of(card));

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).anyMatch(c -> c.getId().equals(card.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(c -> c.getId().equals(card.getId()));
    }

    @Test
    void decliningAmplifyLetsZeroToughnessCreatureDieAfterEntering() {
        GhastlyRemains remains = new GhastlyRemains();
        GempalmPolluter zombie = new GempalmPolluter();
        harness.setHand(player1, List.of(remains, zombie));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Ghastly Remains");
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(remains);
        harness.handleMultipleCardsChosen(player1, List.of());

        harness.assertInGraveyard(player1, "Ghastly Remains");
        harness.assertInHand(player1, "Gempalm Polluter");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void copyingPendingAmplifyDoesNotShareTheEnteringPermanent() {
        harness.setHand(player1, List.of(new GhastlyRemains(), new GempalmPolluter()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.CardPick original = gd.interaction
                .activeInteraction(PendingInteraction.CardPick.class);
        InteractionState copy = gd.simulationCopy().interaction;
        PendingInteraction.CardPick copied = copy
                .activeInteraction(PendingInteraction.CardPick.class);
        amplifiedEntry(copied).permanent().setAmplifyRevealedCards(1);

        assertThat(amplifiedEntry(original).permanent().getAmplifyRevealedCards()).isNull();
        assertThat(amplifiedEntry(copied).permanent()).isNotSameAs(amplifiedEntry(original).permanent());
    }

    @Test
    @DisplayName("Declining the upkeep payment leaves it in the graveyard")
    void decliningPaymentLeavesItInGraveyard() {
        GhastlyRemains card = new GhastlyRemains();
        harness.setGraveyard(player1, List.of(card));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.playerGraveyards.get(player1.getId())).anyMatch(c -> c.getId().equals(card.getId()));
        assertThat(gd.playerHands.get(player1.getId())).noneMatch(c -> c.getId().equals(card.getId()));
    }

    @Test
    void exilingRemainsInResponsePreventsTheUpkeepPaymentChoice() {
        GhastlyRemains card = new GhastlyRemains();
        harness.setGraveyard(player1, List.of(card));
        harness.addToBattlefield(player1, new WitheredWretch());

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, 0, null, card.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertNotInHand(player1, "Ghastly Remains");
    }

    @Test
    void doesNotTriggerDuringOpponentsUpkeep() {
        harness.setGraveyard(player1, List.of(new GhastlyRemains()));

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Ghastly Remains");
    }

    @Test
    void entersWithoutCountersAndDiesWhenThereAreNoZombieCardsToReveal() {
        harness.setHand(player1, List.of(new GhastlyRemains(), new GoblinTurncoat()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Ghastly Remains");
        harness.assertInGraveyard(player1, "Ghastly Remains");
        harness.assertInHand(player1, "Goblin Turncoat");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private static BattlefieldEntryRequest amplifiedEntry(PendingInteraction.CardPick reveal) {
        return ((CardChoiceContext.AmplifyReveal) reveal.context()).entry();
    }
}
