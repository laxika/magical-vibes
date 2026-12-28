package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.t.Twiddle;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FertileGround.class, Forest.class, GrizzlyBears.class, Island.class, Twiddle.class, ForceSpike.class})
class FertileGroundTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Fertile Ground targets and puts it on the stack")
    void castingPutsOnStack() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new FertileGround()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castEnchantment(player1, 0, forest.getId());

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ENCHANTMENT_SPELL);
        assertThat(entry.getTargetId()).isEqualTo(forest.getId());
    }

    @Test
    @DisplayName("Resolving Fertile Ground attaches it to target land")
    void resolvingAttachesToTargetLand() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new FertileGround()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castEnchantment(player1, 0, forest.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> forest.getId().equals(p.getAttachedTo()));
    }

    @Test
    @DisplayName("Tapping enchanted Forest adds one extra mana of the chosen color")
    void enchantedLandAddsExtraManaOfChosenColor() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new FertileGround());
        aura.setAttachedTo(forest.getId());

        harness.tapPermanent(player1, 0);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Each Fertile Ground's color is chosen before the payment the land was tapped for goes on")
    void eachAuraColorIsChosenBeforeThePaymentGoesOn() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefieldAndReturn(player1, new FertileGround()).setAttachedTo(forest.getId());
        harness.addToBattlefieldAndReturn(player1, new FertileGround()).setAttachedTo(forest.getId());
        GrizzlyBears bears = new GrizzlyBears();
        harness.castFromHand(player1, bears, "{1}{G}");
        harness.setHand(player2, List.of(new ForceSpike()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, bears.getId());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        gs.tapPermanent(gd, player1, 0, null);
        harness.handleListChoice(player1, "RED");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "WHITE");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.pendingInteractions).isEmpty();
        var manaPool = gd.playerManaPools.get(player1.getId());
        assertThat(manaPool.get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(manaPool.get(ManaColor.RED)).isEqualTo(1);
        assertThat(manaPool.get(ManaColor.WHITE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Fertile Ground adds the chosen mana alongside the enchanted land's own mana")
    void addsChosenManaToNonGreenLand() {
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new FertileGround());
        aura.setAttachedTo(island.getId());

        harness.tapPermanent(player1, 0);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

        harness.handleListChoice(player1, ManaColor.RED.name());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("Only enchanted land gets the Fertile Ground bonus")
    void onlyEnchantedLandGetsBonus() {
        Permanent firstForest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new FertileGround());
        aura.setAttachedTo(firstForest.getId());

        // Tap second (non-enchanted) Forest at index 1.
        harness.tapPermanent(player1, 1);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Controller of enchanted land gets bonus mana even if aura is controlled by opponent")
    void enchantedLandControllerGetsBonus() {
        Permanent opponentsForest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new FertileGround());
        aura.setAttachedTo(opponentsForest.getId());

        harness.tapPermanent(player2, 0);
        harness.handleListChoice(player2, "RED");

        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(0);
    }

    @Test
    @DisplayName("Fertile Ground bonus stops when aura leaves battlefield")
    void bonusStopsWhenAuraLeavesBattlefield() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new FertileGround());
        aura.setAttachedTo(forest.getId());

        gd.playerBattlefields.get(player1.getId()).remove(aura);
        harness.tapPermanent(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Each Fertile Ground adds one mana when attached to the same land")
    void multipleAurasEachAddMana() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent firstAura = harness.addToBattlefieldAndReturn(player1, new FertileGround());
        Permanent secondAura = harness.addToBattlefieldAndReturn(player1, new FertileGround());
        firstAura.setAttachedTo(forest.getId());
        secondAura.setAttachedTo(forest.getId());

        harness.tapPermanent(player1, 0);
        harness.handleListChoice(player1, "BLUE");
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.ColorChoice) {
            harness.handleListChoice(player1, "RED");
        }

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(3);
    }

    @Test
    @DisplayName("Fertile Ground does not trigger when the enchanted land is tapped without producing mana")
    void doesNotTriggerOnNonManaTap() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new FertileGround());
        aura.setAttachedTo(forest.getId());
        harness.setHand(player1, List.of(new Twiddle()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, forest.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(forest.isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Cannot cast Fertile Ground targeting a non-land permanent")
    void cannotTargetNonLand() {
        harness.addToBattlefield(player1, new Forest()); // valid target so spell is playable
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new FertileGround()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a land");
    }

    @ParameterizedTest
    @ValueSource(strings = {"WHITE", "BLUE", "BLACK", "RED", "GREEN"})
    @DisplayName("The bonus can be any color and resolves without using the stack")
    void bonusManaCanBeAnyColor(String colorName) {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new FertileGround());
        aura.setAttachedTo(forest.getId());

        harness.tapPermanent(player1, 0);
        assertThat(gd.stack).isEmpty();
        harness.handleListChoice(player1, colorName);

        ManaColor chosenColor = ManaColor.valueOf(colorName);
        assertThat(gd.playerManaPools.get(player1.getId()).get(chosenColor))
                .isEqualTo(chosenColor == ManaColor.GREEN ? 2 : 1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Fertile Ground can resolve attached to an opponent's land")
    void canEnchantOpponentsLand() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new FertileGround()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castEnchantment(player1, 0, forest.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard() instanceof FertileGround
                        && forest.getId().equals(p.getAttachedTo()));
        harness.tapPermanent(player2, 0);
        harness.handleListChoice(player2, "BLACK");

        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @DisplayName("Reversing mana abilities doesn't untap the land and leave the additional mana of the chosen color")
    void reversingDoesNotLeaveTheChosenMana() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent ground = harness.addToBattlefieldAndReturn(player1, new FertileGround());
        ground.setAttachedTo(forest.getId());
        harness.tapPermanent(player1, 0);
        harness.handleListChoice(player1, "RED");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);

        gs.revertManaActivations(gd, player1);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(forest.isTapped() ? 2 : 0);
    }
}
