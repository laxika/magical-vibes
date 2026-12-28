package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.s.StalkingTiger;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RestlessDead.class, StalkingTiger.class})
class RestlessDeadTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving the ability grants a regeneration shield")
    void resolvingAbilityGrantsShield() {
        addCreatureReady(player1, new RestlessDead());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.regenerationShieldCount(gd.playerBattlefields.get(player1.getId()).getFirst().getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot activate the ability without enough mana")
    void cannotActivateWithoutMana() {
        addCreatureReady(player1, new RestlessDead());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Regeneration shield saves Restless Dead from lethal combat damage")
    void regenerationSavesFromLethalCombatDamage() {
        Permanent dead = addCreatureReady(player1, new RestlessDead());
        WaitingEffects.addRegenerationShields(gd, dead.getId(), 1);

        addCreatureReady(player2, new StalkingTiger());
        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Restless Dead");
        Permanent survivor = findPermanent(player1, "Restless Dead");
        assertThat(survivor.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(survivor.getId())).isEqualTo(0);
        assertThat(survivor.isBlocking()).isFalse();
    }

    @Test
    @DisplayName("Without a regeneration shield Restless Dead dies in combat")
    void diesWithoutShield() {
        addCreatureReady(player1, new RestlessDead());

        addCreatureReady(player2, new StalkingTiger());
        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Restless Dead");
        harness.assertInGraveyard(player1, "Restless Dead");
    }

    @Test
    @DisplayName("Activated regeneration protects the creature from lethal combat damage")
    void activatedRegenerationProtectsFromCombatDamage() {
        Permanent dead = addCreatureReady(player1, new RestlessDead());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(dead.isTapped()).isFalse();
        addCreatureReady(player2, new StalkingTiger());
        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Restless Dead");
        harness.assertNotInGraveyard(player1, "Restless Dead");
        assertThat(dead.isTapped()).isTrue();
        assertThat(dead.isBlocking()).isFalse();
        assertThat(dead.getMarkedDamage()).isZero();
        assertThat(gd.regenerationShieldCount(dead.getId())).isZero();
    }

    @Test
    @DisplayName("A tapped summoning-sick creature can activate regeneration repeatedly")
    void tappedSummoningSickCreatureCanActivateRepeatedly() {
        Permanent dead = addCreatureReady(player1, new RestlessDead());
        dead.setSummoningSick(true);
        dead.tap();
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(dead.getId())).isEqualTo(2);
        assertThat(dead.isTapped()).isTrue();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }
}
