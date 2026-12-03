package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ObscuraConfluence.class, GrizzlyBears.class, SerraAngel.class, Plains.class})
class ObscuraConfluenceTest extends BaseCardTest {

    @Test
    @DisplayName("Repeated ability removal mode sets creature to one one until end of turn")
    void repeatedAbilityRemovalModeSetsCreatureToOneOneUntilEndOfTurn() {
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        harness.setHand(player1, List.of(new ObscuraConfluence()));

        cast(new int[]{0, 0, 0}, List.of(angel.getId(), angel.getId(), angel.getId()));

        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, angel, Keyword.FLYING)).isFalse();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, angel, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Connive mode draws and adds counter after discarding nonland")
    void conniveModeDrawsAndAddsCounterAfterDiscardingNonland() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ObscuraConfluence(), new SerraAngel()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        cast(new int[]{1, 0, 0}, List.of(creature.getId(), creature.getId(), creature.getId()));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        List<Card> hand = gd.playerHands.get(player1.getId());
        harness.handleCardChosen(player1, hand.indexOf(hand.stream()
                .filter(card -> card.getName().equals("Serra Angel"))
                .findFirst().orElseThrow()));

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .contains("Grizzly Bears");
    }

    @Test
    @DisplayName("Target player returns creature from their graveyard to hand")
    void targetPlayerReturnsCreatureFromTheirGraveyardToHand() {
        Card creature = new GrizzlyBears();
        Permanent battlefieldCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player2, List.of(creature));
        harness.setHand(player1, List.of(new ObscuraConfluence()));

        cast(new int[]{0, 0, 2}, List.of(battlefieldCreature.getId(), battlefieldCreature.getId(), player2.getId()));

        harness.assertInHand(player2, "Grizzly Bears");
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Creature modes reject noncreature targets")
    void creatureModesRejectNoncreatureTargets() {
        harness.setHand(player1, List.of(new ObscuraConfluence()));
        addMana();

        assertThatThrownBy(() -> harness.castModalInstant(player1, 0,
                ChooseOneEffect.encodeRepeatedModeSelection(3, 0, 0, 0),
                List.of(player1.getId(), player1.getId(), player1.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Opponent creature controller draws and discards for connive")
    void opponentCreatureControllerDrawsAndDiscardsForConnive() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ObscuraConfluence(), new GrizzlyBears()));
        harness.setHand(player2, List.of(new SerraAngel()));
        harness.setLibrary(player1, List.of(new SerraAngel()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));

        cast(new int[]{0, 0, 1}, List.of(creature.getId(), creature.getId(), creature.getId()));

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getName)
                .containsExactly("Serra Angel", "Grizzly Bears");
        harness.handleCardChosen(player2, 0);

        harness.assertInGraveyard(player2, "Serra Angel");
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Discarding land to connive does not add counter")
    void discardingLandToConniveDoesNotAddCounter() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ObscuraConfluence(), new Plains()));
        harness.setLibrary(player1, List.of(new SerraAngel()));

        cast(new int[]{0, 0, 1}, List.of(creature.getId(), creature.getId(), creature.getId()));
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Plains");
        harness.assertInHand(player1, "Serra Angel");
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(1);
    }

    @Test
    @DisplayName("Repeated connive resolves three separate draw discard choices")
    void repeatedConniveResolvesThreeSeparateDrawDiscardChoices() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ObscuraConfluence(), new SerraAngel()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        cast(new int[]{1, 1, 1}, List.of(creature.getId(), creature.getId(), creature.getId()));

        for (int i = 0; i < 3; i++) {
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
            assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
            harness.handleCardChosen(player1, 0);
        }

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Each return mode's own target player chooses from their own graveyard, a lone card unasked")
    void returnModesTargetingDifferentPlayersEachChooseFromTheirOwnGraveyard() {
        Card ownKept = new GrizzlyBears();
        Card ownReturned = new SerraAngel();
        Card opposingKept = new GrizzlyBears();
        Card opposingReturned = new SerraAngel();
        harness.setGraveyard(player1, List.of(ownKept, ownReturned));
        harness.setGraveyard(player2, List.of(opposingKept, opposingReturned));
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new ObscuraConfluence()));

        cast(new int[]{2, 2, 2}, List.of(player1.getId(), player2.getId(), player1.getId()));

        PendingInteraction.MultiGraveyardChoice first =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(first.playerId()).isEqualTo(player1.getId());
        assertThat(first.cards()).containsExactlyInAnyOrder(ownKept, ownReturned);
        harness.handleMultipleCardsChosen(player1, List.of(ownReturned.getId()));

        PendingInteraction.MultiGraveyardChoice second =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(second.playerId()).isEqualTo(player2.getId());
        assertThat(second.cards()).containsExactlyInAnyOrder(opposingKept, opposingReturned);
        harness.handleMultipleCardsChosen(player2, List.of(opposingReturned.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ownReturned, ownKept);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(opposingReturned);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opposingKept);
    }

    @Test
    @DisplayName("Repeated return lets target player choose and ignores noncreature cards")
    void repeatedReturnLetsTargetPlayerChooseAndIgnoresNoncreatureCards() {
        Card noncreature = new ObscuraConfluence();
        Card angel = new SerraAngel();
        harness.setGraveyard(player2, List.of(noncreature, new GrizzlyBears(), angel));
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new ObscuraConfluence()));

        cast(new int[]{2, 2, 2}, List.of(player2.getId(), player2.getId(), player2.getId()));

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.cards()).doesNotContain(noncreature).hasSize(2);
        harness.handleMultipleCardsChosen(player2, List.of(angel.getId()));

        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getName)
                .containsExactly("Serra Angel", "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(noncreature);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("All three modes resolve in order and can return the card discarded to connive")
    void allThreeModesResolveInOrderAndCanReturnTheCardDiscardedToConnive() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        harness.setHand(player1, List.of(new ObscuraConfluence(), new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new Plains()));
        harness.setGraveyard(player1, List.of());

        cast(new int[]{0, 1, 2}, List.of(creature.getId(), creature.getId(), player1.getId()));

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.VIGILANCE)).isFalse();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(1);
        harness.handleCardChosen(player1, 0);

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Repeated ability removal can affect three different creatures")
    void repeatedAbilityRemovalCanAffectThreeDifferentCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ObscuraConfluence()));

        cast(new int[]{0, 0, 0}, List.of(first.getId(), second.getId(), third.getId()));

        for (Permanent creature : List.of(first, second, third)) {
            assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(1);
            assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(1);
            assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
            assertThat(gqs.hasKeyword(gd, creature, Keyword.VIGILANCE)).isFalse();
        }
    }

    private void cast(int[] modeIndices, List<java.util.UUID> targetIds) {
        addMana();
        harness.castModalInstant(player1, 0,
                ChooseOneEffect.encodeRepeatedModeSelection(3, modeIndices), targetIds);
        harness.passBothPriorities();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
    }
}
