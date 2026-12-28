package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.a.ArcTrail;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.i.InvasionOfInnistrad;
import com.github.laxika.magicalvibes.cards.l.LilianaVess;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.cards.p.Pyrotechnics;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DeathPitsOfRath.class, GrizzlyBears.class, HillGiant.class, Pyrotechnics.class,
        Shock.class, ArcTrail.class, LilianaVess.class, InvasionOfInnistrad.class,
        Humility.class, Opalescence.class})
class DeathPitsOfRathTest extends BaseCardTest {

    @Test
    @DisplayName("A creature dealt non-lethal noncombat damage is destroyed")
    void noncombatDamageDestroysDamagedCreature() {
        harness.addToBattlefield(player1, new DeathPitsOfRath());
        harness.addToBattlefield(player2, new HillGiant()); // 3/3 survives 2 damage normally
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID giantId = harness.getPermanentId(player2, "Hill Giant");
        harness.castAndResolveInstant(player1, 0, giantId);

        // Death Pits trigger should now be on the stack
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities(); // Resolve the trigger

        harness.assertNotOnBattlefield(player2, "Hill Giant");
    }

    @Test
    @DisplayName("A face-down Death Pits of Rath has no abilities, so damage to a creature triggers nothing")
    void faceDownDeathPitsDoesNotTrigger() {
        Permanent pits = harness.addToBattlefieldAndReturn(player1, new DeathPitsOfRath());
        // A manifested Death Pits is a 2/2 face-down creature with no abilities (CR 708.2).
        pits.setFaceDown(2, 2, java.util.Set.of(com.github.laxika.magicalvibes.model.CardType.CREATURE));
        harness.addToBattlefield(player2, new HillGiant());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID giantId = harness.getPermanentId(player2, "Hill Giant");
        harness.castAndResolveInstant(player1, 0, giantId);

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Hill Giant");
    }

    @Test
    @DisplayName("Each creature dealt damage by the same spell gets its own trigger")
    void eachCreatureDealtDamageInOneEventTriggersIndependently() {
        harness.addToBattlefield(player1, new DeathPitsOfRath());
        Permanent firstGiant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        Permanent secondGiant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setHand(player1, List.of(new Pyrotechnics()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castSorcery(player1, 0, Map.of(firstGiant.getId(), 2, secondGiant.getId(), 2));
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(2);

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Hill Giant");
        assertThat(findPermanents(player2, "Hill Giant")).isEmpty();
    }

    @Test
    @DisplayName("Death Pits destruction cannot be stopped by a regeneration shield")
    void destructionCannotBeRegenerated() {
        harness.addToBattlefield(player1, new DeathPitsOfRath());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        WaitingEffects.addRegenerationShields(gd, giant.getId(), 1);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, giant.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Hill Giant");
        harness.assertInGraveyard(player2, "Hill Giant");
    }

    @Test
    @DisplayName("Prevented damage does not trigger Death Pits")
    void preventedDamageDoesNotTrigger() {
        harness.addToBattlefield(player1, new DeathPitsOfRath());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        Prevention.preventNext(gd, giant.getId(), 2);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, giant.getId());

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Hill Giant");
        assertThat(giant.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Death Pits destroys any creature — including its controller's own")
    void destroysControllersOwnCreature() {
        harness.addToBattlefield(player1, new DeathPitsOfRath());
        harness.addToBattlefield(player1, new HillGiant());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID giantId = harness.getPermanentId(player1, "Hill Giant");
        harness.castAndResolveInstant(player1, 0, giantId);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Hill Giant");
    }

    @Test
    @CardUsed({DeathPitsOfRath.class, HillGiant.class, ArcTrail.class})
    @DisplayName("Each creature dealt damage gets its own Death Pits trigger")
    void eachDamagedCreatureGetsItsOwnTrigger() {
        harness.addToBattlefield(player1, new DeathPitsOfRath());
        Permanent firstGiant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        Permanent secondGiant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setHand(player1, List.of(new ArcTrail()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castSorcery(player1, 0, List.of(firstGiant.getId(), secondGiant.getId()));
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(2);

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Hill Giant");
    }

    @Test
    @DisplayName("A creature dealt non-lethal combat damage is destroyed by Death Pits")
    void combatDamageDestroysSurvivingBlocker() {
        harness.addToBattlefield(player1, new DeathPitsOfRath());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears()); // 2/2 attacker
        attacker.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new HillGiant()); // 3/3 blocker, survives combat
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 1); // Grizzly Bears is index 1 on player1's battlefield

        // Resolve combat damage and the Death Pits trigger it queues.
        resolveCombat();
        resolveAllTriggers();

        // Hill Giant survived combat (3 toughness, took only 2) but Death Pits destroys it anyway.
        harness.assertNotOnBattlefield(player2, "Hill Giant");
    }

    /**
     * "Whenever a creature is dealt damage" — an any-target permanent that is not a creature is not
     * a creature (CR 603.2), so damaging a planeswalker or a battle must not queue the destroy.
     */
    @Nested
    @CardUsed({DeathPitsOfRath.class, HillGiant.class, ArcTrail.class, LilianaVess.class,
            Shock.class, InvasionOfInnistrad.class})
    @DisplayName("Non-creature any-target permanents")
    class NonCreatureAnyTargets {

        @Test
        @CardUsed({DeathPitsOfRath.class, HillGiant.class, ArcTrail.class, LilianaVess.class})
        @DisplayName("Damaging a planeswalker does not trigger Death Pits, but the creature beside it still does")
        void planeswalkerDealtDamageDoesNotTrigger() {
            harness.addToBattlefield(player1, new DeathPitsOfRath());
            Permanent liliana = harness.addToBattlefieldAndReturn(player2, new LilianaVess());
            liliana.setCounterCount(CounterType.LOYALTY, 5);
            harness.addToBattlefield(player2, new HillGiant());
            harness.setHand(player1, List.of(new ArcTrail()));
            harness.addMana(player1, ManaColor.RED, 2);

            UUID giantId = harness.getPermanentId(player2, "Hill Giant");
            // 2 damage to the planeswalker, 1 to the creature.
            harness.castAndResolveSorcery(player1, 0, List.of(liliana.getId(), giantId));

            // Only the Hill Giant's trigger — the planeswalker did not queue one.
            assertThat(gd.stack).hasSize(1);

            harness.passBothPriorities(); // Resolve the trigger

            harness.assertNotOnBattlefield(player2, "Hill Giant");
            harness.assertOnBattlefield(player2, "Liliana Vess");
            assertThat(liliana.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        }

        @Test
        @CardUsed({DeathPitsOfRath.class, Shock.class, InvasionOfInnistrad.class})
        @DisplayName("Damaging a battle does not trigger Death Pits")
        void battleDealtDamageDoesNotTrigger() {
            harness.addToBattlefield(player1, new DeathPitsOfRath());
            Permanent battle = harness.addToBattlefieldAndReturn(player2, new InvasionOfInnistrad());
            battle.setCounterCount(CounterType.DEFENSE, 5);
            harness.setHand(player1, List.of(new Shock()));
            harness.addMana(player1, ManaColor.RED, 1);

            harness.castAndResolveInstant(player1, 0, battle.getId());

            assertThat(gd.stack).isEmpty();
            harness.assertOnBattlefield(player2, "Invasion of Innistrad");
            assertThat(battle.getCounterCount(CounterType.DEFENSE)).isEqualTo(3);
        }
    }

    @Test
    @CardUsed({DeathPitsOfRath.class, Humility.class, Opalescence.class, HillGiant.class, Shock.class})
    @DisplayName("Death Pits stops triggering after it loses all abilities")
    void losingAllAbilitiesStopsDeathPitsTriggers() {
        harness.addToBattlefield(player1, new DeathPitsOfRath());
        harness.addToBattlefield(player1, new Opalescence());
        harness.addToBattlefield(player1, new Humility());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        giant.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, giant.getId());

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Hill Giant");
        assertThat(giant.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @CardUsed({DeathPitsOfRath.class, Opalescence.class, HillGiant.class})
    @DisplayName("Animated Death Pits still triggers for combat damage when it dies simultaneously")
    void dyingAnimatedDeathPitsStillDestroysSurvivingCombatOpponent() {
        harness.addToBattlefield(player2, new Opalescence());
        Permanent pits = addCreatureReady(player2, new DeathPitsOfRath());
        Permanent giant = addCreatureReady(player1, new HillGiant());
        giant.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        giant.setAttacking(true);
        pits.setBlocking(true);
        blockAttackerAt(pits, 0);

        resolveCombat();
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Death Pits of Rath");
        harness.assertNotOnBattlefield(player1, "Hill Giant");
        harness.assertInGraveyard(player1, "Hill Giant");
    }

    @Test
    @DisplayName("Damage to a player does not trigger Death Pits")
    void playerDamageDoesNotTrigger() {
        harness.addToBattlefield(player1, new DeathPitsOfRath());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("Each Death Pits triggers independently for the same damaged creature")
    void multipleDeathPitsTriggerIndependently() {
        harness.addToBattlefield(player1, new DeathPitsOfRath());
        harness.addToBattlefield(player2, new DeathPitsOfRath());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, giant.getId());

        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();
        harness.assertNotOnBattlefield(player2, "Hill Giant");
        harness.assertInGraveyard(player2, "Hill Giant");
    }
}
