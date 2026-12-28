package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.Legerdemain;
import com.github.laxika.magicalvibes.cards.s.SeekerOfSkybreak;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ApesOfRath.class, Legerdemain.class, SeekerOfSkybreak.class})
class ApesOfRathTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking pushes a triggered ability sourced from Apes of Rath")
    void attackTriggerPushesOntoStack() {
        Permanent apes = addCreatureReady(player1, new ApesOfRath());

        declareAttackers(player1, List.of(0));

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(entry.getSourcePermanentId()).isEqualTo(apes.getId());
    }

    @Test
    @DisplayName("Resolving the attack trigger marks Apes of Rath to skip its next untap step")
    void resolvingSkipsNextUntapOnSelf() {
        Permanent apes = addCreatureReady(player1, new ApesOfRath());

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();

        assertThat(apes.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, apes.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Apes of Rath is unmarked while it hasn't attacked")
    void noSkipUntapWithoutAttacking() {
        Permanent apes = addCreatureReady(player1, new ApesOfRath());

        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, apes.getId())).isZero();
    }

    @Test
    @DisplayName("Attacking keeps Apes of Rath tapped through its next untap step only")
    void attackSkipsNextUntapOnly() {
        Permanent apes = addCreatureReady(player1, new ApesOfRath());
        Permanent otherApes = addCreatureReady(player1, new ApesOfRath());
        otherApes.tap();

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();

        harness.performUntapStep(player1);

        assertThat(apes.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, apes.getId())).isZero();
        assertThat(otherApes.isTapped()).isFalse();

        harness.performUntapStep(player1);

        assertThat(apes.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An opponent's untap step does not consume the attack restriction")
    void opponentsUntapDoesNotConsumeRestriction() {
        Permanent apes = addCreatureReady(player1, new ApesOfRath());
        Permanent opposingApes = addCreatureReady(player2, new ApesOfRath());
        opposingApes.tap();

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.performUntapStep(player2);

        assertThat(opposingApes.isTapped()).isFalse();
        assertThat(apes.isTapped()).isTrue();

        harness.performUntapStep(player1);
        assertThat(apes.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(apes.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Other effects can untap Apes and its restriction expires while it is untapped")
    void restrictionExpiresEvenWhenAlreadyUntapped() {
        Permanent apes = addCreatureReady(player1, new ApesOfRath());
        addCreatureReady(player1, new SeekerOfSkybreak());

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.activateAbility(player1, 1, null, apes.getId());
        harness.passBothPriorities();
        assertThat(apes.isTapped()).isFalse();

        harness.performUntapStep(player1);
        apes.tap();
        harness.performUntapStep(player1);
        assertThat(apes.isTapped()).isFalse();
    }

    @Test
    @CardUsed({ApesOfRath.class, SeekerOfSkybreak.class, Legerdemain.class})
    @DisplayName("After changing control, Apes of Rath stays tapped through its new controller's next untap step")
    void restrictionFollowsNewController() {
        Permanent apes = addCreatureReady(player1, new ApesOfRath());

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();

        Permanent seeker = addCreatureReady(player2, new SeekerOfSkybreak());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Legerdemain()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, List.of(apes.getId(), seeker.getId()));
        harness.assertOnBattlefield(player2, "Apes of Rath");

        harness.performUntapStep(player2);
        assertThat(apes.isTapped()).isTrue();

        harness.performUntapStep(player1);
        assertThat(apes.isTapped()).isTrue();

        harness.performUntapStep(player2);
        assertThat(apes.isTapped()).isFalse();
    }

}
