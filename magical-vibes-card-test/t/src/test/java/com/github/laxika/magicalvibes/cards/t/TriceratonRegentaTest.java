package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TriceratonRegenta.class, GrizzlyBears.class})
class TriceratonRegentaTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking offers another creature as a target and untaps it")
    void attackTriggerUntapsAnotherCreature() {
        Permanent regenta = addCreatureReady(player1, new TriceratonRegenta());
        Permanent ally = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponent = addCreatureReady(player2, new GrizzlyBears());
        ally.tap();
        opponent.tap();

        declareAttackers(List.of(0));

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).contains(ally.getId(), opponent.getId())
                .doesNotContain(regenta.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(opponent.getId()));
        harness.passBothPriorities();

        assertThat(opponent.isTapped()).isFalse();
        assertThat(ally.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The attack trigger cannot target Triceraton Regenta itself")
    void cannotTargetItself() {
        Permanent regenta = addCreatureReady(player1, new TriceratonRegenta());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(regenta.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid selection");
    }

    @Test
    @DisplayName("The controller may choose no target even when another creature is available")
    void mayChooseNoTarget() {
        Permanent regenta = addCreatureReady(player1, new TriceratonRegenta());
        Permanent ally = addCreatureReady(player1, new TriceratonRegenta());
        ally.tap();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        assertThat(ally.isTapped()).isTrue();
        assertThat(regenta.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Attacking alone needs no target and does not tap the vigilant attacker")
    void attacksWithoutAnotherCreature() {
        Permanent regenta = addCreatureReady(player1, new TriceratonRegenta());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(regenta.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Another copy is a legal target and is untapped by the attack trigger")
    void untapsAnotherCopy() {
        Permanent regenta = addCreatureReady(player1, new TriceratonRegenta());
        Permanent ally = addCreatureReady(player1, new TriceratonRegenta());
        ally.tap();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(ally.getId()));
        resolveAllTriggers();

        assertThat(ally.isTapped()).isFalse();
        assertThat(regenta.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An already untapped creature is a legal target")
    void mayTargetUntappedCreature() {
        addCreatureReady(player1, new TriceratonRegenta());
        Permanent ally = addCreatureReady(player1, new TriceratonRegenta());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(ally.getId()));
        resolveAllTriggers();

        assertThat(ally.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }
}
