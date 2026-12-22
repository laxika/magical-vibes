package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.ColossalGrowth;
import com.github.laxika.magicalvibes.cards.e.ExtinguishTheLight;
import com.github.laxika.magicalvibes.cards.m.Murder;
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

@CardUsed({BalduvianBerserker.class, GrizzlyBears.class, Murder.class,
        ColossalGrowth.class, ExtinguishTheLight.class})
class BalduvianBerserkerTest extends BaseCardTest {

    @Test
    @DisplayName("Enlist taps a nonattacking creature and boosts the attacker by its power")
    void enlistBoostsAttackerBySupporterPower() {
        Permanent berserker = addCreatureReady(player1, new BalduvianBerserker());
        Permanent supporter = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(supporter.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(supporter.getId()));
        harness.passBothPriorities();

        assertThat(supporter.isTapped()).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, berserker)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, berserker)).isZero();
    }

    @Test
    @DisplayName("When it dies, it deals damage equal to its power to any target")
    void deathTriggerDealsDamageEqualToPower() {
        Permanent berserker = addCreatureReady(player1, new BalduvianBerserker());
        berserker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castInstant(player1, 0, berserker.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        harness.assertInGraveyard(player1, "Balduvian Berserker");
    }
    @Test
    @DisplayName("Enlist uses the supporter's power when the trigger resolves")
    void enlistUsesPowerAtResolution() {
        Permanent berserker = addCreatureReady(player1, new BalduvianBerserker());
        Permanent supporter = addCreatureReady(player1, new BalduvianBerserker());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(supporter.getId()));
        harness.setHand(player1, List.of(new ColossalGrowth()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castInstant(player1, 0, supporter.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, berserker)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, berserker)).isZero();
    }

    @Test
    @DisplayName("Enlist may be declined")
    void canDeclineEnlist() {
        Permanent berserker = addCreatureReady(player1, new BalduvianBerserker());
        Permanent supporter = addCreatureReady(player1, new BalduvianBerserker());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMultiplePermanentsChosen(player1, List.of());
        });

        assertThat(supporter.isTapped()).isFalse();
        assertThat(berserker.isAttacking()).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, berserker)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Enlist excludes tapped, summoning sick, attacking, and opposing creatures")
    void enlistExcludesIneligibleSupporters() {
        addCreatureReady(player1, new BalduvianBerserker());
        Permanent supporter = addCreatureReady(player1, new BalduvianBerserker());
        Permanent tapped = addCreatureReady(player1, new BalduvianBerserker());
        tapped.tap();
        harness.addToBattlefield(player1, new BalduvianBerserker());
        addCreatureReady(player2, new BalduvianBerserker());

        declareAttackers(List.of(0));

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(supporter.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());
    }

    @Test
    @DisplayName("Enlist uses the supporter's last known power when it left the battlefield in response")
    void enlistUsesLastKnownPowerOfDepartedSupporter() {
        Permanent berserker = addCreatureReady(player1, new BalduvianBerserker());
        Permanent supporter = addCreatureReady(player1, new GrizzlyBears());
        supporter.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(supporter.getId()));
            harness.setHand(player1, List.of(new Murder()));
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.addMana(player1, ManaColor.BLACK, 2);
            harness.castInstant(player1, 0, supporter.getId());
            harness.passBothPriorities();
            harness.assertInGraveyard(player1, "Grizzly Bears");
            assertThat(PermanentGrants.powerBoostOf(gd, berserker)).isZero();
            harness.passBothPriorities();
        });

        assertThat(PermanentGrants.powerBoostOf(gd, berserker)).isEqualTo(3);
    }

    @Test
    @DisplayName("One creature can't be tapped for the enlist abilities of two attackers")
    void oneSupporterCannotBeEnlistedTwice() {
        Permanent first = addCreatureReady(player1, new BalduvianBerserker());
        Permanent second = addCreatureReady(player1, new BalduvianBerserker());
        Permanent supporter = addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            PendingInteraction.MultiPermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            assertThat(choice).isNotNull();
            assertThat(choice.validIds()).containsExactly(supporter.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(supporter.getId()));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
            assertThat(gd.stack).hasSize(1);
            harness.passBothPriorities();
        });

        assertThat(PermanentGrants.powerBoostOf(gd, first) + PermanentGrants.powerBoostOf(gd, second)).isEqualTo(2);
    }

    @Test
    @DisplayName("The death trigger can deal its damage to a creature")
    void deathTriggerCanTargetCreature() {
        Permanent berserker = addCreatureReady(player1, new BalduvianBerserker());
        berserker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castInstant(player1, 0, berserker.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Death damage includes the power gained from enlist")
    void deathDamageIncludesEnlistBoost() {
        Permanent berserker = addCreatureReady(player1, new BalduvianBerserker());
        Permanent supporter = addCreatureReady(player1, new BalduvianBerserker());
        supporter.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setLife(player2, 20);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(supporter.getId()));
            harness.passBothPriorities();
        });
        harness.setHand(player1, List.of(new ExtinguishTheLight()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castInstant(player1, 0, berserker.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
        harness.assertInGraveyard(player1, "Balduvian Berserker");
    }
}
