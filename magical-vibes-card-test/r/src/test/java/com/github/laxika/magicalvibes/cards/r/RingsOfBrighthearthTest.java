package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.a.ArmoredArmadillo;
import com.github.laxika.magicalvibes.cards.c.Cinderbones;
import com.github.laxika.magicalvibes.cards.f.FaerieMacabre;
import com.github.laxika.magicalvibes.cards.l.LightningStorm;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredForest;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.HordeOfNotions;
import com.github.laxika.magicalvibes.cards.i.ImpelledGiant;
import com.github.laxika.magicalvibes.cards.m.MoongloveExtract;
import com.github.laxika.magicalvibes.cards.s.Smokebraider;
import com.github.laxika.magicalvibes.cards.s.StreetWraith;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RingsOfBrighthearth.class, ProdigalPyromancer.class, LlanowarElves.class, ArmoredArmadillo.class,
        MoongloveExtract.class, HordeOfNotions.class, ImpelledGiant.class, HillGiant.class, Smokebraider.class, StreetWraith.class,
        LightningStorm.class, SnowCoveredForest.class, FaerieMacabre.class, Cinderbones.class})
class RingsOfBrighthearthTest extends BaseCardTest {

    @Test
    @DisplayName("Paying {2} copies the activated ability — target takes damage twice")
    void payingCopiesAbility() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        addCreatureReady(player1, new ProdigalPyromancer());
        harness.addMana(player1, ManaColor.RED, 2);

        int pyroIndex = harness.getGameData().playerBattlefields.get(player1.getId()).size() - 1;
        harness.activateAbility(player1, pyroIndex, null, player2.getId());

        // Rings' trigger resolves first, offering "pay {2} to copy".
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);   // pay {2}, copy created
        harness.handleMayAbilityChosen(player1, false);  // keep the copy's original target

        // Resolve the copy, then the original ability.
        harness.passBothPriorities();
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Declining to pay leaves the ability uncopied — target takes damage once")
    void decliningDoesNotCopy() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        addCreatureReady(player1, new ProdigalPyromancer());
        harness.addMana(player1, ManaColor.RED, 2);

        int pyroIndex = harness.getGameData().playerBattlefields.get(player1.getId()).size() - 1;
        harness.activateAbility(player1, pyroIndex, null, player2.getId());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);  // decline to pay

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("The copy may be given a new target")
    void copyMayChooseNewTarget() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        addCreatureReady(player1, new ProdigalPyromancer());
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addToBattlefield(player2, new LlanowarElves());

        int pyroIndex = harness.getGameData().playerBattlefields.get(player1.getId()).size() - 1;
        UUID elvesId = harness.getPermanentId(player2, "Llanowar Elves");

        harness.activateAbility(player1, pyroIndex, null, player2.getId());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);   // pay {2}
        harness.handleMayAbilityChosen(player1, true);   // choose new targets for the copy
        harness.handlePermanentChosen(player1, elvesId); // copy now hits the Elves

        harness.passBothPriorities();
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        // Copy killed the 1/1; the original ability still hit player2 for 1.
        harness.assertInGraveyard(player2, "Llanowar Elves");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("The copy goes onto the stack only once its controller has decided its target")
    void copyEntersTheStackOnlyOnceItsTargetIsDecided() {
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        addCreatureReady(player1, new ProdigalPyromancer());
        harness.addMana(player1, ManaColor.RED, 2);

        int pyroIndex = gd.playerBattlefields.get(player1.getId()).size() - 1;
        harness.activateAbility(player1, pyroIndex, null, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        // CR 707.10c: the copy is put onto the stack once its targets are decided.
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.stack).noneMatch(StackEntry::isCopy);
        assertThat(gd.stagedCopies).hasSize(1);

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.stagedCopies).isEmpty();
        StackEntry copy = gd.stack.getLast();
        assertThat(copy.isCopy()).isTrue();
        assertThat(copy.getTargetId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Ward of a creature the copy is retargeted onto triggers once the copy is on the stack")
    void wardTriggersForTheCopysNewTarget() {
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        addCreatureReady(player1, new ProdigalPyromancer());
        harness.addMana(player1, ManaColor.RED, 2);
        Permanent armadillo = harness.addToBattlefieldAndReturn(player2, new ArmoredArmadillo());

        int pyroIndex = gd.playerBattlefields.get(player1.getId()).size() - 1;
        harness.activateAbility(player1, pyroIndex, null, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, armadillo.getId());

        // The ward trigger (CR 702.21a) is put onto the stack above the copy that now targets the creature.
        assertThat(wardTriggersOf(armadillo)).isEqualTo(1);
        assertThat(gd.stack.get(gd.stack.size() - 2).isCopy()).isTrue();
        assertThat(gd.stack.get(gd.stack.size() - 2).getTargetId()).isEqualTo(armadillo.getId());
    }

    private long wardTriggersOf(Permanent permanent) {
        return gd.stack.stream()
                .filter(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY)
                .filter(entry -> entry.getCard().getId().equals(permanent.getCard().getId()))
                .count();
    }

    @Test
    @DisplayName("Mana abilities do not trigger Rings of Brighthearth")
    void manaAbilityDoesNotTrigger() {
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        Permanent elves = addCreatureReady(player1, new LlanowarElves());

        int elvesIndex = harness.getGameData().playerBattlefields.get(player1.getId()).indexOf(elves);
        harness.tapPermanent(player1, elvesIndex);

        GameData gd = harness.getGameData();
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's activated ability does not trigger Rings")
    void opponentActivationDoesNotTrigger() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        harness.addToBattlefield(player2, new MoongloveExtract());

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("A sacrificed source's ability can be copied without paying its costs again")
    void copiesAbilityOfSacrificedSource() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        harness.addToBattlefield(player1, new MoongloveExtract());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, player2.getId());
        harness.assertInGraveyard(player1, "Moonglove Extract");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Each Rings permits one separately paid copy of the same activation")
    void multipleRingsCopyIndependently() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        harness.addToBattlefield(player1, new MoongloveExtract());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 2, null, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Cycling triggers Rings and its copy draws without paying life or discarding again")
    void copiesCyclingAbility() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        harness.setHand(player1, List.of(new StreetWraith()));
        harness.setLibrary(player1, List.of(new MoongloveExtract(), new MoongloveExtract()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        harness.assertInGraveyard(player1, "Street Wraith");
        harness.assertLife(player1, 18);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The copied ability may target a different card in the graveyard")
    void copyMayChooseNewGraveyardTarget() {
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        harness.addToBattlefield(player1, new HordeOfNotions());
        Smokebraider originalTarget = new Smokebraider();
        Smokebraider copyTarget = new Smokebraider();
        harness.setGraveyard(player1, List.of(originalTarget, copyTarget));
        for (ManaColor color : List.of(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK,
                ManaColor.RED, ManaColor.GREEN)) {
            harness.addMana(player1, color, 1);
        }
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, 0, null, originalTarget.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, copyTarget.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard() == originalTarget)
                .anyMatch(p -> p.getCard() == copyTarget);
    }

    @Test
    @DisplayName("The copy uses the creature tapped to pay the original ability's cost")
    void copyUsesTheOriginalsCostPermanent() {
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        Permanent impelled = addCreatureReady(player1, new ImpelledGiant());
        addCreatureReady(player1, new HillGiant());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(impelled), null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        // 3 base, +3 from the original and +3 from the copy: the Hill Giant tapped for the original (CR 707.10).
        assertThat(gqs.getEffectivePower(gd, impelled)).isEqualTo(9);
    }

    @Test
    @DisplayName("Activating Lightning Storm's ability on the stack triggers Rings")
    void stackAbilityActivationTriggers() {
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        LightningStorm storm = new LightningStorm();
        harness.setHand(player1, List.of(storm, new SnowCoveredForest()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castInstant(player1, 0, player2.getId());

        harness.activateStackAbility(player1, storm.getId(), 0, 0);

        assertThat(gd.stack).hasSize(3);
        assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Rings of Brighthearth");
    }

    @Test
    @DisplayName("Activating Faerie Macabre triggers Rings")
    void handAbilityWithGraveyardTargetsTriggers() {
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        harness.setHand(player1, List.of(new FaerieMacabre()));
        Card target = new Cinderbones();
        harness.setGraveyard(player2, List.of(target));

        harness.activateHandAbilityWithGraveyardTargets(player1, 0, List.of(target.getId()));

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Rings of Brighthearth");
    }
}
