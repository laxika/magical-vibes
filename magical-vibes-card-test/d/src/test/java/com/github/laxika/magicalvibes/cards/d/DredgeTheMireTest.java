package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LeylineOfAnticipation;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DredgeTheMire.class, GrizzlyBears.class, Island.class,
        GrafdiggersCage.class, DesecratedTomb.class, LeylineOfAnticipation.class})
class DredgeTheMireTest extends BaseCardTest {

    @Test
    @DisplayName("An opponent's lone creature card enters under your control without a prompt")
    void opponentsLoneCreatureEntersUnderYourControl() {
        Card opponentCreature = new GrizzlyBears();
        Card opponentLand = new Island();
        Card controllerCreature = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(opponentLand, opponentCreature));
        harness.setGraveyard(player1, List.of(controllerCreature));
        harness.castFromHand(player1, new DredgeTheMire(), "{3}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(opponentCreature);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(controllerCreature);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentLand);
    }

    @Test
    @DisplayName("Creature cards in your graveyard and noncreature cards in an opponent's aren't offered")
    void ignoresCreatureCardsInControllerGraveyardAndNoncreaturesInOpponentGraveyard() {
        Card controllerCreature = new GrizzlyBears();
        Card opponentLand = new Island();
        harness.setGraveyard(player1, List.of(controllerCreature));
        harness.setGraveyard(player2, List.of(opponentLand));
        harness.castFromHand(player1, new DredgeTheMire(), "{3}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(controllerCreature);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentLand);
    }

    @Test
    @DisplayName("The opponent chooses exactly one of their creature cards")
    void opponentChoosesExactlyOneOfMultipleCreatures() {
        Card firstCreature = new GrizzlyBears();
        Card chosenCreature = new GrizzlyBears();
        Card land = new Island();
        harness.setGraveyard(player2, List.of(land, firstCreature, chosenCreature));

        harness.castFromHand(player1, new DredgeTheMire(), "{3}{B}");
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.cards()).containsExactly(firstCreature, chosenCreature);
        assertThat(choice.maxCount()).isEqualTo(1);
        chooseOfferedCards(player2, 1);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(chosenCreature);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(land, firstCreature);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The opponent can't choose none while a creature card is in their graveyard")
    void opponentCannotDeclineWhenACreatureIsAvailable() {
        Card creature = new GrizzlyBears();
        Card otherCreature = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(creature, otherCreature));
        harness.castFromHand(player1, new DredgeTheMire(), "{3}{B}");
        harness.passBothPriorities();

        assertThatThrownBy(() -> chooseOfferedCards(player2))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();

        chooseOfferedCards(player2, 0);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(creature);
    }

    @Test
    @DisplayName("An empty opponent graveyard needs no choice")
    void emptyOpponentGraveyardDoesNotRequireAChoice() {
        harness.setGraveyard(player2, List.of());
        harness.castFromHand(player1, new DredgeTheMire(), "{3}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof DredgeTheMire);
    }

    @Test
    @DisplayName("A creature card that can't enter stays in the graveyard and triggers no leave-graveyard ability")
    void creaturePreventedFromEnteringDoesNotTriggerLeavingTheGraveyard() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(creature));
        harness.addToBattlefield(player1, new GrafdiggersCage());
        harness.addToBattlefield(player2, new DesecratedTomb());
        harness.castFromHand(player1, new DredgeTheMire(), "{3}{B}");
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(creature);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).noneMatch(card -> card == creature);
        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player2, "Bat");
    }

    @Test
    @DisplayName("Every opponent chooses before the chosen creature cards enter together")
    void allOpponentsChooseBeforeTheirCreaturesEnterTogether() {
        Player player3 = harness.addOpponent("Charlie");
        Card firstCreature = new GrizzlyBears();
        Card secondCreature = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(firstCreature, new GrizzlyBears()));
        harness.setGraveyard(player3, List.of(secondCreature, new GrizzlyBears()));
        harness.castFromHand(player1, new DredgeTheMire(), "{3}{B}");
        harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));

        chooseOfferedCards(player2, 0);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player3.getId());
        chooseOfferedCards(player3, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactlyInAnyOrder(firstCreature, secondCreature);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player3.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player3.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Off your turn, the opponent whose turn it is chooses first")
    void offTurnChoicesStartWithTheActiveOpponent() {
        Player player3 = harness.addOpponent("Charlie");
        harness.setGraveyard(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setGraveyard(player3, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addToBattlefield(player1, new LeylineOfAnticipation());
        harness.forceActivePlayer(player3);
        harness.castFromHand(player1, new DredgeTheMire(), "{3}{B}");
        harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player3.getId());
        chooseOfferedCards(player3, 0);
        choice = gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
    }
}
