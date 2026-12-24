package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WearyPrisoner.class, WrathfulJailbreaker.class})
class WearyPrisonerTest extends BaseCardTest {

    @Test
    void entersAsWearyPrisonerDuringDay() {
        gd.dayNight = DayNight.DAY;

        Permanent prisoner = harness.enterBattlefieldAndReturn(player1, new WearyPrisoner());

        assertThat(prisoner.isTransformed()).isFalse();
        assertThat(prisoner.getCard()).isInstanceOf(WearyPrisoner.class);
    }

    @Test
    void entersAsWrathfulJailbreakerDuringNight() {
        gd.dayNight = DayNight.NIGHT;

        Permanent prisoner = harness.enterBattlefieldAndReturn(player1, new WearyPrisoner());

        assertThat(prisoner.isTransformed()).isTrue();
        assertThat(prisoner.getCard()).isInstanceOf(WrathfulJailbreaker.class);
    }

    @Test
    void transformsWithDayAndNight() {
        gd.dayNight = DayNight.DAY;
        Permanent prisoner = harness.enterBattlefieldAndReturn(player1, new WearyPrisoner());

        LastTurnFixtures.noSpellsCast(gd);
        harness.performUntapStep(player1);

        assertThat(gd.dayNight).isEqualTo(DayNight.NIGHT);
        assertThat(prisoner.getCard()).isInstanceOf(WrathfulJailbreaker.class);

        LastTurnFixtures.spellsCast(gd, player1.getId(), 2);
        harness.performUntapStep(player1);

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(prisoner.getCard()).isInstanceOf(WearyPrisoner.class);
    }

    @Test
    void wrathfulJailbreakerMustAttackWhenAble() {
        gd.dayNight = DayNight.NIGHT;
        Permanent prisoner = harness.enterBattlefieldAndReturn(player1, new WearyPrisoner());
        prisoner.setSummoningSick(false);

        assertThatThrownBy(() -> declareAttackers(List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must attack");
        assertThat(prisoner.getCard()).isInstanceOf(WrathfulJailbreaker.class);
    }

    @Test
    void establishesDayWhenEnteringBeforeDayOrNightExists() {
        gd.dayNight = DayNight.NEITHER;

        Permanent prisoner = harness.enterBattlefieldAndReturn(player1, new WearyPrisoner());

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(prisoner.isTransformed()).isFalse();
        assertThat(prisoner.getCard()).isInstanceOf(WearyPrisoner.class);
    }

    @Test
    void wearyPrisonerCannotAttackDespiteBeingReady() {
        gd.dayNight = DayNight.DAY;
        Permanent prisoner = harness.enterBattlefieldAndReturn(player1, new WearyPrisoner());
        prisoner.setSummoningSick(false);

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void summoningSickJailbreakerIsNotRequiredToAttack() {
        gd.dayNight = DayNight.NIGHT;
        Permanent prisoner = harness.enterBattlefieldAndReturn(player1, new WearyPrisoner());
        prisoner.setSummoningSick(true);

        declareAttackers(List.of());

        assertThat(prisoner.isAttacking()).isFalse();
    }

    @Test
    void tappedJailbreakerIsNotRequiredToAttack() {
        gd.dayNight = DayNight.NIGHT;
        Permanent prisoner = harness.enterBattlefieldAndReturn(player1, new WearyPrisoner());
        prisoner.setSummoningSick(false);
        prisoner.tap();

        declareAttackers(List.of());

        assertThat(prisoner.isAttacking()).isFalse();
    }

    @Test
    void oneSpellDuringPreviousPlayersTurnKeepsItNight() {
        gd.dayNight = DayNight.NIGHT;
        Permanent prisoner = harness.enterBattlefieldAndReturn(player1, new WearyPrisoner());
        gd.previousTurnActivePlayerId = player2.getId();
        LastTurnFixtures.spellsCast(gd, player2.getId(), 1);
        LastTurnFixtures.spellsCast(gd, player1.getId(), 2);

        harness.performUntapStep(player1);

        assertThat(gd.dayNight).isEqualTo(DayNight.NIGHT);
        assertThat(prisoner.getCard()).isInstanceOf(WrathfulJailbreaker.class);
    }
}
