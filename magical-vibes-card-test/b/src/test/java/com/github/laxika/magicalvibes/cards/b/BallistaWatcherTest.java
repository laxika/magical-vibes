package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.ChandraDressedToKill;
import com.github.laxika.magicalvibes.cards.d.DawnhartDisciple;
import com.github.laxika.magicalvibes.cards.p.PalisadeGiant;
import com.github.laxika.magicalvibes.cards.t.TheCelestus;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BallistaWatcher.class, BallistaWielder.class, DawnhartDisciple.class, ChandraDressedToKill.class,
        PalisadeGiant.class, TheCelestus.class})
class BallistaWatcherTest extends BaseCardTest {

    @Test
    @DisplayName("Ballista Watcher taps to deal 1 damage to a creature, which can still block")
    void watcherDealsDamageToAnyTargetAndTaps() {
        Permanent watcher = addCreatureReady(player1, new BallistaWatcher());
        Permanent bear = addCreatureReady(player2, new DawnhartDisciple());
        addAbilityMana();

        harness.activateAbility(player1, 0, null, bear.getId());
        harness.passBothPriorities();

        assertThat(watcher.isTapped()).isTrue();
        assertThat(bear.getMarkedDamage()).isEqualTo(1);
        assertThat(bls.canBlock(gd, bear)).isTrue();
    }

    @Test
    @DisplayName("Ballista Wielder deals 1 damage to a creature without tapping and that creature can't block")
    void wielderMakesCreatureUnableToBlockAfterDamagingIt() {
        Permanent wielder = addTransformedWatcher(player1);
        Permanent bear = addCreatureReady(player2, new DawnhartDisciple());
        addAbilityMana();

        harness.activateAbility(player1, 0, null, bear.getId());
        harness.passBothPriorities();

        assertThat(wielder.isTapped()).isFalse();
        assertThat(bear.getMarkedDamage()).isEqualTo(1);
        assertThat(bls.canBlock(gd, bear)).isFalse();
    }

    @Test
    @DisplayName("Ballista Wielder can deal its damage to a player without tapping")
    void wielderCanTargetAPlayer() {
        Permanent wielder = addTransformedWatcher(player1);
        harness.setLife(player2, 20);
        addAbilityMana();

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(wielder.isTapped()).isFalse();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Transforms as it becomes night and transforms back as it becomes day")
    void transformsWithTheDayNightDesignation() {
        gd.previousTurnActivePlayerId = player1.getId();
        gd.dayNight = DayNight.DAY;
        Permanent watcher = addCreatureReady(player1, new BallistaWatcher());

        LastTurnFixtures.noSpellsCast(gd);
        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.NIGHT);
        assertThat(watcher.isTransformed()).isTrue();
        assertThat(watcher.getCard()).isInstanceOf(BallistaWielder.class);

        LastTurnFixtures.spellsCast(gd, player1.getId(), 2);
        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(watcher.isTransformed()).isFalse();
        assertThat(watcher.getCard()).isInstanceOf(BallistaWatcher.class);
    }

    @Test
    @DisplayName("Ballista Watcher can deal its damage to a player")
    void watcherCanDamageAPlayer() {
        addCreatureReady(player1, new BallistaWatcher());
        harness.setLife(player2, 20);
        addAbilityMana();

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("It becomes day when Ballista Watcher enters while it's neither day nor night")
    void enteringWatcherEstablishesDay() {
        Permanent watcher = harness.enterBattlefieldAndReturn(player1, new BallistaWatcher());

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(watcher.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("Ballista Wielder's ability can be activated repeatedly while it is tapped and summoning sick")
    void wielderCanActivateRepeatedlyWhileTappedAndSummoningSick() {
        gd.dayNight = DayNight.NIGHT;
        Permanent wielder = harness.enterBattlefieldAndReturn(player1, new BallistaWatcher());
        wielder.tap();
        harness.setLife(player2, 20);
        addAbilityMana();
        addAbilityMana();

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(wielder.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A creature whose damage from Ballista Wielder is prevented can still block")
    void preventedDamageDoesNotStopCreatureFromBlocking() {
        addTransformedWatcher(player1);
        Permanent target = addCreatureReady(player2, new DawnhartDisciple());
        Prevention.preventNext(gd, target.getId(), 1);
        addAbilityMana();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isZero();
        assertThat(bls.canBlock(gd, target)).isTrue();
    }

    @Test
    @DisplayName("It stays day when the previous turn's active player cast one spell")
    void dayRemainsWhenPreviousActivePlayerCastOneSpell() {
        gd.previousTurnActivePlayerId = player1.getId();
        gd.dayNight = DayNight.DAY;
        Permanent watcher = addCreatureReady(player1, new BallistaWatcher());
        LastTurnFixtures.spellsCast(gd, player1.getId(), 1);

        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(watcher.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("Spells cast by the nonactive player don't stop it from becoming night")
    void nonactivePlayersSpellsDoNotPreventNight() {
        gd.previousTurnActivePlayerId = player1.getId();
        gd.dayNight = DayNight.DAY;
        Permanent watcher = addCreatureReady(player1, new BallistaWatcher());
        LastTurnFixtures.spellsCast(gd, player2.getId(), 2);

        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.NIGHT);
        assertThat(watcher.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("It stays night when the previous turn's active player cast only one spell")
    void nightRemainsWhenPreviousActivePlayerCastOneSpell() {
        Permanent wielder = addTransformedWatcher(player1);
        gd.previousTurnActivePlayerId = player1.getId();
        LastTurnFixtures.spellsCast(gd, player1.getId(), 1);

        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.NIGHT);
        assertThat(wielder.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("Ballista Watcher's ability can't be activated while it is summoning sick")
    void watcherCannotActivateWhileSummoningSick() {
        Permanent watcher = harness.enterBattlefieldAndReturn(player1, new BallistaWatcher());
        addAbilityMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(watcher.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Ballista Wielder can deal its damage to a planeswalker")
    void wielderCanDamageAPlaneswalker() {
        addTransformedWatcher(player1);
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraDressedToKill());
        chandra.setCounterCount(CounterType.LOYALTY, 3);
        addAbilityMana();

        harness.activateAbility(player1, 0, null, chandra.getId());
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("When Ballista Wielder's damage is redirected, only the creature actually dealt damage can't block")
    void redirectedDamageStopsTheDamagedCreatureFromBlocking() {
        addTransformedWatcher(player1);
        Permanent giant = addCreatureReady(player2, new PalisadeGiant());
        Permanent target = addCreatureReady(player2, new DawnhartDisciple());
        addAbilityMana();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(giant.getMarkedDamage()).isEqualTo(1);
        assertThat(target.getMarkedDamage()).isZero();
        assertThat(bls.canBlock(gd, giant)).isFalse();
        assertThat(bls.canBlock(gd, target)).isTrue();
    }

    @Test
    @DisplayName("A creature damaged by Ballista Watcher can still block after it becomes night")
    void creatureDamagedByWatcherCanBlockAfterItBecomesNight() {
        gd.dayNight = DayNight.DAY;
        Permanent watcher = addCreatureReady(player1, new BallistaWatcher());
        Permanent target = addCreatureReady(player2, new DawnhartDisciple());
        addAbilityMana();
        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        toggleDayAndNight();

        assertThat(watcher.isTransformed()).isTrue();
        assertThat(target.getMarkedDamage()).isEqualTo(1);
        assertThat(bls.canBlock(gd, target)).isTrue();
    }

    @Test
    @DisplayName("A creature damaged by Ballista Wielder still can't block after Ballista Wielder transforms")
    void creatureDamagedByWielderCannotBlockAfterItBecomesDay() {
        Permanent wielder = addTransformedWatcher(player1);
        Permanent target = addCreatureReady(player2, new DawnhartDisciple());
        addAbilityMana();
        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        toggleDayAndNight();

        assertThat(wielder.isTransformed()).isFalse();
        assertThat(bls.canBlock(gd, target)).isFalse();
    }

    @Test
    @DisplayName("A creature damaged by Ballista Wielder can block again on the next turn")
    void blockingRestrictionEndsWithTheTurn() {
        addTransformedWatcher(player1);
        Permanent target = addCreatureReady(player2, new DawnhartDisciple());
        addAbilityMana();
        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        assertThat(bls.canBlock(gd, target)).isFalse();

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(bls.canBlock(gd, target)).isTrue();
    }

    private void addAbilityMana() {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }

    private Permanent addTransformedWatcher(Player player) {
        gd.dayNight = DayNight.NIGHT;
        Permanent watcher = harness.enterBattlefieldAndReturn(player, new BallistaWatcher());
        watcher.setSummoningSick(false);
        return watcher;
    }

    /** Changes day to night or night to day with The Celestus and declines its optional draw. */
    private void toggleDayAndNight() {
        Permanent celestus = harness.addToBattlefieldAndReturn(player1, new TheCelestus());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        int celestusIndex = gd.playerBattlefields.get(player1.getId()).indexOf(celestus);
        harness.activateAbility(player1, celestusIndex, 1, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
    }
}
