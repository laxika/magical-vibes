package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.testutil.Prevention;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InfernalDarkness;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.k.Karoo;
import com.github.laxika.magicalvibes.cards.m.ManaReflection;
import com.github.laxika.magicalvibes.cards.r.RealityTwist;
import com.github.laxika.magicalvibes.cards.u.UndiscoveredParadise;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@CardUsed({PygmyHippo.class, Forest.class, Island.class, GrizzlyBears.class,
        Karoo.class, UndiscoveredParadise.class, InfernalDarkness.class, ManaReflection.class,
        RealityTwist.class, Plains.class})
class PygmyHippoTest extends BaseCardTest {

    private Permanent addAttacker() {
        return addCreatureReady(player1, new PygmyHippo());
    }

    /**
     * Empties both random default hands first: a combat instant such as Condemn there stops auto-pass at
     * declare attackers, and the trigger would not resolve within this helper.
     */
    private void attackUnblocked(Permanent attacker) {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.BlockerDeclaration) {
            gs.declareBlockers(gd, player2, List.of());
        }
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Accepting drains defending lands, prevents combat damage, and adds equal {C} at next main")
    void unblockedAcceptDrainsAndAddsColorlessAtNextMain() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addAttacker();

        attackUnblocked(attacker);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(forest.isTapped()).isTrue();
        assertThat(island.isTapped()).isTrue();
        assertThat(bears.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        assertThat(Prevention.preventedFromDealingCombat(gd)).contains(attacker.getId());
        harness.assertLife(player2, 20);

        // Auto-pass through the rest of combat drains the delayed mana onto the stack at
        // postcombat main (same path as Conduit of Storms).
        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
        harness.passBothPriorities();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
    }

    @Test
    @DisplayName("Drained lands produce their mana through the land-mana replacements")
    void drainedLandsUseLandManaReplacements() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new InfernalDarkness());
        harness.addToBattlefield(player2, new ManaReflection());
        Permanent attacker = addAttacker();
        attackUnblocked(attacker);

        harness.handleMayAbilityChosen(player1, true);

        // The Forest produces {B}{B} under Infernal Darkness and its controller's Mana Reflection.
        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
        harness.passBothPriorities();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
    }

    @Test
    @DisplayName("Mana that waits for the defending player to order its replacements is still drained")
    void manaWaitingOnReplacementOrderIsDrained() {
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player2, new InfernalDarkness());
        harness.addToBattlefield(player2, new RealityTwist());
        Permanent attacker = addAttacker();
        attackUnblocked(attacker);

        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order).isNotNull();
        assertThat(order.playerId()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, order.options().getFirst());

        // The active player receives priority once the trigger has resolved (CR 117.3b); an answer that added mana
        // isn't followed by an automatic pass for them.
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        assertThat(gd.currentStep).isEqualTo(TurnStep.DECLARE_BLOCKERS);
        assertThat(gd.currentPriorityPlayerId()).isEqualTo(player1.getId());
        harness.passUntil(player1, TurnStep.POSTCOMBAT_MAIN);
        resolveAllTriggers();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Unspent defending mana present at resolution is counted toward the delayed {C}")
    void unspentManaAtResolutionCounted() {
        harness.addToBattlefield(player2, new Forest());
        Permanent attacker = addAttacker();
        attackUnblocked(attacker);
        // Mana empties across steps; add it while the may is open (still declare blockers).
        harness.addMana(player2, ManaColor.RED, 3);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
        harness.passBothPriorities();
        // 3 unspent + 1 from Forest
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(4);
    }

    @Test
    @DisplayName("Declining leaves lands untapped and the Hippo deals combat damage")
    void unblockedDeclineKeepsDamage() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent attacker = addAttacker();

        attackUnblocked(attacker);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(forest.isTapped()).isFalse();
        assertThat(Prevention.preventedFromDealingCombat(gd)).doesNotContain(attacker.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Blocked attacker does not trigger")
    void blockedNoTrigger() {
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addAttacker();

        declareAttackersAndPrepareBlockers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
        gs.declareBlockers(
                gd,
                player2,
                List.of(new BlockerAssignment(
                        gd.playerBattlefields.get(player2.getId()).indexOf(blocker),
                        gd.playerBattlefields.get(player1.getId()).indexOf(attacker))));

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Accepting with no defending mana still prevents combat damage")
    void acceptingWithNoManaPreventsDamage() {
        Permanent attacker = addAttacker();
        attackUnblocked(attacker);
        harness.handleMayAbilityChosen(player1, true);

        harness.passUntil(player1, TurnStep.POSTCOMBAT_MAIN);
        harness.assertLife(player2, 20);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Tapped lands are not activated and a two-mana land contributes two mana")
    void tappedLandSkippedAndMultipleManaCounted() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        forest.tap();
        Permanent karoo = harness.addToBattlefieldAndReturn(player2, new Karoo());
        karoo.untap();
        Permanent attacker = addAttacker();
        attackUnblocked(attacker);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(karoo.isTapped()).isTrue();
        harness.passUntil(player1, TurnStep.POSTCOMBAT_MAIN);
        resolveAllTriggers();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Mana from a land requiring a color choice is included in the delayed reward")
    void chosenColorManaIsDrained() {
        harness.addToBattlefield(player2, new UndiscoveredParadise());
        Permanent attacker = addAttacker();
        attackUnblocked(attacker);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> harness.handleListChoice(player2, "GREEN"));
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        harness.passUntil(player1, TurnStep.POSTCOMBAT_MAIN);
        resolveAllTriggers();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Forcing Undiscovered Paradise's mana ability also schedules its return")
    void forcedManaAbilityResolvesItsOtherEffects() {
        harness.addToBattlefield(player2, new UndiscoveredParadise());
        Permanent attacker = addAttacker();
        attackUnblocked(attacker);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player2, "BLUE");

        harness.performUntapStep(player2);
        harness.assertInHand(player2, "Undiscovered Paradise");
    }
}
