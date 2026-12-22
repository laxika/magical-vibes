package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GildedGoose;
import com.github.laxika.magicalvibes.cards.g.GoldenEgg;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.cards.u.UniversalAutomaton;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AGoldenOpportunity.class, AvenWarhawk.class, GildedGoose.class,
        GoldenEgg.class, Millstone.class, UniversalAutomaton.class})
class AGoldenOpportunityTest extends BaseCardTest {

    @Test
    @DisplayName("Chapter I conjures a nontoken Gilded Goose onto the battlefield")
    void chapterIConjuresGildedGoose() {
        addSagaWithLore(0);

        triggerChapter();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Gilded Goose")).singleElement()
                .satisfies(permanent -> assertThat(permanent.getCard().isToken()).isFalse());
    }

    @Test
    @DisplayName("Chapter II taps a Bird, sacrifices an artifact and conjures Golden Egg")
    void chapterIITapsBirdSacrificesArtifactAndConjuresGoldenEgg() {
        Permanent bird = harness.addToBattlefieldAndReturn(player1, new AvenWarhawk());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Millstone());
        addSagaWithLore(1);

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(bird.isTapped()).isTrue();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(artifact);
        assertThat(findPermanents(player1, "Golden Egg")).singleElement();
    }

    @Test
    @DisplayName("Declining chapter III taps nothing, sacrifices nothing and conjures nothing")
    void chapterIIIDeclinedLeavesPermanentsUnchanged() {
        Permanent bird = harness.addToBattlefieldAndReturn(player1, new AvenWarhawk());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Millstone());
        addSagaWithLore(2);

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(bird.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(artifact);
        assertThat(findPermanents(player1, "Golden Egg")).isEmpty();
    }

    @Test
    @DisplayName("Without an artifact to sacrifice, the Bird stays untapped and nothing is conjured")
    void chapterDoesNothingWithoutAnArtifactToSacrifice() {
        Permanent bird = harness.addToBattlefieldAndReturn(player1, new AvenWarhawk());
        addSagaWithLore(1);

        triggerChapter();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(bird.isTapped()).isFalse();
        assertThat(findPermanents(player1, "Golden Egg")).isEmpty();
    }

    @Test
    @DisplayName("Casting the Saga conjures Gilded Goose, whose enters ability creates a Food token")
    void enteringSagaConjuresGooseAndTriggersItsFoodAbility() {
        harness.setHand(player1, List.of(new AGoldenOpportunity()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castEnchantment(player1, 0);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Gilded Goose")).singleElement()
                .satisfies(goose -> assertThat(goose.getCard().isToken()).isFalse());
        assertThat(findPermanents(player1, "Food")).singleElement()
                .satisfies(food -> assertThat(food.getCard().isToken()).isTrue());
        assertThat(findPermanents(player2, "Gilded Goose")).isEmpty();
    }

    @Test
    @DisplayName("Without a Bird to tap, the artifact is kept and nothing is conjured")
    void chapterDoesNothingWithoutABird() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new GoldenEgg());
        addSagaWithLore(1);

        triggerChapter();
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(findPermanents(player1, "Golden Egg")).containsExactly(artifact);
    }

    @Test
    @DisplayName("A Bird that is already tapped can't be tapped for the chapter")
    void tappedBirdCannotPayForChapter() {
        Permanent bird = harness.addToBattlefieldAndReturn(player1, new GildedGoose());
        bird.tap();
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new GoldenEgg());
        addSagaWithLore(1);

        triggerChapter();
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(bird.isTapped()).isTrue();
        assertThat(findPermanents(player1, "Golden Egg")).containsExactly(artifact);
    }

    @Test
    @DisplayName("An opponent's Bird and artifact can't be used for the chapter")
    void opponentsBirdAndArtifactCannotPayForChapter() {
        Permanent bird = harness.addToBattlefieldAndReturn(player2, new GildedGoose());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new GoldenEgg());
        addSagaWithLore(1);

        triggerChapter();
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(bird.isTapped()).isFalse();
        assertThat(findPermanents(player2, "Golden Egg")).containsExactly(artifact);
        assertThat(findPermanents(player1, "Golden Egg")).isEmpty();
    }

    @Test
    @DisplayName("Chapter III accepts a summoning-sick Bird and a tapped artifact, then the Saga is sacrificed")
    void chapterIIIUsesSummoningSickBirdAndTappedArtifact() {
        Permanent bird = harness.addToBattlefieldAndReturn(player1, new GildedGoose());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new GoldenEgg());
        artifact.tap();
        Permanent saga = addSagaWithLore(2);

        triggerChapter();
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(bird.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(artifact, saga);
        assertThat(findPermanents(player1, "Golden Egg")).singleElement()
                .satisfies(egg -> {
                    assertThat(egg.getCard().getId()).isNotEqualTo(artifact.getCard().getId());
                    assertThat(egg.getCard().isToken()).isFalse();
                    assertThat(egg.isTapped()).isFalse();
                });
        harness.assertInGraveyard(player1, "Golden Egg");
        harness.assertInGraveyard(player1, "A Golden Opportunity");
    }

    @Test
    @DisplayName("With several artifacts, the controller chooses which one to sacrifice")
    void chapterLetsControllerChooseOneOfMultipleArtifacts() {
        Permanent bird = harness.addToBattlefieldAndReturn(player1, new GildedGoose());
        Permanent millstone = harness.addToBattlefieldAndReturn(player1, new Millstone());
        Permanent egg = harness.addToBattlefieldAndReturn(player1, new GoldenEgg());
        Permanent opposingArtifact = harness.addToBattlefieldAndReturn(player2, new Millstone());
        addSagaWithLore(1);

        triggerChapter();
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.PermanentChoice sacrificeChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(sacrificeChoice.validPermanentIds()).containsExactlyInAnyOrder(
                millstone.getId(), egg.getId());
        harness.handlePermanentChosen(player1, millstone.getId());
        resolveAllTriggers();

        assertThat(bird.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(egg).doesNotContain(millstone);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingArtifact);
        assertThat(findPermanents(player1, "Golden Egg")).hasSize(2);
    }

    @Test
    @DisplayName("A lone artifact that is also a Bird can be both tapped and sacrificed")
    void artifactBirdCanBeTappedAndSacrificed() {
        Permanent automaton = harness.addToBattlefieldAndReturn(player1, new UniversalAutomaton());
        addSagaWithLore(1);

        triggerChapter();
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(automaton);
        harness.assertInGraveyard(player1, "Universal Automaton");
        assertThat(findPermanents(player1, "Golden Egg")).singleElement();
    }

    @Test
    @DisplayName("The conjured Golden Egg's enters ability draws a card")
    void conjuredGoldenEggDrawsACard() {
        harness.addToBattlefield(player1, new GildedGoose());
        harness.addToBattlefield(player1, new Millstone());
        harness.setHand(player1, List.of());
        addSagaWithLore(1);

        triggerChapter();
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Golden Egg")).singleElement();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("With several untapped Birds, the controller chooses which one to tap")
    void chapterLetsControllerChooseOneOfMultipleBirds() {
        Permanent firstBird = harness.addToBattlefieldAndReturn(player1, new GildedGoose());
        Permanent secondBird = harness.addToBattlefieldAndReturn(player1, new GildedGoose());
        Permanent opposingBird = harness.addToBattlefieldAndReturn(player2, new GildedGoose());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new GoldenEgg());
        addSagaWithLore(1);

        triggerChapter();
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.PermanentChoice tapChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(tapChoice.validPermanentIds()).containsExactlyInAnyOrder(
                firstBird.getId(), secondBird.getId());
        harness.handlePermanentChosen(player1, secondBird.getId());
        resolveAllTriggers();

        assertThat(firstBird.isTapped()).isFalse();
        assertThat(secondBird.isTapped()).isTrue();
        assertThat(opposingBird.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(artifact);
        assertThat(findPermanents(player1, "Golden Egg")).singleElement();
    }

    private Permanent addSagaWithLore(int loreCounters) {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new AGoldenOpportunity());
        saga.setCounterCount(CounterType.LORE, loreCounters);
        return saga;
    }

    private void triggerChapter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }
}
