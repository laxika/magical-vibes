package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BastionMastodon;
import com.github.laxika.magicalvibes.cards.n.NarnamCobra;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AradaraExpress.class, BastionMastodon.class, NarnamCobra.class})
class AradaraExpressTest extends BaseCardTest {

    @Test
    @DisplayName("Aradara Express is not a creature before it is crewed")
    void isNotACreatureBeforeCrewing() {
        Permanent express = addAradaraExpressReady(player1);

        assertThat(gqs.isCreature(gd, express)).isFalse();
    }

    @Test
    @DisplayName("Crewing with a creature with power 4 taps it and makes the Express a creature")
    void crewWithEnoughPowerAnimatesExpressAndTapsCrew() {
        Permanent express = addAradaraExpressReady(player1);
        Permanent crew = addCreatureReady(player1, new BastionMastodon());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.animatedByFloatingEffect(express.getId())).isTrue();
        assertThat(gqs.isCreature(gd, express)).isTrue();
        assertThat(crew.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Cannot crew with total power less than 4")
    void cannotCrewWithoutEnoughPower() {
        addAradaraExpressReady(player1);
        addCreatureReady(player1, new NarnamCobra());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough creature power to crew");
    }

    @Test
    @DisplayName("The Express stops being a creature at end of turn")
    void crewAnimationResetsAtEndOfTurn() {
        Permanent express = addAradaraExpressReady(player1);
        addCreatureReady(player1, new BastionMastodon());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, express)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.animatedByFloatingEffect(express.getId())).isFalse();
        assertThat(gqs.isCreature(gd, express)).isFalse();
    }

    private Permanent addAradaraExpressReady(Player player) {
        return addCreatureReady(player, new AradaraExpress());
    }

    @Test
    @DisplayName("Two creatures with power 2 can crew together, tapping before the ability resolves")
    void twoCreaturesCanCombineTheirPowerToCrew() {
        Permanent express = addAradaraExpressReady(player1);
        Permanent first = addCreatureReady(player1, new NarnamCobra());
        Permanent second = addCreatureReady(player1, new NarnamCobra());

        harness.activateAbility(player1, 0, null, null);
        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isTrue();
        assertThat(gqs.isCreature(gd, express)).isFalse();
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, express)).isTrue();
        assertThat(express.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A summoning sick creature can be tapped to crew")
    void summoningSickCreatureCanPayCrewCost() {
        Permanent express = addAradaraExpressReady(player1);
        Permanent crew = harness.addToBattlefieldAndReturn(player1, new BastionMastodon());
        crew.setSummoningSick(true);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(crew.isTapped()).isTrue();
        assertThat(gqs.isCreature(gd, express)).isTrue();
    }

    @Test
    @DisplayName("A tapped creature cannot crew")
    void tappedCreatureCannotPayCrewCost() {
        addAradaraExpressReady(player1);
        Permanent crew = addCreatureReady(player1, new BastionMastodon());
        crew.tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough creature power to crew");
    }

    @Test
    @DisplayName("An opponent's creature cannot crew")
    void opponentCreatureCannotPayCrewCost() {
        addAradaraExpressReady(player1);
        addCreatureReady(player2, new BastionMastodon());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough creature power to crew");
    }

    @Test
    @DisplayName("The crewed Express cannot be blocked by a single creature")
    void menaceRejectsOneBlockerAfterCrewing() {
        addAradaraExpressReady(player1);
        addCreatureReady(player1, new BastionMastodon());
        addCreatureReady(player2, new NarnamCobra());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("two or more creatures");
    }

    @Test
    @DisplayName("The crewed Express can be blocked by two creatures")
    void menaceAllowsTwoBlockersAfterCrewing() {
        addAradaraExpressReady(player1);
        addCreatureReady(player1, new BastionMastodon());
        Permanent first = addCreatureReady(player2, new NarnamCobra());
        Permanent second = addCreatureReady(player2, new NarnamCobra());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        declareAttackersAndPrepareBlockers(List.of(0));

        gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));

        assertThat(first.isBlocking()).isTrue();
        assertThat(second.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("More creatures than necessary can be tapped to crew")
    void canChooseMoreCrewAfterReachingRequiredPower() {
        Permanent express = addAradaraExpressReady(player1);
        Permanent first = addCreatureReady(player1, new BastionMastodon());
        Permanent second = addCreatureReady(player1, new BastionMastodon());

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, first.getId());
        harness.handlePermanentChosen(player1, second.getId());
        harness.passBothPriorities();

        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isTrue();
        assertThat(gqs.isCreature(gd, express)).isTrue();
    }

    @Test
    @DisplayName("Crewing can stop once the chosen creatures have enough power, leaving the others untapped")
    void canStopChoosingCrewAfterReachingRequiredPower() {
        Permanent express = addAradaraExpressReady(player1);
        Permanent chosen = addCreatureReady(player1, new BastionMastodon());
        Permanent other = addCreatureReady(player1, new BastionMastodon());

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, chosen.getId());
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        assertThat(chosen.isTapped()).isTrue();
        assertThat(other.isTapped()).isFalse();
        assertThat(gqs.isCreature(gd, express)).isTrue();
    }

    @Test
    @DisplayName("The crewed Express cannot be tapped to crew itself")
    void crewedExpressCannotCrewItself() {
        Permanent express = addAradaraExpressReady(player1);
        addCreatureReady(player1, new BastionMastodon());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough creature power to crew");
        assertThat(express.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A crewed Express can be tapped to crew another Express")
    void crewedExpressCanCrewAnotherVehicle() {
        Permanent first = addAradaraExpressReady(player1);
        Permanent second = addAradaraExpressReady(player1);
        addCreatureReady(player1, new BastionMastodon());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isFalse();
        assertThat(gqs.isCreature(gd, second)).isTrue();
    }

    @Test
    @DisplayName("An Express that came under its controller's control this turn can be crewed but cannot attack")
    void summoningSickExpressCannotAttackAfterCrewing() {
        Permanent express = harness.addToBattlefieldAndReturn(player1, new AradaraExpress());
        express.setSummoningSick(true);
        addCreatureReady(player1, new BastionMastodon());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, express)).isTrue();

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(express.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("An unblocked crewed Express deals combat damage equal to its printed power")
    void unblockedCrewedExpressDealsItsPrintedPower() {
        addAradaraExpressReady(player1);
        addCreatureReady(player1, new BastionMastodon());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        declareAttackers(List.of(0));
        resolveCombat();

        assertThat(gd.getLife(player2.getId())).isEqualTo(12);
    }
}
