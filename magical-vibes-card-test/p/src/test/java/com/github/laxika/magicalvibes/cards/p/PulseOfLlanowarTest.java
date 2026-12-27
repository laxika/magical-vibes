package com.github.laxika.magicalvibes.cards.p;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.InfernalDarkness;
import com.github.laxika.magicalvibes.cards.k.KeldonNecropolis;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PulseOfLlanowar.class, Forest.class, KeldonNecropolis.class, InfernalDarkness.class, GrizzlyBears.class})
class PulseOfLlanowarTest extends BaseCardTest {

    @Test
    void basicLandYouControlProducesChosenColor() {
        harness.addToBattlefield(player1, new PulseOfLlanowar());
        harness.addToBattlefield(player1, new Forest());

        harness.tapPermanent(player1, 1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    void doesNotAffectBasicLandControlledByOpponent() {
        harness.addToBattlefield(player1, new PulseOfLlanowar());
        harness.addToBattlefield(player2, new Forest());

        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.tapPermanent(player2, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    void doesNotAffectNonbasicLandYouControl() {
        harness.addToBattlefield(player1, new PulseOfLlanowar());
        harness.addToBattlefield(player1, new KeldonNecropolis());

        harness.activateAbility(player1, 1, 0, null, null);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    void canChooseDifferentColorsForSeparateLandActivations() {
        harness.addToBattlefield(player1, new PulseOfLlanowar());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());

        harness.tapPermanent(player1, 1);
        harness.handleListChoice(player1, "RED");
        harness.tapPermanent(player1, 2);
        harness.handleListChoice(player1, "WHITE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void multipleCopiesDoNotIncreaseManaProduced() {
        harness.addToBattlefield(player1, new PulseOfLlanowar());
        harness.addToBattlefield(player1, new PulseOfLlanowar());
        harness.addToBattlefield(player1, new Forest());

        harness.tapPermanent(player1, 2);
        harness.handleListChoice(player1, "GREEN");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void controllerChoosesReplacementOrderWithInfernalDarkness() {
        harness.addToBattlefield(player1, new PulseOfLlanowar());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new InfernalDarkness());

        harness.tapPermanent(player1, 1);

        assertThat(gd.interaction.activeInteraction()).isNotNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @DisplayName("Lands tapped during a spell's payment step ask for their colors at once, and that mana pays for the spell")
    void colorsAreChosenDuringPayment() {
        harness.addToBattlefield(player1, new PulseOfLlanowar());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        beginPayingForBears();

        harness.tapPermanent(player1, 1);
        assertChoosing(ChoiceContext.ManaColorChoice.class);
        harness.handleListChoice(player1, "GREEN");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertChoosing(ChoiceContext.CastStepChoice.class);

        harness.tapPermanent(player1, 2);
        harness.handleListChoice(player1, "RED");
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertBearsPaidFor();
    }

    @Test
    @DisplayName("A land tapped during a spell's payment step asks at once for the order of its mana replacements")
    void replacementOrderIsChosenDuringPayment() {
        harness.addToBattlefield(player1, new PulseOfLlanowar());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new InfernalDarkness());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        beginPayingForBears();

        harness.tapPermanent(player1, 1);
        assertChoosing(ChoiceContext.ReplacementEffectOrder.class);
        ChoiceContext.ReplacementEffectOrder order = (ChoiceContext.ReplacementEffectOrder)
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();
        // Infernal Darkness first, so that Pulse of Llanowar decides the color.
        harness.handleListChoice(player1, order.options().stream()
                .filter(option -> option.label().toString().contains("Infernal Darkness"))
                .findFirst().orElseThrow().key());
        assertChoosing(ChoiceContext.ManaColorChoice.class);
        harness.handleListChoice(player1, "GREEN");
        assertChoosing(ChoiceContext.CastStepChoice.class);
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertBearsPaidFor();
    }

    private void beginPayingForBears() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.ensurePriority(player1);
        gs.playCard(gd, player1, CastRequest.forCard(0).openSteps(EnumSet.of(CastStep.PAYMENT)).build());
        assertChoosing(ChoiceContext.CastStepChoice.class);
    }

    private void assertChoosing(Class<? extends ChoiceContext> context) {
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context())
                .isInstanceOf(context);
    }

    private void assertBearsPaidFor() {
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard()).isInstanceOf(GrizzlyBears.class));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.pendingInteractions).isEmpty();
    }
}
