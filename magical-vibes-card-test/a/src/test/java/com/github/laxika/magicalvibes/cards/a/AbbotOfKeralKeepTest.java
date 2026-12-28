package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FieryImpulse;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.r.Ramroller;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.turn.TurnCleanupService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbbotOfKeralKeep.class, FieryImpulse.class, Mountain.class, Ramroller.class})
class AbbotOfKeralKeepTest extends BaseCardTest {

    private void castAbbot(Player player) {
        harness.castFromHand(player, new AbbotOfKeralKeep(), "{1}{R}");
        harness.passBothPriorities();
        // Resolve the enters-the-battlefield trigger put on the stack by the creature resolving.
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("ETB exiles the top card with end-of-turn play permission at normal costs")
    void etbExilesTopCardWithPlayPermission() {
        Card top = new FieryImpulse();
        Card below = new FieryImpulse();
        harness.setLibrary(player1, List.of(below, top));

        castAbbot(player1);

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getId().equals(below.getId()));
        assertThat(ExilePlayPermissions.holder(gd, below.getId())).isEqualTo(player1.getId());
        assertThat(ExilePlayPermissions.cardsWithDuration(gd, Duration.UNTIL_END_OF_TURN)).contains(below.getId());
        assertThat(ExilePlayPermissions.withoutPayingCardIds(gd)).doesNotContain(below.getId());

        // Only the single top card is exiled.
        assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(top.getId());
    }

    @Test
    @DisplayName("Exiles nothing when the library is empty")
    void exilesNothingWithEmptyLibrary() {
        harness.setLibrary(player1, List.of());

        castAbbot(player1);

        assertThat(ExilePlayPermissions.holders(gd)).isEmpty();
    }

    @Test
    @DisplayName("Play permission is cleared during end-of-turn cleanup")
    void permissionExpiresAtEndOfTurn() {
        Card top = new FieryImpulse();
        harness.setLibrary(player1, List.of(top));

        castAbbot(player1);
        assertThat(ExilePlayPermissions.holders(gd)).containsKey(top.getId());

        harness.inMutationScope(() ->
                GameTestEngineContext.get().getBean(TurnCleanupService.class).applyCleanupResets(gd));

        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(top.getId());
    }

    @Test
    @DisplayName("An exiled creature card can be cast only by paying its mana cost")
    void exiledCreatureRequiresNormalManaCost() {
        Card top = new AbbotOfKeralKeep();
        harness.setLibrary(player1, List.of(top));
        castAbbot(player1);
        gd.playerManaPools.get(player1.getId()).clear();

        assertThatThrownBy(() -> harness.castFromExile(player1, top.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(top);

        harness.addMana(player1, ManaColor.RED, 2);
        harness.castFromExile(player1, top.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(p -> p.getCard().getId().equals(top.getId())).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(top);
    }

    @Test
    @DisplayName("An exiled land can be played as the turn's land play and doesn't trigger prowess")
    void exiledLandCanBePlayedWithoutTriggeringProwess() {
        Card top = new Mountain();
        harness.setLibrary(player1, List.of(top));
        castAbbot(player1);

        harness.castFromExile(player1, top.getId());

        harness.assertOnBattlefield(player1, "Mountain");
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        var abbot = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gqs.getEffectivePower(gd, abbot)).isEqualTo(2);
    }

    @Test
    @DisplayName("An exiled land can't be played after a land was already played this turn")
    void exiledLandStillRequiresAnUnusedLandPlay() {
        Card top = new Mountain();
        harness.setLibrary(player1, List.of(top));
        castAbbot(player1);
        harness.setHand(player1, List.of(new Mountain()));
        harness.playLand(player1, 0);

        assertThatThrownBy(() -> harness.castFromExile(player1, top.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(top);
    }

    @Test
    @DisplayName("An exiled land can't be played outside a main phase")
    void exiledLandCannotBePlayedOutsideAMainPhase() {
        Card top = new Mountain();
        harness.setLibrary(player1, List.of(top));
        castAbbot(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.castFromExile(player1, top.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(top);
    }

    @Test
    @DisplayName("A noncreature spell cast from exile triggers prowess, which resolves before the spell")
    void noncreatureSpellFromExileTriggersProwessBeforeResolving() {
        Card top = new FieryImpulse();
        harness.setLibrary(player1, List.of(top));
        castAbbot(player1);
        var abbot = gd.playerBattlefields.get(player1.getId()).getFirst();
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castFromExile(player1, top.getId(), abbot.getId());

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, abbot)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, abbot)).isEqualTo(2);
    }

    @Test
    @DisplayName("Casting a creature spell doesn't trigger prowess")
    void creatureSpellDoesNotTriggerProwess() {
        var abbot = harness.addToBattlefieldAndReturn(player1, new AbbotOfKeralKeep());
        harness.setLibrary(player1, List.of());

        harness.castFromHand(player1, new AbbotOfKeralKeep(), "{1}{R}");

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, abbot)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, abbot)).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's noncreature spell doesn't trigger prowess")
    void opponentsNoncreatureSpellDoesNotTriggerProwess() {
        var abbot = harness.addToBattlefieldAndReturn(player1, new AbbotOfKeralKeep());
        harness.setHand(player2, List.of(new FieryImpulse()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.passPriority(player1);

        harness.castInstant(player2, 0, abbot.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, abbot)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, abbot)).isEqualTo(1);
    }

    @Test
    @DisplayName("Casting an artifact creature spell doesn't trigger prowess")
    void artifactCreatureSpellDoesNotTriggerProwess() {
        var abbot = harness.addToBattlefieldAndReturn(player1, new AbbotOfKeralKeep());

        harness.castFromHand(player1, new Ramroller(), "{3}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, abbot)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, abbot)).isEqualTo(1);
    }

    @Test
    @DisplayName("An exiled creature card can't be cast outside a main phase")
    void exiledCreatureCannotBeCastOutsideAMainPhase() {
        Card top = new Ramroller();
        harness.setLibrary(player1, List.of(top));
        castAbbot(player1);
        harness.addMana(player1, ManaColor.RED, 3);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.castFromExile(player1, top.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(top);
    }

    @Test
    @DisplayName("Killing Abbot in response neither stops the exile nor the permission to play the card")
    void triggerAndPermissionSurviveAbbotDying() {
        Card top = new Mountain();
        harness.setLibrary(player1, List.of(top));
        harness.castFromHand(player1, new AbbotOfKeralKeep(), "{1}{R}");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player2, List.of(new FieryImpulse()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, harness.getPermanentId(player1, "Abbot of Keral Keep"));

        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Abbot of Keral Keep");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        harness.passBothPriorities();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(top);

        harness.castFromExile(player1, top.getId());

        harness.assertOnBattlefield(player1, "Mountain");
    }

    @Test
    @DisplayName("An exiled instant can't be cast during the next turn and stays exiled")
    void exiledInstantCannotBeCastOnTheNextTurn() {
        Card top = new FieryImpulse();
        harness.setLibrary(player1, List.of(top));
        castAbbot(player1);
        var abbot = gd.playerBattlefields.get(player1.getId()).getFirst();

        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFromExile(player1, top.getId(), abbot.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(top);
    }

    @Test
    @DisplayName("The prowess bonus wears off at end of turn")
    void prowessBonusEndsAtEndOfTurn() {
        var abbot = harness.addToBattlefieldAndReturn(player1, new AbbotOfKeralKeep());
        abbot.setSummoningSick(true);
        var ramroller = harness.addToBattlefieldAndReturn(player2, new Ramroller());
        harness.setHand(player1, List.of(new FieryImpulse()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, ramroller.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, abbot)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, abbot)).isEqualTo(2);

        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, abbot)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, abbot)).isEqualTo(1);
    }

    @Test
    @DisplayName("A card that wasn't played stays exiled and can't be cast after cleanup")
    void unplayedCardRemainsExiledAndCannotBeCastAfterCleanup() {
        Card top = new AbbotOfKeralKeep();
        harness.setLibrary(player1, List.of(top));
        castAbbot(player1);
        harness.inMutationScope(() ->
                GameTestEngineContext.get().getBean(TurnCleanupService.class).applyCleanupResets(gd));
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castFromExile(player1, top.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(top);
    }
}
