package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.w.WoodlandChangeling;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbsorbIdentity.class, FirdochCore.class, GrizzlyBears.class, HillGiant.class, Island.class, WoodlandChangeling.class})
class AbsorbIdentityTest extends BaseCardTest {

    @Test
    @DisplayName("Returns the target creature and may make your Shapeshifters copies of it")
    void returnsCreatureAndCopiesControlledShapeshifters() {
        Permanent target = addCreatureReady(player2, new HillGiant());
        Permanent shapeshifter = addCreatureReady(player1, new WoodlandChangeling());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentShapeshifter = addCreatureReady(player2, new WoodlandChangeling());

        castAbsorbIdentity(target);

        harness.assertInHand(player2, "Hill Giant");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(shapeshifter.getCard().getName()).isEqualTo("Hill Giant");
        assertThat(gqs.getEffectivePower(gd, shapeshifter)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, shapeshifter)).isEqualTo(3);
        assertThat(otherCreature.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(opponentShapeshifter.getCard().getName()).isEqualTo("Woodland Changeling");
    }

    @Test
    @DisplayName("Declining the copy option leaves Shapeshifters unchanged")
    void decliningCopyOptionLeavesShapeshiftersUnchanged() {
        Permanent target = addCreatureReady(player2, new HillGiant());
        Permanent shapeshifter = addCreatureReady(player1, new WoodlandChangeling());

        castAbsorbIdentity(target);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(shapeshifter.getCard().getName()).isEqualTo("Woodland Changeling");
        harness.assertInHand(player2, "Hill Giant");
    }

    @Test
    @DisplayName("Temporary copies revert at cleanup")
    void copiesRevertAtCleanup() {
        Permanent target = addCreatureReady(player2, new HillGiant());
        Permanent shapeshifter = addCreatureReady(player1, new WoodlandChangeling());

        castAbsorbIdentity(target);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(shapeshifter.getCard().getName()).isEqualTo("Hill Giant");

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(shapeshifter.getCard().getName()).isEqualTo("Woodland Changeling");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        harness.addToBattlefield(player2, new Island());
        harness.setHand(player1, List.of(new AbsorbIdentity()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0,
                harness.getPermanentId(player2, "Island")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("A noncreature Shapeshifter you control also becomes a copy")
    void noncreatureShapeshifterBecomesCopy() {
        Permanent target = addCreatureReady(player2, new HillGiant());
        Permanent core = harness.addToBattlefieldAndReturn(player1, new FirdochCore());

        castAbsorbIdentity(target);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(core.getCard().getName()).isEqualTo("Hill Giant");
        assertThat(gqs.isCreature(gd, core)).isTrue();
        assertThat(gqs.getEffectivePower(gd, core)).isEqualTo(3);
    }

    @Test
    @DisplayName("Every Shapeshifter you control becomes a copy without the returned creature's counters")
    void allShapeshiftersCopyOnlyCopiableValues() {
        Permanent target = addCreatureReady(player2, new HillGiant());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent first = addCreatureReady(player1, new WoodlandChangeling());
        Permanent second = addCreatureReady(player1, new WoodlandChangeling());

        castAbsorbIdentity(target);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(List.of(first, second)).allSatisfy(shapeshifter -> {
            assertThat(shapeshifter.getCard().getName()).isEqualTo("Hill Giant");
            assertThat(gqs.getEffectivePower(gd, shapeshifter)).isEqualTo(3);
            assertThat(gqs.getEffectiveToughness(gd, shapeshifter)).isEqualTo(3);
        });
    }

    @Test
    @DisplayName("Returning a Shapeshifter that is a copy makes the others copies of what it was copying")
    void copiesWhatReturnedShapeshifterWasCopying() {
        Permanent giant = addCreatureReady(player2, new HillGiant());
        Permanent returned = addCreatureReady(player1, new WoodlandChangeling());

        castAbsorbIdentity(giant);
        harness.handleMayAbilityChosen(player1, true);
        Permanent remaining = addCreatureReady(player1, new WoodlandChangeling());

        castAbsorbIdentity(returned);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInHand(player1, "Woodland Changeling");
        assertThat(remaining.getCard().getName()).isEqualTo("Hill Giant");
    }

    @Test
    @DisplayName("Does nothing when the target left the battlefield before resolution")
    void doesNothingWhenTargetIsIllegal() {
        Permanent target = addCreatureReady(player2, new HillGiant());
        Permanent shapeshifter = addCreatureReady(player1, new WoodlandChangeling());
        harness.setHand(player1, List.of(new AbsorbIdentity()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.setHand(player2, List.of(new AbsorbIdentity()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, target.getId());
        harness.passPriority(player1);
        harness.castInstant(player2, 0, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);
        harness.assertInHand(player2, "Hill Giant");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Absorb Identity");
        assertThat(shapeshifter.getCard().getName()).isEqualTo("Woodland Changeling");
    }

    private void castAbsorbIdentity(Permanent target) {
        harness.setHand(player1, List.of(new AbsorbIdentity()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    @Test
    @CardUsed({AbsorbIdentity.class, FirdochCore.class, HillGiant.class})
    @DisplayName("A noncreature Shapeshifter may become a copy too")
    void noncreatureShapeshifterBecomesACopy() {
        Permanent target = addCreatureReady(player2, new HillGiant());
        Permanent core = harness.addToBattlefieldAndReturn(player1, new FirdochCore());

        castAbsorbIdentity(target);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(core.getCard().getName()).isEqualTo("Hill Giant");
        assertThat(gqs.isCreature(gd, core)).isTrue();
    }
}
