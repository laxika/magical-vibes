package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CoilingStalker;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AtsushiTheBlazingSky.class, Forest.class, CoilingStalker.class, Murder.class})
class AtsushiTheBlazingSkyTest extends BaseCardTest {

    private static final String PLAY_MODE =
            "Exile the top two cards of your library. Until the end of your next turn, you may play those cards.";
    private static final String TREASURE_MODE = "Create three Treasure tokens";

    @Test
    @DisplayName("The exile mode exiles only the top two cards and lets Atsushi's controller play them")
    void deathTriggerExilesTopTwoCardsAndGrantsPlayPermission() {
        Card forest = new Forest();
        Card creature = new CoilingStalker();
        Card third = new Forest();
        harness.setLibrary(player1, List.of(forest, creature, third));
        harness.addToBattlefield(player1, new AtsushiTheBlazingSky());

        killAtsushi();
        harness.handleListChoice(player1, PLAY_MODE);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(forest, creature);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third);
        assertThat(ExilePlayPermissions.holders(gd))
                .containsEntry(forest.getId(), player1.getId())
                .containsEntry(creature.getId(), player1.getId());
        assertThat(findPermanents(player1, "Treasure")).isEmpty();
    }

    @Test
    @DisplayName("The Treasure mode creates three Treasures and exiles nothing")
    void deathTriggerCreatesThreeTreasureTokens() {
        harness.addToBattlefield(player1, new AtsushiTheBlazingSky());

        killAtsushi();
        harness.handleListChoice(player1, TREASURE_MODE);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Treasure")).hasSize(3);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The exile mode can be chosen with an empty library and does nothing")
    void exileModeWithEmptyLibraryDoesNotCreateTreasures() {
        harness.setLibrary(player1, List.of());
        harness.addToBattlefield(player1, new AtsushiTheBlazingSky());

        killAtsushi();
        harness.handleListChoice(player1, PLAY_MODE);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(findPermanents(player1, "Treasure")).isEmpty();
    }

    @Test
    @DisplayName("With one card in the library, that card is exiled and a land can be played from exile")
    void exileModeWithOneCardAllowsPlayingThatLand() {
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        harness.addToBattlefield(player1, new AtsushiTheBlazingSky());

        killAtsushi();
        harness.handleListChoice(player1, PLAY_MODE);
        harness.passBothPriorities();
        harness.castFromExile(player1, forest.getId());

        assertThat(findPermanents(player1, "Forest")).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(forest);
    }

    @Test
    @DisplayName("An exiled creature card can be cast by paying its mana cost")
    void exiledCreatureCanBeCastByPayingItsManaCost() {
        Card creature = new CoilingStalker();
        harness.setLibrary(player1, List.of(creature));
        harness.addToBattlefield(player1, new AtsushiTheBlazingSky());

        killAtsushi();
        harness.handleListChoice(player1, PLAY_MODE);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castFromExile(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Coiling Stalker")).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(creature);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("When Atsushi dies on its controller's turn, the cards can be played through the end of their next turn")
    void playPermissionLastsThroughNextTurnAndThenExpires() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(forest, new Forest(), new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));
        harness.addToBattlefield(player1, new AtsushiTheBlazingSky());

        killAtsushi();
        harness.handleListChoice(player1, PLAY_MODE);
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(forest.getId(), player1.getId());
        harness.passUntil(player1, TurnStep.END_STEP);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(forest.getId(), player1.getId());
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(forest.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(forest);
    }

    @Test
    @DisplayName("When Atsushi dies on an opponent's turn, the cards can be played only through the turn that follows")
    void playPermissionFromOpponentsTurnExpiresAfterControllersFollowingTurn() {
        harness.setHand(player1, List.of());
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(forest, new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));
        harness.addToBattlefield(player1, new AtsushiTheBlazingSky());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        opponentMurdersAtsushi();
        harness.handleListChoice(player1, PLAY_MODE);
        harness.passBothPriorities();
        harness.passUntil(player1, TurnStep.END_STEP);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(forest.getId(), player1.getId());
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(forest.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(forest);
    }

    @Test
    @DisplayName("When an opponent destroys Atsushi, its controller chooses the mode before the ability resolves")
    void controllerChoosesModeAsAbilityIsPutOnStack() {
        harness.addToBattlefield(player1, new AtsushiTheBlazingSky());

        opponentMurdersAtsushi();
        harness.assertInGraveyard(player1, "Atsushi, the Blazing Sky");
        harness.handleListChoice(player1, TREASURE_MODE);

        assertThat(gd.stack).hasSize(1);
        assertThat(findPermanents(player1, "Treasure")).isEmpty();

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Treasure")).hasSize(3);
        assertThat(findPermanents(player2, "Treasure")).isEmpty();
    }

    private void opponentMurdersAtsushi() {
        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player2, 0,
                findPermanent(player1, "Atsushi, the Blazing Sky").getId());
    }

    private void killAtsushi() {
        Permanent atsushi = findPermanent(player1, "Atsushi, the Blazing Sky");
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToGraveyard(gd, atsushi));
        harness.passBothPriorities();
    }
}
