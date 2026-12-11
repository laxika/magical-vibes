package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.d.DeadlyInsect;
import com.github.laxika.magicalvibes.cards.g.GideonChampionOfJustice;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CreaturesCantAttackControllerUnlessPredicateEffect;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({OrzhovAdvokist.class, GrizzlyBears.class, DeadlyInsect.class, GideonChampionOfJustice.class})
class OrzhovAdvokistTest extends BaseCardTest {

    @Test
    @DisplayName("Every player chooses a creature or none before any counters are put (CR 101.4)")
    void everyPlayerChoosesBeforeAnyCountersArePut() {
        harness.addToBattlefield(player1, new OrzhovAdvokist());
        Permanent player1Creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent player2Creature = addCreatureReady(player2, new GrizzlyBears());

        triggerAndResolve();
        assertThat(choice().playerId()).isEqualTo(player1.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(player1Creature.getId()));

        assertThat(choice().playerId()).isEqualTo(player2.getId());
        assertThat(player1Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.handleMultiplePermanentsChosen(player2, List.of(player2Creature.getId()));

        assertThat(player1Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(player2Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A player who puts counters can't attack you with any creature until your next turn")
    void aPlayerWhoPutsCountersCantAttackYou() {
        harness.addToBattlefield(player1, new OrzhovAdvokist());
        Permanent player1Creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent player2Creature = addCreatureReady(player2, new GrizzlyBears());
        Permanent player2OtherCreature = addCreatureReady(player2, new GrizzlyBears());

        triggerAndResolve();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        assertThat(choice().validIds()).containsExactlyInAnyOrder(player2Creature.getId(),
                player2OtherCreature.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(player2Creature.getId()));

        assertThat(player1Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(player2Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(player2OtherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThatThrownBy(() -> declareAttackers(player2, List.of(0)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> declareAttackers(player2, List.of(1)))
                .isInstanceOf(IllegalStateException.class);

        gd.rulesEvents.occur(new TurnEvent.Began(player1.getId()));
        assertThat(gd.floatingEffects)
                .noneMatch(floating -> floating.effect() instanceof CreaturesCantAttackControllerUnlessPredicateEffect);
    }

    @Test
    @DisplayName("A creature with shroud can be chosen because the ability doesn't target")
    void aCreatureWithShroudCanBeChosen() {
        harness.addToBattlefield(player1, new OrzhovAdvokist());
        Permanent insect = harness.addToBattlefieldAndReturn(player2, new DeadlyInsect());
        Permanent otherCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        triggerAndResolve();
        harness.handleMultiplePermanentsChosen(player1, List.of());

        assertThat(choice().validIds()).containsExactlyInAnyOrder(insect.getId(), otherCreature.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(insect.getId()));
        assertThat(insect.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A player who chooses none gets no counters and may still attack you")
    void decliningDoesNotRestrictAttacking() {
        harness.addToBattlefield(player1, new OrzhovAdvokist());
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());

        triggerAndResolve();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handleMultiplePermanentsChosen(player2, List.of());

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(als.canAttackDefender(gd, creature, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("The controller may put counters on their own creature, and a player without creatures isn't asked")
    void controllerCanAcceptAndOpponentWithoutCreaturesIsSkipped() {
        Permanent advokist = harness.addToBattlefieldAndReturn(player1, new OrzhovAdvokist());
        Permanent otherCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        triggerAndResolve();
        harness.handleMultiplePermanentsChosen(player1, List.of(otherCreature.getId()));

        assertThat(otherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(advokist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The restriction covers your planeswalkers and new creatures and outlasts the source and recipient")
    void restrictionProtectsPlaneswalkersAndOutlivesSourceAndRecipient() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new OrzhovAdvokist());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player1, new GideonChampionOfJustice());
        planeswalker.setCounterCount(CounterType.LOYALTY, 4);
        Permanent recipient = addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        triggerAndResolve();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handleMultiplePermanentsChosen(player2, List.of(recipient.getId()));
        resolveAllTriggers();

        gd.playerBattlefields.get(player1.getId()).remove(source);
        gd.playerBattlefields.get(player2.getId()).remove(recipient);
        Permanent newCreature = addCreatureReady(player2, new GrizzlyBears());

        assertThat(als.canAttackDefender(gd, newCreature, player1.getId())).isFalse();
        assertThat(als.canAttackDefender(gd, newCreature, planeswalker.getId())).isFalse();
        gd.rulesEvents.occur(new TurnEvent.Began(player2.getId()));
        assertThat(als.canAttackDefender(gd, newCreature, player1.getId())).isFalse();
        gd.rulesEvents.occur(new TurnEvent.Began(player1.getId()));
        assertThat(als.canAttackDefender(gd, newCreature, player1.getId())).isTrue();
        assertThat(als.canAttackDefender(gd, newCreature, planeswalker.getId())).isTrue();
    }

    private void triggerAndResolve() {
        advanceToUpkeep(player1);
        harness.passBothPriorities();
    }

    private PendingInteraction.MultiPermanentChoice choice() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
    }
}
