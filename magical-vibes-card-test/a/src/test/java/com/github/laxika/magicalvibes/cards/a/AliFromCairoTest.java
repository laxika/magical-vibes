package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CryptRats;
import com.github.laxika.magicalvibes.cards.h.HarmsWay;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.cards.b.BloodletterOfAclazotz;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.Humble;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HarmsWay.class, CryptRats.class, ProdigalSorcerer.class, AliFromCairo.class, AjanisSunstriker.class, BloodletterOfAclazotz.class, HillGiant.class, Shock.class,
        Humble.class})
class AliFromCairoTest extends BaseCardTest {

    @Test
    @DisplayName("Noncombat damage can't reduce its controller's life total below 1")
    void noncombatDamageCannotReduceLifeBelowOne() {
        harness.addToBattlefield(player1, new AliFromCairo());
        harness.setLife(player1, 2);

        shockPlayer1();

        assertThat(gd.getLife(player1.getId())).isEqualTo(1);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Combat damage can't reduce its controller's life total below 1")
    void combatDamageCannotReduceLifeBelowOne() {
        harness.addToBattlefield(player1, new AliFromCairo());
        harness.setLife(player1, 2);

        Permanent attacker = addCreatureReady(player2, new HillGiant());
        attacker.setAttacking(true);

        resolveCombat(player2);

        assertThat(gd.getLife(player1.getId())).isEqualTo(1);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Protects its controller from combat damage dealt at the same time as lethal damage to Ali")
    void protectsWhileDyingInTheSameCombat() {
        addCreatureReady(player1, new AliFromCairo());
        harness.setLife(player1, 2);
        addCreatureReady(player2, new HillGiant()).setAttacking(true);
        addCreatureReady(player2, new HillGiant()).setAttacking(true);

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        resolveCombat(player2);

        harness.assertInGraveyard(player1, "Ali from Cairo");
        harness.assertLife(player1, 1);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Life gained from lifelink in the same combat damage counts before the life total is held at 1")
    void simultaneousLifelinkCountsBeforeTheFloor() {
        addCreatureReady(player1, new AliFromCairo());
        addCreatureReady(player1, new AjanisSunstriker());
        harness.setLife(player1, 3);
        addCreatureReady(player2, new HillGiant()).setAttacking(true);
        addCreatureReady(player2, new HillGiant()).setAttacking(true);

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(1, 0)));
        resolveCombat(player2);

        // Loses 3 and gains 2 in one event: 3 - 3 + 2 = 2, so Ali has nothing to replace.
        harness.assertLife(player1, 2);
    }

    @Test
    @DisplayName("When combat damage is too much even with the life gained from lifelink, the life total ends at 1")
    void simultaneousLifelinkDoesNotRaiseTheFloor() {
        addCreatureReady(player1, new AliFromCairo());
        addCreatureReady(player1, new AjanisSunstriker());
        harness.setLife(player1, 1);
        addCreatureReady(player2, new HillGiant()).setAttacking(true);
        addCreatureReady(player2, new HillGiant()).setAttacking(true);

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(1, 0)));
        resolveCombat(player2);

        // 1 - 3 + 2 = 0 is less than 1, so the damage reduces the life total to 1 instead.
        harness.assertLife(player1, 1);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Combat damage whose life loss is doubled can't reduce its controller's life total below 1")
    void doubledCombatLifeLossCannotReduceLifeBelowOne() {
        harness.addToBattlefield(player1, new AliFromCairo());
        harness.setLife(player1, 5);
        addCreatureReady(player2, new HillGiant()).setAttacking(true);
        addCreatureReady(player2, new BloodletterOfAclazotz());

        resolveCombat(player2);

        harness.assertLife(player1, 1);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Noncombat damage whose life loss is doubled can't reduce its controller's life total below 1")
    void doubledNoncombatLifeLossCannotReduceLifeBelowOne() {
        harness.addToBattlefield(player1, new AliFromCairo());
        harness.setLife(player1, 4);
        harness.addToBattlefield(player2, new BloodletterOfAclazotz());

        shockPlayer1();

        harness.assertLife(player1, 1);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Life loss that isn't damage can reduce its controller's life total below 1")
    void lifeLossIsNotPrevented() {
        harness.addToBattlefield(player1, new AliFromCairo());
        harness.setLife(player1, 1);

        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player1.getId(), 1, "test"));

        assertThat(gd.getLife(player1.getId())).isEqualTo(0);
    }

    @Test
    @DisplayName("Damage at 1 life is still dealt in full while the life total stays at 1")
    void damageAtOneLifeStillCountsAsDamage() {
        harness.addToBattlefield(player1, new AliFromCairo());
        harness.setLife(player1, 1);

        shockPlayer1();

        harness.assertLife(player1, 1);
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.toPlayer(player1.getId()))).isEqualTo(2);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Damage that leaves its controller at 1 or more life reduces life normally")
    void nonlethalDamageReducesLifeNormally() {
        harness.addToBattlefield(player1, new AliFromCairo());
        harness.setLife(player1, 5);

        shockPlayer1();

        harness.assertLife(player1, 3);
    }

    @Test
    @DisplayName("Doesn't protect its controller's opponent")
    void doesNotProtectOpponent() {
        harness.addToBattlefield(player2, new AliFromCairo());
        harness.setLife(player1, 2);

        shockPlayer1();

        harness.assertLife(player1, 0);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Doesn't protect its controller after losing all abilities")
    void losingAbilitiesRemovesDamageProtection() {
        Permanent ali = harness.addToBattlefieldAndReturn(player1, new AliFromCairo());
        harness.setLife(player1, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Humble()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player2, 0, ali.getId());

        shockPlayer1();

        harness.assertLife(player1, 0);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Doesn't protect its controller from damage dealt after Ali dies")
    void protectionEndsWhenAliDies() {
        Permanent ali = harness.addToBattlefieldAndReturn(player1, new AliFromCairo());
        harness.setLife(player1, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, ali.getId());
        harness.assertInGraveyard(player1, "Ali from Cairo");

        shockPlayer1();

        harness.assertLife(player1, 0);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Life gained from lifelink in the same noncombat damage counts before the life total is held at 1")
    void noncombatLifelinkCountsBeforeTheFloor() {
        harness.addToBattlefield(player1, new AliFromCairo());
        Permanent sorcerer = addCreatureReady(player1, new ProdigalSorcerer());
        sorcerer.setCounterCount(CounterType.LIFELINK, 1);
        harness.setLife(player1, 1);

        harness.activateAbility(player1, 1, null, player1.getId());
        harness.passBothPriorities();

        // Loses 1 and gains 1 in one event, so Ali has nothing to replace.
        harness.assertLife(player1, 1);
    }

    @Test
    @DisplayName("Lifelink from damage dealt to creatures at the same time counts before the life total is held at 1")
    void lifelinkFromTheWholeDamageEventCountsBeforeTheFloor() {
        harness.addToBattlefield(player1, new AliFromCairo());
        Permanent rats = addCreatureReady(player1, new CryptRats());
        rats.setCounterCount(CounterType.LIFELINK, 1);
        harness.setLife(player1, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 1, 1, null);
        harness.passBothPriorities();

        // 1 damage to Ali, the Rats and each player gains 4 life, and player1 loses 1.
        harness.assertLife(player1, 4);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Life gained from lifelink in combat damage redirected to its controller counts before the life floor")
    void redirectedCombatLifelinkCountsBeforeTheFloor() {
        harness.addToBattlefield(player2, new AliFromCairo());
        Permanent sunstriker = addCreatureReady(player2, new AjanisSunstriker());
        harness.setLife(player2, 1);
        harness.setHand(player1, List.of(new HarmsWay()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handlePermanentChosen(player1, sunstriker.getId());

        sunstriker.setAttacking(true);
        resolveCombat(player2);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 1);
    }

    private void shockPlayer1() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());
    }
}
