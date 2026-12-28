package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.r.Reverberate;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.a.AegisOfHonor;
import com.github.laxika.magicalvibes.cards.a.AngelicWall;
import com.github.laxika.magicalvibes.cards.c.CoffinPurge;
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

@CardUsed({Decompose.class, AegisOfHonor.class, AngelicWall.class, CoffinPurge.class})
class DecomposeTest extends BaseCardTest {

    @Test
    void canResolveWithEmptyGraveyards() {
        harness.setGraveyard(player1, List.of());
        harness.setGraveyard(player2, List.of());
        harness.setHand(player1, List.of(new Decompose()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Decompose");
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    void rejectsMoreThanThreeTargets() {
        Card a = new AegisOfHonor();
        Card b = new AegisOfHonor();
        Card c = new AngelicWall();
        Card d = new AngelicWall();
        harness.setGraveyard(player1, List.of(a, b, c, d));
        harness.setHand(player1, List.of(new Decompose()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castSorcery(player1, 0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(a.getId(), b.getId(), c.getId(), d.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsDuplicateTargets() {
        Card a = new AegisOfHonor();
        Card b = new AngelicWall();
        harness.setGraveyard(player1, List.of(a, b));
        harness.setHand(player1, List.of(new Decompose()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castSorcery(player1, 0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(a.getId(), a.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void resolvesRemainingTargetsWhenOneIsExiledInResponse() {
        Card removed = new AegisOfHonor();
        Card remaining = new AngelicWall();
        Card unchosen = new AegisOfHonor();
        harness.setGraveyard(player2, List.of(removed, remaining, unchosen));
        harness.setHand(player1, List.of(new Decompose()));
        harness.setHand(player2, List.of(new CoffinPurge()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(removed.getId(), remaining.getId()));
        harness.castAndResolveInstant(player2, 0, removed.getId());
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(remaining, unchosen);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(unchosen).doesNotContain(remaining, removed);
        assertThat(gd.exiledCards.stream().map(e -> e.card().getId()))
                .contains(removed.getId(), remaining.getId()).doesNotContain(unchosen.getId());
        harness.assertInGraveyard(player1, "Decompose");
    }

    @Test
    @DisplayName("Exiles up to three chosen cards from a single graveyard")
    void exilesThreeFromOneGraveyard() {
        Card a = new AegisOfHonor();
        Card b = new AegisOfHonor();
        Card c = new AngelicWall();
        harness.setGraveyard(player1, List.of(a, b, c));
        harness.setHand(player1, List.of(new Decompose()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castSorcery(player1, 0);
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
        Card opponentCard = new AegisOfHonor();
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.setHand(player1, List.of(new Decompose()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId()))
                .noneMatch(card -> card.getId().equals(opponentCard.getId()));
        assertThat(gd.exiledCards.stream().map(e -> e.card().getId())).contains(opponentCard.getId());
    }

    @Test
    @DisplayName("Choosing fewer than three targets leaves the rest in the graveyard")
    void choosingFewerLeavesRest() {
        Card chosen = new AegisOfHonor();
        Card left = new AngelicWall();
        harness.setGraveyard(player1, List.of(chosen, left));
        harness.setHand(player1, List.of(new Decompose()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(chosen.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(left.getId()))
                .noneMatch(card -> card.getId().equals(chosen.getId()));
    }

    @Test
    @DisplayName("May choose no cards")
    void mayChooseNoCards() {
        Card left = new AngelicWall();
        harness.setGraveyard(player1, List.of(left));
        harness.setHand(player1, List.of(new Decompose()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(left);
        assertThat(gd.exiledCards.stream().map(e -> e.card().getId())).doesNotContain(left.getId());
    }

    @Test
    @DisplayName("Targets must all come from a single graveyard")
    void rejectsTargetsAcrossTwoGraveyards() {
        Card mine = new AegisOfHonor();
        Card theirs = new AngelicWall();
        harness.setGraveyard(player1, List.of(mine));
        harness.setGraveyard(player2, List.of(theirs));
        harness.setHand(player1, List.of(new Decompose()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castSorcery(player1, 0);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds())
                .contains(mine.getId(), theirs.getId());

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(mine.getId(), theirs.getId())))
                .isInstanceOf(IllegalStateException.class);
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
        harness.setHand(player1, List.of(new Decompose(), new Reverberate()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castSorcery(player1, 0);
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
