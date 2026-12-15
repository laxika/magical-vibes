package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CursedLand.class, Forest.class, GrizzlyBears.class, Disenchant.class})
class CursedLandTest extends BaseCardTest {

    // ===== Targeting =====

    @Test
    @DisplayName("Can enchant a land with Cursed Land")
    void canEnchantLand() {
        Permanent land = addLand(player2);

        harness.setHand(player1, List.of(new CursedLand()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castEnchantment(player1, 0, land.getId());

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Cannot enchant a non-land creature")
    void cannotEnchantCreature() {
        addLand(player2); // a legal target exists so the Aura is playable
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new CursedLand()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a land");
    }

    @Test
    @DisplayName("Resolving Cursed Land attaches it to the target land")
    void resolvingAttachesToLand() {
        Permanent land = addLand(player2);

        harness.setHand(player1, List.of(new CursedLand()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castEnchantment(player1, 0, land.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.isAttached()
                        && p.getAttachedTo().equals(land.getId()));
    }

    // ===== Upkeep damage =====

    @Test
    @DisplayName("Enchanted land's controller takes 1 damage at their upkeep")
    void enchantedControllerTakesDamageAtUpkeep() {
        Permanent land = addLand(player2);
        attachCursedLand(land);

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        harness.passBothPriorities(); // resolve trigger

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 1);
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.noncombat().and(DamageHistory.toPlayer(player2.getId())))).isEqualTo(1);
    }

    @Test
    @DisplayName("Cursed Land does NOT damage the aura controller during their own upkeep")
    void doesNotFireDuringAuraControllerUpkeep() {
        Permanent land = addLand(player2);
        attachCursedLand(land);

        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Damage accumulates over multiple upkeeps")
    void damageAccumulatesOverUpkeeps() {
        Permanent land = addLand(player2);
        attachCursedLand(land);

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    void usesControllerAtTriggerTime() {
        Permanent land = addLand(player2);
        attachCursedLand(land);
        int player1LifeBefore = gd.playerLifeTotals.get(player1.getId());
        int player2LifeBefore = gd.playerLifeTotals.get(player2.getId());
        advanceToUpkeep(player2);
        gd.playerBattlefields.get(player2.getId()).remove(land);
        gd.playerBattlefields.get(player1.getId()).add(land);
        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(player1LifeBefore);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(player2LifeBefore - 1);
    }

    @Test
    void canEnchantOwnLandAndDamageItsController() {
        Permanent land = addLand(player1);
        harness.setHand(player1, List.of(new CursedLand()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castEnchantment(player1, 0, land.getId());
        harness.passBothPriorities();

        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        int opponentLifeBefore = gd.playerLifeTotals.get(player2.getId());
        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 1);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLifeBefore);
    }

    @Test
    void damageTriggerResolvesAfterAuraIsDestroyed() {
        Permanent land = addLand(player2);
        attachCursedLand(land);
        Permanent aura = findPermanent(player1, "Cursed Land");
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());
        harness.setHand(player2, List.of(new Disenchant()));
        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player2, 0, aura.getId());
        harness.assertInGraveyard(player1, "Cursed Land");
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 1);
    }

    // ===== Helpers =====

    private void attachCursedLand(Permanent land) {
        Permanent cursedLand = harness.addToBattlefieldAndReturn(player1, new CursedLand());
        cursedLand.setAttachedTo(land.getId());
    }

    private Permanent addLand(Player player) {
        return harness.addToBattlefieldAndReturn(player, new Forest());
    }
}
