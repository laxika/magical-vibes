package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.h.HerosDownfall;
import com.github.laxika.magicalvibes.cards.n.NessianCourser;
import com.github.laxika.magicalvibes.cards.s.SetessanGriffin;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArborColossus.class, HerosDownfall.class, NessianCourser.class, SetessanGriffin.class})
class ArborColossusTest extends BaseCardTest {

    @Test
    @DisplayName("Monstrosity puts three +1/+1 counters on Arbor Colossus and destroys a chosen opposing flier")
    void becomingMonstrousAddsCountersAndDestroysOpposingFlier() {
        Permanent colossus = addReadyColossus();
        Permanent flier = harness.addToBattlefieldAndReturn(player2, new SetessanGriffin());
        addMonstrosityMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, flier.getId());
        harness.passBothPriorities();

        assertThat(colossus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(colossus.isMonstrous()).isTrue();
        harness.assertInGraveyard(player2, "Setessan Griffin");
    }

    @Test
    @DisplayName("Arbor Colossus cannot target a creature without flying")
    void cannotTargetNonFlyingCreature() {
        Permanent colossus = addReadyColossus();
        Permanent courser = harness.addToBattlefieldAndReturn(player2, new NessianCourser());
        addMonstrosityMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(colossus.isMonstrous()).isTrue();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(courser);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Monstrosity can be activated again but has no effect once monstrous")
    void monstrosityCanBeActivatedAgainWithoutAddingCountersOrRetriggering() {
        Permanent colossus = addReadyColossus();
        addMonstrosityMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        Permanent flier = harness.addToBattlefieldAndReturn(player2, new SetessanGriffin());
        addMonstrosityMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(colossus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(colossus.isMonstrous()).isTrue();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(flier);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Becoming monstrous does not destroy a friendly flier")
    void cannotTargetFriendlyFlier() {
        Permanent colossus = addReadyColossus();
        Permanent flier = harness.addToBattlefieldAndReturn(player1, new SetessanGriffin());
        addMonstrosityMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(colossus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(colossus.isMonstrous()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(flier);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Two pending monstrosity activations add counters and trigger destruction only once")
    void multiplePendingActivationsBecomeMonstrousOnlyOnce() {
        Permanent colossus = addReadyColossus();
        Permanent chosenFlier = harness.addToBattlefieldAndReturn(player2, new SetessanGriffin());
        Permanent otherFlier = harness.addToBattlefieldAndReturn(player2, new SetessanGriffin());
        addMonstrosityMana();
        addMonstrosityMana();

        harness.activateAbility(player1, 0, null, null);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, chosenFlier.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(colossus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(colossus.isMonstrous()).isTrue();
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(otherFlier);
        harness.assertInGraveyard(player2, "Setessan Griffin");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Monstrosity can be activated while summoning sick")
    void canActivateWhileSummoningSick() {
        Permanent colossus = harness.addToBattlefieldAndReturn(player1, new ArborColossus());
        colossus.setSummoningSick(true);
        addMonstrosityMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(colossus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(colossus.isMonstrous()).isTrue();
    }

    @Test
    @DisplayName("Destroying Arbor Colossus in response to monstrosity prevents the destruction trigger")
    @CardUsed({ArborColossus.class, SetessanGriffin.class, HerosDownfall.class})
    void leavingBeforeMonstrosityResolvesPreventsTrigger() {
        Permanent colossus = addReadyColossus();
        Permanent flier = harness.addToBattlefieldAndReturn(player2, new SetessanGriffin());
        addMonstrosityMana();

        harness.activateAbility(player1, 0, null, null);
        destroyWithHerosDownfall(colossus);
        harness.assertInGraveyard(player1, "Arbor Colossus");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(flier);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The trigger still destroys its target after Arbor Colossus leaves the battlefield")
    @CardUsed({ArborColossus.class, SetessanGriffin.class, HerosDownfall.class})
    void triggerResolvesAfterColossusLeaves() {
        Permanent colossus = addReadyColossus();
        Permanent flier = harness.addToBattlefieldAndReturn(player2, new SetessanGriffin());
        addMonstrosityMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, flier.getId());
        destroyWithHerosDownfall(colossus);
        harness.assertInGraveyard(player1, "Arbor Colossus");
        harness.assertOnBattlefield(player2, "Setessan Griffin");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Setessan Griffin");
    }

    private void destroyWithHerosDownfall(Permanent target) {
        harness.setHand(player2, List.of(new HerosDownfall()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player2, 0, target.getId());
    }

    private Permanent addReadyColossus() {
        Permanent colossus = harness.addToBattlefieldAndReturn(player1, new ArborColossus());
        colossus.setSummoningSick(false);
        return colossus;
    }

    private void addMonstrosityMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.GREEN, 3);
    }
}
