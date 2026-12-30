package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.a.AlliesAtLast;
import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.g.GlistenerElf;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HarmsWay;
import com.github.laxika.magicalvibes.cards.i.InvasionOfKamigawa;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.l.LiquimetalCoating;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.o.ObNixilisCaptiveKingpin;
import com.github.laxika.magicalvibes.cards.p.PhyrexianSeedling;
import com.github.laxika.magicalvibes.cards.p.PirImaginativeRascal;
import com.github.laxika.magicalvibes.cards.r.RakdosCharm;
import com.github.laxika.magicalvibes.cards.s.SpitefulShadows;
import com.github.laxika.magicalvibes.cards.s.StackOfPaperwork;
import com.github.laxika.magicalvibes.cards.t.ToralfGodOfFury;
import com.github.laxika.magicalvibes.cards.t.TyphoidRats;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.v.VampireNighthawk;
import com.github.laxika.magicalvibes.cards.v.VengefulPharaoh;
import com.github.laxika.magicalvibes.cards.v.VorinclexMonstrousRaider;
import com.github.laxika.magicalvibes.cards.w.WolverineFierceFighter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What damage results in (CR 120.3) when several sources deal it to one player or permanent at once: it is one damage
 * event (CR 120.4d), while each source keeps its own results.
 */
@CardUsed({AlliesAtLast.class, ColossalDreadmaw.class, GlistenerElf.class, GrizzlyBears.class, HarmsWay.class,
        InvasionOfKamigawa.class, JaceBeleren.class, LiquimetalCoating.class, LlanowarElves.class,
        MarchOfTheMachines.class, ObNixilisCaptiveKingpin.class, PhyrexianSeedling.class, PirImaginativeRascal.class,
        RakdosCharm.class, SpitefulShadows.class, StackOfPaperwork.class, ToralfGodOfFury.class, TyphoidRats.class,
        Unsummon.class, VampireNighthawk.class, VengefulPharaoh.class, VorinclexMonstrousRaider.class,
        WolverineFierceFighter.class})
class DamageResultsMechanicTest extends BaseCardTest {

    @Test
    @DisplayName("Creatures that each deal a player 1 damage at once make that player lose life once")
    void damageAtOnceIsOneLossOfLife() {
        Permanent obNixilis = harness.addToBattlefieldAndReturn(player1, new ObNixilisCaptiveKingpin());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new RakdosCharm()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, 2, null);
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(gd.stack).isEmpty();
        assertThat(obNixilis.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("With one deathtouch source among several, all the damage but 1 is excess damage")
    void excessDamageWithOneDeathtouchSource() {
        harness.addToBattlefield(player1, new ToralfGodOfFury());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());

        bearsAndRatsDamage(victim);

        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("A creature that heals when it is dealt damage keeps all the damage dealt to it at once")
    void healingKeepsTheDamageDealtAtOnce() {
        Permanent wolverine = harness.addToBattlefieldAndReturn(player2, new WolverineFierceFighter());
        wolverine.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);
        wolverine.setCounterCount(CounterType.INDESTRUCTIBLE, 1);
        wolverine.setMarkedDamage(4);

        bearsAndRatsDamage(wolverine);

        assertThat(wolverine.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("Combat damage to a creature that is also a planeswalker is marked on it and removes loyalty")
    void combatDamageToACreaturePlaneswalker() {
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        makeCreature(jace);
        Permanent bears = attacking(player1, new GrizzlyBears());
        blocks(jace, bears);

        resolveCombat();

        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        assertThat(jace.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Combat damage to a creature that is also a battle is marked on it and removes defense")
    void combatDamageToACreatureBattle() {
        Permanent battle = harness.addToBattlefieldAndReturn(player2, new InvasionOfKamigawa());
        battle.setCounterCount(CounterType.DEFENSE, 4);
        makeCreature(battle);
        Permanent bears = attacking(player1, new GrizzlyBears());
        blocks(battle, bears);

        resolveCombat();

        assertThat(battle.getCounterCount(CounterType.DEFENSE)).isEqualTo(2);
        assertThat(battle.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Combat damage redirected to a player counts as commander damage")
    void redirectedCombatDamageIsCommanderDamage() {
        Card commander = new GrizzlyBears();
        commander.setOwnerId(player1.getId());
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), commander);
        Permanent bears = attacking(player1, commander);
        blocks(harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw()), bears);
        redirectToPlayer2(bears);

        resolveCombat();

        harness.assertLife(player2, 18);
        assertThat(gd.commanderDamageReceived.getOrDefault(player2.getId(), Map.of()))
                .containsEntry(commander.getId(), 2);
    }

    @Test
    @DisplayName("Combat damage redirected to the monarch makes the creature's controller the monarch")
    void redirectedCombatDamageMovesTheMonarch() {
        gd.monarchPlayerId = player2.getId();
        Permanent bears = attacking(player1, new GrizzlyBears());
        blocks(harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw()), bears);
        redirectToPlayer2(bears);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Combat damage redirected to the player who has the initiative makes its controller take it")
    void redirectedCombatDamageMovesTheInitiative() {
        gd.initiativePlayerId = player2.getId();
        Permanent bears = attacking(player1, new GrizzlyBears());
        blocks(harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw()), bears);
        redirectToPlayer2(bears);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.initiativePlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("An enchanted creature two blockers deal combat damage is dealt damage once, with the total")
    void enchantedCreatureIsDealtCombatDamageOnce() {
        Permanent obNixilis = harness.addToBattlefieldAndReturn(player2, new ObNixilisCaptiveKingpin());
        Permanent dreadmaw = attacking(player1, new ColossalDreadmaw());
        enchant(dreadmaw, new SpitefulShadows());
        blocks(harness.addToBattlefieldAndReturn(player2, new LlanowarElves()), dreadmaw);
        blocks(harness.addToBattlefieldAndReturn(player2, new LlanowarElves()), dreadmaw);

        resolveCombat();
        if (gd.interaction.isAwaitingInput()) {
            harness.handleCombatDamageAssigned(player1, 0, Map.of(
                    findPermanents(player2, "Llanowar Elves").get(0).getId(), 1,
                    findPermanents(player2, "Llanowar Elves").get(1).getId(), 1, player2.getId(), 4));
        }
        resolveAllTriggers();

        harness.assertLife(player1, 18);
        assertThat(obNixilis.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A creature with lifelink that left before its combat damage resolved still gains its controller life")
    void lifelinkOfACreatureThatLeft() {
        harness.addToBattlefield(player1, new StackOfPaperwork());
        Permanent nighthawk = attacking(player1, new VampireNighthawk());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);

        harness.resolveCombatDamage();
        harness.castAndResolveInstant(player2, 0, nighthawk.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Combat damage with proliferatelink proliferates the poison counters the same damage gave")
    void proliferatesThePoisonOfTheSameDamage() {
        attacking(player1, new GlistenerElf());
        attacking(player1, new PhyrexianSeedling()).setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        resolveCombat();
        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId()));

        assertThat(gd.playerPoisonCounters.get(player2.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Combat damage on the stack finishes resolving after its proliferating")
    void proliferatingForCombatDamageOnTheStack() {
        harness.addToBattlefield(player1, new StackOfPaperwork());
        Permanent seedling = attacking(player1, new PhyrexianSeedling());
        seedling.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);

        harness.resolveCombatDamage();
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(seedling.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(seedling.getId()));

        harness.assertLife(player2, 18);
        assertThat(seedling.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
        assertThat(gd.combatRecords.waitingDamage).isNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Nothing dies and nothing triggers while the counters of combat damage wait for their replacement order")
    void nothingHappensBeforeTheCountersAreOrdered() {
        Permanent elf = attacking(player1, new GlistenerElf());
        enchant(elf, new SpitefulShadows());
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        harness.addToBattlefield(player2, new PirImaginativeRascal());
        blocks(harness.addToBattlefieldAndReturn(player2, new LlanowarElves()), elf);

        resolveCombat();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.assertOnBattlefield(player1, "Glistener Elf");
        assertThat(elf.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Llanowar Elves");

        harness.handleListChoice(player2, gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)
                .options().getFirst());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Glistener Elf");
        harness.assertInGraveyard(player2, "Llanowar Elves");
        assertThat(gd.playerPoisonCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Combat damage to a battle isn't damage to a planeswalker you control")
    void combatDamageToABattleIsNotToAPlaneswalker() {
        harness.setGraveyard(player1, List.of(new VengefulPharaoh()));
        Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfKamigawa());
        battle.setCounterCount(CounterType.DEFENSE, 4);
        battle.setProtectorPlayerId(player2.getId());
        attacking(player1, new GrizzlyBears()).setAttackTarget(battle.getId());

        resolveCombat();

        assertThat(battle.getCounterCount(CounterType.DEFENSE)).isEqualTo(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Vengeful Pharaoh");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A creature that heals when it is dealt damage keeps all the combat damage dealt to it at once")
    void healingKeepsTheCombatDamageDealtAtOnce() {
        Permanent wolverine = attacking(player1, new WolverineFierceFighter());
        wolverine.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);
        wolverine.setCounterCount(CounterType.INDESTRUCTIBLE, 1);
        wolverine.setMarkedDamage(4);
        blocks(harness.addToBattlefieldAndReturn(player2, new LlanowarElves()), wolverine);
        blocks(harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()), wolverine);

        resolveCombat();
        if (gd.interaction.isAwaitingInput()) {
            Permanent elves = findPermanent(player2, "Llanowar Elves");
            Permanent bears = findPermanent(player2, "Grizzly Bears");
            int power = gqs.getEffectivePower(gd, wolverine);
            harness.handleCombatDamageAssigned(player1, 0, Map.of(elves.getId(), 1, bears.getId(), power - 1));
        }

        assertThat(wolverine.getMarkedDamage()).isEqualTo(3);
    }

    private Permanent attacking(Player player, Card card) {
        Permanent attacker = addCreatureReady(player, card);
        attacker.setAttacking(true);
        attacker.setAttackTarget(player == player1 ? player2.getId() : player1.getId());
        harness.forceActivePlayer(player);
        return attacker;
    }

    private void blocks(Permanent blocker, Permanent attacker) {
        blocker.setBlocking(true);
        blockAttackerAt(blocker, gd.playerBattlefields.get(player1.getId()).indexOf(attacker));
    }

    private void enchant(Permanent creature, Card aura) {
        harness.addToBattlefieldAndReturn(player1, aura).setAttachedTo(creature.getId());
    }

    /** The next 2 damage {@code source} would deal to player2 or a permanent they control is dealt to player2. */
    private void redirectToPlayer2(Permanent source) {
        harness.setHand(player2, List.of(new HarmsWay()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player2, 0, player2.getId());
        harness.handlePermanentChosen(player2, source.getId());
    }

    /** Makes {@code permanent} an artifact, which is a creature with power and toughness equal to its mana value. */
    private void makeCreature(Permanent permanent) {
        harness.addToBattlefield(player1, new LiquimetalCoating());
        harness.activateAbility(player1, 0, null, permanent.getId());
        harness.passBothPriorities();
        harness.addToBattlefield(player2, new MarchOfTheMachines());
    }

    /** A 2/2 and a 1/1 with deathtouch deal damage equal to their power to {@code victim} at once. */
    private void bearsAndRatsDamage(Permanent victim) {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent rats = harness.addToBattlefieldAndReturn(player1, new TyphoidRats());
        harness.setHand(player1, List.of(new AlliesAtLast()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castInstant(player1, 0, List.of(victim.getId(), bears.getId(), rats.getId()));
        harness.passBothPriorities();
    }
}
