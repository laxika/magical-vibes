package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.f.FirstVolley;
import com.github.laxika.magicalvibes.cards.f.Frostling;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({OpalEyeKondasYojimbo.class, FirstVolley.class, Frostling.class, GrizzlyBears.class, ProdigalPyromancer.class})
class OpalEyeKondasYojimboTest extends BaseCardTest {

    @Test
    @DisplayName("Defender prevents Opal-Eye from attacking")
    void defenderPreventsAttacking() {
        addCreatureReady(player1, new OpalEyeKondasYojimbo());

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("Bushido gives Opal-Eye +1/+1 when it becomes blocked")
    void becomesBlockedGetsBushidoBonus() {
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        opalEye.setAttacking(true);
        addCreatureReady(player2, new GrizzlyBears());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, opalEye)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opalEye)).isEqualTo(5);
    }

    @Test
    @DisplayName("Bushido gives Opal-Eye +1/+1 when it blocks")
    void blocksGetsBushidoBonus() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        Permanent opalEye = addCreatureReady(player2, new OpalEyeKondasYojimbo());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, opalEye)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opalEye)).isEqualTo(5);
    }

    @Test
    @DisplayName("Bushido does not trigger when Opal-Eye is unblocked")
    void unblockedGetsNoBushidoBonus() {
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        opalEye.setAttacking(true);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());

        assertThat(gqs.getEffectivePower(gd, opalEye)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, opalEye)).isEqualTo(4);
    }

    @Test
    @DisplayName("Activating the tap ability prompts for a damage source choice")
    void tapAbilityPromptsForSourceChoice() {
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        addReadyStats(player2, 2, 2);

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
    }

    @Test
    @DisplayName("Noncombat damage the chosen source would deal to a player is dealt to Opal-Eye instead")
    void redirectsNoncombatPlayerDamageToSelf() {
        harness.setLife(player2, 20);
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, pyromancer.getId());

        harness.activateAbility(player1, battlefieldIndex(player1, pyromancer), null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        assertThat(opalEye.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.shields(RedirectDamageEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("Noncombat damage the chosen source would deal to a creature is dealt to Opal-Eye instead")
    void redirectsNoncombatCreatureDamageToSelf() {
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());
        Permanent victim = addReadyStats(player2, 3, 3);

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, pyromancer.getId());

        harness.activateAbility(player1, battlefieldIndex(player1, pyromancer), null, victim.getId());
        harness.passBothPriorities();

        assertThat(victim.getMarkedDamage()).isEqualTo(0);
        assertThat(opalEye.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Combat damage the chosen attacker would deal to the controller is dealt to Opal-Eye instead")
    void redirectsCombatDamageToSelf() {
        harness.setLife(player1, 20);
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        Permanent attacker = addReadyStats(player2, 3, 3);

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, attacker.getId());

        attacker.setAttacking(true);
        resolveCombat(player2);

        harness.assertLife(player1, 20);
        assertThat(opalEye.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("Damage from a source other than the chosen one is not redirected")
    void doesNotRedirectOtherSources() {
        harness.setLife(player2, 20);
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());
        Permanent decoy = addReadyStats(player1, 2, 2);

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, decoy.getId());

        harness.activateAbility(player1, battlefieldIndex(player1, pyromancer), null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        assertThat(opalEye.getMarkedDamage()).isEqualTo(0);
        assertThat(gd.shields(RedirectDamageEffect.class)).isNotEmpty();
    }

    @Test
    @DisplayName("Only the next damage event from the chosen source is redirected")
    void onlyNextDamageEventIsRedirected() {
        harness.setLife(player2, 20);
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, pyromancer.getId());

        harness.activateAbility(player1, battlefieldIndex(player1, pyromancer), null, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 20);

        pyromancer.untap();
        harness.activateAbility(player1, battlefieldIndex(player1, pyromancer), null, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 19);
        assertThat(opalEye.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("The redirect shield is cleared at end of turn")
    void shieldClearedAtEndOfTurn() {
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        addReadyStats(player2, 2, 2);

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, gd.playerBattlefields.get(player2.getId()).getFirst().getId());

        assertThat(gd.shields(RedirectDamageEffect.class)).isNotEmpty();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.shields(RedirectDamageEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("The {1}{W} ability prevents the next 1 damage dealt to Opal-Eye")
    void preventsNextDamageToSelf() {
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 1, null, null);
        harness.passBothPriorities();

        harness.activateAbility(player1, battlefieldIndex(player1, pyromancer), null, opalEye.getId());
        harness.passBothPriorities();

        assertThat(opalEye.getMarkedDamage()).isEqualTo(0);
    }

    @Test
    @DisplayName("The {1}{W} prevention shield applies only to the next damage")
    void preventionShieldAppliesOnlyToNextDamage() {
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 1, null, null);
        harness.passBothPriorities();

        harness.activateAbility(player1, battlefieldIndex(player1, pyromancer), null, opalEye.getId());
        harness.passBothPriorities();
        assertThat(opalEye.getMarkedDamage()).isZero();

        pyromancer.untap();
        harness.activateAbility(player1, battlefieldIndex(player1, pyromancer), null, opalEye.getId());
        harness.passBothPriorities();

        assertThat(opalEye.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("The tap ability can choose a damage-dealing spell on the stack as its source")
    void canChooseSpellOnStackAsDamageSource() {
        harness.setLife(player2, 20);
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        Permanent victim = addCreatureReady(player2, new GrizzlyBears());
        FirstVolley firstVolley = new FirstVolley();
        harness.setHand(player1, List.of(firstVolley));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, victim.getId());
        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();

        assertThatCode(() -> harness.handlePermanentChosen(player1, firstVolley.getId()))
                .doesNotThrowAnyException();
        harness.passBothPriorities();

        assertThat(victim.getMarkedDamage()).isZero();
        assertThat(opalEye.getMarkedDamage()).isEqualTo(2);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A sacrificed creature referenced by an ability on the stack can be chosen as the source")
    void canChooseSacrificedDamageSource() {
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        Permanent victim = addCreatureReady(player2, new GrizzlyBears());
        Permanent frostling = addCreatureReady(player1, new Frostling());

        harness.activateAbility(player1, battlefieldIndex(player1, frostling), null, victim.getId());
        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();

        assertThatCode(() -> harness.handlePermanentChosen(player1, frostling.getId()))
                .doesNotThrowAnyException();
        harness.passBothPriorities();

        assertThat(victim.getMarkedDamage()).isZero();
        assertThat(opalEye.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Multiple prevention activations add together and prevent redirected damage")
    void stackedPreventionAppliesToRedirectedDamage() {
        harness.setLife(player1, 20);
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 1, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 1, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, attacker.getId());

        attacker.setAttacking(true);
        resolveCombat(player2);

        harness.assertLife(player1, 20);
        assertThat(opalEye.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("A permanent spell on the stack is a legal damage source choice")
    void canChoosePermanentSpellAsDamageSource() {
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        GrizzlyBears bears = new GrizzlyBears();
        harness.castFromHand(player1, bears, "{1}{G}");
        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();

        assertThatCode(() -> harness.handlePermanentChosen(player1, bears.getId()))
                .doesNotThrowAnyException();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The tap ability cannot be activated while summoning sick")
    void tapAbilityRequiresSummoningSicknessToEnd() {
        harness.addToBattlefield(player1, new OpalEyeKondasYojimbo());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The prevention ability works while summoning sick and tapped")
    void preventionDoesNotRequireTapOrHaste() {
        Permanent opalEye = harness.addToBattlefieldAndReturn(player1, new OpalEyeKondasYojimbo());
        opalEye.tap();
        Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 1, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, battlefieldIndex(player1, pyromancer), null, opalEye.getId());
        harness.passBothPriorities();

        assertThat(opalEye.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Damage already dealt to Opal-Eye consumes the chosen source's next-damage effect")
    void damageToSelfConsumesRedirection() {
        harness.setLife(player2, 20);
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, pyromancer.getId());
        harness.activateAbility(player1, battlefieldIndex(player1, pyromancer), null, opalEye.getId());
        harness.passBothPriorities();
        pyromancer.untap();
        harness.activateAbility(player1, battlefieldIndex(player1, pyromancer), null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        assertThat(opalEye.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("All the combat damage the chosen attacker deals its two blockers at once is dealt to Opal-Eye")
    void redirectsAllSimultaneousCombatDamageOfTheSource() {
        Permanent attacker = addReadyStats(player1, 2, 2);
        Permanent opalEye = addCreatureReady(player1, new OpalEyeKondasYojimbo());
        Permanent firstBlocker = addReadyStats(player2, 2, 2);
        Permanent secondBlocker = addReadyStats(player2, 2, 2);

        harness.activateAbility(player1, battlefieldIndex(player1, opalEye), 0, null, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, attacker.getId());

        declareAttackersAndPrepareBlockers(player1, List.of(0));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));
        resolveCombat(player1);
        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                firstBlocker.getId(), 1, secondBlocker.getId(), 1));

        assertThat(firstBlocker.getMarkedDamage()).isZero();
        assertThat(secondBlocker.getMarkedDamage()).isZero();
        assertThat(opalEye.getMarkedDamage()).isEqualTo(2);
    }

    private Permanent addReadyStats(Player player, int power, int toughness) {
        GrizzlyBears card = new GrizzlyBears();
        card.setPower(power);
        card.setToughness(toughness);
        return addCreatureReady(player, card);
    }
}
