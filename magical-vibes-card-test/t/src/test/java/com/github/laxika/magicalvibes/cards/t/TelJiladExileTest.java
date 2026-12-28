package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.c.Cathodion;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TelJiladExile.class, Cathodion.class})
class TelJiladExileTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving the regeneration ability grants a regeneration shield")
    void resolvingAbilityGrantsRegenerationShield() {
        Permanent exile = addTelJiladExileReady(player1);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(exile.getId())).isEqualTo(1);
        assertThat(exile.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The regeneration ability requires its generic mana component")
    void regenerationAbilityRequiresGenericMana() {
        addTelJiladExileReady(player1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("The regeneration ability requires green mana")
    void regenerationAbilityRequiresGreenMana() {
        addTelJiladExileReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("A regeneration shield saves Tel-Jilad Exile from lethal combat damage")
    void regenerationSavesFromLethalCombatDamage() {
        Permanent exile = addTelJiladExileReady(player1);
        WaitingEffects.addRegenerationShields(gd, exile.getId(), 1);
        exile.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new Cathodion());
        attacker.setAttacking(true);
        blockAttackerAt(exile, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Tel-Jilad Exile");
        Permanent survivingExile = findPermanent(player1, "Tel-Jilad Exile");
        assertThat(survivingExile.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(survivingExile.getId())).isZero();
    }

    @Test
    @DisplayName("Regeneration can be activated while tapped and summoning sick")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent exile = addTelJiladExileReady(player1);
        exile.setSummoningSick(true);
        exile.tap();
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(exile.getId())).isEqualTo(1);
        assertThat(exile.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Repeated activations create independent regeneration shields")
    void repeatedActivationsCreateMultipleShields() {
        Permanent exile = addTelJiladExileReady(player1);
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(gd.regenerationShieldCount(exile.getId())).isEqualTo(2);
        assertThat(exile.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An activated shield removes lethal damage and removes the creature from combat")
    void activatedShieldSavesCreatureInCombat() {
        Permanent exile = addTelJiladExileReady(player1);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        exile.setBlocking(true);
        Permanent attacker = addCreatureReady(player2, new Cathodion());
        attacker.setAttacking(true);
        blockAttackerAt(exile, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Tel-Jilad Exile");
        harness.assertNotInGraveyard(player1, "Tel-Jilad Exile");
        assertThat(gd.regenerationShieldCount(exile.getId())).isZero();
        assertThat(exile.getMarkedDamage()).isZero();
        assertThat(exile.isTapped()).isTrue();
        assertThat(exile.isBlocking()).isFalse();
        harness.assertLife(player1, 20);
    }

    private Permanent addTelJiladExileReady(Player player) {
        return addCreatureReady(player, new TelJiladExile());
    }
}
