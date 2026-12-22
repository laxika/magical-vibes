package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvengingHuntbonder.class, GrizzlyBears.class})
class AvengingHuntbonderTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking puts a double strike counter on another target attacking creature")
    void putsDoubleStrikeCounterOnAnotherAttackingCreature() {
        Permanent huntbonder = addCreatureReady(player1, new AvengingHuntbonder());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1));
        harness.handlePermanentChosen(player1, attacker.getId());
        harness.passBothPriorities();

        assertThat(attacker.getCounterCount(CounterType.DOUBLE_STRIKE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(huntbonder.getCounterCount(CounterType.DOUBLE_STRIKE)).isZero();
    }

    @Test
    @DisplayName("Can't target itself")
    void cannotTargetItself() {
        Permanent huntbonder = addCreatureReady(player1, new AvengingHuntbonder());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1));

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, huntbonder.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't target a creature that isn't attacking")
    void cannotTargetNonAttackingCreature() {
        addCreatureReady(player1, new AvengingHuntbonder());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent nonAttacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1));

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, nonAttacker.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Asks for no target when it attacks alone")
    void hasNoTargetChoiceWhenAttackingAlone() {
        addCreatureReady(player1, new AvengingHuntbonder());

        declareAttackers(player1, List.of(0));

        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Doesn't trigger when only other creatures attack")
    void doesNotTriggerWhenItStaysHome() {
        addCreatureReady(player1, new AvengingHuntbonder());
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(1, 2));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(first.getCounterCount(CounterType.DOUBLE_STRIKE)).isZero();
        assertThat(second.getCounterCount(CounterType.DOUBLE_STRIKE)).isZero();
    }

    @Test
    @DisplayName("Two attacking Huntbonders can put a counter on each other")
    void twoHuntbondersCanTargetEachOther() {
        Permanent first = addCreatureReady(player1, new AvengingHuntbonder());
        Permanent second = addCreatureReady(player1, new AvengingHuntbonder());

        declareAttackers(player1, List.of(0, 1));
        harness.handlePermanentChosen(player1, second.getId());
        harness.handlePermanentChosen(player1, first.getId());
        resolveAllTriggers();

        assertThat(first.getCounterCount(CounterType.DOUBLE_STRIKE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.DOUBLE_STRIKE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The counter and double strike last beyond the turn")
    void counterLastsBeyondTheTurn() {
        addCreatureReady(player1, new AvengingHuntbonder());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1));
        harness.handlePermanentChosen(player1, attacker.getId());
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(attacker.isAttacking()).isFalse();
        assertThat(attacker.getCounterCount(CounterType.DOUBLE_STRIKE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.DOUBLE_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Puts no counter on a target that stopped attacking before the ability resolves")
    void doesNotPutCounterOnCreatureThatStopsAttackingBeforeResolution() {
        addCreatureReady(player1, new AvengingHuntbonder());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1));
        harness.handlePermanentChosen(player1, attacker.getId());
        attacker.setAttacking(false);
        harness.passBothPriorities();

        assertThat(attacker.getCounterCount(CounterType.DOUBLE_STRIKE)).isZero();
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.DOUBLE_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Still puts the counter after Huntbonder has left the battlefield")
    void resolvesAfterHuntbonderLeavesBattlefield() {
        Permanent huntbonder = addCreatureReady(player1, new AvengingHuntbonder());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1));
        harness.handlePermanentChosen(player1, attacker.getId());
        gd.playerBattlefields.get(player1.getId()).remove(huntbonder);
        gd.playerGraveyards.get(player1.getId()).add(huntbonder.getCard());
        harness.passBothPriorities();

        assertThat(attacker.getCounterCount(CounterType.DOUBLE_STRIKE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.DOUBLE_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("An unblocked attacker with the counter deals combat damage twice that combat")
    void counterMakesUnblockedAttackerDealDamageTwice() {
        addCreatureReady(player1, new AvengingHuntbonder());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        harness.setLife(player2, 20);

        declareAttackers(player1, List.of(0, 1));
        harness.handlePermanentChosen(player1, attacker.getId());
        harness.passBothPriorities();
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(10);
        assertThat(attacker.getCounterCount(CounterType.DOUBLE_STRIKE)).isEqualTo(1);
    }
}
