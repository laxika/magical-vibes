package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardGrantFreePlayUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.Gamble;
import com.github.laxika.magicalvibes.cards.g.GoblinRaider;
import com.github.laxika.magicalvibes.cards.h.HeatRay;
import com.github.laxika.magicalvibes.cards.p.Preordain;
import com.github.laxika.magicalvibes.cards.r.Raze;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.turn.TurnCleanupService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TemporalAperture.class, DarkRitual.class, Forest.class, Gamble.class, HeatRay.class, GoblinRaider.class, Raze.class,
        Preordain.class})
class TemporalApertureTest extends BaseCardTest {

    private Permanent activate() {
        Permanent temporalAperture = harness.addToBattlefieldAndReturn(player1, new TemporalAperture());
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        return temporalAperture;
    }

    @Test
    @DisplayName("Activation pays five generic mana and taps the artifact")
    void activationPaysManaAndTapsArtifact() {
        DarkRitual darkRitual = new DarkRitual();
        harness.setLibrary(player1, List.of(darkRitual));

        Permanent temporalAperture = activate();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(temporalAperture.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Activation reveals the top card and grants delayed free play")
    void activationGrantsFreePlayWithoutImmediateChoice() {
        DarkRitual darkRitual = new DarkRitual();
        harness.setLibrary(player1, List.of(darkRitual));

        activate();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.floatingEffectsOnPlayer(player1.getId(), RevealTopCardGrantFreePlayUntilEndOfTurnEffect.class))
                .extracting(fe -> ((RevealTopCardGrantFreePlayUntilEndOfTurnEffect) fe.effect()).cardId()).containsExactly(darkRitual.getId());
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(darkRitual);
    }

    @Test
    @DisplayName("The revealed top card is visible to both players")
    void revealsTopCardToBothPlayers() {
        DarkRitual darkRitual = new DarkRitual();
        harness.setLibrary(player1, List.of(darkRitual));

        activate();
        harness.clearMessages();
        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\":[[{")
                        && message.contains("Dark Ritual"));
        assertThat(harness.getConn2().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\":[[{")
                        && message.contains("Dark Ritual"));
    }

    @Test
    @DisplayName("The revealed spell can be cast later without paying mana")
    void castsRevealedSpellLaterForFree() {
        DarkRitual darkRitual = new DarkRitual();
        harness.setLibrary(player1, List.of(darkRitual));
        activate();

        harness.castFromLibraryTop(player1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        harness.assertInGraveyard(player1, "Dark Ritual");
        assertThat(gd.hasFloatingEffectOnPlayer(player1.getId(), RevealTopCardGrantFreePlayUntilEndOfTurnEffect.class)).isFalse();
    }

    @Test
    @DisplayName("The permission does not follow a card that leaves the top")
    void permissionEndsWhenCardLeavesTop() {
        DarkRitual darkRitual = new DarkRitual();
        Gamble gamble = new Gamble();
        harness.setLibrary(player1, List.of(darkRitual));
        activate();

        harness.setLibrary(player1, List.of(gamble, darkRitual));
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);

        harness.setLibrary(player1, List.of(darkRitual));
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The revealed land can be played from the top")
    void playsRevealedLandFromTop() {
        Forest forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        activate();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A free X spell uses zero for X")
    void freeXSpellUsesZeroForX() {
        HeatRay heatRay = new HeatRay();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GoblinRaider());
        harness.setLibrary(player1, List.of(heatRay));

        activate();

        harness.castFromLibraryTop(player1, target.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Goblin Raider");
        assertThat(target.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("A later library shuffle ends the free-play permission")
    void laterLibraryShuffleEndsFreePlayPermission() {
        DarkRitual darkRitual = new DarkRitual();
        Forest searchedForest = new Forest();
        Gamble gamble = new Gamble();
        harness.setLibrary(player1, List.of(darkRitual));

        activate();
        harness.setLibrary(player1, List.of(darkRitual, searchedForest));
        harness.castFromHand(player1, gamble, "{R}");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(darkRitual);
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
    }

    private boolean mayPlayFreely() {
        return gd.hasFloatingEffectOnPlayer(player1.getId(), RevealTopCardGrantFreePlayUntilEndOfTurnEffect.class);
    }

    @Test
    @DisplayName("A card put on top ends the permission, even when it leaves the top again")
    void cardPutOnTopEndsPermission() {
        harness.setLibrary(player1, List.of(new DarkRitual()));
        activate();

        gd.playerDecks.get(player1.getId()).addFirst(new Forest());
        assertThat(mayPlayFreely()).isFalse();

        gd.playerDecks.get(player1.getId()).removeFirst();
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Drawing the card ends the permission, even when the card is put back on top")
    void drawingTheCardEndsPermission() {
        DarkRitual darkRitual = new DarkRitual();
        harness.setLibrary(player1, List.of(darkRitual));
        activate();
        harness.setLibrary(player1, List.of(darkRitual, new Forest()));

        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(DrawService.class)
                .resolveDrawCard(gd, player1.getId()));
        assertThat(gd.playerHands.get(player1.getId())).contains(darkRitual);
        gd.playerHands.get(player1.getId()).remove(darkRitual);
        gd.playerDecks.get(player1.getId()).addFirst(darkRitual);

        assertThat(mayPlayFreely()).isFalse();
    }

    @Test
    @DisplayName("A card put on the bottom of the library keeps the permission for the top card")
    void cardPutOnBottomKeepsPermission() {
        harness.setLibrary(player1, List.of(new DarkRitual()));
        activate();

        gd.playerDecks.get(player1.getId()).addLast(new Forest());

        harness.castFromLibraryTop(player1);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Looking at the card and keeping it on top keeps the permission until the card is drawn")
    void scryKeepingTheCardOnTop() {
        DarkRitual darkRitual = new DarkRitual();
        harness.setLibrary(player1, List.of(darkRitual));
        activate();
        harness.setLibrary(player1, List.of(darkRitual, new Forest(), new Forest()));

        harness.castFromHand(player1, new Preordain(), "{U}");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(mayPlayFreely()).isTrue();
    }

    @Test
    @DisplayName("Putting another library card above it and drawing that one doesn't bring the permission back")
    void scryPuttingAnotherCardAbove() {
        DarkRitual darkRitual = new DarkRitual();
        harness.setLibrary(player1, List.of(darkRitual));
        activate();
        harness.setLibrary(player1, List.of(darkRitual, new Forest(), new Forest()));

        harness.castFromHand(player1, new Preordain(), "{U}");
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(1, 0), List.of()));

        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(darkRitual);
        assertThat(mayPlayFreely()).isFalse();
    }

    @Test
    @DisplayName("A cast that fails leaves the card on top and keeps the permission")
    void failedCastKeepsPermission() {
        harness.setLibrary(player1, List.of(new HeatRay()));
        activate();

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1)).isInstanceOf(RuntimeException.class);

        assertThat(mayPlayFreely()).isTrue();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The free-play permission expires at cleanup")
    void permissionExpiresAtCleanup() {
        DarkRitual darkRitual = new DarkRitual();
        harness.setLibrary(player1, List.of(darkRitual));
        activate();

        GameTestEngineContext.get().getBean(TurnCleanupService.class).applyCleanupResets(gd);
        gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));

        assertThat(gd.hasFloatingEffectOnPlayer(player1.getId(), RevealTopCardGrantFreePlayUntilEndOfTurnEffect.class)).isFalse();
    }

    @Test
    @DisplayName("An empty library grants no free-play permission")
    void emptyLibraryGrantsNoPermission() {
        harness.setLibrary(player1, List.of());

        Permanent temporalAperture = activate();

        assertThat(temporalAperture.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.hasFloatingEffectOnPlayer(player1.getId(), RevealTopCardGrantFreePlayUntilEndOfTurnEffect.class)).isFalse();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Free play does not let a creature be cast during combat")
    void freePlayRespectsCreatureTiming() {
        harness.setLibrary(player1, List.of(new GoblinRaider()));
        activate();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.castAndResolveFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Goblin Raider");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The revealed instant can be cast on the opponent's turn")
    void freeInstantCanBeCastOnOpponentsTurn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setLibrary(player1, List.of(new DarkRitual()));
        activate();

        harness.castAndResolveFromLibraryTop(player1);

        harness.assertInGraveyard(player1, "Dark Ritual");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    @DisplayName("Free play does not allow an extra land play")
    void freeLandRespectsLandPlayLimit() {
        harness.setLibrary(player1, List.of(new Forest()));
        activate();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        gd.payLandDrop(player1.getId());

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);

        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A revealed Raze can be cast by paying its additional land sacrifice")
    void freePlayAllowsMandatoryLandSacrifice() {
        harness.setLibrary(player1, List.of(new Raze()));
        activate();
        Permanent sacrificedLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent targetLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.ensurePriority(player1);

        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder().targetId(targetLand.getId())
                .pay(CostPayment.permanents(CostKey.additional(0),
                        List.of(sacrificedLand.getId()))).build());

        harness.assertInGraveyard(player1, "Forest");
        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Raze");
        harness.assertInGraveyard(player2, "Forest");
    }
}
