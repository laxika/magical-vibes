package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.d.DesecratedTomb;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RejoinTheFight.class, GrizzlyBears.class, Island.class, DesecratedTomb.class})
class RejoinTheFightTest extends BaseCardTest {

    @Test
    @DisplayName("Mills three, then the opponent's choice of a creature card returns under your control")
    void millsThreeThenOpponentChoosesCreatureToReturnUnderControllerControl() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.setGraveyard(player1, List.of(first, second));
        cast();

        PendingInteraction.MultiGraveyardChoice choice = activeChoice();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.cards()).containsExactly(first, second);
        harness.handleMultipleCardsChosen(player2, List.of(second.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(second);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(first)
                .filteredOn(card -> card instanceof Island).hasSize(3);
    }

    @Test
    @DisplayName("A lone creature card is chosen unasked")
    void loneCreatureCardIsChosenUnasked() {
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.setGraveyard(player1, List.of(creature));
        cast();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(creature);
    }

    @Test
    @DisplayName("Each opponent chooses a creature card that hasn't been chosen")
    void eachOpponentChoosesAUniqueRemainingCreature() {
        Player player3 = harness.addOpponent("Charlie");
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of(first, second, third));
        cast();

        assertThat(activeChoice().playerId()).isEqualTo(player2.getId());
        harness.handleMultipleCardsChosen(player2, List.of(first.getId()));

        PendingInteraction.MultiGraveyardChoice secondChoice = activeChoice();
        assertThat(secondChoice.playerId()).isEqualTo(player3.getId());
        assertThat(secondChoice.cards()).containsExactly(second, third);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(first, second, third);
        harness.handleMultipleCardsChosen(player3, List.of(third.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactlyInAnyOrder(first, third);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(second);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player3.getId())).isEmpty();
    }

    @Test
    @DisplayName("Noncreature cards are not offered")
    void doesNotOfferNoncreatureCards() {
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.setGraveyard(player1, List.of(new Island()));
        cast();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(card -> card instanceof Island).hasSize(4);
    }

    @Test
    @DisplayName("A creature card milled by the spell from a short library can be chosen")
    void canReturnACreatureMilledByTheSpellFromAShortLibrary() {
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new Island(), creature));
        harness.setGraveyard(player1, List.of());
        cast();

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(creature);
    }

    @Test
    @DisplayName("Once every creature card is chosen, later opponents choose none")
    void skipsLaterOpponentsWhenAllCreaturesHaveBeenChosen() {
        harness.addOpponent("Charlie");
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of(creature));
        cast();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(creature);
    }

    @Test
    @CardUsed({DesecratedTomb.class})
    @DisplayName("The chosen cards return simultaneously, so Desecrated Tomb triggers once")
    void simultaneousReturnTriggersDesecratedTombOnlyOnce() {
        harness.addOpponent("Charlie");
        harness.addToBattlefield(player1, new DesecratedTomb());
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of(first, second));
        cast();

        harness.handleMultipleCardsChosen(player2, List.of(first.getId()));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).contains(first, second);
        assertThat(findPermanents(player1, "Bat")).hasSize(1);
    }

    @Test
    @DisplayName("Starts with the opponent after you in turn order and wraps around")
    void startsAfterControllerAndWrapsAroundTurnOrder() {
        Player player3 = harness.addOpponent("Charlie");
        gd.orderedPlayerIds.clear();
        gd.orderedPlayerIds.addAll(List.of(player2.getId(), player1.getId(), player3.getId()));
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of(first, second));
        cast();

        assertThat(activeChoice().playerId()).isEqualTo(player3.getId());
        harness.handleMultipleCardsChosen(player3, List.of(second.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactlyInAnyOrder(first, second);
    }

    private void cast() {
        harness.setHand(player1, List.of(new RejoinTheFight()));
        harness.addMana(player1, ManaColor.BLACK, 6);
        harness.castAndResolveSorcery(player1, 0, List.of());
    }

    private PendingInteraction.MultiGraveyardChoice activeChoice() {
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        return choice;
    }
}
