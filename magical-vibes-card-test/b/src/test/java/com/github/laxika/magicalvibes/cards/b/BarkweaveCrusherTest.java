package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.ColossalGrowth;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.cards.p.PhoenixChick;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BarkweaveCrusher.class, GrizzlyBears.class, ColossalGrowth.class, PhoenixChick.class,
        LightningStrike.class})
class BarkweaveCrusherTest extends BaseCardTest {

    @Test
    @DisplayName("Enlist can be declined, leaving the other creature untapped and giving no boost")
    void enlistCanBeDeclined() {
        Permanent crusher = addCreatureReady(player1, new BarkweaveCrusher());
        Permanent supporter = addCreatureReady(player1, new BarkweaveCrusher());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(supporter.isTapped()).isFalse();
        assertThat(PermanentGrants.powerBoostOf(gd, crusher)).isZero();
    }

    @Test
    @DisplayName("Enlist can't tap a tapped, summoning sick, attacking or opposing creature")
    void enlistExcludesTappedSummoningSickAttackingAndOpposingCreatures() {
        addCreatureReady(player1, new BarkweaveCrusher());
        Permanent tapped = addCreatureReady(player1, new BarkweaveCrusher());
        tapped.tap();
        Permanent sick = addCreatureReady(player1, new BarkweaveCrusher());
        sick.setSummoningSick(true);
        addCreatureReady(player1, new BarkweaveCrusher());
        Permanent eligible = addCreatureReady(player1, new BarkweaveCrusher());
        addCreatureReady(player2, new BarkweaveCrusher());

        declareAttackers(List.of(0, 3));
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(eligible.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(eligible.getId()));
        harness.passBothPriorities();

        assertThat(eligible.isTapped()).isTrue();
        assertThat(sick.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Enlist uses the tapped creature's power as the triggered ability resolves")
    void enlistUsesSupporterPowerWhenTriggerResolves() {
        Permanent crusher = addCreatureReady(player1, new BarkweaveCrusher());
        Permanent supporter = addCreatureReady(player1, new BarkweaveCrusher());
        harness.setHand(player1, List.of(new ColossalGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(supporter.getId()));
            assertThat(PermanentGrants.powerBoostOf(gd, crusher)).isZero();
            assertThat(gd.stack).hasSize(1);
            harness.castInstant(player1, 0, supporter.getId());
            harness.passBothPriorities();
            assertThat(PermanentGrants.powerBoostOf(gd, supporter)).isEqualTo(3);
            harness.passBothPriorities();
        });

        assertThat(PermanentGrants.powerBoostOf(gd, crusher)).isEqualTo(5);
        assertThat(PermanentGrants.toughnessBoostOf(gd, crusher)).isZero();
    }

    @Test
    @DisplayName("Enlist taps a nonattacking creature and boosts Barkweave Crusher by its power")
    void enlistBoostsAttackerBySupporterPower() {
        Permanent crusher = addCreatureReady(player1, new BarkweaveCrusher());
        Permanent supporter = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(supporter.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(supporter.getId()));
        harness.passBothPriorities();

        assertThat(supporter.isTapped()).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, crusher)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, crusher)).isZero();
    }

    @Test
    @DisplayName("Enlist can tap a creature with haste that came under your control this turn")
    void enlistCanTapHastyCreatureThatJustArrived() {
        Permanent crusher = addCreatureReady(player1, new BarkweaveCrusher());
        Permanent chick = addCreatureReady(player1, new PhoenixChick());
        chick.setSummoningSick(true);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(chick.getId()));
            harness.passBothPriorities();
        });

        assertThat(chick.isTapped()).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, crusher)).isEqualTo(1);
    }

    @Test
    @DisplayName("Two attacking Crushers each enlist a different creature")
    void twoAttackersEnlistDifferentCreatures() {
        Permanent first = addCreatureReady(player1, new BarkweaveCrusher());
        Permanent second = addCreatureReady(player1, new BarkweaveCrusher());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent chick = addCreatureReady(player1, new PhoenixChick());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice).isNotNull();
            assertThat(choice.validIds()).containsExactly(chick.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(chick.getId()));

            assertThat(gd.stack).hasSize(2);
            harness.passBothPriorities();
            harness.passBothPriorities();
        });

        assertThat(List.of(PermanentGrants.powerBoostOf(gd, first), PermanentGrants.powerBoostOf(gd, second)))
                .containsExactlyInAnyOrder(2, 1);
    }

    @Test
    @DisplayName("Enlist still gives the boost when the tapped creature dies in response")
    void enlistUsesLastKnownPowerOfDeadSupporter() {
        Permanent crusher = addCreatureReady(player1, new BarkweaveCrusher());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
            harness.castInstant(player1, 0, bears.getId());
            harness.passBothPriorities();
            harness.assertInGraveyard(player1, "Grizzly Bears");
            assertThat(PermanentGrants.powerBoostOf(gd, crusher)).isZero();
            harness.passBothPriorities();
        });

        assertThat(PermanentGrants.powerBoostOf(gd, crusher)).isEqualTo(2);
    }

    @Test
    @DisplayName("The enlist boost wears off at end of turn")
    void enlistBoostExpiresAtEndOfTurn() {
        Permanent crusher = addCreatureReady(player1, new BarkweaveCrusher());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
            harness.passBothPriorities();
        });
        assertThat(PermanentGrants.powerBoostOf(gd, crusher)).isEqualTo(2);

        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(PermanentGrants.powerBoostOf(gd, crusher)).isZero();
    }
}
