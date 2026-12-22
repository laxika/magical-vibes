package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AangALotToLearn.class, AirbendingLesson.class, GrizzlyBears.class, Shock.class, LightningStrike.class,
        Pyroclasm.class, ActOfTreason.class})
class AangALotToLearnTest extends BaseCardTest {

    @Test
    @DisplayName("Has vigilance only while a Lesson card is in its controller's graveyard")
    void hasVigilanceOnlyWithLessonInControllerGraveyard() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AangALotToLearn());

        assertThat(gqs.hasKeyword(gd, aang, Keyword.VIGILANCE)).isFalse();

        harness.setGraveyard(player1, List.of(new AirbendingLesson()));

        assertThat(gqs.hasKeyword(gd, aang, Keyword.VIGILANCE)).isTrue();

        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new AirbendingLesson()));

        assertThat(gqs.hasKeyword(gd, aang, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Gets a +1/+1 counter when another creature you control dies")
    void putsCounterOnAangWhenAnotherCreatureYouControlDies() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AangALotToLearn());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, bears.getId());
        harness.passBothPriorities();

        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not trigger when an opponent's creature dies")
    void doesNotTriggerForOpponentCreatureDeath() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AangALotToLearn());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Does not trigger when Aang itself dies")
    void doesNotTriggerForItsOwnDeath() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AangALotToLearn());
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0, aang.getId());

        harness.assertInGraveyard(player1, "Aang, A Lot to Learn");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Attacking with a Lesson in the graveyard leaves Aang untapped, even if the Lesson leaves later")
    void attacksWithoutTappingWithLessonInGraveyard() {
        Permanent aang = addCreatureReady(player1, new AangALotToLearn());
        harness.setGraveyard(player1, List.of(new AirbendingLesson()));

        declareAttackers(List.of(0));
        assertThat(aang.isTapped()).isFalse();

        harness.setGraveyard(player1, List.of());
        assertThat(gqs.hasKeyword(gd, aang, Keyword.VIGILANCE)).isFalse();
        assertThat(aang.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Gaining vigilance after attacking does not untap Aang")
    void gainingVigilanceAfterAttackingDoesNotUntap() {
        Permanent aang = addCreatureReady(player1, new AangALotToLearn());

        declareAttackers(List.of(0));
        assertThat(aang.isTapped()).isTrue();

        harness.setGraveyard(player1, List.of(new AirbendingLesson()));
        assertThat(gqs.hasKeyword(gd, aang, Keyword.VIGILANCE)).isTrue();
        assertThat(aang.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Vigilance checks the graveyard of Aang's current controller")
    void vigilanceFollowsCurrentController() {
        Permanent aang = harness.addToBattlefieldAndReturn(player2, new AangALotToLearn());
        harness.setGraveyard(player2, List.of(new AirbendingLesson()));
        assertThat(gqs.hasKeyword(gd, aang, Keyword.VIGILANCE)).isTrue();

        harness.setHand(player1, List.of(new ActOfTreason()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castAndResolveSorcery(player1, 0, aang.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(aang);
        assertThat(gqs.hasKeyword(gd, aang, Keyword.VIGILANCE)).isFalse();

        harness.setGraveyard(player1, List.of(new AirbendingLesson()));
        assertThat(gqs.hasKeyword(gd, aang, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("Creatures dying simultaneously each trigger Aang separately")
    void simultaneousDeathsTriggerSeparately() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AangALotToLearn());
        aang.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.castFromHand(player1, new Pyroclasm(), "{1}{R}");
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();
        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Triggers for a creature dying at the same time as Aang, but the counter is not placed")
    void triggersWhenDyingAlongsideAnotherCreature() {
        harness.addToBattlefield(player1, new AangALotToLearn());
        harness.addToBattlefield(player1, new GrizzlyBears());

        harness.castFromHand(player1, new Pyroclasm(), "{1}{R}");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Aang, A Lot to Learn");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Aang, A Lot to Learn");
    }

    @Test
    @DisplayName("Triggers once for each creature you control that dies and adds each counter on resolution")
    void triggersForEachAlliedDeathAndAddsCountersOnlyOnResolution() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AangALotToLearn());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new LightningStrike(), new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castAndResolveInstant(player1, 0, first.getId());
        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.passBothPriorities();
        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        harness.castAndResolveInstant(player1, 0, second.getId());
        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.passBothPriorities();
        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }
}
