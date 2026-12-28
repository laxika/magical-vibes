package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.d.DarkBanishing;
import com.github.laxika.magicalvibes.cards.h.HeartwoodTreefolk;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RangerEnVec.class, HeartwoodTreefolk.class, DarkBanishing.class})
class RangerEnVecTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving the {G} ability grants a regeneration shield")
    void resolvingRegenGrantsShield() {
        Permanent ranger = addCreatureReady(player1, new RangerEnVec());
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(ranger.getId())).isEqualTo(1);
        assertThat(ranger.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Cannot activate the regeneration ability without green mana")
    void cannotActivateWithoutGreenMana() {
        addCreatureReady(player1, new RangerEnVec());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Regeneration shield saves Ranger en-Vec from lethal combat damage")
    void regenSavesFromLethalCombat() {
        Permanent perm = addCreatureReady(player1, new RangerEnVec());
        WaitingEffects.addRegenerationShields(gd, perm.getId(), 1);
        perm.setBlocking(true);

        Permanent attacker = addHeartwoodTreefolkReady(player2, 5, 5);
        attacker.setAttacking(true);
        blockAttackerAt(perm, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Ranger en-Vec");
        Permanent ranger = findPermanent(player1, "Ranger en-Vec");
        assertThat(ranger.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(ranger.getId())).isEqualTo(0);
    }

    @Test
    @DisplayName("Ranger en-Vec dies to lethal combat damage without a shield")
    void diesWithoutRegenShield() {
        Permanent perm = addCreatureReady(player1, new RangerEnVec());
        perm.setBlocking(true);

        Permanent attacker = addHeartwoodTreefolkReady(player2, 5, 5);
        attacker.setAttacking(true);
        blockAttackerAt(perm, 0);

        resolveCombat(player2);

        harness.assertNotOnBattlefield(player1, "Ranger en-Vec");
        harness.assertInGraveyard(player1, "Ranger en-Vec");
    }

    @Test
    @DisplayName("First strike kills the blocker before it deals damage back")
    void firstStrikeKillsBlockerFirst() {
        Permanent ranger = addCreatureReady(player1, new RangerEnVec());
        ranger.setAttacking(true);

        Permanent blocker = addHeartwoodTreefolkReady(player2, 2, 2);
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        resolveCombat();

        harness.assertOnBattlefield(player1, "Ranger en-Vec");
        harness.assertNotOnBattlefield(player2, "Heartwood Treefolk");
    }

    @Test
    @DisplayName("Regeneration can be activated while tapped and summoning sick")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent ranger = harness.addToBattlefieldAndReturn(player1, new RangerEnVec());
        ranger.tap();
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.regenerationShieldCount(ranger.getId())).isZero();

        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(ranger.getId())).isEqualTo(1);
        assertThat(ranger.isTapped()).isTrue();
        assertThat(ranger.isSummoningSick()).isTrue();
    }

    @Test
    @DisplayName("Each regeneration activation creates a separate shield")
    void repeatedActivationsCreateSeparateShields() {
        Permanent ranger = addCreatureReady(player1, new RangerEnVec());
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(gd.regenerationShieldCount(ranger.getId())).isEqualTo(2);
        assertThat(ranger.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An unused regeneration shield expires at end of turn")
    void unusedShieldExpiresAtEndOfTurn() {
        Permanent ranger = addCreatureReady(player1, new RangerEnVec());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(ranger.getId())).isEqualTo(1);

        harness.passUntilWithNoAttackers(null, TurnStep.UPKEEP);

        assertThat(gd.regenerationShieldCount(ranger.getId())).isZero();
        harness.assertOnBattlefield(player1, "Ranger en-Vec");
    }

    @Test
    @DisplayName("An activated shield replaces lethal-damage destruction and removes damage and combat status")
    void activatedShieldSavesFromCombatAndRemovesDamage() {
        Permanent ranger = addCreatureReady(player1, new RangerEnVec());
        Permanent attacker = addCreatureReady(player2, new HeartwoodTreefolk());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        ranger.setBlocking(true);
        attacker.setAttacking(true);
        blockAttackerAt(ranger, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Ranger en-Vec");
        harness.assertNotInGraveyard(player1, "Ranger en-Vec");
        assertThat(ranger.isTapped()).isTrue();
        assertThat(ranger.isBlocking()).isFalse();
        assertThat(blockedPositions(ranger)).isEmpty();
        assertThat(ranger.getMarkedDamage()).isZero();
        assertThat(gd.regenerationShieldCount(ranger.getId())).isZero();
    }

    @Test
    @DisplayName("Dark Banishing destroys Ranger en-Vec despite a regeneration shield")
    void cannotRegenerateFromDarkBanishing() {
        Permanent ranger = addCreatureReady(player1, new RangerEnVec());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.setHand(player2, List.of(new DarkBanishing()));
        harness.addMana(player2, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player2, 0, ranger.getId());

        harness.assertNotOnBattlefield(player1, "Ranger en-Vec");
        harness.assertInGraveyard(player1, "Ranger en-Vec");
    }

    private Permanent addHeartwoodTreefolkReady(Player player, int power, int toughness) {
        HeartwoodTreefolk card = new HeartwoodTreefolk();
        card.setPower(power);
        card.setToughness(toughness);
        return addCreatureReady(player, card);
    }
}
