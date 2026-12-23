package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AlpineWatchdog;
import com.github.laxika.magicalvibes.cards.f.FinishingBlow;
import com.github.laxika.magicalvibes.cards.n.NiambiEsteemedSpeaker;
import com.github.laxika.magicalvibes.cards.s.ShatterTheSky;
import com.github.laxika.magicalvibes.cards.s.Skinrender;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BasrisLieutenant.class, AlpineWatchdog.class, FinishingBlow.class})
class BasrisLieutenantTest extends BaseCardTest {

    @Test
    @DisplayName("ETB puts a +1/+1 counter on target creature you control")
    void etbPutsCounterOnTargetCreatureYouControl() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());
        harness.setHand(player1, List.of(new BasrisLieutenant()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("ETB cannot target an opponent's creature")
    void etbCannotTargetOpponentCreature() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new AlpineWatchdog());
        harness.setHand(player1, List.of(new BasrisLieutenant()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, opponentCreature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature you control");
    }

    @Test
    @DisplayName("Creates a vigilant Knight when an ally with a +1/+1 counter dies")
    void createsKnightWhenCounteredAllyDies() {
        harness.addToBattlefield(player1, new BasrisLieutenant());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        destroyWithFinishingBlow(player2, bears.getId());
        harness.passBothPriorities();

        Permanent knight = findPermanents(player1, "Knight").getFirst();
        assertThat(gqs.getEffectivePower(gd, knight)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, knight)).isEqualTo(2);
        assertThat(knight.getCard().getColor()).isEqualTo(CardColor.WHITE);
        assertThat(knight.getCard().getType()).isEqualTo(CardType.CREATURE);
        assertThat(knight.getCard().getSubtypes()).containsExactly(CardSubtype.KNIGHT);
        assertThat(knight.getCard().getKeywords()).contains(Keyword.VIGILANCE);
    }

    @Test
    @DisplayName("The Lieutenant creates a Knight when it dies with a +1/+1 counter")
    void createsKnightWhenItselfDiesWithCounter() {
        Permanent lieutenant = harness.addToBattlefieldAndReturn(player1, new BasrisLieutenant());
        lieutenant.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        destroyWithFinishingBlow(player2, lieutenant.getId());
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Knight")).hasSize(1);
    }

    @Test
    @DisplayName("Does not create a Knight when an ally dies without a +1/+1 counter")
    void doesNotCreateKnightWhenAllyHasNoPlusOnePlusOneCounter() {
        harness.addToBattlefield(player1, new BasrisLieutenant());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());

        destroyWithFinishingBlow(player2, bears.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Knight")).isEmpty();
    }

    @Test
    @DisplayName("Attacking doesn't cause the Lieutenant to tap")
    void vigilanceKeepsLieutenantUntappedWhenAttacking() {
        Permanent lieutenant = addCreatureReady(player1, new BasrisLieutenant());

        declareAttackers(List.of(0));

        assertThat(lieutenant.isTapped()).isFalse();
    }

    @Test
    @CardUsed({NiambiEsteemedSpeaker.class})
    @DisplayName("Can't be targeted by its controller's own multicolored creature's ability")
    void protectionPreventsTargetingByYourOwnMulticoloredAbility() {
        Permanent lieutenant = harness.addToBattlefieldAndReturn(player1, new BasrisLieutenant());
        harness.setHand(player1, List.of(new NiambiEsteemedSpeaker()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.addToBattlefield(player1, new AlpineWatchdog());
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, lieutenant.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Does not create a Knight when the Lieutenant dies without a +1/+1 counter")
    void doesNotCreateKnightWhenItselfDiesWithoutCounter() {
        Permanent lieutenant = harness.addToBattlefieldAndReturn(player1, new BasrisLieutenant());

        destroyWithFinishingBlow(player2, lieutenant.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Knight")).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger when an opponent's creature with a +1/+1 counter dies")
    void doesNotTriggerForOpponentCreatureWithCounter() {
        harness.addToBattlefield(player1, new BasrisLieutenant());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new AlpineWatchdog());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        destroyWithFinishingBlow(player1, creature.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Knight")).isEmpty();
    }

    @Test
    @DisplayName("Creates only one Knight when the dying creature had several +1/+1 counters")
    void multipleCountersStillCreateOnlyOneKnight() {
        harness.addToBattlefield(player1, new BasrisLieutenant());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

        destroyWithFinishingBlow(player2, creature.getId());
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Knight")).hasSize(1);
    }

    @Test
    @CardUsed({ShatterTheSky.class})
    @DisplayName("Creates a Knight for each creature with a +1/+1 counter that dies at the same time, the Lieutenant included")
    void simultaneousDeathsCreateKnightForEachCounteredCreatureIncludingLieutenant() {
        Permanent lieutenant = harness.addToBattlefieldAndReturn(player1, new BasrisLieutenant());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());
        lieutenant.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLibrary(player1, List.of(new AlpineWatchdog()));
        harness.setHand(player1, List.of(new ShatterTheSky()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Knight")).hasSize(2);
        harness.assertInGraveyard(player1, "Basri's Lieutenant");
        harness.assertInGraveyard(player1, "Alpine Watchdog");
    }

    @Test
    @DisplayName("The Lieutenant can be the target of its own enters ability")
    void etbCanTargetItself() {
        harness.setHand(player1, List.of(new BasrisLieutenant()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        Permanent lieutenant = findPermanent(player1, "Basri's Lieutenant");
        harness.handlePermanentChosen(player1, lieutenant.getId());
        resolveAllTriggers();

        assertThat(lieutenant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed({Skinrender.class})
    @DisplayName("Creates a Knight when a creature with a +1/+1 counter dies from getting more -1/-1 counters")
    void createsKnightWhenCounteredAllyDiesFromMinusCounters() {
        harness.addToBattlefield(player1, new BasrisLieutenant());
        Permanent watchdog = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());
        watchdog.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Skinrender()));
        harness.addMana(player2, ManaColor.BLACK, 4);

        harness.castCreature(player2, 0, watchdog.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Alpine Watchdog");
        assertThat(findPermanents(player1, "Knight")).hasSize(1);
    }

    @Test
    @CardUsed({NiambiEsteemedSpeaker.class})
    @DisplayName("A multicolored creature can't block the Lieutenant")
    void multicoloredCreatureCannotBlock() {
        addCreatureReady(player1, new BasrisLieutenant());
        addCreatureReady(player2, new NiambiEsteemedSpeaker());

        declareAttackersAndPrepareBlockers(player1, List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
    }

    @Test
    @CardUsed({NiambiEsteemedSpeaker.class})
    @DisplayName("Combat damage a multicolored creature would deal to the Lieutenant is prevented")
    void multicoloredCombatDamageIsPrevented() {
        Permanent lieutenant = addCreatureReady(player1, new BasrisLieutenant());
        addCreatureReady(player2, new NiambiEsteemedSpeaker());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(lieutenant.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player2, "Niambi, Esteemed Speaker");
    }

    private void destroyWithFinishingBlow(Player caster, UUID targetId) {
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(caster, List.of(new FinishingBlow()));
        harness.addMana(caster, ManaColor.BLACK, 5);

        harness.castAndResolveInstant(caster, 0, targetId);
    }
}
