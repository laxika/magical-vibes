package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CrazedGoblin;
import com.github.laxika.magicalvibes.cards.d.DarksteelGargoyle;
import com.github.laxika.magicalvibes.cards.d.DarksteelPendant;
import com.github.laxika.magicalvibes.cards.d.DrossGolem;
import com.github.laxika.magicalvibes.cards.o.Oxidize;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcboundBruiser.class, CrazedGoblin.class, DarksteelGargoyle.class,
        DarksteelPendant.class, DrossGolem.class, Oxidize.class})
class ArcboundBruiserTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with three +1/+1 counters")
    void entersWithThreePlusOnePlusOneCounters() {
        harness.castFromHand(player1, new ArcboundBruiser(), "{5}");
        harness.passBothPriorities();

        Permanent bruiser = findPermanent(player1, "Arcbound Bruiser");
        assertThat(bruiser.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, bruiser)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bruiser)).isEqualTo(3);
    }

    @Test
    @DisplayName("When it dies, its controller may put its +1/+1 counters on target artifact creature")
    void deathTriggerMayPutItsCountersOnTargetArtifactCreature() {
        Permanent bruiser = addCreatureReady(player1, new ArcboundBruiser());
        bruiser.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroyBruiser(player2, bruiser.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Modular can target an opponent's artifact creature")
    void deathTriggerCanTargetOpponentsArtifactCreature() {
        Permanent bruiser = addCreatureReady(player1, new ArcboundBruiser());
        bruiser.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player2, new DarksteelGargoyle());

        destroyBruiser(player2, bruiser.getId());

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Modular can target only an artifact creature, and declining it puts no counters")
    void deathTriggerCannotTargetNonArtifactCreature() {
        Permanent bruiser = addCreatureReady(player1, new ArcboundBruiser());
        bruiser.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        Permanent pendant = harness.addToBattlefieldAndReturn(player1, new DarksteelPendant());

        destroyBruiser(player2, bruiser.getId());

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId())
                .doesNotContain(goblin.getId(), pendant.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular counts every +1/+1 counter it died with and adds to the target's own counters")
    void deathTriggerUsesAllCountersAtDeathAndAddsToExistingCounters() {
        Permanent bruiser = addCreatureReady(player1, new ArcboundBruiser());
        bruiser.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 6);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        gargoyle.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        destroyBruiser(player2, bruiser.getId());
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(8);
        assertThat(gargoyle.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular asks for nothing when there is no artifact creature to target")
    void deathWithNoLegalTargetDoesNotRequestAChoice() {
        Permanent bruiser = addCreatureReady(player1, new ArcboundBruiser());
        bruiser.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());
        harness.addToBattlefield(player1, new DarksteelPendant());

        destroyBruiser(player2, bruiser.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof ArcboundBruiser);
    }

    @Test
    @DisplayName("The modular prompt describes +1/+1 counters")
    void deathAbilityChoiceDescribesPlusOnePlusOneCounters() {
        Permanent bruiser = addCreatureReady(player1, new ArcboundBruiser());
        bruiser.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroyBruiser(player2, bruiser.getId());
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();

        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice.description().renderPublic()).contains("+1/+1").doesNotContain("-1/-1");
    }

    @Test
    @DisplayName("Dying from -1/-1 counters still gives the target every +1/+1 counter it had")
    void deathFromMinusCountersStillUsesAllPlusCounters() {
        Permanent bruiser = addCreatureReady(player1, new ArcboundBruiser());
        bruiser.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        bruiser.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Arcbound Bruiser");
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gargoyle.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular does nothing when its target is destroyed in response")
    void deathTriggerDoesNothingWhenTargetIsDestroyedInResponse() {
        Permanent bruiser = addCreatureReady(player1, new ArcboundBruiser());
        bruiser.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent golem = addCreatureReady(player1, new DrossGolem());
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroyBruiser(player2, bruiser.getId());
        harness.handlePermanentChosen(player1, golem.getId());
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player2, List.of(new Oxidize()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player2, 0, golem.getId());
        harness.assertInGraveyard(player1, "Dross Golem");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void destroyBruiser(com.github.laxika.magicalvibes.model.Player destroyer, UUID bruiserId) {
        harness.forceActivePlayer(destroyer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(destroyer, List.of(new Oxidize()));
        harness.addMana(destroyer, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(destroyer, 0, bruiserId);
    }
}
