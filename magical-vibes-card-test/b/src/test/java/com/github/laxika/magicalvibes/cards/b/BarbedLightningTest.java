package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.d.DarksteelGargoyle;
import com.github.laxika.magicalvibes.cards.e.ElspethKnightErrant;
import com.github.laxika.magicalvibes.cards.f.FlaringPain;
import com.github.laxika.magicalvibes.cards.g.GideonBlackblade;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarbedLightning.class, DarksteelGargoyle.class, ElspethKnightErrant.class, FlaringPain.class,
        GideonBlackblade.class})
class BarbedLightningTest extends BaseCardTest {

    @Test
    @DisplayName("Creature mode deals 3 damage to target creature")
    void creatureModeDealsDamageToCreature() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new DarksteelGargoyle());
        cast(new int[]{0}, List.of(giant.getId()));

        assertThat(giant.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("Player mode deals 3 damage to target player")
    void playerModeDealsDamageToPlayer() {
        cast(new int[]{1}, List.of(player2.getId()));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @CardUsed(ElspethKnightErrant.class)
    @DisplayName("Player mode deals 3 damage to target planeswalker")
    void playerModeDealsDamageToPlaneswalker() {
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new ElspethKnightErrant());
        planeswalker.setCounterCount(CounterType.LOYALTY, 5);
        cast(new int[]{1}, List.of(planeswalker.getId()));

        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("Player mode can target the controller")
    void playerModeCanDamageController() {
        cast(new int[]{1}, List.of(player1.getId()));

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Entwine pays {2} and resolves both modes")
    void entwinedResolvesBothModes() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new DarksteelGargoyle());
        addMana(2);

        harness.setHand(player1, List.of(new BarbedLightning()));
        harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0, 1}, List.of(giant.getId(), player2.getId()));
        harness.passBothPriorities();

        assertThat(giant.getMarkedDamage()).isEqualTo(3);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Creature mode rejects a player target")
    void creatureModeRejectsPlayerTarget() {
        harness.setHand(player1, List.of(new BarbedLightning()));
        addMana(0);

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0}, List.of(player2.getId())))
                .hasMessageContaining("cannot target players");
    }

    @Test
    @DisplayName("Entwine is rejected without its additional mana")
    void entwineRequiresAdditionalMana() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new DarksteelGargoyle());
        harness.setHand(player1, List.of(new BarbedLightning()));
        addMana(0);

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0, 1}, List.of(giant.getId(), player2.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Player or planeswalker mode rejects a creature target")
    void playerModeRejectsCreatureTarget() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new DarksteelGargoyle());
        harness.setHand(player1, List.of(new BarbedLightning()));
        addMana(0);

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{1}, List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Entwined spell still damages the player when its creature target leaves")
    void entwinedResolvesWithOnlyPlayerTargetLegal() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new DarksteelGargoyle());
        harness.setHand(player1, List.of(new BarbedLightning()));
        addMana(2);
        harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0, 1}, List.of(creature.getId(), player2.getId()));

        gd.playerBattlefields.get(player2.getId()).remove(creature);
        gd.playerGraveyards.get(player2.getId()).add(creature.getCard());
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        assertThat(creature.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Entwined spell still damages the creature when its planeswalker target leaves")
    void entwinedResolvesWithOnlyCreatureTargetLegal() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new DarksteelGargoyle());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new ElspethKnightErrant());
        planeswalker.setCounterCount(CounterType.LOYALTY, 5);
        harness.setHand(player1, List.of(new BarbedLightning()));
        addMana(2);
        harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0, 1}, List.of(creature.getId(), planeswalker.getId()));

        gd.playerBattlefields.get(player2.getId()).remove(planeswalker);
        gd.playerGraveyards.get(player2.getId()).add(planeswalker.getCard());
        harness.passBothPriorities();

        assertThat(creature.getMarkedDamage()).isEqualTo(3);
        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Both modes can target the same planeswalker creature, which is dealt 3 damage twice")
    void entwinedModesCanShareAPlaneswalkerCreature() {
        Permanent gideon = harness.addToBattlefieldAndReturn(player1, new GideonBlackblade());
        gideon.setCounterCount(CounterType.LOYALTY, 10);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        // Gideon prevents damage dealt to him during his controller's turn.
        harness.castFromHand(player1, new FlaringPain(), "{1}{R}");
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new BarbedLightning()));
        addMana(2);

        harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0, 1}, List.of(gideon.getId(), gideon.getId()));
        harness.passBothPriorities();

        assertThat(gideon.getMarkedDamage()).isEqualTo(6);
        assertThat(gideon.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        harness.assertOnBattlefield(player1, "Gideon Blackblade");
    }

    private void cast(int[] modes, List<UUID> targets) {
        harness.setHand(player1, List.of(new BarbedLightning()));
        addMana(0);
        harness.castModalInstantWithModes(player1, 0, 1, 2, modes, targets);
        harness.passBothPriorities();
    }

    private void addMana(int additionalColorless) {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2 + additionalColorless);
    }
}
