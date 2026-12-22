package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BonfireOfTheDamned;
import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.FanningTheFlames;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MassAppeal;
import com.github.laxika.magicalvibes.cards.n.NaturalEnd;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcaneMelee.class, Divination.class, AngelsMercy.class, GrizzlyBears.class,
        ArmyOfTheDamned.class, MassAppeal.class, BonfireOfTheDamned.class, NaturalEnd.class,
        ThaliaGuardianOfThraben.class, BurstLightning.class, ThinkTwice.class, FanningTheFlames.class})
class ArcaneMeleeTest extends BaseCardTest {

    @Test
    @DisplayName("Sorcery spells cost {2} less for the controller")
    void sorceryCostsTwoLessForController() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        // Divination {2}{U} reduced to {U}
        harness.setHand(player1, List.of(new Divination()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castSorcery(player1, 0, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Divination");
    }

    @Test
    @DisplayName("Instant spells cost {2} less for the controller")
    void instantCostsTwoLessForController() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        // Angel's Mercy {2}{W}{W} reduced to {W}{W}
        harness.setHand(player1, List.of(new AngelsMercy()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castInstant(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Angel's Mercy");
    }

    @Test
    @DisplayName("Reduction is symmetric — opponents' instants and sorceries are cheaper too")
    void opponentSpellsAreAlsoReduced() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        harness.setHand(player2, List.of(new AngelsMercy()));
        harness.addMana(player2, ManaColor.WHITE, 2);

        harness.castInstant(player2, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Angel's Mercy");
    }

    @Test
    @DisplayName("Creature spells are not reduced")
    void creatureSpellsNotReduced() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        // Grizzly Bears {1}{G} is unaffected; one green is not enough
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Two Arcane Melees reduce a sorcery's cost by {4}")
    void reductionsStack() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        harness.addToBattlefield(player1, new ArcaneMelee());
        // Army of the Damned {5}{B}{B}{B} reduced to {1}{B}{B}{B}
        harness.setHand(player1, List.of(new ArmyOfTheDamned()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Army of the Damned");
    }

    @Test
    @DisplayName("A single Arcane Melee is not enough for a {5}{B}{B}{B} sorcery on four mana")
    void singleMeleeDoesNotStack() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        // Army of the Damned reduced only to {3}{B}{B}{B}
        harness.setHand(player1, List.of(new ArmyOfTheDamned()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Instant is not castable when mana falls short of the reduced cost")
    void notCastableBelowReducedCost() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        // Reduced to {W}{W}; one white is still not enough
        harness.setHand(player1, List.of(new AngelsMercy()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Excess generic reduction leaves the full colored requirement payable")
    void excessReductionDoesNotReduceColoredCost() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        harness.addToBattlefield(player2, new ArcaneMelee());
        harness.setHand(player1, List.of(new AngelsMercy()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0);

        harness.assertLife(player1, 27);
        harness.assertInGraveyard(player1, "Angel's Mercy");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Excess reduction does not create mana when a sorcery is cast")
    void excessReductionDoesNotCreateMana() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        harness.addToBattlefield(player2, new ArcaneMelee());
        harness.setHand(player1, List.of(new MassAppeal()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.assertInGraveyard(player1, "Mass Appeal");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Generic reduction applies after choosing X without reducing the effect's X")
    void reductionAppliesToTotalXCost() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        harness.setHand(player1, List.of(new BonfireOfTheDamned()));
        // X = 3 gives {6}{R}, reduced to {4}{R}.
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveSorcery(player1, 0, 3, player2.getId());

        harness.assertLife(player2, 17);
        harness.assertInGraveyard(player1, "Bonfire of the Damned");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The reduction ends when Arcane Melee leaves the battlefield")
    void reductionEndsWhenSourceIsDestroyed() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        harness.setHand(player1, List.of(new NaturalEnd(), new MassAppeal()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0,
                harness.getPermanentId(player1, "Arcane Melee"));

        harness.assertInGraveyard(player1, "Arcane Melee");
        harness.assertNotOnBattlefield(player1, "Arcane Melee");
        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Arcane Melee in hand does not reduce spell costs")
    void sourceInHandDoesNotReduceCosts() {
        harness.setHand(player1, List.of(new MassAppeal(), new ArcaneMelee()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The reduction applies to a miracle cost without reducing the chosen X")
    void reducesMiracleCost() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        harness.setLibrary(player1, List.of(new BonfireOfTheDamned()));
        // Miracle {X}{R} with X = 3 gives {3}{R}, reduced to {1}{R}.
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.inMutationScope(() -> harness.getPlayerInputService().processNextMayAbility(gd));
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleXValueChosen(player1, 3);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class})
    @DisplayName("Cost increases are added before the reductions are taken off")
    void costIncreasesApplyBeforeReductions() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        harness.addToBattlefield(player1, new ArcaneMelee());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        // Mass Appeal {2}{U} is taxed to {3}{U}, then reduced by {4} to {U}.
        harness.setHand(player1, List.of(new MassAppeal()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.assertInGraveyard(player1, "Mass Appeal");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({BurstLightning.class})
    @DisplayName("The reduction applies to the generic mana of a kicker cost")
    void reducesKickerCost() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        // Burst Lightning {R} with kicker {4} costs {4}{R}, reduced to {2}{R}.
        harness.setHand(player1, List.of(new BurstLightning()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castKickedInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThinkTwice.class})
    @DisplayName("The reduction applies to a flashback cost")
    void reducesFlashbackCost() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        harness.setGraveyard(player1, List.of(new ThinkTwice()));
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        // Flashback {2}{U} is reduced to {U}.
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castFlashback(player1, 0);
        harness.passBothPriorities();

        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({FanningTheFlames.class})
    @DisplayName("The reduction is taken only once from an X spell cast with buyback")
    void reducesXSpellWithBuybackOnlyOnce() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        harness.setHand(player1, List.of(new FanningTheFlames()));
        // {X}{R}{R} with X = 3 and buyback {3} costs {6}{R}{R}, reduced to {4}{R}{R}.
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(3).targetId(player2.getId()).buyback(true).build());
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        harness.assertInHand(player1, "Fanning the Flames");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Arcane Melee does not reduce enchantment spells")
    void enchantmentSpellsAreNotReduced() {
        harness.addToBattlefield(player1, new ArcaneMelee());
        harness.setHand(player1, List.of(new ArcaneMelee()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }
}
