package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Capsize;
import com.github.laxika.magicalvibes.cards.d.Disfigure;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArgothianUprooting.class, Forest.class, GrizzlyBears.class, Swamp.class, Disfigure.class, Capsize.class,
        ActOfTreason.class})
class ArgothianUprootingTest extends BaseCardTest {

    @Test
    @DisplayName("Each of the X target lands gets two +1/+1 counters and becomes a 0/0 Elemental with reach and haste")
    void animatesExactlyXControlledLands() {
        Permanent firstLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent secondLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new ArgothianUprooting()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castSorcery(player1, 0, 2, List.of(firstLand.getId(), secondLand.getId()));
        harness.passBothPriorities();

        for (Permanent land : List.of(firstLand, secondLand)) {
            assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
            assertThat(gqs.isCreature(gd, land)).isTrue();
            assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, land)).isEqualTo(2);
            assertThat(gqs.getEffectiveSubtypes(gd, land)).contains(CardSubtype.ELEMENTAL);
            assertThat(gqs.hasKeyword(gd, land, Keyword.REACH)).isTrue();
            assertThat(gqs.hasKeyword(gd, land, Keyword.HASTE)).isTrue();
            assertThat(land.getCard().hasType(CardType.LAND)).isTrue();
        }
    }

    @Test
    @DisplayName("An animated land put into the graveyard conjures a tapped Forest")
    void leavingLandConjuresTappedForest() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new ArgothianUprooting()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castSorcery(player1, 0, 1, land.getId());
        harness.passBothPriorities();
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, land));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Forest"))
                .anySatisfy(forest -> assertThat(forest.isTapped()).isTrue());
    }

    @Test
    @DisplayName("With X equal to 0 it resolves without targets and changes no land")
    void xZeroChangesNothing() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Swamp());
        harness.setHand(player1, List.of(new ArgothianUprooting()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, land)).isFalse();
        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertInGraveyard(player1, "Argothian Uprooting");
    }

    @Test
    @DisplayName("Cannot be cast with fewer or more targets than X")
    void targetCountMustMatchX() {
        Permanent firstLand = harness.addToBattlefieldAndReturn(player1, new Swamp());
        Permanent secondLand = harness.addToBattlefieldAndReturn(player1, new Swamp());
        harness.setHand(player1, List.of(new ArgothianUprooting()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 2, List.of(firstLand.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1,
                List.of(firstLand.getId(), secondLand.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The lands stay 2/2 Elemental creatures with reach and haste after the turn ends")
    void animationLastsBeyondTheTurn() {
        Permanent land = animateSwamp();

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(gqs.isCreature(gd, land)).isTrue();
        assertThat(gqs.isLand(gd, land)).isTrue();
        assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, land)).isEqualTo(2);
        assertThat(gqs.getEffectiveSubtypes(gd, land)).contains(CardSubtype.ELEMENTAL, CardSubtype.SWAMP);
        assertThat(gqs.hasKeyword(gd, land, Keyword.REACH)).isTrue();
        assertThat(gqs.hasKeyword(gd, land, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("An animated land that dies conjures one tapped noncreature Forest")
    void dyingLandConjuresForest() {
        Permanent land = animateSwamp();
        harness.setHand(player2, List.of(new Disfigure()));
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player2, 0, land.getId());
        harness.assertInGraveyard(player1, "Swamp");
        harness.assertNotOnBattlefield(player1, "Forest");
        harness.passBothPriorities();

        assertSingleTappedForest(player1);
    }

    @Test
    @DisplayName("An animated land returned to hand also conjures a tapped Forest")
    void bouncedLandConjuresForest() {
        Permanent land = animateSwamp();
        harness.setHand(player2, List.of(new Capsize()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castAndResolveInstant(player2, 0, land.getId());
        harness.assertInHand(player1, "Swamp");
        harness.passBothPriorities();

        assertSingleTappedForest(player1);
    }

    @Test
    @DisplayName("The player who controlled the animated land as it left conjures the Forest")
    void lastControllerConjuresForest() {
        Permanent land = animateSwamp();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new ActOfTreason(), new Disfigure()));
        harness.addMana(player2, ManaColor.RED, 3);
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castAndResolveSorcery(player2, 0, land.getId());
        harness.castAndResolveInstant(player2, 0, land.getId());
        harness.assertInGraveyard(player1, "Swamp");
        harness.passBothPriorities();

        assertSingleTappedForest(player2);
        harness.assertNotOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("Still animates the remaining target when another target left, without conjuring for the missing one")
    void animatesRemainingTarget() {
        Permanent leavingLand = harness.addToBattlefieldAndReturn(player1, new Swamp());
        Permanent remainingLand = harness.addToBattlefieldAndReturn(player1, new Swamp());
        harness.setHand(player1, List.of(new ArgothianUprooting()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.setHand(player2, List.of(new Capsize()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castSorcery(player1, 0, 2, List.of(leavingLand.getId(), remainingLand.getId()));
        harness.castAndResolveInstant(player2, 0, leavingLand.getId());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, remainingLand)).isTrue();
        assertThat(remainingLand.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Swamp");
        harness.assertNotOnBattlefield(player1, "Forest");
    }

    private Permanent animateSwamp() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Swamp());
        harness.setHand(player1, List.of(new ArgothianUprooting()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveSorcery(player1, 0, 1, land.getId());
        return land;
    }

    private void assertSingleTappedForest(Player player) {
        assertThat(gd.playerBattlefields.get(player.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Forest"))
                .singleElement()
                .satisfies(forest -> {
                    assertThat(forest.isTapped()).isTrue();
                    assertThat(gqs.isCreature(gd, forest)).isFalse();
                });
    }

    @Test
    @DisplayName("Can target only lands you control")
    void onlyTargetsLandsYouControl() {
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ArgothianUprooting()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1, opponentLand.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.setHand(player1, List.of(new ArgothianUprooting()));
        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
