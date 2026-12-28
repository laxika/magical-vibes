package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.h.HengeGuardian;
import com.github.laxika.magicalvibes.cards.h.HornedTroll;
import com.github.laxika.magicalvibes.cards.p.PaladinEnVec;
import com.github.laxika.magicalvibes.cards.p.PrimevalShambler;
import com.github.laxika.magicalvibes.cards.r.RockBadger;
import com.github.laxika.magicalvibes.cards.s.ScatheZombies;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Deathgazer.class, HengeGuardian.class, RockBadger.class, PrimevalShambler.class,
        GiantSpider.class, ScatheZombies.class, HornedTroll.class, PaladinEnVec.class})
class DeathgazerTest extends BaseCardTest {

    @Test
    @DisplayName("When Deathgazer becomes blocked by a nonblack creature, that creature is scheduled for end-of-combat destruction")
    void becomesBlockedByNonblackSchedulesDestruction() {
        Permanent deathgazer = addCreatureReady(player1, new Deathgazer());
        deathgazer.setAttacking(true);
        Permanent spider = addCreatureReady(player2, new GiantSpider());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        // A becomes-blocked trigger referencing the blocker is created
        assertThat(gd.stack).anyMatch(se ->
                se.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && se.getCard().getName().equals("Deathgazer")
                        && se.getTargetId().equals(spider.getId()));

        // Resolving it schedules the blocker for destruction at end of combat
        resolveAllTriggers();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                .anyMatch(a -> a.watchedPermanentId().equals(spider.getId()));
    }

    @Test
    @DisplayName("Deathgazer creates one destruction trigger for each nonblack blocker")
    void eachNonblackBlockerCreatesItsOwnTrigger() {
        Permanent deathgazer = addCreatureReady(player1, new Deathgazer());
        deathgazer.setAttacking(true);
        Permanent firstBlocker = addCreatureReady(player2, new GiantSpider());
        Permanent secondBlocker = addCreatureReady(player2, new GiantSpider());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)));

        assertThat(gd.stack.stream()
                .filter(se -> se.getEntryType() == StackEntryType.TRIGGERED_ABILITY)
                .filter(se -> se.getCard().getName().equals("Deathgazer")))
                .hasSize(2);

        resolveAllTriggers();

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                .extracting(TemporaryGlobalTriggeredAbility::watchedPermanentId)
                .containsExactlyInAnyOrder(firstBlocker.getId(), secondBlocker.getId());
    }

    @Test
    @DisplayName("A nonblack blocker survives combat damage but is destroyed at end of combat")
    void nonblackBlockerDestroyedAtEndOfCombat() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        Permanent deathgazer = addCreatureReady(player1, new Deathgazer());
        deathgazer.setAttacking(true);
        addCreatureReady(player2, new GiantSpider());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        // Resolve the trigger, then advance through end of combat
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);

        harness.assertNotOnBattlefield(player2, "Giant Spider");
        harness.assertInGraveyard(player2, "Giant Spider");
    }

    @Test
    @DisplayName("When Deathgazer becomes blocked by a black creature, nothing is scheduled for destruction")
    void becomesBlockedByBlackSchedulesNothing() {
        Permanent deathgazer = addCreatureReady(player1, new Deathgazer());
        deathgazer.setAttacking(true);
        addCreatureReady(player2, new ScatheZombies());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(gd.stack)
                .noneMatch(se -> se.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && se.getCard().getName().equals("Deathgazer"));
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT)).isEmpty();
    }

    @Test
    @DisplayName("When Deathgazer blocks a nonblack creature, that attacker is scheduled for end-of-combat destruction")
    void blocksNonblackSchedulesDestruction() {
        Permanent attacker = addCreatureReady(player1, new GiantSpider());
        attacker.setAttacking(true);
        addCreatureReady(player2, new Deathgazer());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        // The block trigger references the blocked attacker, not Deathgazer itself
        assertThat(gd.stack).anyMatch(se ->
                se.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && se.getCard().getName().equals("Deathgazer")
                        && se.getTargetId().equals(attacker.getId()));

        resolveAllTriggers();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                .anyMatch(a -> a.watchedPermanentId().equals(attacker.getId()));
    }

    @Test
    @DisplayName("When Deathgazer blocks a black creature, nothing is scheduled for destruction")
    void blocksBlackSchedulesNothing() {
        Permanent attacker = addCreatureReady(player1, new ScatheZombies());
        attacker.setAttacking(true);
        addCreatureReady(player2, new Deathgazer());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(gd.stack)
                .noneMatch(se -> se.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && se.getCard().getName().equals("Deathgazer"));
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT)).isEmpty();
    }

    @Test
    @DisplayName("A nonblack creature blocked by Deathgazer is destroyed at end of combat")
    void nonblackAttackerDestroyedAtEndOfCombat() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        Permanent rockBadger = addCreatureReady(player1, new RockBadger());
        rockBadger.setAttacking(true);
        addCreatureReady(player2, new Deathgazer());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);

        harness.assertNotOnBattlefield(player1, "Rock Badger");
        harness.assertInGraveyard(player1, "Rock Badger");
    }

    @Test
    @DisplayName("Becoming blocked by multiple nonblack creatures creates one destruction for each blocker")
    void becomesBlockedByMultipleNonblackCreaturesSchedulesEachBlocker() {
        Permanent deathgazer = addCreatureReady(player1, new Deathgazer());
        deathgazer.setAttacking(true);
        Permanent firstBlocker = addCreatureReady(player2, new RockBadger());
        Permanent secondBlocker = addCreatureReady(player2, new RockBadger());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)
        ));

        assertThat(gd.stack).filteredOn(se ->
                se.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && se.getCard().getName().equals("Deathgazer"))
                .hasSize(2);

        resolveAllTriggers();

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                .extracting(TemporaryGlobalTriggeredAbility::watchedPermanentId)
                .containsExactlyInAnyOrder(firstBlocker.getId(), secondBlocker.getId());
    }

    @Test
    @DisplayName("When Deathgazer becomes blocked by a colorless creature, that creature is scheduled for end-of-combat destruction")
    void becomesBlockedByColorlessSchedulesDestruction() {
        Permanent deathgazer = addCreatureReady(player1, new Deathgazer());
        deathgazer.setAttacking(true);
        Permanent hengeGuardian = addCreatureReady(player2, new HengeGuardian());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        harness.passBothPriorities();

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                .extracting(TemporaryGlobalTriggeredAbility::watchedPermanentId)
                .containsExactly(hengeGuardian.getId());
    }

    @Test
    @DisplayName("When Deathgazer becomes blocked by black and nonblack creatures, only the nonblack blocker is scheduled")
    void becomesBlockedByMixedColorsSchedulesOnlyNonblack() {
        Permanent deathgazer = addCreatureReady(player1, new Deathgazer());
        deathgazer.setAttacking(true);
        Permanent nonblackBlocker = addCreatureReady(player2, new RockBadger());
        Permanent blackBlocker = addCreatureReady(player2, new PrimevalShambler());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)
        ));

        assertThat(gd.stack).filteredOn(se ->
                se.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && se.getCard().getName().equals("Deathgazer"))
                .hasSize(1)
                .allMatch(se -> se.getTargetId().equals(nonblackBlocker.getId()));

        harness.passBothPriorities();

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                .extracting(TemporaryGlobalTriggeredAbility::watchedPermanentId)
                .containsExactly(nonblackBlocker.getId());
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                .extracting(TemporaryGlobalTriggeredAbility::watchedPermanentId)
                .doesNotContain(blackBlocker.getId());
    }

    @Test
    @DisplayName("Destruction waits for the end-of-combat trigger to resolve")
    void destructionUsesTheStackAtEndOfCombat() {
        Permanent deathgazer = addCreatureReady(player1, new Deathgazer());
        deathgazer.setAttacking(true);
        Permanent spider = addCreatureReady(player2, new GiantSpider());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertOnBattlefield(player2, "Giant Spider");
        assertThat(gd.stack).anyMatch(se ->
                se.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && se.getCard().getName().equals("Deathgazer")
                        && spider.getId().equals(se.getTargetId()));

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Giant Spider");
        harness.assertInGraveyard(player2, "Giant Spider");
    }

    @Test
    @DisplayName("Protection from black does not prevent destruction after Deathgazer dies in first-strike combat")
    void protectionAndSourceDeathDoNotStopDestruction() {
        Permanent deathgazer = addCreatureReady(player1, new Deathgazer());
        deathgazer.setAttacking(true);
        addCreatureReady(player2, new PaladinEnVec());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertInGraveyard(player1, "Deathgazer");
        harness.assertOnBattlefield(player2, "Paladin en-Vec");

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Paladin en-Vec");
        harness.assertInGraveyard(player2, "Paladin en-Vec");
    }

    @Test
    @DisplayName("Regenerating out of combat does not cancel the delayed destruction")
    void regenerationDuringDamageDoesNotCancelDelayedDestruction() {
        Permanent deathgazer = addCreatureReady(player1, new Deathgazer());
        deathgazer.setAttacking(true);
        Permanent troll = addCreatureReady(player2, new HornedTroll());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.activateAbility(player2, 0, null, null);
        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertOnBattlefield(player2, "Horned Troll");
        assertThat(troll.isBlocking()).isFalse();
        assertThat(gd.regenerationShieldCount(troll.getId())).isZero();
        harness.assertInGraveyard(player1, "Deathgazer");

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Horned Troll");
        harness.assertInGraveyard(player2, "Horned Troll");
    }

    @Test
    @DisplayName("The end-of-combat destruction can be regenerated in response")
    void canRegenerateInResponseToDelayedDestruction() {
        Permanent deathgazer = addCreatureReady(player1, new Deathgazer());
        deathgazer.setAttacking(true);
        Permanent troll = addCreatureReady(player2, new HornedTroll());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.activateAbility(player2, 0, null, null);
        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertOnBattlefield(player2, "Horned Troll");
        assertThat(gd.regenerationShieldCount(troll.getId())).isZero();
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.activateAbility(player2, 0, null, null);
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Horned Troll");
        harness.assertNotInGraveyard(player2, "Horned Troll");
        assertThat(gd.regenerationShieldCount(troll.getId())).isZero();
        assertThat(troll.isTapped()).isTrue();
    }

}
