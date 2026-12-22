package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.EchoingTruth;
import com.github.laxika.magicalvibes.cards.l.LoxodonWarhammer;
import com.github.laxika.magicalvibes.cards.p.PulseOfTheFields;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AgelessEntity.class, PulseOfTheFields.class, LoxodonWarhammer.class, EchoingTruth.class})
class AgelessEntityTest extends BaseCardTest {

    @Test
    @DisplayName("Puts as many +1/+1 counters on itself as life gained")
    void putsCountersEqualToLifeGained() {
        Permanent entity = harness.addToBattlefieldAndReturn(player1, new AgelessEntity());
        harness.setLife(player1, 16);
        harness.setLife(player2, 20);

        harness.castFromHand(player1, new PulseOfTheFields(), "{1}{W}{W}");
        resolveAllTriggers();

        assertThat(entity.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, entity)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, entity)).isEqualTo(8);
    }

    @Test
    @DisplayName("Does not trigger when only an opponent gains life")
    void doesNotTriggerForOpponentLifeGain() {
        Permanent entity = harness.addToBattlefieldAndReturn(player1, new AgelessEntity());

        harness.forceActivePlayer(player2);
        harness.setLife(player1, 20);
        harness.setLife(player2, 16);

        harness.castFromHand(player2, new PulseOfTheFields(), "{1}{W}{W}");
        resolveAllTriggers();

        assertThat(entity.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Triggers separately for each life-gain event")
    void triggersForEachLifeGainEvent() {
        Permanent entity = harness.addToBattlefieldAndReturn(player1, new AgelessEntity());
        harness.setLife(player1, 16);
        harness.setLife(player2, 20);

        harness.castFromHand(player1, new PulseOfTheFields(), "{1}{W}{W}");
        resolveAllTriggers();
        harness.castFromHand(player1, new PulseOfTheFields(), "{1}{W}{W}");
        resolveAllTriggers();

        assertThat(entity.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(8);
    }

    @Test
    @DisplayName("Life gain puts a separate ability on the stack before counters are added")
    void countersWaitForTriggeredAbilityToResolve() {
        Permanent entity = harness.addToBattlefieldAndReturn(player1, new AgelessEntity());

        harness.castFromHand(player1, new PulseOfTheFields(), "{1}{W}{W}");
        harness.passBothPriorities();

        harness.assertLife(player1, 24);
        assertThat(entity.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        assertThat(entity.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Each controlled Entity gets the full life-gain amount even above starting life")
    void eachEntityGetsCountersIndependently() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AgelessEntity());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AgelessEntity());
        Permanent opponentEntity = harness.addToBattlefieldAndReturn(player2, new AgelessEntity());
        harness.setLife(player1, 30);

        harness.castFromHand(player1, new PulseOfTheFields(), "{1}{W}{W}");
        resolveAllTriggers();

        harness.assertLife(player1, 34);
        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(opponentEntity.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Triggers once for each creature with lifelink that deals combat damage at the same time")
    void triggersForEachSimultaneousLifelinkSource() {
        Permanent first = addCreatureReady(player1, new AgelessEntity());
        Permanent second = addCreatureReady(player1, new AgelessEntity());
        harness.addToBattlefieldAndReturn(player1, new LoxodonWarhammer()).setAttachedTo(first.getId());
        harness.addToBattlefieldAndReturn(player1, new LoxodonWarhammer()).setAttachedTo(second.getId());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        first.setAttacking(true);
        second.setAttacking(true);

        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, this::resolveCombat);

        harness.assertLife(player1, 34);
        harness.assertLife(player2, 6);
        assertThat(gd.stack).hasSize(4);

        resolveAllTriggers();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(14);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(14);
    }

    @Test
    @DisplayName("Puts no counters on an Entity that left the battlefield and came back before the ability resolves")
    void doesNotPutCountersOnReturnedEntity() {
        AgelessEntity card = new AgelessEntity();
        Permanent entity = harness.addToBattlefieldAndReturn(player1, card);
        harness.castFromHand(player1, new PulseOfTheFields(), "{1}{W}{W}");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new EchoingTruth()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, entity.getId());
        harness.passBothPriorities();
        harness.assertInHand(player1, "Ageless Entity");
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of());
        Permanent returned = harness.addToBattlefieldAndReturn(player1, card);
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(returned.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }
}
