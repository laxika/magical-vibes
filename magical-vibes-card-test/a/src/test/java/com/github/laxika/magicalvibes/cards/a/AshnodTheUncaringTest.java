package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.ExiledCards;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;
import com.github.laxika.magicalvibes.cards.g.GreaterGargadon;
import com.github.laxika.magicalvibes.cards.f.Forest;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.b.BloodthroneVampire;
import com.github.laxika.magicalvibes.cards.b.BlazingTorch;
import com.github.laxika.magicalvibes.cards.i.IcyManipulator;
import com.github.laxika.magicalvibes.cards.l.LiquimetalCoating;
import com.github.laxika.magicalvibes.cards.s.SealOfFire;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AshnodTheUncaring.class, AetherSpellbomb.class, GrizzlyBears.class, ProdigalPyromancer.class,
        GreaterGargadon.class, Forest.class, BloodthroneVampire.class, BlazingTorch.class,
        AshnodsAltar.class, IcyManipulator.class, LiquimetalCoating.class, SealOfFire.class})
class AshnodTheUncaringTest extends BaseCardTest {

    @Test
    @DisplayName("May copy an artifact's ability activated by sacrificing that artifact")
    void mayCopyAbilityAfterSourceArtifactIsSacrificed() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addToBattlefield(player1, new AshnodTheUncaring());
        harness.addToBattlefield(player1, new AetherSpellbomb());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, 1, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Declining to copy leaves only the original ability")
    void decliningCopyLeavesAbilityUncopied() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addToBattlefield(player1, new AshnodTheUncaring());
        harness.addToBattlefield(player1, new AetherSpellbomb());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, 1, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("An ability activated without sacrificing a permanent does not trigger Ashnod")
    void doesNotTriggerForAnAbilityThatDidNotSacrificeAPermanent() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new AshnodTheUncaring());
        Permanent pyromancer = harness.addToBattlefieldAndReturn(player1, new ProdigalPyromancer());
        pyromancer.setSummoningSick(false);

        int pyromancerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(pyromancer);
        harness.activateAbility(player1, pyromancerIndex, null, player2.getId());

        assertThat(gd.pendingMayAbilities).isEmpty();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("An ability of a suspended creature card does not trigger Ashnod")
    void suspendedCreatureCardAbilityDoesNotTrigger() {
        harness.addToBattlefield(player1, new AshnodTheUncaring());
        GreaterGargadon gargadon = new GreaterGargadon();
        harness.setHand(player1, List.of(gargadon));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.activateHandAbility(player1, 0, null);
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

        harness.activateExiledAbility(player1, gargadon.getId());
        harness.handlePermanentChosen(player1, forest.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(forest);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(GreaterGargadon.class);
        harness.passBothPriorities();
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(gargadon.getId(), 9);
    }

    @Test
    @DisplayName("Sacrificing another creature to Bloodthrone Vampire triggers Ashnod, and the copy resolves")
    void chosenSacrificeTriggersAndCopyResolves() {
        harness.addToBattlefield(player1, new AshnodTheUncaring());
        Permanent vampire = harness.addToBattlefieldAndReturn(player1, new BloodthroneVampire());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(vampire), null, null);
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, vampire)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, vampire)).isEqualTo(4);
    }

    @Test
    @DisplayName("Sacrificing Blazing Torch for its equipped creature's ability triggers Ashnod")
    void equipmentSacrificeTriggers() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new AshnodTheUncaring());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent torch = harness.addToBattlefieldAndReturn(player1, new BlazingTorch());
        torch.setAttachedTo(bears.getId());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bears), null,
                player2.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(torch);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("The copy may be given a new target while the original keeps its own")
    void copyMayChooseNewTarget() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new AshnodTheUncaring());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent torch = harness.addToBattlefieldAndReturn(player1, new BlazingTorch());
        torch.setAttachedTo(bears.getId());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bears), null,
                player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, opposingBears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opposingBears);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("An opponent sacrificing a permanent to activate an ability does not trigger Ashnod")
    void opponentActivationDoesNotTrigger() {
        harness.addToBattlefield(player1, new AshnodTheUncaring());
        Permanent vampire = harness.addToBattlefieldAndReturn(player2, new BloodthroneVampire());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.activateAbility(player2, gd.playerBattlefields.get(player2.getId()).indexOf(vampire), null, null);
        harness.handlePermanentChosen(player2, bears.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(BloodthroneVampire.class);
    }

    @Test
    @DisplayName("Sacrificing Ashnod itself to activate an ability does not trigger it")
    void sacrificingAshnodDoesNotTrigger() {
        Permanent ashnod = harness.addToBattlefieldAndReturn(player1, new AshnodTheUncaring());
        Permanent vampire = harness.addToBattlefieldAndReturn(player1, new BloodthroneVampire());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(vampire), null, null);
        harness.handlePermanentChosen(player1, ashnod.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ashnod);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(BloodthroneVampire.class);
    }

    @Test
    @DisplayName("Neither a sacrifice for mana nor the ability paid for with that mana triggers Ashnod")
    void sacrificeForManaDoesNotTrigger() {
        harness.addToBattlefield(player1, new AshnodTheUncaring());
        Permanent altar = harness.addToBattlefieldAndReturn(player1, new AshnodsAltar());
        Permanent icy = harness.addToBattlefieldAndReturn(player1, new IcyManipulator());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(altar), null, null);
        harness.handlePermanentChosen(player1, bears.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.stack).isEmpty();

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(icy), null,
                opposingBears.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(IcyManipulator.class);
    }

    @Test
    @DisplayName("An enchantment that is neither an artifact nor a creature does not trigger Ashnod")
    void enchantmentAbilityDoesNotTrigger() {
        harness.addToBattlefield(player1, new AshnodTheUncaring());
        Permanent seal = harness.addToBattlefieldAndReturn(player1, new SealOfFire());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(seal), null,
                player2.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(seal);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(SealOfFire.class);
    }

    @Test
    @DisplayName("Sacrificing an enchantment that an effect made an artifact for its own ability triggers Ashnod")
    void sacrificedSourceMadeAnArtifactTriggers() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new AshnodTheUncaring());
        Permanent coating = harness.addToBattlefieldAndReturn(player1, new LiquimetalCoating());
        Permanent seal = harness.addToBattlefieldAndReturn(player1, new SealOfFire());
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(coating), null,
                seal.getId());
        harness.passBothPriorities();
        assertThat(gqs.isArtifact(gd, seal)).isTrue();

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(seal), null,
                player2.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(seal);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }
}
