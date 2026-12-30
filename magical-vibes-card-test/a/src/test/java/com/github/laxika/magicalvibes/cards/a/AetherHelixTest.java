package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.cards.s.SnakeskinVeil;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AetherHelix.class, GrizzlyBears.class, HolyDay.class, Forest.class, SnakeskinVeil.class, Twincast.class})
class AetherHelixTest extends BaseCardTest {

    @Test
    @DisplayName("Returns a target permanent to its owner's hand and a permanent card from your graveyard to your hand")
    void returnsPermanentAndGraveyardCard() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card graveyardCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new AetherHelix()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castSorcery(player1, 0, List.of(permanent.getId(), graveyardCard.getId()));
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.playerHands.get(player1.getId())).anyMatch(card -> card.getId().equals(graveyardCard.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(card -> card.getId().equals(graveyardCard.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).anyMatch(card -> card.getId().equals(permanent.getCard().getId()));
        harness.assertInGraveyard(player1, "Aether Helix");
    }

    @Test
    @DisplayName("Cannot cast without both required targets")
    void requiresBothTargets() {
        Card graveyardCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new AetherHelix()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(graveyardCard.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a non-permanent card in a graveyard")
    void cannotTargetNonPermanentCardFromGraveyard() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card graveyardCard = new HolyDay();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new AetherHelix()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(permanent.getId(), graveyardCard.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a permanent card in an opponent's graveyard")
    void cannotTargetOpponentsGraveyard() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card graveyardCard = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(graveyardCard));
        prepareHelix();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(permanent.getId(), graveyardCard.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot cast with only a permanent target and no graveyard target")
    void requiresGraveyardTargetEvenWithLegalPermanentTarget() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareHelix();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(permanent.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can return a permanent you control along with a card from your graveyard")
    void canReturnOwnPermanent() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card graveyardCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(graveyardCard));
        prepareHelix();

        harness.castSorcery(player1, 0, List.of(permanent.getId(), graveyardCard.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        assertThat(harness.getGameData().playerHands.get(player1.getId()))
                .extracting(Card::getId).containsExactlyInAnyOrder(permanent.getCard().getId(), graveyardCard.getId());
    }

    @Test
    @DisplayName("Still returns the graveyard card when the targeted permanent has left the battlefield")
    void stillReturnsGraveyardCardWhenPermanentTargetLeaves() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card graveyardCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(graveyardCard));
        prepareHelix();
        harness.castSorcery(player1, 0, List.of(permanent.getId(), graveyardCard.getId()));
        harness.getGameData().playerBattlefields.get(player2.getId()).remove(permanent);
        harness.setGraveyard(player2, List.of(permanent.getCard()));

        harness.passBothPriorities();

        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertNotInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Still returns the permanent when the targeted card has left the graveyard")
    void stillBouncesPermanentWhenGraveyardTargetLeaves() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card graveyardCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(graveyardCard));
        prepareHelix();
        harness.castSorcery(player1, 0, List.of(permanent.getId(), graveyardCard.getId()));
        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(graveyardCard));

        harness.passBothPriorities();

        harness.assertInHand(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotInHand(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Aether Helix");
    }

    @Test
    @DisplayName("Can return lands from both the battlefield and your graveyard")
    void canReturnLandsFromBothZones() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, new Forest());
        Card graveyardCard = new Forest();
        harness.setGraveyard(player1, List.of(graveyardCard));
        prepareHelix();

        harness.castSorcery(player1, 0, List.of(permanent.getId(), graveyardCard.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Forest");
        harness.assertNotInGraveyard(player1, "Forest");
        harness.assertInHand(player2, "Forest");
        harness.assertNotOnBattlefield(player2, "Forest");
    }

    @Test
    @DisplayName("Returns the permanent before the graveyard card")
    void bouncesPermanentBeforeReturningGraveyardCard() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, new Forest());
        Card graveyardCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(graveyardCard));
        prepareHelix();

        harness.castSorcery(player1, 0, List.of(permanent.getId(), graveyardCard.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player2, "Forest");
        harness.assertInHand(player1, "Grizzly Bears");
        GameData gd = harness.getGameData();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText).toList())
                .containsSubsequence("Forest is returned to its owner's hand.",
                        gd.playerIdToName.get(player1.getId()) + " puts Grizzly Bears from their graveyard into their hand.");
    }

    @Test
    @DisplayName("Does nothing when both targets have left their zones")
    void resolvesNeitherReturnWhenBothTargetsLeave() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card graveyardCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(graveyardCard));
        prepareHelix();
        harness.castSorcery(player1, 0, List.of(permanent.getId(), graveyardCard.getId()));
        harness.getGameData().playerBattlefields.get(player2.getId()).remove(permanent);
        harness.setGraveyard(player2, List.of(permanent.getCard()));
        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(graveyardCard));

        harness.passBothPriorities();

        harness.assertNotInHand(player1, "Grizzly Bears");
        harness.assertNotInHand(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Aether Helix");
    }

    @Test
    @DisplayName("Leaves a permanent that gained hexproof in response but still returns the graveyard card")
    void stillReturnsGraveyardCardWhenPermanentGainsHexproof() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card graveyardCard = new Forest();
        harness.setGraveyard(player1, List.of(graveyardCard));
        prepareHelix();
        harness.castSorcery(player1, 0, List.of(permanent.getId(), graveyardCard.getId()));

        harness.setHand(player2, List.of(new SnakeskinVeil()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.castInstant(player2, 0, permanent.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotInHand(player2, "Grizzly Bears");
        harness.assertInHand(player1, "Forest");
        harness.assertNotInGraveyard(player1, "Forest");
        harness.assertInGraveyard(player1, "Aether Helix");
    }

    @Test
    @DisplayName("Returns a permanent controlled by another player to its owner's hand")
    void returnsStolenPermanentToItsOwner() {
        Card stolenCard = new GrizzlyBears();
        stolenCard.setOwnerId(player1.getId());
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, stolenCard);
        setOwnerAndController(permanent, player1, player2);
        Card graveyardCard = new Forest();
        harness.setGraveyard(player1, List.of(graveyardCard));
        prepareHelix();

        harness.castSorcery(player1, 0, List.of(permanent.getId(), graveyardCard.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotInHand(player2, "Grizzly Bears");
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Forest");
    }

    private void prepareHelix() {
        harness.setHand(player1, List.of(new AetherHelix()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }

    @Test
    @DisplayName("An opponent's copy may bounce another permanent and return a card from the opponent's own graveyard")
    void opponentsCopyTakesNewTargets() {
        Permanent bounced = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new Forest());
        Card ownCard = new GrizzlyBears();
        Card opponentsCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentsCard));
        AetherHelix helix = new AetherHelix();
        harness.setHand(player1, List.of(helix));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, List.of(bounced.getId(), ownCard.getId()));
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, helix.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, other.getId());
        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(opponentsCard.getId());
        harness.handlePermanentChosen(player2, opponentsCard.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(bounced);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(opponentsCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ownCard);

        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).contains(ownCard, bounced.getCard());
    }
}
