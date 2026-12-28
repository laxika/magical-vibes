package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.r.Reverberate;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.cards.b.BanditsHaul;
import com.github.laxika.magicalvibes.cards.d.DuneBeetle;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ScarabFeast.class, DuneBeetle.class, GiantSpider.class, GroundSeal.class})
class ScarabFeastTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles up to three chosen cards from a single graveyard")
    void exilesThreeFromOneGraveyard() {
        Card a = new DuneBeetle();
        Card b = new DuneBeetle();
        Card c = new GiantSpider();
        harness.setGraveyard(player1, List.of(a, b, c));
        harness.setHand(player1, List.of(new ScarabFeast()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        List<UUID> targets = List.of(a.getId(), b.getId(), c.getId());
        harness.handleMultipleCardsChosen(player1, targets);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> targets.contains(card.getId()));
        assertThat(gd.exiledCards.stream().map(e -> e.card().getId()))
                .contains(a.getId(), b.getId(), c.getId());
    }

    @Test
    @DisplayName("Can exile cards from an opponent's graveyard")
    void exilesFromOpponentGraveyard() {
        Card opponentCard = new DuneBeetle();
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new ScarabFeast()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId()))
                .noneMatch(card -> card.getId().equals(opponentCard.getId()));
        assertThat(gd.exiledCards.stream().map(e -> e.card().getId())).contains(opponentCard.getId());
    }

    @Test
    @DisplayName("Choosing fewer than three targets leaves the rest in the graveyard")
    void choosingFewerLeavesRest() {
        Card chosen = new DuneBeetle();
        Card left = new GiantSpider();
        harness.setGraveyard(player1, List.of(chosen, left));
        harness.setHand(player1, List.of(new ScarabFeast()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(chosen.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(left.getId()))
                .noneMatch(card -> card.getId().equals(chosen.getId()));
    }

    @Test
    @DisplayName("Targets must all come from a single graveyard")
    void rejectsTargetsAcrossTwoGraveyards() {
        Card mine = new DuneBeetle();
        Card theirs = new GiantSpider();
        harness.setGraveyard(player1, List.of(mine));
        harness.setGraveyard(player2, List.of(theirs));
        harness.setHand(player1, List.of(new ScarabFeast()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        // Both graveyards' cards are legal targets, but picking one from each is illegal.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds())
                .contains(mine.getId(), theirs.getId());

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(mine.getId(), theirs.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cycling discards the card and draws one")
    void cyclingDrawsACard() {
        harness.setHand(player1, List.of(new ScarabFeast()));
        harness.setLibrary(player1, List.of(new DuneBeetle()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Scarab Feast");
        harness.assertInHand(player1, "Dune Beetle");
    }

    @Test
    void cyclingDiscardsAsCostBeforeDrawing() {
        harness.setHand(player1, List.of(new ScarabFeast()));
        harness.setLibrary(player1, List.of(new DuneBeetle()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateHandAbility(player1, 0, null);

        harness.assertInGraveyard(player1, "Scarab Feast");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Dune Beetle");
    }

    @Test
    void canChooseZeroTargetsWhenCardsAreAvailable() {
        Card untouched = new DuneBeetle();
        harness.setGraveyard(player2, List.of(untouched));
        harness.setHand(player1, List.of(new ScarabFeast()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(untouched);
        assertThat(gd.exiledCards).isEmpty();
        harness.assertInGraveyard(player1, "Scarab Feast");
    }

    @Test
    void canCastWithEmptyGraveyards() {
        harness.setGraveyard(player1, List.of());
        harness.setGraveyard(player2, List.of());
        harness.setHand(player1, List.of(new ScarabFeast()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.exiledCards).isEmpty();
        harness.assertInGraveyard(player1, "Scarab Feast");
    }

    @Test
    void rejectsMoreThanThreeTargets() {
        Card a = new DuneBeetle();
        Card b = new DuneBeetle();
        Card c = new GiantSpider();
        Card d = new GiantSpider();
        harness.setGraveyard(player2, List.of(a, b, c, d));
        harness.setHand(player1, List.of(new ScarabFeast()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(a.getId(), b.getId(), c.getId(), d.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void canExileNoncreatureCards() {
        Card instant = new ScarabFeast();
        harness.setGraveyard(player2, List.of(instant));
        harness.setHand(player1, List.of(new ScarabFeast()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(instant.getId()));
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.exiledCards.stream().map(e -> e.card().getId())).containsExactly(instant.getId());
    }

    @Test
    void exilesRemainingLegalTargetAfterAnotherTargetLeaves() {
        Card removed = new DuneBeetle();
        Card remaining = new GiantSpider();
        harness.setGraveyard(player2, List.of(removed, remaining));
        harness.setHand(player1, List.of(new ScarabFeast(), new ScarabFeast()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(removed.getId(), remaining.getId()));
        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(removed.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(remaining);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.exiledCards.stream().map(e -> e.card().getId()))
                .containsExactlyInAnyOrder(removed.getId(), remaining.getId());
    }

    @Test
    @CardUsed({BanditsHaul.class})
    @DisplayName("Choosing a card in an opponent's graveyard as it is cast commits a crime")
    void targetingOpponentGraveyardCommitsCrime() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        Card opponentCard = new DuneBeetle();
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new ScarabFeast()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));
        harness.passBothPriorities();

        assertThat(haul.getCounterCount(CounterType.LOOT)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can be cast with no targets while cards in graveyards can't be targeted")
    void canBeCastWithNoTargetsUnderGroundSeal() {
        harness.addToBattlefield(player2, new GroundSeal());
        harness.setGraveyard(player2, List.of(new DuneBeetle()));
        harness.setHand(player1, List.of(new ScarabFeast()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Dune Beetle");
    }

    @Test
    @DisplayName("New targets for a copy have to be in the same graveyard as the target kept")
    void copyKeepsToASingleGraveyard() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        Card elsewhere = new GrizzlyBears();
        castCopied(List.of(first, second, third), List.of(elsewhere), first, second);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(third.getId()).doesNotContain(elsewhere.getId());
        harness.handlePermanentChosen(player1, third.getId());

        assertThat(copyTargets(second)).containsExactly(third.getId(), second.getId());
    }

    @Test
    @DisplayName("A copy keeps a target that has become illegal while its other target changes")
    void copyKeepsAnIllegalTargetUnchanged() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        castCopied(List.of(first, second, third), List.of(), first, second);
        gd.playerGraveyards.get(player1.getId()).remove(second);
        harness.setExile(player1, List.of(second));

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, third.getId());

        assertThat(copyTargets(second)).containsExactly(third.getId(), second.getId());
    }

    /** Casts the spell with the two targets and Reverberate on it. */
    private void castCopied(List<Card> own, List<Card> opponents, Card first, Card second) {
        harness.setGraveyard(player1, own);
        harness.setGraveyard(player2, opponents);
        harness.setHand(player1, List.of(new ScarabFeast(), new Reverberate()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));
        harness.castInstant(player1, 0, gd.stack.getLast().getCard().getId());
    }

    /** Leaves the copy's other target as it is, {@code kept}, and reads its targets. */
    private List<UUID> copyTargets(Card kept) {
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, false);
        } else if (gd.interaction.activeInteraction() instanceof PendingInteraction.PermanentChoice) {
            harness.handlePermanentChosen(player1, kept.getId());
        }
        return gd.stack.getLast().getTargetCardIds();
    }
}
