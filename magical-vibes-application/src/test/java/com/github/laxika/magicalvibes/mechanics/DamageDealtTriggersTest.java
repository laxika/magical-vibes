package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.b.BlasphemousAct;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Trigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Abilities that trigger on damage dealt: who watches it, as it is dealt (CR 603.2, 603.10). */
@CardUsed({BlasphemousAct.class, GrizzlyBears.class, HillGiant.class, LlanowarElves.class, Shock.class})
class DamageDealtTriggersTest extends BaseCardTest {

    @Test
    @DisplayName("An emblem's \"you're dealt damage\" ability triggers for its controller only, with the damage dealt")
    void emblemSeesDamageToItsController() {
        Card source = emblemOf(player1.getId(), Triggers.youAreDealtDamage());

        shock(player1.getId());
        assertThat(entriesOf(source)).singleElement().satisfies(entry -> {
            assertThat(entry.getControllerId()).isEqualTo(player1.getId());
            assertThat(entry.getEventValue()).isEqualTo(2);
        });
        resolveAllTriggers();
        harness.assertLife(player1, 20);

        shock(player2.getId());
        assertThat(entriesOf(source)).isEmpty();
    }

    @Test
    @DisplayName("An emblem's \"a creature is dealt damage\" ability triggers for combat damage")
    void emblemSeesCombatDamageToACreature() {
        Card source = emblemOf(player1.getId(), Triggers.creatureDealtDamage());
        Permanent attacker = addCreatureReady(player1, new HillGiant());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        fight(attacker, blocker);

        assertThat(entriesOf(source)).hasSize(2);
    }

    @Test
    @DisplayName("A creature that dies together with the creatures it watches still triggers for each of them")
    void watcherDyingWithTheWatchedCreaturesTriggers() {
        Card watcher = watcher(Triggers.creatureDealtDamage());
        harness.addToBattlefield(player1, watcher);
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new BlasphemousAct()));
        harness.addMana(player2, ManaColor.RED, 9);
        harness.forceActivePlayer(player2);

        harness.castAndResolveSorcery(player2, 0, 0);

        harness.assertNotOnBattlefield(player1, "Watcher");
        assertThat(entriesOf(watcher)).hasSize(2);
    }

    @Test
    @DisplayName("A blocker that dies from the combat damage it is dealt still triggers for the other blocker")
    void watcherDyingInCombatTriggers() {
        Card watcher = watcher(Triggers.creatureDealtDamage());
        Permanent attacker = addCreatureReady(player1, new HillGiant());
        Permanent blocker = addCreatureReady(player2, watcher);

        fight(attacker, blocker);

        harness.assertNotOnBattlefield(player2, "Watcher");
        assertThat(entriesOf(watcher)).hasSize(2);
    }

    @Test
    @DisplayName("A creature that left the battlefield before the damage doesn't trigger from the graveyard")
    void watcherGoneBeforeTheDamageDoesNotTrigger() {
        Card watcher = watcher(Triggers.creatureDealtDamage());
        Permanent watching = harness.addToBattlefieldAndReturn(player1, watcher);
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, watching));

        shock(giant.getId());

        assertThat(giant.getMarkedDamage()).isEqualTo(2);
        assertThat(entriesOf(watcher)).isEmpty();
    }

    @Test
    @DisplayName("A first striker's kill keeps the dead watcher from seeing the regular combat damage")
    void watcherKilledInTheFirstStrikeStepMissesRegularDamage() {
        Card watcher = watcher(Triggers.creatureDealtDamage());
        Permanent firstStriker = addCreatureReady(player1, new HillGiant());
        PermanentGrants.keywordUntilEndOfTurn(gd, firstStriker,
                Keyword.FIRST_STRIKE);
        Permanent regular = addCreatureReady(player1, new HillGiant());
        Permanent watching = addCreatureReady(player2, watcher);
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        firstStriker.setAttacking(true);
        regular.setAttacking(true);
        watching.setBlocking(true);
        blockAttackerAt(watching, 0);
        bears.setBlocking(true);
        blockAttackerAt(bears, 1);

        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> resolveCombat(player1));
        resolveAllTriggers();

        assertThat(gd.gameLog).filteredOn(entry -> entry.plainText().equals("Watcher's ability triggers."))
                .hasSize(1);
    }

    @Test
    @DisplayName("An ability of two effects is one stack object that names the damaged creature and the damage")
    void abilityOfTwoEffectsIsOneObjectNamingTheDamagedCreature() {
        Card watcher = watcher(Triggers.creatureOpponentControlsDealtDamage());
        watcher.addTrigger(Triggers.creatureOrPlaneswalkerOpponentControlsDealtExcessDamage(),
                new GainLifeEffect(new EventValue()), new DrawCardEffect(1));
        harness.addToBattlefield(player1, watcher);
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());

        shock(elves.getId());

        assertThat(entriesOf(watcher)).hasSize(2).allSatisfy(entry -> {
            assertThat(entry.getTriggeringPermanentId()).isEqualTo(elves.getId());
            assertThat(entry.getTriggeringPermanentControllerId()).isEqualTo(player2.getId());
        });
        assertThat(entriesOf(watcher)).extracting(StackEntry::getEventValue).containsExactlyInAnyOrder(2, 1);
        assertThat(entriesOf(watcher)).extracting(entry -> entry.getEffectsToResolve().size())
                .containsExactlyInAnyOrder(1, 2);
    }

    @Test
    @DisplayName("Damage to your own creature isn't damage to a creature an opponent controls")
    void damageToYourOwnCreatureIsNoOpponentsCreature() {
        Card watcher = watcher(Triggers.creatureOpponentControlsDealtDamage());
        harness.addToBattlefield(player1, watcher);
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());

        shock(giant.getId());

        assertThat(giant.getMarkedDamage()).isEqualTo(2);
        assertThat(entriesOf(watcher)).isEmpty();
    }

    @Test
    @DisplayName("A creature destroyed by the spell's next instruction still triggers for the damage it was dealt first")
    void creatureDestroyedByTheNextInstructionTriggers() {
        Card watcher = watcher(Triggers.dealtDamage());
        watcher.setToughness(5);
        Permanent damaged = harness.addToBattlefieldAndReturn(player2, watcher);
        Card spell = new Card();
        spell.setName("Damage and Destroy");
        spell.setType(CardType.INSTANT);
        spell.setManaCost("{R}");
        spell.target(TargetFilters.creature()).addSpellEffect(DealDamageEffect.toTargetCreature(2))
                .addSpellEffect(new DestroyTargetPermanentEffect());
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, damaged.getId());

        harness.assertNotOnBattlefield(player2, "Watcher");
        assertThat(entriesOf(watcher)).singleElement().extracting(StackEntry::getEventValue).isEqualTo(2);
    }

    private void fight(Permanent attacker, Permanent blocker) {
        attacker.setAttacking(true);
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);
        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> resolveCombat(player1));
    }

    private void shock(UUID targetId) {
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, targetId);
    }

    private static Card watcher(Trigger trigger) {
        Card card = new Card();
        card.setName("Watcher");
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setPower(1);
        card.setToughness(1);
        card.addTrigger(trigger, new GainLifeEffect(new EventValue()));
        return card;
    }

    private Card emblemOf(UUID controllerId, Trigger trigger) {
        Card source = new Card();
        source.setName("Planeswalker");
        gd.emblems.add(new Emblem(controllerId, List.of(), source, List.of(), 0L,
                List.of(new TriggeredAbility(trigger, new GainLifeEffect(new EventValue())))));
        return source;
    }

    private List<StackEntry> entriesOf(Card source) {
        return gd.stack.stream().filter(entry -> entry.getCard() == source).toList();
    }
}
