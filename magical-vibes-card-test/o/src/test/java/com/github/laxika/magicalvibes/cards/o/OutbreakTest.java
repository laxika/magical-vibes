package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.PlagueFiend;
import com.github.laxika.magicalvibes.cards.s.Swamp;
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

@CardUsed({Outbreak.class, GrizzlyBears.class, HillGiant.class, Mountain.class, PlagueFiend.class, Swamp.class})
class OutbreakTest extends BaseCardTest {

    private void castOutbreak(Player caster) {
        harness.castFromHand(caster, new Outbreak(), "{3}{B}");
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("All creatures of the chosen type get -1/-1")
    void weakensAllCreaturesOfChosenType() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new HillGiant());

        castOutbreak(player1);
        harness.handleListChoice(player1, "BEAR");

        assertThat(PermanentGrants.powerBoostOf(gd, findPermanent(player1, "Grizzly Bears"))).isEqualTo(-1);
        assertThat(PermanentGrants.powerBoostOf(gd, findPermanent(player2, "Grizzly Bears"))).isEqualTo(-1);
        assertThat(PermanentGrants.powerBoostOf(gd, findPermanent(player1, "Hill Giant"))).isZero();
    }

    @Test
    @DisplayName("A creature reduced to 0 toughness is put into its owner's graveyard")
    void putsCreatureWithZeroToughnessIntoGraveyard() {
        harness.addToBattlefield(player2, new PlagueFiend());

        castOutbreak(player1);
        harness.handleListChoice(player1, "INSECT");

        harness.assertNotOnBattlefield(player2, "Plague Fiend");
        harness.assertInGraveyard(player2, "Plague Fiend");
    }

    @Test
    @DisplayName("The -1/-1 modifier wears off at end of turn")
    void modifierWearsOffAtEndOfTurn() {
        harness.addToBattlefield(player1, new GrizzlyBears());

        castOutbreak(player1);
        harness.handleListChoice(player1, "BEAR");
        Permanent bear = findPermanent(player1, "Grizzly Bears");
        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isEqualTo(-1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isZero();
    }

    @Test
    @DisplayName("Can be cast by discarding a Swamp")
    void canBeCastByDiscardingSwamp() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Outbreak(), new Swamp()));

        harness.castInstantWithAlternateDiscards(player1, 0, null, 1, List.of());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BEAR");

        harness.assertInGraveyard(player1, "Outbreak");
        harness.assertInGraveyard(player1, "Swamp");
        assertThat(PermanentGrants.powerBoostOf(gd, findPermanent(player2, "Grizzly Bears"))).isEqualTo(-1);
    }

    @Test
    @DisplayName("The alternate cost requires a Swamp")
    void alternateCostRequiresSwamp() {
        harness.setHand(player1, List.of(new Outbreak(), new Mountain()));

        assertThatThrownBy(() -> harness.castInstantWithAlternateDiscards(player1, 0, null, 1, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A creature type absent from the battlefield can be chosen")
    void canChooseAbsentCreatureType() {
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castOutbreak(player1);
        harness.handleListChoice(player1, "INSECT");

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isZero();
        harness.assertInGraveyard(player1, "Outbreak");
    }

    @Test
    @DisplayName("Creatures entering after resolution are not weakened")
    void doesNotWeakenCreaturesEnteringLater() {
        Permanent originalBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castOutbreak(player1);
        harness.handleListChoice(player1, "BEAR");
        Permanent laterBear = harness.enterBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(PermanentGrants.powerBoostOf(gd, originalBear)).isEqualTo(-1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, originalBear)).isEqualTo(-1);
        assertThat(PermanentGrants.powerBoostOf(gd, laterBear)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, laterBear)).isZero();
    }

    @Test
    @DisplayName("Two Outbreaks apply cumulative penalties")
    void penaltiesAccumulate() {
        harness.addToBattlefield(player2, new GrizzlyBears());

        castOutbreak(player1);
        harness.handleListChoice(player1, "BEAR");
        castOutbreak(player1);
        harness.handleListChoice(player1, "BEAR");

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The Swamp is discarded as a cost before Outbreak resolves")
    void swampIsDiscardedBeforeResolution() {
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Swamp(), new Outbreak()));

        harness.castInstantWithAlternateDiscards(player1, 1, null, 0, List.of());

        harness.assertInGraveyard(player1, "Swamp");
        harness.assertNotInHand(player1, "Swamp");
        harness.assertNotInGraveyard(player1, "Outbreak");
        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isZero();

        harness.passBothPriorities();
        harness.handleListChoice(player1, "BEAR");

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isEqualTo(-1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isEqualTo(-1);
        harness.assertInGraveyard(player1, "Outbreak");
    }
}
