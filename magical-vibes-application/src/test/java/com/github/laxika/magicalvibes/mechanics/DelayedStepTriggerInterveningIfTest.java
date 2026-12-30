package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.condition.SourceIsOnBattlefield;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A delayed ability with two intervening "if"s: "exile the top card of your library. At the beginning of the next end
 * step, if that card remains exiled and this is on the battlefield, you gain 3 life."
 */
class DelayedStepTriggerInterveningIfTest extends BaseCardTest {

    private static final class ExilesAndWaits extends Card {

        private ExilesAndWaits() {
            setName("Exiles and Waits");
            setType(CardType.ENCHANTMENT);
            addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                    new ExileTopCardMayPlayThisTurnEffect(1, false),
                    RegisterDelayedStepTriggerEffect.aboutExiled(Triggers.endStep(ActivePlayer.ANY),
                                    new GainLifeEffect(3))
                            .onlyIfAnyStillExiled().onlyIf(new SourceIsOnBattlefield())));
        }
    }

    private Permanent source;
    private Card exiled;
    private int lifeBefore;

    private void exileACardAndWait() {
        source = harness.enterBattlefieldAndReturn(player1, new ExilesAndWaits());
        exiled = gd.playerDecks.get(player1.getId()).getFirst();
        resolveAllTriggers();
        lifeBefore = gd.getLife(player1.getId());
        assertThat(gd.findExiledCard(exiled.getId())).isNotNull();
    }

    private void sourceLeaves() {
        harness.inMutationScope(() -> harness.departures().toGraveyard(gd, source));
    }

    private void toEndStep() {
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
    }

    @Test
    @DisplayName("Triggers and does what it says when the card remains exiled and the source is on the battlefield")
    void triggersWhenBothHold() {
        exileACardAndWait();

        toEndStep();
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 3);
    }

    @Test
    @DisplayName("Doesn't trigger when the card remains exiled but the source has left the battlefield")
    void doesNotTriggerWithoutItsSource() {
        exileACardAndWait();
        sourceLeaves();

        toEndStep();

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Doesn't trigger when the source is on the battlefield but the card has left exile")
    void doesNotTriggerWithoutTheExiledCard() {
        exileACardAndWait();
        harness.inMutationScope(() -> gd.removeFromExile(exiled.getId()));

        toEndStep();

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Does nothing when the source leaves the battlefield in response to it")
    void checksAgainAsItResolves() {
        exileACardAndWait();
        toEndStep();
        assertThat(gd.stack).hasSize(1);
        sourceLeaves();

        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
    }
}
