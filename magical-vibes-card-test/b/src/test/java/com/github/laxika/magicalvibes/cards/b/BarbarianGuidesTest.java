package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.h.Hammerheim;
import com.github.laxika.magicalvibes.cards.h.Humble;
import com.github.laxika.magicalvibes.cards.r.RimeDryad;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredForest;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredSwamp;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({
        BarbarianGuides.class,
        BalduvianBears.class,
        Hammerheim.class,
        Humble.class,
        RimeDryad.class,
        SnowCoveredForest.class,
        SnowCoveredSwamp.class,
        Swamp.class
})
class BarbarianGuidesTest extends BaseCardTest {

    @Test
    @DisplayName("Target creature can't be blocked while the defender controls a snow land of the chosen type")
    void grantsSnowLandwalkOfChosenType() {
        harness.addToBattlefield(player2, new SnowCoveredSwamp());
        Permanent blocker = addCreatureReady(player2, new BalduvianBears());
        Permanent attacker = readyAttacker(player1);

        grantSnowLandwalk(attacker, "SWAMP");

        prepareDeclareBlockers();
        assertThatThrownBy(() -> declareBlock(blocker, attacker))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("A non-snow land of the chosen type does not turn the landwalk on")
    void nonSnowLandDoesNotGrantEvasion() {
        harness.addToBattlefield(player2, new Swamp());
        Permanent blocker = addCreatureReady(player2, new BalduvianBears());
        Permanent attacker = readyAttacker(player1);
        harness.setLife(player2, 20);

        grantSnowLandwalk(attacker, "SWAMP");

        prepareDeclareBlockers();
        declareBlock(blocker, attacker);
        resolveCombat();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(attacker);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("A snow land of a different type does not turn the landwalk on")
    void snowLandOfOtherTypeDoesNotGrantEvasion() {
        harness.addToBattlefield(player2, new SnowCoveredForest());
        Permanent blocker = addCreatureReady(player2, new BalduvianBears());
        Permanent attacker = readyAttacker(player1);
        harness.setLife(player2, 20);

        grantSnowLandwalk(attacker, "SWAMP");

        prepareDeclareBlockers();
        declareBlock(blocker, attacker);
        resolveCombat();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(attacker);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("The snow-landwalking attacker is not offered as a blockable attacker")
    void snowLandwalkerIsNotOfferedAsBlockableAttacker() {
        harness.addToBattlefield(player2, new SnowCoveredSwamp());
        addCreatureReady(player2, new BalduvianBears());
        Permanent landwalker = readyAttacker(player1);
        Permanent plainAttacker = addCreatureReady(player1, new BalduvianBears());

        grantSnowLandwalk(landwalker, "SWAMP");
        plainAttacker.setAttacking(true);

        // The prompt path (which attackers the defender may be asked to block) must agree with the
        // enforcement path: only the attacker without snow swampwalk is offered.
        List<Integer> blockable = harness.getCombatBlockService()
                .getBlockableAttackerIndices(gd, player1.getId(), player2.getId());

        assertThat(blockable)
                .contains(indexOf(player1, plainAttacker))
                .doesNotContain(indexOf(player1, landwalker));
    }

    @Test
    @DisplayName("Snow landwalk expires during cleanup")
    void snowLandwalkExpiresAtCleanup() {
        harness.addToBattlefield(player2, new SnowCoveredSwamp());
        addCreatureReady(player2, new BalduvianBears());
        Permanent attacker = readyAttacker(player1);

        grantSnowLandwalk(attacker, "SWAMP");

        prepareDeclareBlockers();
        assertThat(harness.getCombatBlockService()
                .getBlockableAttackerIndices(gd, player1.getId(), player2.getId()))
                .doesNotContain(indexOf(player1, attacker));

        harness.ensurePriority(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.UPKEEP);

        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
        assertThat(attacker.isAttacking()).isTrue();
        prepareDeclareBlockers();
        assertThat(harness.getCombatBlockService()
                .getBlockableAttackerIndices(gd, player1.getId(), player2.getId()))
                .contains(indexOf(player1, attacker));
    }

    @Test
    @DisplayName("The target creature is returned to its owner's hand at the beginning of the next end step")
    void returnsTargetToHandAtEndStep() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        Permanent guides = addCreatureReady(player1, new BarbarianGuides());
        Permanent bears = addCreatureReady(player1, new BalduvianBears());

        harness.addMana(player1, ManaColor.RED, 3);
        harness.activateAbility(player1, indexOf(player1, guides), 0, null, bears.getId());
        assertThat(guides.isTapped()).isTrue();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "SWAMP");

        harness.assertOnBattlefield(player1, "Balduvian Bears");

        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertInHand(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("Cannot target an opponent's creature")
    void cannotTargetOpponentCreature() {
        Permanent guides = addCreatureReady(player1, new BarbarianGuides());
        Permanent opponentBears = addCreatureReady(player2, new BalduvianBears());

        harness.addMana(player1, ManaColor.RED, 3);
        assertThatThrownBy(() -> harness.activateAbility(
                player1, indexOf(player1, guides), 0, null, opponentBears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Nonbasic land types are legal choices for snow landwalk")
    void canChooseNonbasicLandType() {
        Permanent guides = addCreatureReady(player1, new BarbarianGuides());
        Permanent bears = addCreatureReady(player1, new BalduvianBears());
        harness.addMana(player1, ManaColor.RED, 3);
        harness.activateAbility(player1, indexOf(player1, guides), 0, null, bears.getId());
        harness.passBothPriorities();

        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options()).contains("DESERT", "GATE", "LOCUS", "LAIR")
                .doesNotContain("CLOUD", "ULAMOGS", "OMEN");
        harness.handleListChoice(player1, "DESERT");
    }

    @Test
    @DisplayName("The delayed return uses the stack and allows responses before the creature leaves")
    void endStepReturnWaitsForTriggerResolution() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        Permanent guides = addCreatureReady(player1, new BarbarianGuides());
        Permanent bears = addCreatureReady(player1, new BalduvianBears());
        harness.addMana(player1, ManaColor.RED, 3);
        harness.activateAbility(player1, indexOf(player1, guides), 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "SWAMP");

        harness.passUntil(TurnStep.END_STEP);

        harness.assertOnBattlefield(player1, "Balduvian Bears");
        harness.assertNotInHand(player1, "Balduvian Bears");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertInHand(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("Barbarian Guides can target itself and is returned to hand at the next end step")
    void canTargetItself() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        Permanent guides = addCreatureReady(player1, new BarbarianGuides());
        harness.addMana(player1, ManaColor.RED, 3);
        harness.activateAbility(player1, indexOf(player1, guides), 0, null, guides.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "SWAMP");

        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Barbarian Guides");
        harness.assertInHand(player1, "Barbarian Guides");
    }

    @Test
    @CardUsed({Humble.class})
    @DisplayName("A creature that loses all abilities after gaining snow landwalk can be blocked")
    void laterLossOfAllAbilitiesRemovesSnowLandwalk() {
        harness.addToBattlefield(player2, new SnowCoveredSwamp());
        addCreatureReady(player2, new BalduvianBears());
        Permanent attacker = readyAttacker(player1);

        grantSnowLandwalk(attacker, "SWAMP");
        assertThat(blockableAttackers()).doesNotContain(indexOf(player1, attacker));

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Humble()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, attacker.getId());
        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());

        assertThat(gqs.getEffectivePower(gd, attacker)).isZero();
        assertThat(blockableAttackers()).contains(indexOf(player1, attacker));
    }

    @Test
    @CardUsed({Hammerheim.class, RimeDryad.class})
    @DisplayName("Gaining snow swampwalk doesn't give back the snow forestwalk that Hammerheim removed")
    void grantDoesNotRestoreRemovedLandwalk() {
        Permanent hammerheim = harness.addToBattlefieldAndReturn(player1, new Hammerheim());
        harness.addToBattlefield(player2, new SnowCoveredForest());
        addCreatureReady(player2, new BalduvianBears());
        Permanent dryad = addCreatureReady(player1, new RimeDryad());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.activateAbility(player1, indexOf(player1, hammerheim), 1, null, dryad.getId());
        harness.passBothPriorities();

        grantSnowLandwalk(dryad, "SWAMP");

        assertThat(blockableAttackers()).contains(indexOf(player1, dryad));
    }

    private List<Integer> blockableAttackers() {
        return harness.getCombatBlockService()
                .getBlockableAttackerIndices(gd, player1.getId(), player2.getId());
    }

    /**
     * Activates the ability targeting {@code attacker}, answers the land-type prompt, and flags the
     * creature as attacking. Resolving the ability advances the turn out of combat, so the attacking
     * flag is set afterwards and {@code prepareDeclareBlockers()} forces the step back.
     */
    private void grantSnowLandwalk(Permanent attacker, String landType) {
        Permanent guides = addCreatureReady(player1, new BarbarianGuides());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.addMana(player1, ManaColor.RED, 3);
        harness.activateAbility(player1, indexOf(player1, guides), 0, null, attacker.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, landType);

        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());
    }

    private void declareBlock(Permanent blocker, Permanent attacker) {
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                indexOf(player2, blocker), indexOf(player1, attacker))));
    }

    private int indexOf(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }

    /** The creature that will attack; {@link #grantSnowLandwalk} flags it as attacking. */
    private Permanent readyAttacker(Player player) {
        return addCreatureReady(player, new BalduvianBears());
    }
}
