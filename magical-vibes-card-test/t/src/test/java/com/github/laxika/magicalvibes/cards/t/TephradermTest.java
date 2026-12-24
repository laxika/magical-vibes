package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.b.BandTogether;
import com.github.laxika.magicalvibes.cards.g.GempalmIncinerator;
import com.github.laxika.magicalvibes.cards.g.GoblinSharpshooter;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GoblinTurncoat;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KamahlFistOfKrosa;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MoggFanatic;
import com.github.laxika.magicalvibes.cards.r.RodOfRuin;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Tephraderm.class, Shock.class, GoblinSharpshooter.class, Forest.class, KamahlFistOfKrosa.class,
        LightningBolt.class, MoggFanatic.class, RodOfRuin.class, BandTogether.class, GrizzlyBears.class,
        LlanowarElves.class, GempalmIncinerator.class, GoblinTurncoat.class})
class TephradermTest extends BaseCardTest {

    @Test
    @DisplayName("Spell damage makes Tephraderm deal that much damage to the spell's controller")
    void spellDamageHitsSpellController() {
        Permanent tephraderm = harness.addToBattlefieldAndReturn(player2, new Tephraderm());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, tephraderm.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(tephraderm.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Creature damage makes Tephraderm deal that much damage back to the creature")
    void creatureDamageHitsDamagingCreature() {
        addCreatureReady(player1, new GoblinSharpshooter());
        Permanent tephraderm = addCreatureReady(player2, new Tephraderm());

        harness.activateAbility(player1, 0, null, tephraderm.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Goblin Sharpshooter");
        harness.assertOnBattlefield(player2, "Tephraderm");
        assertThat(tephraderm.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Combat damage makes Tephraderm deal that much damage back to the creature")
    void combatDamageHitsDamagingCreature() {
        addCreatureReady(player1, new GoblinSharpshooter());
        Permanent tephraderm = addCreatureReady(player2, new Tephraderm());

        declareAttackersAndPrepareBlockers(player1, List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat(player1);

        // Check before the automatic progression reaches cleanup, which clears marked damage.
        assertThat(tephraderm.getMarkedDamage()).isEqualTo(1);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Goblin Sharpshooter");
        harness.assertOnBattlefield(player2, "Tephraderm");
    }

    @Test
    @DisplayName("Lethal spell damage still reflects the full amount after Tephraderm dies")
    void lethalSpellDamageStillReflects() {
        Permanent tephraderm = harness.addToBattlefieldAndReturn(player2, new Tephraderm());
        harness.setHand(player1, List.of(new Shock(), new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 3);

        for (int i = 0; i < 3; i++) {
            harness.castAndResolveInstant(player1, 0, tephraderm.getId());
            resolveAllTriggers();
        }

        harness.assertInGraveyard(player2, "Tephraderm");
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(14);
    }

    @Test
    @DisplayName("Damage from an animated land is reflected even when Tephraderm dies")
    void animatedLandDamageIsReflected() {
        addCreatureReady(player1, new KamahlFistOfKrosa());
        Permanent forest = addCreatureReady(player1, new Forest());
        Permanent tephraderm = addCreatureReady(player2, new Tephraderm());
        harness.addMana(player1, ManaColor.GREEN, 11);

        harness.activateAbility(player1, 0, 0, null, forest.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        declareAttackersAndPrepareBlockers(player1, List.of(1));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        resolveCombat(player1);
        harness.handleCombatDamageAssigned(player1, 1, Map.of(tephraderm.getId(), 7));
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Tephraderm");
        harness.assertInGraveyard(player1, "Forest");
    }
    @Test
    @DisplayName("That much damage is the damage actually dealt, after prevention")
    void reflectsOnlyTheDamageDealt() {
        Permanent tephraderm = harness.addToBattlefieldAndReturn(player2, new Tephraderm());
        Prevention.preventNext(gd, tephraderm.getId(), 1);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, tephraderm.getId());
        resolveAllTriggers();

        assertThat(tephraderm.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("A creature that left the battlefield to deal the damage still triggers, but isn't dealt damage")
    void departedCreatureSourceStillTriggers() {
        addCreatureReady(player1, new MoggFanatic());
        Permanent tephraderm = addCreatureReady(player2, new Tephraderm());

        harness.activateAbility(player1, 0, null, tephraderm.getId());
        harness.passBothPriorities();

        assertThat(tephraderm.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Tephraderm"));
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Mogg Fanatic");
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Damage from a noncreature permanent's ability triggers neither ability")
    void noncreaturePermanentDamageDoesNotTrigger() {
        addCreatureReady(player1, new RodOfRuin());
        Permanent tephraderm = addCreatureReady(player2, new Tephraderm());
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateAbility(player1, 0, null, tephraderm.getId());
        harness.passBothPriorities();

        assertThat(tephraderm.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        harness.assertOnBattlefield(player1, "Rod of Ruin");
    }

    @Test
    @DisplayName("Damage from a card's ability in another zone is no spell's and triggers neither ability")
    void cardAbilityDamageIsNotSpellDamage() {
        Permanent tephraderm = harness.addToBattlefieldAndReturn(player2, new Tephraderm());
        harness.addToBattlefield(player1, new GoblinTurncoat());
        harness.setHand(player1, List.of(new GempalmIncinerator()));
        harness.setLibrary(player1, List.of(new GoblinTurncoat()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, tephraderm.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(tephraderm.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        harness.assertOnBattlefield(player1, "Goblin Turncoat");
    }

    @Test
    @DisplayName("Creatures a spell has deal damage at once trigger the creature ability once for each creature")
    void eachCreatureSourceTriggersSeparately() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        Permanent tephraderm = harness.addToBattlefieldAndReturn(player2, new Tephraderm());
        harness.setHand(player1, List.of(new BandTogether()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castAndResolveInstant(player1, 0, List.of(tephraderm.getId(), bears.getId(), elves.getId()));

        assertThat(tephraderm.getMarkedDamage()).isEqualTo(3);
        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Llanowar Elves");
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }
}
