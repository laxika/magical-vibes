package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CrestedSunmare.class, WrathOfGod.class})
class CrestedSunmareTest extends BaseCardTest {

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities(); // advance to end step -> trigger queued
    }

    private long horseTokenCount(Player owner) {
        return countPermanents(owner, "Horse");
    }

    @Test
    @DisplayName("Creates a 5/5 white Horse token at end step if you gained life this turn")
    void createsHorseTokenWhenLifeGained() {
        harness.addToBattlefield(player1, new CrestedSunmare());
        LifeHistoryFixtures.gainedLife(gd, player1.getId(), 3);

        advanceToEndStep(player1);
        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        harness.passBothPriorities(); // resolve trigger -> token created

        var horses = findPermanents(player1, "Horse");
        assertThat(horses).hasSize(1);
        assertThat(horses).allSatisfy(t -> {
            assertThat(t.getCard().getPower()).isEqualTo(5);
            assertThat(t.getCard().getToughness()).isEqualTo(5);
            assertThat(t.getCard().isToken()).isTrue();
        });
    }

    @Test
    @DisplayName("Creates no token at end step if you did not gain life this turn")
    void noTokenWithoutLifeGain() {
        harness.addToBattlefield(player1, new CrestedSunmare());

        advanceToEndStep(player1);
        harness.passBothPriorities(); // resolve any trigger

        assertThat(horseTokenCount(player1)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Triggers on each end step, including the opponent's, when you gained life")
    void triggersOnOpponentEndStep() {
        harness.addToBattlefield(player1, new CrestedSunmare());
        LifeHistoryFixtures.gainedLife(gd, player1.getId(), 1);

        // It is the opponent's turn/end step.
        advanceToEndStep(player2);
        harness.passBothPriorities(); // resolve trigger -> token created

        assertThat(horseTokenCount(player1)).isEqualTo(1);
    }

    @Test
    @DisplayName("Two Crested Sunmares grant each other indestructible")
    void twoSunmaresGrantEachOtherIndestructible() {
        harness.addToBattlefield(player1, new CrestedSunmare());
        harness.addToBattlefield(player1, new CrestedSunmare());

        List<Permanent> sunmares = gd.playerBattlefields.get(player1.getId());
        assertThat(sunmares).hasSize(2);
        assertThat(sunmares).allSatisfy(s ->
                assertThat(gqs.hasKeyword(gd, s, Keyword.INDESTRUCTIBLE)).isTrue());
    }

    @Test
    @DisplayName("A lone Crested Sunmare does not grant itself indestructible")
    void loneSunmareNotIndestructible() {
        harness.addToBattlefield(player1, new CrestedSunmare());

        Permanent sunmare = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gqs.hasKeyword(gd, sunmare, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Two Crested Sunmares both survive Wrath of God; a lone one does not")
    void indestructibleSunmaresSurviveWrath() {
        harness.addToBattlefield(player1, new CrestedSunmare());
        harness.addToBattlefield(player1, new CrestedSunmare());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player2, new WrathOfGod(), "{2}{W}{W}");
        harness.passBothPriorities();

        // Each grants the other indestructible -> both survive.
        assertThat(countPermanents(player1, "Crested Sunmare")).isEqualTo(2);
    }

    @Test
    @DisplayName("A lone Crested Sunmare is destroyed by Wrath of God")
    void loneSunmareDiesToWrath() {
        harness.addToBattlefield(player1, new CrestedSunmare());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player2, new WrathOfGod(), "{2}{W}{W}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Crested Sunmare");
    }

    @Test
    void opponentsLifeGainDoesNotTriggerSunmare() {
        harness.addToBattlefield(player1, new CrestedSunmare());
        LifeHistoryFixtures.gainedLife(gd, player2.getId(), 5);

        advanceToEndStep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(horseTokenCount(player1)).isZero();
    }

    @Test
    void gainingLifeAfterEndStepBeginsDoesNotTriggerSunmare() {
        harness.addToBattlefield(player1, new CrestedSunmare());
        advanceToEndStep(player1);
        assertThat(gd.stack).isEmpty();

        LifeHistoryFixtures.gainedLife(gd, player1.getId(), 1);
        harness.passBothPriorities();

        assertThat(horseTokenCount(player1)).isZero();
    }

    @Test
    void opposingSunmaresDoNotProtectEachOther() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new CrestedSunmare());
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new CrestedSunmare());

        assertThat(gqs.hasKeyword(gd, own, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opposing, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    void horseTokenSurvivesFirstWrathButLosesProtectionWhenSunmareDies() {
        harness.addToBattlefield(player1, new CrestedSunmare());
        LifeHistoryFixtures.gainedLife(gd, player1.getId(), 1);
        advanceToEndStep(player1);
        harness.passBothPriorities();
        Permanent horse = findPermanents(player1, "Horse").getFirst();
        assertThat(gqs.hasKeyword(gd, horse, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, new WrathOfGod(), "{2}{W}{W}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Crested Sunmare");
        assertThat(horseTokenCount(player1)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, horse, Keyword.INDESTRUCTIBLE)).isFalse();

        harness.castFromHand(player2, new WrathOfGod(), "{2}{W}{W}");
        harness.passBothPriorities();

        assertThat(horseTokenCount(player1)).isZero();
    }
}
