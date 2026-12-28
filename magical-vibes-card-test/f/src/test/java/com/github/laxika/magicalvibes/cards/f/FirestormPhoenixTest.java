package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.c.Cytoshape;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.k.KazanduMammoth;
import com.github.laxika.magicalvibes.cards.m.MoonlitWake;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FirestormPhoenix.class, Humility.class})
class FirestormPhoenixTest extends BaseCardTest {

    @Test
    @DisplayName("When Firestorm Phoenix would die, it returns to its owner's hand instead")
    void returnsToHandInsteadOfDying() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new FirestormPhoenix());
        Card phoenixCard = phoenix.getCard();
        Card otherPhoenix = new FirestormPhoenix();

        harness.setHand(player1, List.of(otherPhoenix));
        killPhoenix(phoenix);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(phoenix);
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(card -> card.getId().equals(phoenixCard.getId()));
        assertThat(gd.playerHands.get(player1.getId())).contains(phoenixCard);

        harness.clearMessages();
        harness.publishState();

        assertThat(harness.getConn2().getSentMessages())
                .anyMatch(message -> message.contains("\"opponentHand\":[")
                        && message.contains(phoenixCard.getId().toString()));
    }

    @Test
    @DisplayName("Only the returned Firestorm Phoenix is barred from being played")
    void onlyReturnedCardCannotBePlayed() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new FirestormPhoenix());
        Card returnedPhoenix = phoenix.getCard();
        Card otherPhoenix = new FirestormPhoenix();

        harness.setHand(player1, List.of(otherPhoenix));
        killPhoenix(phoenix);

        harness.addMana(player1, ManaColor.RED, 6);
        assertThatThrownBy(() -> harness.castCreature(player1, 1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(otherPhoenix.getId()));
        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(returnedPhoenix.getId()));
    }

    @Test
    @DisplayName("The play restriction ends when its owner begins their next turn")
    void playRestrictionEndsAtOwnersNextTurn() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new FirestormPhoenix());
        Card returnedPhoenix = phoenix.getCard();

        harness.setHand(player1, List.of());
        killPhoenix(phoenix);

        harness.setHand(player2, List.of());
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 6);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(returnedPhoenix.getId()));
    }

    @Test
    @DisplayName("A stolen Firestorm Phoenix returns to its owner's hand")
    void returnsToOwnersHandWhenControlledByAnotherPlayer() {
        Card phoenixCard = new FirestormPhoenix();
        phoenixCard.setOwnerId(player2.getId());
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, phoenixCard);
        setOwnerAndController(phoenix, player2, player1);

        killPhoenix(phoenix);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(phoenix);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(phoenixCard);
        assertThat(gd.playerHands.get(player2.getId())).contains(phoenixCard);
    }

    @Test
    @DisplayName("A Phoenix that has lost its abilities dies normally")
    void doesNotReturnToHandAfterLosingAbilities() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new FirestormPhoenix());
        harness.addToBattlefield(player2, new Humility());

        phoenix.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(phoenix);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(phoenix.getCard());
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(phoenix.getCard());
    }

    @Test
    @DisplayName("The returned Phoenix stays revealed throughout the intervening opponent turn")
    void revealEndsOnlyAtOwnersNextTurn() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new FirestormPhoenix());
        Card returnedPhoenix = phoenix.getCard();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        killPhoenix(phoenix);

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.clearMessages();
        harness.publishState();
        assertThat(harness.getConn2().getSentMessages())
                .anyMatch(message -> message.contains("\"opponentHand\":[")
                        && message.contains(returnedPhoenix.getId().toString()));

        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.clearMessages();
        harness.publishState();
        assertThat(harness.getConn2().getSentMessages())
                .noneMatch(message -> message.contains(returnedPhoenix.getId().toString()));
        assertThat(gd.playerHands.get(player1.getId())).contains(returnedPhoenix);
    }

    @Test
    @CardUsed({RestInPeace.class, MoonlitWake.class, WrathOfGod.class, GrizzlyBears.class})
    @DisplayName("Under Rest in Peace, Wrath of God asks once about the Phoenix, then both creatures leave together")
    void restInPeaceWrathAsksOnceThenBothCreaturesLeaveTogether() {
        harness.addToBattlefield(player1, new RestInPeace());
        harness.addToBattlefield(player1, new MoonlitWake());
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new FirestormPhoenix());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        harness.forceActivePlayer(player1);
        harness.castFromHand(player1, new WrathOfGod(), "{2}{W}{W}");

        harness.passBothPriorities();

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.options())
                .containsExactlyInAnyOrder("Return it to its owner's hand (Firestorm Phoenix)", "Exile it");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(phoenix);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);

        harness.handleListChoice(player1, "Return it to its owner's hand (Firestorm Phoenix)");

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(phoenix);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
        assertThat(gd.playerHands.get(player1.getId())).contains(phoenix.getCard());
        assertThat(gd.findExiledCard(bears.getCard().getId())).isNotNull();
        assertThat(gd.findExiledCard(phoenix.getCard().getId())).isNull();
        harness.assertNotInGraveyard(player1, "Firestorm Phoenix");
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void killPhoenix(Permanent phoenix) {
        phoenix.setMarkedDamage(2);
        harness.runStateBasedActions();
        harness.passBothPriorities();
    }

    @Test
    @CardUsed({Cytoshape.class, KazanduMammoth.class})
    @DisplayName("Neither face of a double-faced card that returned as a copy of Firestorm Phoenix can be played")
    void bothFacesOfReturnedDoubleFacedCardAreBarred() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player2, new FirestormPhoenix());
        Permanent mammoth = harness.addToBattlefieldAndReturn(player1, new KazanduMammoth());
        Card mammothCard = mammoth.getOriginalCard();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Cytoshape()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, mammoth.getId());
        if (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null) {
            harness.handlePermanentChosen(player1, phoenix.getId());
        }
        killPhoenix(mammoth);
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).containsExactly(mammothCard.getId());
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThat(harness.publishedGameState(player1).playableCardIndices()).isEmpty();
        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }
}
