package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Carbonize;
import com.github.laxika.magicalvibes.cards.i.IllusionaryMask;
import com.github.laxika.magicalvibes.cards.s.ScornfulEgotist;
import com.github.laxika.magicalvibes.cards.s.Stabilizer;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AphettoRunecaster.class, ScornfulEgotist.class, Stabilizer.class, IllusionaryMask.class, Carbonize.class})
class AphettoRunecasterTest extends BaseCardTest {

    @Test
    @DisplayName("Its controller may still draw when it leaves the battlefield before the ability resolves")
    void mayDrawAfterRunecasterLeavesInResponse() {
        Card drawn = new ScornfulEgotist();
        harness.setLibrary(player1, List.of(drawn));
        Permanent runecaster = harness.addToBattlefieldAndReturn(player1, new AphettoRunecaster());
        Permanent egotist = harness.addToBattlefieldAndReturn(player2, new ScornfulEgotist());
        egotist.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.setHand(player2, List.of(new Carbonize()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.RED, 3);

        harness.turnFaceUp(player2, 0);
        assertThat(gd.stack).hasSize(1);
        harness.castAndResolveInstant(player2, 0, runecaster.getId());
        harness.assertNotOnBattlefield(player1, "Aphetto Runecaster");
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Its controller may draw when an opponent's permanent is turned face up")
    void mayDrawWhenAnyPermanentTurnsFaceUp() {
        Card drawn = new ScornfulEgotist();
        harness.setLibrary(player1, List.of(drawn));
        harness.addToBattlefield(player1, new AphettoRunecaster());
        Permanent faceDownPermanent = harness.addToBattlefieldAndReturn(player2, new ScornfulEgotist());
        faceDownPermanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.turnFaceUp(player2, gd.playerBattlefields.get(player2.getId()).indexOf(faceDownPermanent));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(drawn);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
    }

    @Test
    @DisplayName("Its controller may decline to draw")
    void mayDeclineTheDraw() {
        Card drawn = new ScornfulEgotist();
        harness.setLibrary(player1, List.of(drawn));
        harness.addToBattlefield(player1, new AphettoRunecaster());
        Permanent faceDownPermanent = harness.addToBattlefieldAndReturn(player2, new ScornfulEgotist());
        faceDownPermanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.turnFaceUp(player2, gd.playerBattlefields.get(player2.getId()).indexOf(faceDownPermanent));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerDecks.get(player1.getId())).contains(drawn);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(drawn);
    }

    @Test
    @DisplayName("Triggers when it is itself turned face up")
    void mayDrawWhenRunecasterItselfTurnsFaceUp() {
        Card drawn = new ScornfulEgotist();
        harness.setLibrary(player1, List.of(drawn));
        Permanent runecaster = harness.addToBattlefieldAndReturn(player1, new AphettoRunecaster());
        runecaster.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, runecaster);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(drawn);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
    }

    @Test
    @DisplayName("Triggers when a permanent that isn't a creature is turned face up")
    void mayDrawWhenNoncreaturePermanentTurnsFaceUp() {
        Card drawn = new ScornfulEgotist();
        harness.setLibrary(player1, List.of(drawn));
        harness.addToBattlefield(player1, new AphettoRunecaster());
        Permanent faceDownPermanent = harness.addToBattlefieldAndReturn(player2, new Stabilizer());
        faceDownPermanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, faceDownPermanent);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(drawn);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
    }

    @Test
    @DisplayName("Doesn't trigger while it is face down")
    void faceDownRunecasterDoesNotTriggerForAnotherPermanent() {
        Card drawn = new ScornfulEgotist();
        harness.setLibrary(player1, List.of(drawn));
        Permanent runecaster = harness.addToBattlefieldAndReturn(player1, new AphettoRunecaster());
        runecaster.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        Permanent egotist = harness.addToBattlefieldAndReturn(player2, new ScornfulEgotist());
        egotist.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.turnFaceUp(player2, 0);

        assertThat(egotist.isFaceDown()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).contains(drawn);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(drawn);
    }

    @Test
    @DisplayName("Each of two Runecasters offers its own draw when a permanent you control is turned face up")
    void eachRunecasterOffersAnIndependentDrawForAnAlliedPermanent() {
        Card firstDraw = new ScornfulEgotist();
        Card secondDraw = new ScornfulEgotist();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(firstDraw, secondDraw));
        harness.addToBattlefield(player1, new AphettoRunecaster());
        harness.addToBattlefield(player1, new AphettoRunecaster());
        Permanent egotist = harness.addToBattlefieldAndReturn(player1, new ScornfulEgotist());
        egotist.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.turnFaceUp(player1, 2);
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstDraw);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(secondDraw);
        assertThat(gd.stack).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    @DisplayName("Triggers when an Illusionary Mask creature is turned face up by being tapped or dealt damage")
    void mayDrawWhenIllusionaryMaskCreatureTurnsFaceUpAutomatically(boolean tapped) {
        Card drawn = new ScornfulEgotist();
        harness.setLibrary(player1, List.of(drawn));
        harness.addToBattlefield(player1, new AphettoRunecaster());
        harness.addToBattlefield(player1, new IllusionaryMask());
        harness.setHand(player1, List.of(new ScornfulEgotist()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 1, 8, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        Permanent maskedCreature = findPermanent(player1, "Scornful Egotist");
        if (tapped) {
            maskedCreature.tap();
        } else {
            maskedCreature.addMarkedDamage(null, 1);
        }
        assertThat(maskedCreature.isFaceDown()).isFalse();
        harness.passBothPriorities();
        if (!tapped) {
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(maskedCreature.getCard());
        }
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(drawn);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(maskedCreature.isPendingAutomaticTurnFaceUp()).isFalse();
        assertThat(gd.stack).isEmpty();
    }
}
