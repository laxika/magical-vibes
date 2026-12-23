package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.a.AGoodThing;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.Naturalize;
import com.github.laxika.magicalvibes.cards.s.SavannahLions;
import com.github.laxika.magicalvibes.cards.s.SuperShredder;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AGoodThing.class, DescentIntoMadness.class, GrizzlyBears.class, SavannahLions.class, Naturalize.class, SuperShredder.class})
class DescentIntoMadnessTest extends BaseCardTest {

    @Test
    @DisplayName("First upkeep adds a despair counter and each player exiles one object")
    void firstUpkeepExilesOneEach() {
        emptyHands();
        Permanent descent = addDescent(player1);
        Permanent bears = addCreature(player1, new GrizzlyBears());
        Permanent lions = addCreature(player2, new SavannahLions());

        triggerUpkeep(player1);

        assertThat(descent.getCounterCount(CounterType.DESPAIR)).isEqualTo(1);

        // Player 1 controls Descent + Grizzly Bears, so they must choose; player 2 only has the
        // Lions, which is auto-exiled with no prompt.
        answerChoice(player1, bears.getId());

        assertThat(battlefield(player1)).doesNotContain(bears);
        assertThat(battlefield(player2)).doesNotContain(lions);
        assertThat(exiledCardIds()).contains(bears.getCard().getId(), lions.getCard().getId());
        assertThat(battlefield(player1)).contains(descent);
    }

    @Test
    @DisplayName("Every chosen permanent is exiled in one event, so each sees the others leave (CR 603.10a)")
    void chosenPermanentsLeaveTogether() {
        emptyHands();
        Permanent shredder = addCreature(player1, new SuperShredder());
        Permanent descent = addDescent(player1);
        descent.setCounterCount(CounterType.DESPAIR, 1);

        triggerUpkeep(player1);

        assertThat(battlefield(player1)).doesNotContain(shredder, descent);
        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals("Super Shredder")).hasSize(1);
    }

    @Test
    @DisplayName("Exile count scales with despair counters already on the enchantment")
    void exileCountScalesWithCounters() {
        emptyHands();
        Permanent descent = addDescent(player1);
        descent.setCounterCount(CounterType.DESPAIR, 1);
        Permanent bears = addCreature(player1, new GrizzlyBears());
        Permanent lions = addCreature(player1, new SavannahLions());

        triggerUpkeep(player1);

        // Counter goes to 2, so player 1 exiles two of their three permanents.
        assertThat(descent.getCounterCount(CounterType.DESPAIR)).isEqualTo(2);
        answerChoice(player1, bears.getId(), lions.getId());

        assertThat(battlefield(player1)).containsExactly(descent);
        assertThat(exiledCardIds()).contains(bears.getCard().getId(), lions.getCard().getId());
    }

    @Test
    @DisplayName("A player may exile cards from their hand instead of permanents")
    void handCardsAreValidChoices() {
        emptyHands();
        addDescent(player1);
        Card handCard = new GrizzlyBears();
        harness.setHand(player1, List.of(handCard));

        triggerUpkeep(player1);

        // Descent itself plus the hand card are the two choosable objects; keeping Descent means
        // exiling the hand card.
        answerChoice(player1, handCard.getId());

        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(handCard);
        assertThat(exiledCardIds()).contains(handCard.getId());
    }

    @Test
    @DisplayName("Descent into Madness can eat itself when it is the only object")
    void exilesItselfWhenSoleObject() {
        emptyHands();
        Permanent descent = addDescent(player1);

        triggerUpkeep(player1);

        // Only one object: no prompt, it is exiled automatically.
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(battlefield(player1)).doesNotContain(descent);
        assertThat(exiledCardIds()).contains(descent.getCard().getId());
    }

    @Test
    @DisplayName("A player with no permanents and an empty hand exiles nothing")
    void emptyPlayerExilesNothing() {
        emptyHands();
        addDescent(player1);
        Permanent bears = addCreature(player1, new GrizzlyBears());

        triggerUpkeep(player1);
        answerChoice(player1, bears.getId());

        assertThat(battlefield(player2)).isEmpty();
        assertThat(exiledCardIds()).containsExactly(bears.getCard().getId());
    }

    @Test
    @DisplayName("A player can mix permanents and hand cards in one exile choice")
    void mixesPermanentsAndHandCards() {
        emptyHands();
        Permanent descent = addDescent(player1);
        descent.setCounterCount(CounterType.DESPAIR, 1);
        Permanent bears = addCreature(player1, new GrizzlyBears());
        Card handCard = new SavannahLions();
        harness.setHand(player1, List.of(handCard));

        triggerUpkeep(player1);
        answerChoice(player1, bears.getId(), handCard.getId());

        assertThat(battlefield(player1)).containsExactly(descent);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(exiledCardIds()).containsExactlyInAnyOrder(bears.getCard().getId(), handCard.getId());
    }

    @Test
    @DisplayName("Players with fewer than X objects exile their entire battlefield and hand")
    void exilesAllAvailableObjectsWhenCountIsTooLarge() {
        emptyHands();
        Permanent descent = addDescent(player1);
        descent.setCounterCount(CounterType.DESPAIR, 4);
        Permanent bears = addCreature(player1, new GrizzlyBears());
        Card handCard = new SavannahLions();
        harness.setHand(player2, List.of(handCard));

        triggerUpkeep(player1);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(battlefield(player1)).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(exiledCardIds()).containsExactlyInAnyOrder(
                descent.getCard().getId(), bears.getCard().getId(), handCard.getId());
    }

    @Test
    @DisplayName("The enchantment does not trigger during its opponent's upkeep")
    void doesNotTriggerOnOpponentsUpkeep() {
        emptyHands();
        Permanent descent = addDescent(player1);

        triggerUpkeep(player2);

        assertThat(descent.getCounterCount(CounterType.DESPAIR)).isZero();
        assertThat(battlefield(player1)).containsExactly(descent);
        assertThat(exiledCardIds()).isEmpty();
    }

    @Test
    @DisplayName("All players choose before any selected objects are exiled")
    void waitsForBothPlayersBeforeExiling() {
        emptyHands();
        Permanent descent = addDescent(player1);
        Permanent bears = addCreature(player1, new GrizzlyBears());
        Permanent lions = addCreature(player2, new SavannahLions());
        Permanent otherBears = addCreature(player2, new GrizzlyBears());

        triggerUpkeep(player1);
        answerChoice(player1, descent.getId());

        assertThat(exiledCardIds()).isEmpty();
        assertThat(battlefield(player1)).containsExactly(descent, bears);
        assertThat(battlefield(player2)).containsExactly(lions, otherBears);
        answerChoice(player2, lions.getId());

        assertThat(battlefield(player1)).containsExactly(bears);
        assertThat(battlefield(player2)).containsExactly(otherBears);
        assertThat(exiledCardIds()).containsExactlyInAnyOrder(descent.getCard().getId(), lions.getCard().getId());
    }

    @Test
    @DisplayName("Removing the enchantment in response uses its last battlefield counter count")
    void usesLastKnownCountersWhenSourceIsDestroyed() {
        emptyHands();
        Permanent descent = addDescent(player1);
        descent.setCounterCount(CounterType.DESPAIR, 1);
        Permanent bears = addCreature(player1, new GrizzlyBears());
        Permanent lions = addCreature(player2, new SavannahLions());
        harness.setHand(player1, List.of(new Naturalize()));

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, descent.getId());
        harness.passBothPriorities();
        assertThat(battlefield(player1)).doesNotContain(descent);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(battlefield(player1)).isEmpty();
        assertThat(battlefield(player2)).isEmpty();
        assertThat(exiledCardIds()).containsExactlyInAnyOrder(bears.getCard().getId(), lions.getCard().getId());
    }

    @Test
    @DisplayName("An exile choice cannot exceed the required number of objects")
    void rejectsTooManyExileChoices() {
        emptyHands();
        Permanent descent = addDescent(player1);
        Permanent bears = addCreature(player1, new GrizzlyBears());

        triggerUpkeep(player1);

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1,
                List.of(descent.getId(), bears.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(exiledCardIds()).isEmpty();
        answerChoice(player1, bears.getId());
        assertThat(battlefield(player1)).containsExactly(descent);
    }

    @Test
    @DisplayName("Each chooser is shown only their own hand, and the log counts a chosen hand card without naming it")
    void handCardsStayHidden() {
        emptyHands();
        addDescent(player1);
        Permanent bears = addCreature(player2, new GrizzlyBears());
        Permanent lions = addCreature(player2, new SavannahLions());
        Card ownCard = new SavannahLions();
        Card opponentCard = new GrizzlyBears();
        harness.setHand(player1, List.of(ownCard));
        harness.setHand(player2, List.of(opponentCard));

        triggerUpkeep(player1);

        assertThat(harness.promptCardIds(player1)).containsExactly(ownCard.getId());
        answerChoice(player1, ownCard.getId());

        assertThat(harness.promptCardIds(player2)).containsExactly(opponentCard.getId());
        answerChoice(player2, lions.getId());

        assertThat(gd.gameLog).anySatisfy(line -> assertThat(line.renderFor(player2.getId()))
                .isEqualTo("Chosen by each player: Savannah Lions, 1 card from "
                        + gd.playerIdToName.get(player1.getId()) + "'s hand."));

        assertThat(exiledCardIds()).containsExactlyInAnyOrder(ownCard.getId(), lions.getCard().getId());
        assertThat(battlefield(player2)).containsExactly(bears);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(opponentCard);
    }

    /** Hand cards are legal picks, so the default starting hands must be cleared to isolate a case. */
    @Test
    @DisplayName("A Good Thing can't be exiled by its controller's Descent into Madness, so it is no choice")
    void permanentProtectedFromOwnAbilitiesIsNoChoice() {
        emptyHands();
        addDescent(player1);
        Permanent goodThing = harness.addToBattlefieldAndReturn(player1, new AGoodThing());
        Permanent bears = addCreature(player1, new GrizzlyBears());

        triggerUpkeep(player1);
        resolveAllTriggers();

        assertThatThrownBy(() -> answerChoice(player1, goodThing.getId())).isInstanceOf(RuntimeException.class);
        answerChoice(player1, bears.getId());
        assertThat(battlefield(player1)).contains(goodThing).doesNotContain(bears);
    }

    @Test
    @DisplayName("A Good Thing is a choice for an opponent's Descent into Madness")
    void permanentIsAChoiceForAnOpponentsAbility() {
        emptyHands();
        addDescent(player1);
        Permanent goodThing = harness.addToBattlefieldAndReturn(player2, new AGoodThing());

        triggerUpkeep(player1);

        assertThat(battlefield(player2)).doesNotContain(goodThing);
    }

    private void emptyHands() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
    }

    private Permanent addDescent(Player owner) {
        return addCreature(owner, new DescentIntoMadness());
    }

    private Permanent addCreature(Player owner, Card card) {
        return harness.addToBattlefieldAndReturn(owner, card);
    }

    private List<Permanent> battlefield(Player player) {
        return gd.playerBattlefields.get(player.getId());
    }

    private List<UUID> exiledCardIds() {
        return gd.exiledCards.stream().map(e -> e.card().getId()).toList();
    }

    private void triggerUpkeep(Player activePlayer) {
        advanceToUpkeep(activePlayer);
        harness.passBothPriorities(); // resolve the trigger
    }

    /** Answers the choice with permanents (by permanent id) and hand cards (by card id). */
    private void answerChoice(Player player, UUID... ids) {
        PendingInteraction.MultiPermanentChoice pending = gd.interaction
                .activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(pending).isNotNull();
        assertThat(pending.playerId()).isEqualTo(player.getId());
        harness.handleMultiplePermanentsChosen(player, List.of(ids));
    }
}
