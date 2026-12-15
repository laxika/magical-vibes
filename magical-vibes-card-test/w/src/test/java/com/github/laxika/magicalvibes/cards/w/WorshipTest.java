package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.p.PlatinumAngel;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GrizzlyBears.class, HillGiant.class, PlatinumAngel.class, Shock.class, Worship.class})
class WorshipTest extends BaseCardTest {

    @Test
    @DisplayName("Noncombat damage can't reduce controller's life below 1 while they control a creature")
    void noncombatDamageCappedToOneWithCreature() {
        harness.addToBattlefield(player1, new Worship());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setLife(player1, 2);

        shockPlayer1();

        harness.assertLife(player1, 1);
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.toPlayer(player1.getId()))).isEqualTo(2);
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.noncombat().and(DamageHistory.toPlayer(player1.getId())))).isEqualTo(2);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Worship does not protect the controller when they control no creature")
    void noProtectionWithoutCreature() {
        harness.addToBattlefield(player1, new Worship());
        harness.setLife(player1, 2);

        shockPlayer1();

        harness.assertLife(player1, 0);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Worship checks whether its controller controls a creature")
    void opponentCreatureDoesNotEnableProtection() {
        harness.addToBattlefield(player1, new Worship());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setLife(player1, 2);

        shockPlayer1();

        harness.assertLife(player1, 0);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Combat damage is capped to 1 regardless of magnitude while controlling a creature")
    void combatDamageCappedToOne() {
        harness.addToBattlefield(player1, new Worship());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setLife(player1, 2);

        // player2 attacks player1 with a 3/3 — lethal (would go to -1) without Worship
        Permanent attacker = addCreatureReady(player2, new HillGiant());
        attacker.setAttacking(true);

        resolveCombat(player2);

        harness.assertLife(player1, 1);
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.toPlayer(player1.getId()))).isEqualTo(3);
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.combat().and(DamageHistory.toPlayer(player1.getId())))).isEqualTo(3);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Worship does not replace life loss")
    void lifeLossIsNotPrevented() {
        harness.addToBattlefield(player1, new Worship());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setLife(player1, 1);

        harness.inMutationScope(() -> harness.getLifeSupport().applyLifeLoss(
                gd, player1.getId(), 1, "test"));

        harness.assertLife(player1, 0);
    }

    @Test
    @DisplayName("Damage at 1 life is still dealt without reducing life")
    void damageAtOneLifeStillCountsAsDamage() {
        harness.addToBattlefield(player1, new Worship());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setLife(player1, 1);

        shockPlayer1();

        harness.assertLife(player1, 1);
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.toPlayer(player1.getId()))).isEqualTo(2);
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.noncombat().and(DamageHistory.toPlayer(player1.getId())))).isEqualTo(2);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Nonlethal damage reduces life normally")
    void nonlethalDamageIsNotChanged() {
        harness.addToBattlefield(player1, new Worship());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setLife(player1, 5);

        shockPlayer1();

        harness.assertLife(player1, 3);
    }

    @Test
    @DisplayName("Killing the last creature disables Worship for subsequent damage")
    void losingLastCreatureDisablesProtection() {
        harness.addToBattlefield(player1, new Worship());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setLife(player1, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, creature.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");

        shockPlayer1();

        harness.assertLife(player1, 0);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    private void shockPlayer1() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());
    }

    @Test
    @DisplayName("Life loss bypasses Worship")
    void lifeLossBypassesWorship() {
        harness.addToBattlefield(player1, new Worship());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setLife(player1, 2);

        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player1.getId(), 2, "test"));
        harness.runStateBasedActions();

        harness.assertLife(player1, 0);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Damage does not raise life from below 1")
    void damageDoesNotRaiseLifeFromBelowOne() {
        harness.addToBattlefield(player1, new Worship());
        harness.addToBattlefield(player1, new PlatinumAngel());
        harness.setLife(player1, 1);

        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player1.getId(), 1, "test"));
        shockPlayer1();

        harness.assertLife(player1, -2);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }
}
