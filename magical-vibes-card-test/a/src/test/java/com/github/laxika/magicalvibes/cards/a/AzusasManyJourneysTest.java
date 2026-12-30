package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LikenessOfTheSeeker;
import com.github.laxika.magicalvibes.cards.m.MythosOfIlluna;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AzusasManyJourneys.class, LikenessOfTheSeeker.class, Forest.class, GrizzlyBears.class,
        MythosOfIlluna.class})
class AzusasManyJourneysTest extends BaseCardTest {

    @Test
    @DisplayName("Chapter I lets you play one additional land this turn, but not two")
    void chapterIGrantsAnAdditionalLandPlayThisTurn() {
        addSagaWithLore(0);
        harness.setHand(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        advanceToNextChapter();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.playLand(player1, 0);
        harness.playLand(player1, 0);

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(3);
        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Chapter II gains you 3 life")
    void chapterIIGainsThreeLife() {
        addSagaWithLore(1);

        advanceToNextChapter();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(23);
    }

    @Test
    @DisplayName("Chapter III returns the Saga transformed under your control")
    void chapterIIIReturnsTheSagaTransformedUnderYourControl() {
        addSagaWithLore(2);

        advanceToNextChapter();

        Permanent transformed = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof LikenessOfTheSeeker)
                .findFirst()
                .orElse(null);
        assertThat(transformed).isNotNull();
        assertThat(transformed.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("Likeness of the Seeker untaps up to three lands you control when it becomes blocked")
    void transformedFaceUntapsUpToThreeLandsYouControlWhenBlocked() {
        AzusasManyJourneys front = new AzusasManyJourneys();
        Permanent seeker = addCreatureReady(player1, front);
        seeker.setCard(front.getBackFaceCard());
        seeker.setTransformed(true);

        List<Permanent> lands = List.of(
                harness.addToBattlefieldAndReturn(player1, new Forest()),
                harness.addToBattlefieldAndReturn(player1, new Forest()),
                harness.addToBattlefieldAndReturn(player1, new Forest()),
                harness.addToBattlefieldAndReturn(player1, new Forest()));
        lands.forEach(Permanent::tap);
        Permanent opposingLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        opposingLand.tap();
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        seeker.setAttacking(true);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(1, 0)));
        harness.passBothPriorities();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactlyElementsOf(lands.stream().map(Permanent::getId).toList());
        harness.handleMultiplePermanentsChosen(player1, lands.subList(0, 3).stream().map(Permanent::getId).toList());

        assertThat(lands.subList(0, 3)).allMatch(permanent -> !permanent.isTapped());
        assertThat(lands.get(3).isTapped()).isTrue();
        assertThat(opposingLand.isTapped()).isTrue();
        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Likeness of the Seeker can't attack on the turn it returns")
    void transformedCreatureCannotAttackOnTheTurnItReturns() {
        addSagaWithLore(2);

        advanceToNextChapter();

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("You may choose to untap no lands when Likeness of the Seeker becomes blocked")
    void transformedFaceCanDeclineToUntapAnyLandsWhenBlocked() {
        Permanent seeker = addCreatureReady(player1, new LikenessOfTheSeeker());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        land.tap();
        addCreatureReady(player2, new GrizzlyBears());
        seeker.setAttacking(true);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of());

        assertThat(land.isTapped()).isTrue();
    }

    @Test
    @DisplayName("You may untap only one of two tapped lands when Likeness of the Seeker becomes blocked")
    void transformedFaceCanChooseOnlyOneOfTwoLandsWhenBlocked() {
        Permanent seeker = addCreatureReady(player1, new LikenessOfTheSeeker());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());
        first.tap();
        second.tap();
        addCreatureReady(player2, new GrizzlyBears());
        seeker.setAttacking(true);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(second.getId()));

        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Casting the Saga triggers chapter I as it enters")
    void enteringTheBattlefieldTriggersTheFirstChapter() {
        harness.castFromHand(player1, new AzusasManyJourneys(), "{1}{G}");

        resolveAllTriggers();

        harness.setHand(player1, List.of(new Forest(), new Forest()));
        harness.playLand(player1, 0);
        harness.playLand(player1, 0);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Chapter III returns a Saga an opponent owns under your control")
    void chapterIIIReturnsAnOpponentsSagaUnderItsControllersControl() {
        AzusasManyJourneys card = new AzusasManyJourneys();
        card.setOwnerId(player2.getId());
        Permanent saga = harness.addToBattlefieldAndReturn(player1, card);
        saga.setCounterCount(CounterType.LORE, 2);

        advanceToNextChapter();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof LikenessOfTheSeeker);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Chapter III doesn't return a token copy of the Saga, because an exiled token can't come back")
    void chapterIIIDoesNotReturnATokenCopy() {
        Permanent original = harness.addToBattlefieldAndReturn(player2, new AzusasManyJourneys());
        harness.setHand(player1, List.of(new MythosOfIlluna()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castAndResolveSorcery(player1, 0, original.getId());
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        Permanent token = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(token.getCard().isToken()).isTrue();
        token.setCounterCount(CounterType.LORE, 2);

        advanceToNextChapter();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(original);
    }

    @Test
    @DisplayName("Chapter III doesn't return the Saga if it left the battlefield before the ability resolved")
    void chapterIIIDoesNothingIfTheSagaAlreadyLeft() {
        Permanent saga = addSagaWithLore(2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.sacrifice(saga);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(saga.getOriginalCard());
    }

    @Test
    @DisplayName("Likeness of the Seeker triggers only once when two creatures block it")
    void transformedFaceTriggersOnceWhenBlockedByTwoCreatures() {
        Permanent seeker = addCreatureReady(player1, new LikenessOfTheSeeker());
        harness.addToBattlefieldAndReturn(player1, new Forest()).tap();
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        seeker.setAttacking(true);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));

        assertThat(gd.stack).hasSize(1);
    }

    private Permanent addSagaWithLore(int loreCounters) {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new AzusasManyJourneys());
        saga.setCounterCount(CounterType.LORE, loreCounters);
        return saga;
    }

    private void advanceToNextChapter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
