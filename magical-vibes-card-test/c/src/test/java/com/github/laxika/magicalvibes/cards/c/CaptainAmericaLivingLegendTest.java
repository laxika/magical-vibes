package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.cards.a.AgentsOfSHIELD;
import com.github.laxika.magicalvibes.cards.m.MishrasFactory;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CaptainAmericaLivingLegend.class, AgentsOfSHIELD.class, MishrasFactory.class})
class CaptainAmericaLivingLegendTest extends BaseCardTest {

    @Test
    @DisplayName("Untaps each creature you control the first time it becomes tapped during your turn")
    void untapsEachCreatureTheFirstTimeItBecomesTappedDuringYourTurn() {
        addCreatureReady(player1, new CaptainAmericaLivingLegend());
        Permanent first = addCreatureReady(player1, new AgentsOfSHIELD());
        Permanent second = addCreatureReady(player1, new AgentsOfSHIELD());

        tapAndCollect(first);
        tapAndCollect(second);
        resolveAllTriggers();

        assertThat(first.isTapped()).isFalse();
        assertThat(second.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Doesn't trigger again when the same creature becomes tapped later that turn")
    void doesNotTriggerAgainWhenTheSameCreatureBecomesTappedLaterThatTurn() {
        addCreatureReady(player1, new CaptainAmericaLivingLegend());
        Permanent creature = addCreatureReady(player1, new AgentsOfSHIELD());

        tapAndCollect(creature);
        resolveAllTriggers();
        tapAndCollect(creature);

        assertThat(creature.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Counts a tap from before Captain America entered the battlefield")
    void remembersATapFromBeforeCaptainEnteredTheBattlefield() {
        Permanent creature = addCreatureReady(player1, new AgentsOfSHIELD());

        tapAndCollect(creature);
        creature.untap();
        addCreatureReady(player1, new CaptainAmericaLivingLegend());
        tapAndCollect(creature);

        assertThat(creature.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Doesn't trigger during another player's turn")
    void triggersOnlyDuringCaptainsControllersTurn() {
        addCreatureReady(player1, new CaptainAmericaLivingLegend());
        Permanent creature = addCreatureReady(player1, new AgentsOfSHIELD());
        harness.forceActivePlayer(player2);

        tapAndCollect(creature);

        assertThat(creature.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Counts a tap from before the permanent was a creature")
    void countsATapFromBeforeThePermanentWasACreature() {
        Permanent factory = addCreatureReady(player1, new MishrasFactory());
        addCreatureReady(player1, new CaptainAmericaLivingLegend());
        gs.tapPermanent(gd, player1, 0, null);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, factory)).isTrue();
        factory.untap();

        tapAndCollect(factory);

        assertThat(factory.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Untaps a permanent that became a creature on its first tap this turn")
    void untapsAnAnimatedPermanentOnItsFirstTap() {
        Permanent factory = addCreatureReady(player1, new MishrasFactory());
        addCreatureReady(player1, new CaptainAmericaLivingLegend());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        tapAndCollect(factory);
        resolveAllTriggers();

        assertThat(factory.isTapped()).isFalse();
    }

    private void tapAndCollect(Permanent permanent) {
        permanent.tap();
        harness.inMutationScope(() -> gd.rulesEvents.occur(new TapEvent.BecameTapped(permanent, null, true)));
    }

    @Test
    @DisplayName("Untaps Captain America when it becomes tapped itself")
    void untapsCaptainHimselfWhenHeBecomesTapped() {
        Permanent captain = addCreatureReady(player1, new CaptainAmericaLivingLegend());

        tapAndCollect(captain);
        resolveAllTriggers();

        assertThat(captain.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Doesn't untap a creature an opponent controls")
    void doesNotUntapAnOpponentsCreatureDuringYourTurn() {
        addCreatureReady(player1, new CaptainAmericaLivingLegend());
        Permanent creature = addCreatureReady(player2, new AgentsOfSHIELD());

        tapAndCollect(creature);

        assertThat(creature.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Counts a tap under another controller earlier in the turn")
    void remembersATapUnderAnotherControllerEarlierInTheTurn() {
        addCreatureReady(player1, new CaptainAmericaLivingLegend());
        Permanent creature = addCreatureReady(player2, new AgentsOfSHIELD());
        tapAndCollect(creature);
        creature.untap();
        gd.playerBattlefields.get(player2.getId()).remove(creature);
        gd.playerBattlefields.get(player1.getId()).add(creature);

        tapAndCollect(creature);

        assertThat(creature.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The first tap's trigger still untaps after an untap and a retap in response")
    void firstTapTriggerStillUntapsAfterAnUntapAndRetapInResponse() {
        addCreatureReady(player1, new CaptainAmericaLivingLegend());
        Permanent creature = addCreatureReady(player1, new AgentsOfSHIELD());
        tapAndCollect(creature);
        assertThat(gd.stack).hasSize(1);

        creature.untap();
        tapAndCollect(creature);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The ability still resolves after Captain America leaves the battlefield")
    void abilityStillResolvesAfterCaptainLeavesTheBattlefield() {
        Permanent captain = addCreatureReady(player1, new CaptainAmericaLivingLegend());
        Permanent creature = addCreatureReady(player1, new AgentsOfSHIELD());
        tapAndCollect(creature);
        gd.playerBattlefields.get(player1.getId()).remove(captain);

        resolveAllTriggers();

        assertThat(creature.isTapped()).isFalse();
    }

}
