package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.Naturalize;
import com.github.laxika.magicalvibes.cards.r.RayOfCommand;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({BattleAtTheHelvault.class, GrizzlyBears.class, Forest.class, Naturalize.class,
        RayOfCommand.class})
class BattleAtTheHelvaultTest extends BaseCardTest {

    @Test
    @DisplayName("Chapters I and II exile up to one non-Saga, nonland permanent per player")
    void chaptersIAndIIExileOnePermanentPerPlayer() {
        Permanent saga = addSaga(0);
        Permanent ownBear = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentBear = addCreatureReady(player2, new GrizzlyBears());
        Permanent opponentForest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent opponentSaga = harness.addToBattlefieldAndReturn(player2, new BattleAtTheHelvault());

        triggerChapter();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds())
                .contains(ownBear.getId(), opponentBear.getId())
                .doesNotContain(opponentForest.getId(), opponentSaga.getId());

        harness.handlePermanentChosen(player1, ownBear.getId());
        harness.handlePermanentChosen(player1, opponentBear.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ownBear);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opponentBear);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(ownBear.getCard());
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(opponentBear.getCard());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponentForest, opponentSaga);
        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(1);

        Permanent chapterTwoBear = addCreatureReady(player2, new GrizzlyBears());
        triggerChapter();
        harness.handlePermanentChosen(player1, chapterTwoBear.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(chapterTwoBear);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(chapterTwoBear.getCard());
        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Exiled permanents return when Battle at the Helvault leaves")
    void exiledPermanentsReturnWhenSagaLeaves() {
        Permanent saga = addSaga(0);
        Permanent ownBear = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentBear = addCreatureReady(player2, new GrizzlyBears());

        triggerChapter();
        harness.handlePermanentChosen(player1, ownBear.getId());
        harness.handlePermanentChosen(player1, opponentBear.getId());
        harness.passBothPriorities();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Naturalize()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castAndResolveInstant(player2, 0, saga.getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard() == ownBear.getCard());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(p -> p.getCard() == opponentBear.getCard());
        assertThat(gd.exileReturnOnPermanentLeave).isEmpty();
    }

    @Test
    @DisplayName("Chapter III creates legendary Avacyn with flying, vigilance, and indestructible")
    void chapterIIICreatesAvacyn() {
        addSaga(2);

        triggerChapter();
        harness.passBothPriorities();

        Permanent avacyn = findPermanent(player1, "Avacyn");
        assertThat(avacyn.getCard().getPower()).isEqualTo(8);
        assertThat(avacyn.getCard().getToughness()).isEqualTo(8);
        assertThat(avacyn.getCard().getSupertypes()).contains(CardSupertype.LEGENDARY);
        assertThat(avacyn.getCard().getKeywords())
                .contains(Keyword.FLYING, Keyword.VIGILANCE, Keyword.INDESTRUCTIBLE);
        assertThat(avacyn.getCard().getSubtypes())
                .containsExactly(CardSubtype.ANGEL);
    }

    @Test
    @DisplayName("A chapter can exile no permanents even when valid targets exist")
    void mayChooseNoTargets() {
        Permanent saga = addSaga(0);
        Permanent ownBear = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentBear = addCreatureReady(player2, new GrizzlyBears());

        triggerChapter();
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(saga, ownBear);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponentBear);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Choosing one permanent excludes other permanents controlled by that player")
    void onlyOneTargetPerController() {
        addSaga(0);
        Permanent firstBear = addCreatureReady(player2, new GrizzlyBears());
        Permanent secondBear = addCreatureReady(player2, new GrizzlyBears());
        Permanent ownBear = addCreatureReady(player1, new GrizzlyBears());

        triggerChapter();
        harness.handlePermanentChosen(player1, firstBear.getId());

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(ownBear.getId())
                .doesNotContain(firstBear.getId(), secondBear.getId());
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(secondBear).doesNotContain(firstBear);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ownBear);
    }

    @Test
    @DisplayName("The final chapter creates Avacyn and sacrificing the Saga returns cards from both chapters")
    void finalChapterReturnsCardsFromBothChapters() {
        Permanent saga = addSaga(0);
        Permanent firstBear = addCreatureReady(player2, new GrizzlyBears());
        triggerChapter();
        harness.handlePermanentChosen(player1, firstBear.getId());
        harness.passBothPriorities();

        Permanent secondBear = addCreatureReady(player2, new GrizzlyBears());
        triggerChapter();
        harness.handlePermanentChosen(player1, secondBear.getId());
        harness.passBothPriorities();

        triggerChapter();
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Avacyn")).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(saga);
        harness.assertInGraveyard(player1, "Battle at the Helvault");
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(p -> p.getCard() == firstBear.getCard())
                .anyMatch(p -> p.getCard() == secondBear.getCard());
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Entering the battlefield triggers chapter I immediately")
    void enteringTriggersFirstChapter() {
        Permanent bear = addCreatureReady(player2, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new BattleAtTheHelvault(), "{4}{W}{W}");
        harness.passBothPriorities();

        harness.handlePermanentChosen(player1, bear.getId());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Battle at the Helvault")
                .getCounterCount(CounterType.LORE)).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bear);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(bear.getCard());
    }

    @Test
    @DisplayName("Nothing is exiled if the Saga leaves the battlefield before its chapter resolves")
    void exilesNothingIfSagaLeavesInResponse() {
        Permanent saga = addSaga(0);
        Permanent opponentBear = addCreatureReady(player2, new GrizzlyBears());

        triggerChapter();
        harness.handlePermanentChosen(player1, opponentBear.getId());
        harness.setHand(player1, List.of(new Naturalize()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveInstant(player1, 0, saga.getId());
        harness.assertInGraveyard(player1, "Battle at the Helvault");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponentBear);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("An exiled token doesn't return when the Saga leaves the battlefield")
    void exiledTokenDoesNotReturn() {
        addSaga(2);
        triggerChapter();
        harness.passBothPriorities();
        Permanent avacyn = findPermanent(player1, "Avacyn");

        Permanent secondSaga = addSaga(0);
        triggerChapter();
        harness.handlePermanentChosen(player1, avacyn.getId());
        harness.passBothPriorities();
        assertThat(countPermanents(player1, "Avacyn")).isZero();

        harness.setHand(player1, List.of(new Naturalize()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveInstant(player1, 0, secondSaga.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(secondSaga);
        assertThat(countPermanents(player1, "Avacyn")).isZero();
    }

    @Test
    @DisplayName("A target that changed controller isn't exiled, but the other player's target still is")
    void controlChangeMakesOnlyThatTargetIllegal() {
        addSaga(0);
        Permanent ownBear = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentBear = addCreatureReady(player2, new GrizzlyBears());

        triggerChapter();
        harness.handlePermanentChosen(player1, ownBear.getId());
        harness.handlePermanentChosen(player1, opponentBear.getId());
        gainControlInResponse(opponentBear);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .contains(opponentBear)
                .doesNotContain(ownBear);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(ownBear.getCard());
    }

    @Test
    @DisplayName("A single target that changed controller before resolution isn't exiled")
    void singleTargetThatChangedControllerIsIllegal() {
        addSaga(0);
        Permanent opponentBear = addCreatureReady(player2, new GrizzlyBears());

        triggerChapter();
        harness.handlePermanentChosen(player1, opponentBear.getId());
        gainControlInResponse(opponentBear);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(opponentBear);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    private void gainControlInResponse(Permanent creature) {
        harness.setHand(player1, List.of(new RayOfCommand()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castAndResolveInstant(player1, 0, creature.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature);
        assertThat(gd.stack).hasSize(1);
    }

    private Permanent addSaga(int loreCounters) {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new BattleAtTheHelvault());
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
