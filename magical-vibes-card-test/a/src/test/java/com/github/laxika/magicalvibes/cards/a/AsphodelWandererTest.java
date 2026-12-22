package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LashOfTheWhip;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.cards.n.NessianCourser;
import com.github.laxika.magicalvibes.cards.s.SipOfHemlock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AsphodelWanderer.class, LashOfTheWhip.class, LightningStrike.class, NessianCourser.class,
        SipOfHemlock.class})
class AsphodelWandererTest extends BaseCardTest {

    @Test
    @DisplayName("Activating regeneration grants a regeneration shield")
    void activatingRegenerationGrantsShield() {
        Permanent wanderer = addWandererReady(player1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
        assertThat(entry.getTargetId()).isEqualTo(wanderer.getId());

        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(findPermanent(player1, "Asphodel Wanderer").getId())).isEqualTo(1);
        assertThat(wanderer.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A regeneration shield saves Asphodel Wanderer from lethal damage")
    void regenerationShieldSavesFromLethalDamage() {
        addWandererReady(player1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        Permanent wanderer = findPermanent(player1, "Asphodel Wanderer");
        wanderer.setBlocking(true);
        wanderer.addBlockingTarget(0);

        Permanent attacker = harness.addToBattlefieldAndReturn(player2, new NessianCourser());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);

        resolveCombat(player2);

        assertThat(findPermanent(player1, "Asphodel Wanderer")).isNotNull();
        assertThat(gd.regenerationShieldCount(findPermanent(player1, "Asphodel Wanderer").getId())).isZero();
        assertThat(wanderer.isTapped()).isTrue();
        assertThat(wanderer.isBlocking()).isFalse();
        assertThat(wanderer.getMarkedDamage()).isZero();
    }

    private Permanent addWandererReady(Player player) {
        return addCreatureReady(player, new AsphodelWanderer());
    }

    @Test
    @DisplayName("Regeneration can be activated while tapped and summoning sick")
    void regenerationDoesNotRequireTapOrHaste() {
        Permanent wanderer = harness.addToBattlefieldAndReturn(player1, new AsphodelWanderer());
        wanderer.setSummoningSick(true);
        wanderer.tap();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(wanderer.getId())).isEqualTo(1);
        assertThat(wanderer.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Regeneration replaces destruction but does not prevent the destroy spell's life loss")
    void regenerationReplacesDestruction() {
        Permanent wanderer = addWandererReady(player2);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new SipOfHemlock()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castSorcery(player1, 0, wanderer.getId());
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(wanderer.getId())).isEqualTo(1);
        assertThat(wanderer.isTapped()).isFalse();

        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Asphodel Wanderer");
        assertThat(gd.regenerationShieldCount(wanderer.getId())).isZero();
        assertThat(wanderer.isTapped()).isTrue();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Regeneration can't be activated without black mana")
    void regenerationRequiresBlackMana() {
        addWandererReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("One regeneration shield replaces only one destruction")
    void shieldProtectsOnlyOnce() {
        Permanent wanderer = addWandererReady(player1);
        activateAndResolveRegeneration();
        harness.setHand(player2, List.of(new LightningStrike(), new LightningStrike()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player2, 0, wanderer.getId());

        harness.assertOnBattlefield(player1, "Asphodel Wanderer");
        assertThat(wanderer.isTapped()).isTrue();
        assertThat(wanderer.getMarkedDamage()).isZero();

        harness.castAndResolveInstant(player2, 0, wanderer.getId());

        harness.assertNotOnBattlefield(player1, "Asphodel Wanderer");
        harness.assertInGraveyard(player1, "Asphodel Wanderer");
    }

    @Test
    @DisplayName("Lethal damage in response to the ability kills Asphodel Wanderer before it has a shield")
    void lethalDamageInResponseKillsIt() {
        Permanent wanderer = addWandererReady(player1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setHand(player2, List.of(new LightningStrike()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.castAndResolveInstant(player2, 0, wanderer.getId());

        harness.assertInGraveyard(player1, "Asphodel Wanderer");

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Asphodel Wanderer");
    }

    @Test
    @DisplayName("Regeneration doesn't save Asphodel Wanderer from having 0 or less toughness")
    void regenerationDoesNotReplaceZeroToughness() {
        Permanent wanderer = addWandererReady(player1);
        activateAndResolveRegeneration();
        harness.setHand(player2, List.of(new LashOfTheWhip()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        harness.castAndResolveInstant(player2, 0, wanderer.getId());

        harness.assertNotOnBattlefield(player1, "Asphodel Wanderer");
        harness.assertInGraveyard(player1, "Asphodel Wanderer");
    }

    @Test
    @DisplayName("An unused regeneration shield ends with the turn")
    void unusedShieldEndsWithTheTurn() {
        Permanent wanderer = addWandererReady(player1);
        activateAndResolveRegeneration();
        assertThat(gd.regenerationShieldCount(wanderer.getId())).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(TurnStep.CLEANUP);

        assertThat(gd.regenerationShieldCount(wanderer.getId())).isZero();
    }

    private void activateAndResolveRegeneration() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
    }
}
