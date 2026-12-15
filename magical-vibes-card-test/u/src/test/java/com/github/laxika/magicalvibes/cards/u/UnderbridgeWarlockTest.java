package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.cards.d.DragonbornImmolator;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({UnderbridgeWarlock.class, DragonbornImmolator.class})
class UnderbridgeWarlockTest extends BaseCardTest {

    @Test
    @DisplayName("The boon is used up as it triggers, so the rider that triggered with it finds no boon and does nothing")
    void qualifyingEndStepUsesUpTheBoonAsItTriggers() {
        addWarlock();
        setLibraryWithFourCards();
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 3);
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.stack).hasSize(2);
        assertThat(boonCount()).isZero();

        harness.passUntil(player1, TurnStep.CLEANUP);

        harness.assertLife(player1, 25);
        harness.assertLife(player2, 15);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore);
    }

    @Test
    @DisplayName("A boon gained before the triggered rider resolves lets it mill, draw and lose life")
    void riderSeesABoonGainedInResponse() {
        addWarlock();
        setLibraryWithFourCards();
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 3);
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);

        harness.enterBattlefieldAndReturn(player1, new UnderbridgeWarlock());
        harness.passBothPriorities();
        assertThat(boonCount()).isEqualTo(1);
        harness.passUntil(player1, TurnStep.CLEANUP);

        harness.assertLife(player1, 23);
        harness.assertLife(player2, 15);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 1);
        assertThat(boonCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("While fewer than three creatures died, the boon doesn't trigger, stays, and the rider applies")
    void boonRiderAppliesWhileTheDeathConditionIsFalseAndTheBoonWaits() {
        addWarlock();
        setLibraryWithFourCards();
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 2);
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        triggerEndStep();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 1);
        assertThat(boonCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("The boon doesn't trigger at an opponent's end step and stays")
    void boonWaitsThroughAnOpponentsEndStep() {
        addWarlock();
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 3);

        harness.forceActivePlayer(player2);
        harness.passUntil(player2, TurnStep.CLEANUP);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(boonCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Without a boon the rider doesn't mill, draw or lose life")
    void noBoonMeansNoMillDrawOrLifeLoss() {
        harness.addToBattlefield(player1, new UnderbridgeWarlock());
        setLibraryWithFourCards();
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        triggerEndStep();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore);
    }

    @Test
    @DisplayName("Creature deaths under both players' control count toward the three")
    void qualifyingDeathsCanBeSplitBetweenBothPlayers() {
        addWarlock();
        setLibraryWithFourCards();
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 1);
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 2);

        triggerEndStep();

        harness.assertLife(player1, 25);
        harness.assertLife(player2, 15);
        assertThat(boonCount()).isZero();
    }

    @Test
    @DisplayName("An opponent's boon doesn't enable the rider")
    void opponentsBoonDoesNotEnableTheRider() {
        harness.addToBattlefield(player1, new UnderbridgeWarlock());
        harness.enterBattlefieldAndReturn(player2, new UnderbridgeWarlock());
        harness.passBothPriorities();
        setLibraryWithFourCards();
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        triggerEndStep();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore);
        assertThat(boonCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("The boon still triggers after Underbridge Warlock has left the battlefield")
    void boonResolvesAfterWarlockLeavesWithoutItsPermanentRider() {
        Permanent warlock = harness.enterBattlefieldAndReturn(player1, new UnderbridgeWarlock());
        harness.passBothPriorities();
        setLibraryWithFourCards();
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, warlock));
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 3);

        triggerEndStep();

        harness.assertLife(player1, 25);
        harness.assertLife(player2, 15);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore);
        assertThat(boonCount()).isZero();
    }

    @Test
    @DisplayName("Another card's boon enables the rider")
    void riderRecognizesGiftOfTiamatBoonWithoutWarlocksOwnBoon() {
        harness.addToBattlefield(player1, new UnderbridgeWarlock());
        Permanent immolator = harness.addToBattlefieldAndReturn(player1, new DragonbornImmolator());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, immolator));
        harness.passBothPriorities();
        setLibraryWithFourCards();
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        triggerEndStep();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 1);
    }

    private void addWarlock() {
        harness.enterBattlefieldAndReturn(player1, new UnderbridgeWarlock());
        harness.passBothPriorities();
    }

    private void setLibraryWithFourCards() {
        List<Card> cards = List.of(
                new UnderbridgeWarlock(),
                new UnderbridgeWarlock(),
                new UnderbridgeWarlock(),
                new UnderbridgeWarlock());
        harness.setLibrary(player1, cards);
    }

    private void triggerEndStep() {
        harness.forceActivePlayer(player1);
        harness.passUntil(player1, TurnStep.CLEANUP);
    }

    private long boonCount() {
        return gd.temporaryGlobalTriggeredAbilities.stream().filter(TemporaryGlobalTriggeredAbility::boon).count();
    }
}
