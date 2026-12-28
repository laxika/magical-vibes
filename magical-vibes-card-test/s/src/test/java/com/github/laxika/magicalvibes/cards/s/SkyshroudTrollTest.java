package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.m.MoggFanatic;
import com.github.laxika.magicalvibes.cards.r.RollingThunder;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SkyshroudTroll.class, MoggFanatic.class, RollingThunder.class})
class SkyshroudTrollTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving the activated ability grants a regeneration shield")
    void resolvingRegenGrantsShield() {
        addCreatureReady(player1, new SkyshroudTroll());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        Permanent troll = findPermanent(player1, "Skyshroud Troll");
        assertThat(gd.regenerationShieldCount(troll.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The regeneration ability can be activated while Skyshroud Troll is tapped")
    void canActivateWhileTapped() {
        Permanent troll = addCreatureReady(player1, new SkyshroudTroll());
        troll.tap();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(troll.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Regeneration shield saves Skyshroud Troll from lethal combat damage")
    void regenSavesFromLethalCombat() {
        Permanent perm = addCreatureReady(player1, new SkyshroudTroll());
        WaitingEffects.addRegenerationShields(gd, perm.getId(), 1);
        perm.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, 5, 5);
        attacker.setAttacking(true);
        blockAttackerAt(perm, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Skyshroud Troll");
        Permanent troll = findPermanent(player1, "Skyshroud Troll");
        assertThat(troll.isTapped()).isTrue();
        assertThat(troll.isBlocking()).isFalse();
        assertThat(troll.getMarkedDamage()).isZero();
        assertThat(gd.regenerationShieldCount(troll.getId())).isEqualTo(0);
    }

    @Test
    @DisplayName("Skyshroud Troll dies without a regeneration shield")
    void diesWithoutRegenShield() {
        Permanent perm = addCreatureReady(player1, new SkyshroudTroll());
        perm.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, 5, 5);
        attacker.setAttacking(true);
        blockAttackerAt(perm, 0);

        resolveCombat(player2);

        harness.assertNotOnBattlefield(player1, "Skyshroud Troll");
        harness.assertInGraveyard(player1, "Skyshroud Troll");
    }

    @Test
    @DisplayName("Regeneration can be activated in response to lethal spell damage")
    void regenerationInResponseToLethalSpellDamage() {
        Permanent troll = harness.addToBattlefieldAndReturn(player1, new SkyshroudTroll());
        harness.setHand(player1, List.of(new RollingThunder()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castSorceryForX(player1, 0, 3, Map.of(troll.getId(), 3));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(troll.getId())).isEqualTo(1);
        assertThat(troll.isTapped()).isFalse();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Skyshroud Troll");
        harness.assertNotInGraveyard(player1, "Skyshroud Troll");
        assertThat(gd.regenerationShieldCount(troll.getId())).isZero();
        assertThat(troll.getMarkedDamage()).isZero();
        assertThat(troll.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Repeated activations create separate shields without tapping the creature")
    void repeatedActivationsCreateSeparateShields() {
        Permanent troll = harness.addToBattlefieldAndReturn(player1, new SkyshroudTroll());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(troll.getId())).isEqualTo(2);
        assertThat(troll.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Regeneration requires both the generic and green mana cost")
    void regenerationRequiresFullManaCost() {
        Permanent troll = addCreatureReady(player1, new SkyshroudTroll());
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.regenerationShieldCount(troll.getId())).isZero();
    }

    private Permanent addCreatureReady(Player player, int power, int toughness) {
        MoggFanatic card = new MoggFanatic();
        card.setPower(power);
        card.setToughness(toughness);
        return addCreatureReady(player, card);
    }
}
