package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.cards.b.BandTogether;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MoggFanatic;
import com.github.laxika.magicalvibes.cards.r.RodOfRuin;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.service.trigger.pipeline.DamageTriggers.Read;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A "whenever this is dealt damage" ability narrowed by the kind of source ({@code DamageTriggers}): "a creature" is the
 * permanent that deals the damage as it deals it, "a spell" only a spell dealing damage itself, and either triggers
 * once for each source (CR 603.2c).
 */
@CardUsed({Shock.class, MoggFanatic.class, RodOfRuin.class, GrizzlyBears.class, LlanowarElves.class,
        BandTogether.class})
class DealtDamageSourceFilterTest extends BaseCardTest {

    private static final CardEffect BY_CREATURE = new GainLifeEffect(1);
    private static final CardEffect BY_RED_SPELL = new GainLifeEffect(2);
    private static final CardEffect BY_BLUE_SPELL = new GainLifeEffect(3);

    private static Card watcher() {
        Card card = new Card();
        card.setName("Source Watcher");
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setPower(1);
        card.setToughness(10);
        card.addTrigger(Triggers.dealtDamage().withDamageSourceFilter(new PermanentIsCreaturePredicate()),
                TriggerOptions.EACH_SOURCE, BY_CREATURE);
        card.addTrigger(Triggers.dealtDamage().withDamageSourceSpellFilter(new CardColorPredicate(CardColor.RED)),
                TriggerOptions.EACH_SOURCE, BY_RED_SPELL);
        card.addTrigger(Triggers.dealtDamage().withDamageSourceSpellFilter(new CardColorPredicate(CardColor.BLUE)),
                TriggerOptions.EACH_SOURCE, BY_BLUE_SPELL);
        return card;
    }

    private List<CardEffect> triggeredEffects() {
        return gd.stack.stream()
                .filter(entry -> entry.getCard().getName().equals("Source Watcher"))
                .flatMap(entry -> entry.getEffectsToResolve().stream())
                .toList();
    }

    @Test
    @DisplayName("A spell dealing damage triggers only the spell abilities whose filter it matches")
    void spellDamageTriggersMatchingSpellAbility() {
        Permanent watcher = harness.addToBattlefieldAndReturn(player2, watcher());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, watcher.getId());

        assertThat(triggeredEffects()).containsExactly(BY_RED_SPELL);
    }

    @Test
    @DisplayName("A creature that left the battlefield to deal the damage is judged as it last existed")
    void departedCreatureIsJudgedAsItLastExisted() {
        addCreatureReady(player1, new MoggFanatic());
        Permanent watcher = addCreatureReady(player2, watcher());

        harness.activateAbility(player1, 0, null, watcher.getId());
        harness.passBothPriorities();

        assertThat(triggeredEffects()).containsExactly(BY_CREATURE);
    }

    @Test
    @DisplayName("A noncreature permanent's ability is neither a creature nor a spell")
    void noncreaturePermanentMatchesNoFilter() {
        addCreatureReady(player1, new RodOfRuin());
        Permanent watcher = addCreatureReady(player2, watcher());
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateAbility(player1, 0, null, watcher.getId());
        harness.passBothPriorities();

        assertThat(watcher.getMarkedDamage()).isEqualTo(1);
        assertThat(triggeredEffects()).isEmpty();
    }

    @Test
    @DisplayName("Combat damage from a creature triggers the creature ability")
    void combatDamageFromCreatureTriggers() {
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, watcher());

        declareAttackersAndPrepareBlockers(player1, List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> resolveCombat(player1));

        assertThat(triggeredEffects()).containsExactly(BY_CREATURE);
    }

    @Test
    @DisplayName("Creatures dealing noncombat damage at once trigger an each-source ability once for each creature, "
            + "and a plain one once")
    void simultaneousSourcesTriggerEachSourceAbilityPerSource() {
        CardEffect eachSource = new GainLifeEffect(4);
        CardEffect once = new GainLifeEffect(5);
        Card card = new Card();
        card.setName("Source Watcher");
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setPower(1);
        card.setToughness(10);
        card.addTrigger(Triggers.dealtDamage(), TriggerOptions.EACH_SOURCE, eachSource);
        card.addTrigger(Triggers.dealtDamage(), once);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        Permanent watcher = harness.addToBattlefieldAndReturn(player2, card);
        harness.setHand(player1, List.of(new BandTogether()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castAndResolveInstant(player1, 0, List.of(watcher.getId(), bears.getId(), elves.getId()));

        assertThat(watcher.getMarkedDamage()).isEqualTo(3);
        assertThat(triggeredEffects()).containsExactlyInAnyOrder(once, eachSource, eachSource);
    }

    @Test
    @DisplayName("A source-filtered ability that doesn't trigger once for each source is refused")
    void sourceFilterNeedsEachSource() {
        Card card = new Card();
        card.addTrigger(Triggers.dealtDamage().withDamageSourceFilter(new PermanentIsCreaturePredicate()),
                BY_CREATURE);
        Permanent watcher = addCreatureReady(player2, card);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        List<List<Read>> reads = Read.readByAbility(Read.printed(card, Triggers.dealtDamage()),
                Triggers.dealtDamage());

        assertThatThrownBy(() -> harness.getDamageTriggers().abilitiesMatchingDamageSource(gd, reads,
                Triggers.dealtDamage(), watcher, player2.getId(), bears, null, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
