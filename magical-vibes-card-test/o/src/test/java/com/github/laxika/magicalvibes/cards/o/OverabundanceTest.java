package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.cards.a.AncientSpring;
import com.github.laxika.magicalvibes.cards.d.DarkwaterCatacombs;
import com.github.laxika.magicalvibes.cards.d.DimirAqueduct;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GaeasCradle;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.f.ForceSpike;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Overabundance.class, Forest.class, MindStone.class, AncientSpring.class, DarkwaterCatacombs.class,
        GaeasCradle.class, ForceSpike.class, LlanowarElves.class, DimirAqueduct.class})
class OverabundanceTest extends BaseCardTest {

    @Test
    @DisplayName("Controller tapping a land adds mana and takes 1 damage")
    void controllerTappingLandGetsExtraManaAndTakesDamage() {
        harness.addToBattlefield(player1, new Overabundance());
        harness.addToBattlefield(player1, new Forest());
        harness.setLife(player1, 20);

        harness.tapPermanent(player1, 1);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(2);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Opponent tapping a land adds mana and takes 1 damage")
    void opponentTappingLandGetsExtraManaAndTakesDamage() {
        harness.addToBattlefield(player1, new Overabundance());
        harness.addToBattlefield(player2, new Forest());
        harness.setLife(player2, 20);

        harness.tapPermanent(player2, 0);

        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isEqualTo(2);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Tapping a land for multiple mana types adds only one extra mana")
    void tappingLandForMultipleManaTypesAddsOnlyOneExtraMana() {
        harness.addToBattlefield(player1, new Overabundance());
        harness.addToBattlefield(player1, new DarkwaterCatacombs());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 1, null, null);

        harness.handleListChoice(player1, "BLUE");
        var manaPool = gd.playerManaPools.get(player1.getId());
        assertThat(manaPool.get(ManaColor.BLUE) + manaPool.get(ManaColor.BLACK)).isEqualTo(3);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("A land sacrificed for its mana still grants Overabundance's bonus mana")
    void landSacrificedForManaStillGetsBonusMana() {
        harness.addToBattlefield(player1, new Overabundance());
        harness.addToBattlefield(player1, new AncientSpring());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 1, 1, null, null);
        harness.handleListChoice(player1, "WHITE");

        var manaPool = gd.playerManaPools.get(player1.getId());
        assertThat(manaPool.get(ManaColor.WHITE) + manaPool.get(ManaColor.BLACK)).isEqualTo(3);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Tapping a land that produces no mana deals no damage (CR 106.12a)")
    void tappingLandForZeroManaDealsNoDamage() {
        harness.addToBattlefield(player1, new Overabundance());
        harness.addToBattlefield(player1, new GaeasCradle());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Tapping a nonland mana source does not trigger Overabundance")
    void tappingNonlandManaSourceDoesNotTrigger() {
        harness.addToBattlefield(player1, new Overabundance());
        harness.addToBattlefield(player1, new MindStone());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Overabundance itself deals the damage when an opponent taps a land")
    void enchantmentIsDamageSourceForOpponentLandTap() {
        var enchantment = harness.addToBattlefieldAndReturn(player1, new Overabundance());
        var land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setLife(player2, 20);

        harness.tapPermanent(player2, 0);

        harness.assertLife(player2, 19);
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.by(enchantment.getId()))).isEqualTo(1);
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.by(land.getId()))).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingManaAbilityTriggers).isEmpty();
    }

    @Test
    @DisplayName("Multiple Overabundances each add mana and deal damage immediately")
    void multipleCopiesEachAddManaAndDealDamage() {
        var first = harness.addToBattlefieldAndReturn(player1, new Overabundance());
        var second = harness.addToBattlefieldAndReturn(player2, new Overabundance());
        harness.addToBattlefield(player1, new Forest());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.tapPermanent(player1, 1);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(3);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.by(first.getId()))).isEqualTo(1);
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.by(second.getId()))).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingManaAbilityTriggers).isEmpty();
    }

    @Test
    @DisplayName("Its damage while paying for a resolving spell's cost lets that spell finish resolving")
    void damageWhilePayingLetsResolvingSpellFinish() {
        harness.addToBattlefield(player1, new Overabundance());
        harness.addToBattlefield(player1, new DarkwaterCatacombs());
        LlanowarElves elves = new LlanowarElves();
        harness.castFromHand(player1, elves, "{G}");
        harness.setHand(player2, List.of(new ForceSpike()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, elves.getId());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        gs.activateAbility(gd, player1, 1, null, 0, null, null, null, null, null, null);
        harness.handleListChoice(player1, "BLUE");
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).extracting(entry -> entry.getCard().getName()).containsExactly("Llanowar Elves");
        harness.assertInGraveyard(player2, "Force Spike");
    }

    @Test
    @DisplayName("Every Overabundance's mana choice is asked before the payment it was tapped for goes on")
    void everyBonusManaChoiceIsAskedBeforeThePaymentGoesOn() {
        harness.addToBattlefield(player1, new Overabundance());
        harness.addToBattlefield(player2, new Overabundance());
        harness.addToBattlefield(player1, new DimirAqueduct());
        LlanowarElves elves = new LlanowarElves();
        harness.castFromHand(player1, elves, "{G}");
        harness.setHand(player2, List.of(new ForceSpike()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, elves.getId());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        gs.activateAbility(gd, player1, 1, null, 0, null, null, null, null, null, null);
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "BLACK");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.pendingInteractions).isEmpty();
        var manaPool = gd.playerManaPools.get(player1.getId());
        assertThat(manaPool.get(ManaColor.BLUE)).isEqualTo(2);
        assertThat(manaPool.get(ManaColor.BLACK)).isEqualTo(2);
        harness.assertLife(player1, 18);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).extracting(entry -> entry.getCard().getName()).containsExactly("Llanowar Elves");
        harness.assertInGraveyard(player2, "Force Spike");
    }

    @Test
    @DisplayName("A land tap that dealt damage stays in place when mana abilities are reversed, with its damage and mana")
    void reversingLeavesATapThatDealtDamage() {
        harness.addToBattlefield(player1, new Overabundance());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setLife(player1, 20);
        harness.tapPermanent(player1, 1);

        gs.revertManaActivations(gd, player1);

        assertThat(forest.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(2);
        harness.assertLife(player1, 19);
    }
}
