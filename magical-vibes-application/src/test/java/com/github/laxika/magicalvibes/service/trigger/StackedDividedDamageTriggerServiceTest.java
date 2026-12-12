package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.condition.Metalcraft;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link StackedDividedDamageTriggerService} announces a triggered ability's targets and division as it is put on the
 * stack (CR 601.2d via CR 603.3d) also when the division is behind a choice or condition made as it resolves: a "you
 * may", a "you may pay. If you do", an "if" or an earlier step.
 */
@CardUsed({GrizzlyBears.class})
class StackedDividedDamageTriggerServiceTest extends BaseCardTest {

    private static final DealDividedDamageEffect THREE_DIVIDED = DealDividedDamageEffect.chosenAmongAnyTargetsEtb(3, 3);

    @BeforeEach
    void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    private static Card entersWith(CardEffect effect) {
        Card card = new Card();
        card.setName("Divided Igniter");
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setPower(1);
        card.setToughness(1);
        card.addTrigger(Triggers.enters(ObjectRelation.THIS), effect);
        return card;
    }

    /** Casts the creature and resolves it, so its enters ability is put on the stack. */
    private void castIgniter(CardEffect effect) {
        harness.setHand(player1, List.of(entersWith(effect)));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }

    private void enterAnnouncing(CardEffect effect, Map<UUID, Integer> division) {
        harness.declareDivision(division);
        castIgniter(effect);
        resolveAllTriggers();
    }

    @Nested
    @DisplayName("A division behind a choice made as the ability resolves")
    class BehindAChoice {

        @Test
        @DisplayName("Behind a \"you may\", it is announced before the choice is made")
        void announcedBeforeTheMayChoice() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            castIgniter(new MayEffect(THREE_DIVIDED, "Deal the damage?"));

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

            assertThat(gd.stack.getFirst().getDamageAssignments()).containsExactlyEntriesOf(Map.of(bears.getId(), 3));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        }

        @Test
        @DisplayName("In the \"if you don't\" half of a \"you may\", it is dealt when the choice is declined")
        void dealtFromTheElseHalf() {
            enterAnnouncing(new MayEffect(new GainLifeEffect(5), "Gain 5 life?", THREE_DIVIDED),
                    Map.of(player2.getId(), 3));

            harness.handleMayAbilityChosen(player1, false);

            harness.assertLife(player1, 20);
            harness.assertLife(player2, 17);
        }

        @Test
        @DisplayName("After \"you may pay life. If you do\", it is dealt only when the life is paid")
        void dealtOnlyWhenPaid() {
            enterAnnouncing(UnlessPaysEffect.youMayPayLife(2, THREE_DIVIDED), Map.of(player2.getId(), 3));

            harness.handleMayAbilityChosen(player1, true);

            harness.assertLife(player1, 18);
            harness.assertLife(player2, 17);
        }

        @Test
        @DisplayName("After \"you may pay life. If you do\", declining deals no damage")
        void notDealtWhenNotPaid() {
            enterAnnouncing(UnlessPaysEffect.youMayPayLife(2, THREE_DIVIDED), Map.of(player2.getId(), 3));

            harness.handleMayAbilityChosen(player1, false);

            harness.assertLife(player1, 20);
            harness.assertLife(player2, 20);
        }
    }

    @Nested
    @DisplayName("A division behind a condition or an earlier step")
    class BehindAConditionOrStep {

        @Test
        @DisplayName("Behind an \"if\" that isn't met as it resolves, it is announced but deals no damage")
        void announcedButNotDealtWhenTheConditionFails() {
            harness.declareDivision(Map.of(player2.getId(), 3));
            castIgniter(new ConditionalEffect(new Metalcraft(), THREE_DIVIDED));

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getDamageAssignments())
                    .containsExactlyEntriesOf(Map.of(player2.getId(), 3));

            harness.passBothPriorities();

            harness.assertLife(player2, 20);
        }

        @Test
        @DisplayName("After an earlier step of a sequence, it is dealt once that step is done")
        void dealtAfterAnEarlierStep() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            enterAnnouncing(SequenceEffect.of(new GainLifeEffect(2), THREE_DIVIDED),
                    Map.of(bears.getId(), 2, player2.getId(), 1));

            harness.assertLife(player1, 22);
            harness.assertInGraveyard(player2, "Grizzly Bears");
            harness.assertLife(player2, 19);
        }
    }

    @Nested
    @DisplayName("Choosing how many targets")
    class NumberOfTargets {

        @Test
        @DisplayName("\"One, two, or three targets\" can't be divided among no target")
        void oneToThreeTargetsNeedsATarget() {
            harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            castIgniter(THREE_DIVIDED);

            assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of()))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("\"Any number of targets\" damage may be no target, and stays on the stack dealing nothing")
        void anyNumberOfDamageTargetsMayBeNone() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            castIgniter(DealDividedDamageEffect.chosenAmongAnyNumberOfAnyTargetsEtb(3));

            harness.handleMultiplePermanentsChosen(player1, List.of());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getDamageAssignments()).isEmpty();
            harness.passBothPriorities();
            assertThat(gd.stack).isEmpty();
            harness.assertLife(player2, 20);
            assertThat(bears.getMarkedDamage()).isZero();
        }

        @Test
        @DisplayName("\"Any number of targets\" prevention may be no target")
        void anyNumberOfPreventionTargetsMayBeNone() {
            castIgniter(PreventDividedDamageEffect.chosenAmongAnyTargetsEtb(5));

            harness.handleMultiplePermanentsChosen(player1, List.of());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getDamageAssignments()).isEmpty();
            harness.passBothPriorities();
            assertThat(gd.stack).isEmpty();
        }
    }
}
