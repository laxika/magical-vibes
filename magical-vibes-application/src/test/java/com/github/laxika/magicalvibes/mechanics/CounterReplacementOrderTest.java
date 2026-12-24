package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.v.VorinclexMonstrousRaider;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A placement over several permanents that waits for its controller to order counter replacements (CR 616.1) resumes
 * the later permanents with their own amounts.
 */
@CardUsed({DoublingSeason.class, HardenedScales.class, GrizzlyBears.class, AirElemental.class,
        VorinclexMonstrousRaider.class})
class CounterReplacementOrderTest extends BaseCardTest {

    @Test
    @DisplayName("After an ordered placement, each later named permanent gets the amount evaluated for it")
    void laterNamedPermanentsKeepTheirOwnAmount() {
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Card spell = new Card();
        spell.setName("Growth Surge");
        spell.setType(CardType.SORCERY);
        List<CardEffect> effects = new ArrayList<>(List.of(new PutCountersEffect(
                Subjects.creaturesYouControl(), CounterType.PLUS_ONE_PLUS_ONE, new SourcePower()).evaluatedForEach()));
        gd.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1.getId(), "Growth Surge", effects));

        harness.passBothPriorities();
        chooseHardenedScalesFirst();
        chooseHardenedScalesFirst();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(10);
    }

    @Test
    @DisplayName("After an ordered placement, the later permanents of a set get the set's amount")
    void laterPermanentsOfASetGetTheSetsAmount() {
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Card spell = new Card();
        spell.setName("Growth Surge");
        spell.setType(CardType.SORCERY);
        List<CardEffect> effects = new ArrayList<>(List.of(new PutCountersEffect(
                Subjects.creaturesYouControl(), CounterType.PLUS_ONE_PLUS_ONE, 2)));
        gd.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1.getId(), "Growth Surge", effects));

        harness.passBothPriorities();
        chooseHardenedScalesFirst();
        chooseHardenedScalesFirst();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Counters each chooser puts keep their chooser across an ordered placement and the choices after it")
    void eachChoosersPlacementKeepsItsChooserAcrossTheOrder() {
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.addToBattlefield(player1, new HardenedScales());
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elemental = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        Card spell = new Card();
        spell.setName("Shared Growth");
        spell.setType(CardType.SORCERY);
        List<CardEffect> effects = new ArrayList<>(List.of(
                ChoosePermanentsEffect.eachChoosesOneOf(Subjects.eachPlayer(),
                        Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate()),
                        "a creature to put a +1/+1 counter on"),
                new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.PLUS_ONE_PLUS_ONE)
                        .placedByEachChooser()));
        gd.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, spell, player2.getId(), "Shared Growth", effects));

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, bears.getId());
        harness.handlePermanentChosen(player2, elemental.getId());
        chooseHardenedScalesFirst();

        // Player 1 puts theirs, so their Vorinclex doubles it: (1 + 1) x 2 x 2.
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(8);
        // Player 2 puts theirs after the order, so player 1's Vorinclex halves it.
        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An effect that stopped applying after it was offered isn't applied, the ones that still do are")
    void anOfferedEffectThatStoppedApplyingIsSkipped() {
        harness.addToBattlefield(player1, new DoublingSeason());
        Permanent scales = harness.addToBattlefieldAndReturn(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card spell = new Card();
        spell.setName("Growth Surge");
        spell.setType(CardType.SORCERY);
        List<CardEffect> effects = new ArrayList<>(List.of(new PutCountersEffect(
                Subjects.creaturesYouControl(), CounterType.PLUS_ONE_PLUS_ONE, 1)));
        gd.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, spell, player1.getId(), "Growth Surge", effects));

        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(scales);
        chooseHardenedScalesFirst();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void chooseHardenedScalesFirst() {
        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order).isNotNull();
        String hardenedScales = order.options().stream()
                .filter(option -> option.contains("Hardened Scales"))
                .findFirst().orElseThrow();
        harness.handleListChoice(player1, hardenedScales);
    }
}
