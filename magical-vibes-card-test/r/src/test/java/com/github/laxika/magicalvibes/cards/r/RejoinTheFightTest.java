package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.d.DesecratedTomb;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RejoinTheFight.class, GrizzlyBears.class, Island.class, DesecratedTomb.class})
class RejoinTheFightTest extends BaseCardTest {

    @Test
    void millsThreeThenOpponentChoosesCreatureToReturnUnderControllerControl() {
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new RejoinTheFight()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castAndResolveSorcery(player1, 0, List.of());

        PendingInteraction.GraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.cardPool()).containsExactly(creature);
        harness.handleGraveyardCardChosen(player2, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(creature);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(card -> card instanceof Island).hasSize(3);
    }

    @Test
    void eachOpponentChoosesAUniqueRemainingCreature() {
        Player player3 = harness.addOpponent("Charlie");
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.setGraveyard(player1, List.of(first, second));
        harness.setHand(player1, List.of(new RejoinTheFight()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castAndResolveSorcery(player1, 0, List.of());

        PendingInteraction.GraveyardChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(firstChoice.playerId()).isEqualTo(player2.getId());
        harness.handleGraveyardCardChosen(player2, 0);

        PendingInteraction.GraveyardChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(secondChoice).isNotNull();
        assertThat(secondChoice.playerId()).isEqualTo(player3.getId());
        assertThat(secondChoice.cardPool()).containsExactly(second);
        harness.handleGraveyardCardChosen(player3, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(first, second);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player3.getId())).isEmpty();
    }

    @Test
    void doesNotOfferNoncreatureCards() {
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.setGraveyard(player1, List.of(new Island()));
        harness.setHand(player1, List.of(new RejoinTheFight()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castAndResolveSorcery(player1, 0, List.of());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(card -> card instanceof Island).hasSize(4);
    }

    @Test
    void canReturnACreatureMilledByTheSpellFromAShortLibrary() {
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new Island(), creature));
        harness.setGraveyard(player1, List.of());
        harness.setHand(player1, List.of(new RejoinTheFight()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castAndResolveSorcery(player1, 0, List.of());

        PendingInteraction.GraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.cardPool()).containsExactly(creature);
        harness.handleGraveyardCardChosen(player2, 0);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(creature);
    }

    @Test
    void skipsLaterOpponentsWhenAllCreaturesHaveBeenChosen() {
        harness.addOpponent("Charlie");
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new RejoinTheFight()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.handleGraveyardCardChosen(player2, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(creature);
    }

    @Test
    void chosenCardsRemainInGraveyardUntilEveryOpponentHasChosen() {
        Player player3 = harness.addOpponent("Charlie");
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of(first, second));
        harness.setHand(player1, List.of(new RejoinTheFight()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.handleGraveyardCardChosen(player2, 0);

        PendingInteraction.GraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(choice.playerId()).isEqualTo(player3.getId());
        assertThat(choice.cardPool()).containsExactly(second);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(first, second);
    }

    @Test
    @CardUsed({DesecratedTomb.class})
    void simultaneousReturnTriggersDesecratedTombOnlyOnce() {
        Player player3 = harness.addOpponent("Charlie");
        harness.addToBattlefield(player1, new DesecratedTomb());
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player1, List.of(new RejoinTheFight()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.handleGraveyardCardChosen(player2, 0);
        harness.handleGraveyardCardChosen(player3, 0);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Bat")).hasSize(1);
    }

    @Test
    void startsAfterControllerAndWrapsAroundTurnOrder() {
        Player player3 = harness.addOpponent("Charlie");
        gd.orderedPlayerIds.clear();
        gd.orderedPlayerIds.addAll(List.of(player2.getId(), player1.getId(), player3.getId()));
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of(first, second));
        harness.setHand(player1, List.of(new RejoinTheFight()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castAndResolveSorcery(player1, 0, List.of());

        PendingInteraction.GraveyardChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(firstChoice.playerId()).isEqualTo(player3.getId());
        harness.handleGraveyardCardChosen(player3, 0);
        PendingInteraction.GraveyardChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(secondChoice.playerId()).isEqualTo(player2.getId());
        harness.handleGraveyardCardChosen(player2, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(first, second);
    }
}
