package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.f.FurnaceGremlin;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WrennsResolve.class, FurnaceGremlin.class, Forest.class})
class WrennsResolveTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles the top two cards and grants play permission until the end of the next turn")
    void exilesTopTwoCardsAndGrantsPlayPermission() {
        Card first = new FurnaceGremlin();
        Card second = new Forest();
        Card remaining = new FurnaceGremlin();
        harness.setLibrary(player1, List.of(first, second, remaining));
        harness.castFromHand(player1, new WrennsResolve(), "{1}{R}");

        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(first.getId(), second.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remaining);
        assertThat(ExilePlayPermissions.holders(gd))
                .containsEntry(first.getId(), player1.getId())
                .containsEntry(second.getId(), player1.getId());
        assertThat(ExilePlayPermissions.durationPlayers(gd, Duration.UNTIL_END_OF_YOUR_NEXT_TURN))
                .containsEntry(first.getId(), player1.getId())
                .containsEntry(second.getId(), player1.getId());
    }

    @Test
    @DisplayName("Exiles only the cards left when the library has fewer than two cards")
    void exilesWholeLibraryWhenShort() {
        Card only = new FurnaceGremlin();
        harness.setLibrary(player1, List.of(only));
        harness.castFromHand(player1, new WrennsResolve(), "{1}{R}");

        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(only);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(only.getId(), player1.getId());
    }

    @Test
    @DisplayName("Play permission expires at the end of the next turn")
    void playPermissionExpiresAtEndOfNextTurn() {
        Card top = new FurnaceGremlin();
        harness.setLibrary(player1, List.of(top, new Forest(), new Forest(), new Forest()));
        harness.setHand(player2, List.of());
        harness.castFromHand(player1, new WrennsResolve(), "{1}{R}");

        harness.passBothPriorities();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holders(gd)).containsKey(top.getId());

        harness.passUntil(player1, TurnStep.END_STEP);
        assertThat(ExilePlayPermissions.holders(gd)).containsKey(top.getId());

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(top.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(top);
        assertThatThrownBy(() -> harness.castFromExile(player1, top.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("May cast an exiled creature by paying its normal mana cost")
    void castsExiledCreatureWithNormalManaCost() {
        Card creature = new FurnaceGremlin();
        harness.setLibrary(player1, List.of(creature));
        harness.castFromHand(player1, new WrennsResolve(), "{1}{R}");
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castFromExile(player1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(creature);

        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(permanent -> assertThat(permanent.getCard().getId()).isEqualTo(creature.getId()));
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(creature);
    }

    @Test
    @DisplayName("May play an exiled land, but still only one land per turn")
    void playsExiledLandWithNormalLandLimit() {
        Card first = new Forest();
        Card second = new Forest();
        harness.setLibrary(player1, List.of(first, second));
        harness.castFromHand(player1, new WrennsResolve(), "{1}{R}");
        harness.passBothPriorities();

        harness.castFromExile(player1, first.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(permanent -> assertThat(permanent.getCard().getId()).isEqualTo(first.getId()));
        assertThatThrownBy(() -> harness.castFromExile(player1, second.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(second);
    }

    @Test
    @DisplayName("Permission does not allow casting a creature during the opponent's turn")
    void normalTimingRestrictionsStillApply() {
        Card creature = new FurnaceGremlin();
        harness.setLibrary(player1, List.of(creature, new Forest(), new Forest()));
        harness.setHand(player2, List.of());
        harness.castFromHand(player1, new WrennsResolve(), "{1}{R}");
        harness.passBothPriorities();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThatThrownBy(() -> harness.castFromExile(player1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(creature);

        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, creature.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(permanent -> assertThat(permanent.getCard().getId()).isEqualTo(creature.getId()));
    }

    @Test
    @DisplayName("An empty library exiles nothing without losing the game")
    void emptyLibraryExilesNothing() {
        harness.setLibrary(player1, List.of());
        harness.castFromHand(player1, new WrennsResolve(), "{1}{R}");
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anySatisfy(card -> assertThat(card).isInstanceOf(WrennsResolve.class));
    }

    @Test
    @DisplayName("Only the caster may play the cards exiled by Wrenn's Resolve")
    void opponentCannotUsePlayPermission() {
        Card land = new Forest();
        harness.setLibrary(player1, List.of(land, new Forest(), new Forest()));
        harness.setHand(player2, List.of());
        harness.castFromHand(player1, new WrennsResolve(), "{1}{R}");
        harness.passBothPriorities();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        assertThatThrownBy(() -> harness.castFromExile(player2, land.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(land);

        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.castFromExile(player1, land.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(permanent -> assertThat(permanent.getCard().getId()).isEqualTo(land.getId()));
    }

    @Test
    @DisplayName("Permission expires after the caster's next turn even when it is an extra turn")
    void permissionExpiresAfterNextExtraTurn() {
        Card top = new FurnaceGremlin();
        harness.setLibrary(player1, List.of(top, new Forest(), new Forest(), new Forest()));
        harness.castFromHand(player1, new WrennsResolve(), "{1}{R}");
        harness.passBothPriorities();
        gd.addExtraTurn(player1.getId());

        harness.passUntil(player1, TurnStep.END_STEP);
        int currentTurn = gd.turnNumber;
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        assertThat(gd.turnNumber).isEqualTo(currentTurn + 1);
        assertThat(ExilePlayPermissions.holders(gd)).containsKey(top.getId());
        harness.passUntil(player1, TurnStep.END_STEP);
        assertThat(ExilePlayPermissions.holders(gd)).containsKey(top.getId());

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(top.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(top);
    }
}
