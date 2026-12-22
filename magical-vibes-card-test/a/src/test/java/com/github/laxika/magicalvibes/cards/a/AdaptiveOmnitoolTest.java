package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.ShimmerMyr;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AdaptiveOmnitool.class, GrizzlyBears.class, ShimmerMyr.class, Forest.class})
class AdaptiveOmnitoolTest extends BaseCardTest {

    @Test
    @DisplayName("Equipped creature gets +1/+1 for each artifact its controller controls")
    void equippedCreatureGetsArtifactCountBoost() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent tool = harness.addToBattlefieldAndReturn(player1, new AdaptiveOmnitool());
        tool.setAttachedTo(creature.getId());
        harness.addToBattlefield(player1, new ShimmerMyr());
        harness.addToBattlefield(player2, new ShimmerMyr());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);
    }

    @Test
    @DisplayName("Attacking offers an artifact among the top six cards")
    void attackingOffersArtifactAmongTopSix() {
        Card artifact = new ShimmerMyr();
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new Forest(), artifact,
                new GrizzlyBears(), new Forest(), new GrizzlyBears()));

        declareAttackWithAttachedTool();

        PendingInteraction.LibraryRevealChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        assertThat(choice.allCards()).hasSize(6);
        assertThat(choice.validCardIds()).containsExactly(artifact.getId());
        assertThat(choice.maxCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Choosing an artifact puts it into hand and bottoms the rest")
    void choosingArtifactPutsItIntoHand() {
        Card artifact = new ShimmerMyr();
        List<Card> otherCards = List.of(
                new GrizzlyBears(), new Forest(), new GrizzlyBears(), new Forest(), new GrizzlyBears());
        harness.setLibrary(player1, List.of(artifact, otherCards.get(0), otherCards.get(1),
                otherCards.get(2), otherCards.get(3), otherCards.get(4)));

        declareAttackWithAttachedTool();
        harness.handleMultipleCardsChosen(player1, List.of(artifact.getId()));

        assertThat(gd.playerHands.get(player1.getId())).contains(artifact);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrderElementsOf(otherCards);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Does not trigger when the Equipment is not attached")
    void noTriggerWhenUnattached() {
        addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new AdaptiveOmnitool());
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new Forest(), new GrizzlyBears(),
                new Forest(), new GrizzlyBears(), new Forest()));

        declareAttackers(List.of(0));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Adaptive Omnitool"));
    }

    @Test
    @DisplayName("Declining to reveal an artifact puts all six cards on the bottom below the seventh card")
    void decliningPutsAllSixOnBottom() {
        Card artifact = new ShimmerMyr();
        Card seventh = new ShimmerMyr();
        List<Card> topSix = List.of(artifact, new GrizzlyBears(), new Forest(),
                new GrizzlyBears(), new Forest(), new GrizzlyBears());
        List<Card> library = new ArrayList<>(topSix);
        library.add(seventh);
        harness.setLibrary(player1, library);

        declareAttackWithAttachedTool();
        harness.handleMultipleCardsChosen(player1, List.of());

        List<Card> deck = gd.playerDecks.get(player1.getId());
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(artifact, seventh);
        assertThat(deck).hasSize(7);
        assertThat(deck.getFirst()).isSameAs(seventh);
        assertThat(deck.subList(1, 7)).containsExactlyInAnyOrderElementsOf(topSix);
    }

    @Test
    @DisplayName("With no artifact among the top six, no choice is offered and they go to the bottom")
    void noArtifactAmongTopSix() {
        Card seventh = new ShimmerMyr();
        List<Card> topSix = List.of(new Forest(), new GrizzlyBears(), new Forest(),
                new GrizzlyBears(), new Forest(), new GrizzlyBears());
        List<Card> library = new ArrayList<>(topSix);
        library.add(seventh);
        harness.setLibrary(player1, library);

        declareAttackWithAttachedTool();

        List<Card> deck = gd.playerDecks.get(player1.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class)).isNull();
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(seventh);
        assertThat(deck).hasSize(7);
        assertThat(deck.getFirst()).isSameAs(seventh);
        assertThat(deck.subList(1, 7)).containsExactlyInAnyOrderElementsOf(topSix);
    }

    @Test
    @DisplayName("With fewer than six cards in the library, looks at all of them")
    void looksAtWholeSmallLibrary() {
        Card artifact = new ShimmerMyr();
        Card land = new Forest();
        harness.setLibrary(player1, List.of(land, artifact));

        declareAttackWithAttachedTool();

        PendingInteraction.LibraryRevealChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        assertThat(choice.allCards()).containsExactly(land, artifact);

        harness.handleMultipleCardsChosen(player1, List.of(artifact.getId()));

        assertThat(gd.playerHands.get(player1.getId())).contains(artifact);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
    }

    @Test
    @DisplayName("Attached to an opponent's creature, counts the Equipment controller's artifacts")
    void boostCountsEquipmentControllersArtifacts() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent tool = harness.addToBattlefieldAndReturn(player2, new AdaptiveOmnitool());
        tool.setAttachedTo(creature.getId());
        harness.addToBattlefield(player2, new ShimmerMyr());
        harness.addToBattlefield(player2, new ShimmerMyr());
        harness.addToBattlefield(player1, new ShimmerMyr());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(5);
    }

    @Test
    @DisplayName("When an opponent's equipped creature attacks, the Equipment's controller looks at their own library")
    void equipmentControllerLooksWhenOpponentsCreatureAttacks() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent tool = harness.addToBattlefieldAndReturn(player2, new AdaptiveOmnitool());
        tool.setAttachedTo(creature.getId());
        Card artifact = new ShimmerMyr();
        harness.setLibrary(player1, List.of(new ShimmerMyr(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), artifact));

        declareAttackers(List.of(0));
        resolveAllTriggers();

        PendingInteraction.LibraryRevealChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validCardIds()).containsExactly(artifact.getId());
    }

    @Test
    @DisplayName("Equip for {3} moves the Equipment and its bonus to another creature you control")
    void equipMovesBonus() {
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent tool = harness.addToBattlefieldAndReturn(player1, new AdaptiveOmnitool());
        tool.setAttachedTo(first.getId());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 1, null, second.getId());
        harness.passBothPriorities();

        assertThat(tool.getAttachedTo()).isEqualTo(second.getId());
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    private void declareAttackWithAttachedTool() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent tool = harness.addToBattlefieldAndReturn(player1, new AdaptiveOmnitool());
        tool.setAttachedTo(creature.getId());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
    }
}
