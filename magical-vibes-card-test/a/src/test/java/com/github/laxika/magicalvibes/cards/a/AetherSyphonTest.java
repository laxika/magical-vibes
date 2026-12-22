package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RiskyShortcut;
import com.github.laxika.magicalvibes.cards.t.TradeTheHelm;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AetherSyphon.class, GrizzlyBears.class, RiskyShortcut.class, TradeTheHelm.class})
class AetherSyphonTest extends BaseCardTest {

    @Test
    @DisplayName("Activating Aether Syphon draws a card and taps it")
    void activatingDrawsAndTaps() {
        Permanent syphon = addSyphon();
        harness.setLibrary(player1, List.of(new AetherSyphon()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 1);
        assertThat(gd.playerHands.get(player1.getId())).anyMatch(card -> card instanceof AetherSyphon);
        assertThat(syphon.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("At max speed, drawing with Aether Syphon mills two cards from each opponent")
    void maxSpeedMillsEachOpponent() {
        addSyphon();
        gd.playerSpeeds.put(player1.getId(), 4);
        harness.setLibrary(player1, List.of(new AetherSyphon()));
        harness.setLibrary(player2, List.of(new AetherSyphon(), new AetherSyphon()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Aether Syphon does not mill below max speed")
    void belowMaxSpeedDoesNotMill() {
        addSyphon();
        gd.playerSpeeds.put(player1.getId(), 3);
        harness.setLibrary(player1, List.of(new AetherSyphon()));
        harness.setLibrary(player2, List.of(new AetherSyphon(), new AetherSyphon()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(2);
    }

    private Permanent addSyphon() {
        return harness.addToBattlefieldAndReturn(player1, new AetherSyphon());
    }

    @Test
    @DisplayName("Controlling Aether Syphon sets speed to 1 only for a player with no speed")
    void enteringStartsEnginesWithoutResettingExistingSpeed() {
        harness.enterBattlefieldAndReturn(player1, new AetherSyphon());
        harness.runStateBasedActions();
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(1);

        gd.playerSpeeds.put(player1.getId(), 3);
        harness.enterBattlefieldAndReturn(player1, new AetherSyphon());
        harness.runStateBasedActions();
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(3);
    }

    @Test
    @DisplayName("Each card drawn from another source triggers milling separately")
    void eachCardDrawnFromAnotherSourceTriggersMilling() {
        addSyphon();
        gd.playerSpeeds.put(player1.getId(), 4);
        harness.setLibrary(player1, List.of(new AetherSyphon(), new AetherSyphon(), new AetherSyphon()));
        harness.setLibrary(player2, List.of(new AetherSyphon(), new AetherSyphon(),
                new AetherSyphon(), new AetherSyphon(), new AetherSyphon()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player1.getId(), 2));
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("An opponent drawing a card does not trigger milling")
    void opponentDrawingDoesNotTriggerMilling() {
        addSyphon();
        gd.playerSpeeds.put(player1.getId(), 4);
        harness.setLibrary(player2, List.of(new AetherSyphon(), new AetherSyphon()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("An opponent with one card in their library mills just that card")
    void millsOnlyAvailableCardsWhenOpponentLibraryHasOneCard() {
        addSyphon();
        gd.playerSpeeds.put(player1.getId(), 4);
        harness.setLibrary(player1, List.of(new AetherSyphon()));
        harness.setLibrary(player2, List.of(new AetherSyphon()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A mill trigger on the stack still resolves after its controller loses max speed")
    void triggeredMillingStillResolvesAfterSpeedDrops() {
        addSyphon();
        gd.playerSpeeds.put(player1.getId(), 4);
        harness.setLibrary(player1, List.of(new AetherSyphon()));
        harness.setLibrary(player2, List.of(new AetherSyphon(), new AetherSyphon()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        assertThat(gd.stack).hasSize(1);
        gd.playerSpeeds.put(player1.getId(), 3);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A mill trigger on the stack still resolves after Aether Syphon leaves the battlefield")
    void triggeredMillingStillResolvesAfterSyphonLeavesBattlefield() {
        Permanent syphon = addSyphon();
        gd.playerSpeeds.put(player1.getId(), 4);
        harness.setLibrary(player1, List.of(new AetherSyphon()));
        harness.setLibrary(player2, List.of(new AetherSyphon(), new AetherSyphon()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        assertThat(gd.stack).hasSize(1);
        gd.playerBattlefields.get(player1.getId()).remove(syphon);
        gd.playerGraveyards.get(player1.getId()).add(syphon.getCard());
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A draw below max speed never triggers, even if max speed is reached afterwards")
    void drawBelowMaxSpeedDoesNotCreateTriggerThatCanResolveAfterSpeedIncreases() {
        addSyphon();
        gd.playerSpeeds.put(player1.getId(), 3);
        harness.setLibrary(player1, List.of(new AetherSyphon()));
        harness.setLibrary(player2, List.of(new AetherSyphon(), new AetherSyphon()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        assertThat(gd.stack).isEmpty();
        gd.playerSpeeds.put(player1.getId(), 4);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("The draw ability cannot be activated while Aether Syphon is tapped")
    void cannotActivateWhileTapped() {
        Permanent syphon = addSyphon();
        syphon.tap();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
    }

    @Test
    @DisplayName("The draw ability cannot be activated with only one mana")
    void cannotActivateWithoutTwoMana() {
        Permanent syphon = addSyphon();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(syphon.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Reaching max speed from an opponent's life loss turns on milling for later draws only")
    void reachingMaxSpeedEnablesMillingForLaterDraws() {
        addSyphon();
        gd.playerSpeeds.put(player1.getId(), 3);
        harness.setHand(player1, List.of(new RiskyShortcut()));
        harness.setLibrary(player1, List.of(new AetherSyphon(), new AetherSyphon(), new AetherSyphon()));
        harness.setLibrary(player2, List.of(new AetherSyphon(), new AetherSyphon(), new AetherSyphon()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        resolveAllTriggers();

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(4);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("An opponent's max speed does not turn on your Aether Syphon")
    void opponentsMaxSpeedDoesNotEnableMilling() {
        addSyphon();
        gd.playerSpeeds.put(player1.getId(), 1);
        gd.playerSpeeds.put(player2.getId(), 4);
        harness.setLibrary(player1, List.of(new AetherSyphon()));
        harness.setLibrary(player2, List.of(new AetherSyphon(), new AetherSyphon()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Two Aether Syphons each trigger on the same draw")
    void twoSyphonsTriggerSeparately() {
        addSyphon();
        addSyphon();
        gd.playerSpeeds.put(player1.getId(), 4);
        harness.setLibrary(player1, List.of(new AetherSyphon()));
        harness.setLibrary(player2, List.of(new AetherSyphon(), new AetherSyphon(),
                new AetherSyphon(), new AetherSyphon(), new AetherSyphon()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Gaining control of Aether Syphon starts your engines and its former controller keeps their speed")
    void gainingControlStartsEnginesAndFormerControllerKeepsSpeed() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent syphon = harness.addToBattlefieldAndReturn(player2, new AetherSyphon());
        gd.playerSpeeds.put(player2.getId(), 2);
        harness.setHand(player1, List.of(new TradeTheHelm()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveSorcery(player1, 0, List.of(bears.getId(), syphon.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(syphon);
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(1);
        assertThat(gd.playerSpeeds.get(player2.getId())).isEqualTo(2);
    }
}
