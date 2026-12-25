package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LuckBobblehead;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AgilityBobblehead.class, GrizzlyBears.class, LuckBobblehead.class, RagingGoblin.class})
class AgilityBobbleheadTest extends BaseCardTest {

    @Test
    @DisplayName("A Bobblehead with another name counts toward the target limit")
    void otherBobbleheadsCountTowardTargetLimit() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        harness.addToBattlefield(player1, new LuckBobblehead());
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, first, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, second, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Can't target the same creature twice")
    void cannotTargetTheSameCreatureTwice() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        harness.addToBattlefield(player1, new AgilityBobblehead());
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 1, List.of(creature.getId(), creature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A target an opponent gained control of is unaffected while the other target gets both effects")
    void targetThatChangedControllerIsUnaffected() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        harness.addToBattlefield(player1, new AgilityBobblehead());
        Permanent stolen = addCreatureReady(player1, new GrizzlyBears());
        Permanent kept = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(stolen.getId(), kept.getId()));
        setOwnerAndController(stolen, player1, player2);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, stolen, Keyword.HASTE)).isFalse();
        assertThat(gd.floatingEffectsOnPermanent(stolen.getId(), CanBeBlockedOnlyByFilterEffect.class)).isEmpty();
        assertThat(gqs.hasKeyword(gd, kept, Keyword.HASTE)).isTrue();
        assertThat(gd.floatingEffectsOnPermanent(kept.getId(), CanBeBlockedOnlyByFilterEffect.class)).hasSize(1);
    }

    @Test
    @DisplayName("Activating after blocks doesn't unblock a creature blocked by a creature without haste")
    void activatingAfterBlocksDoesNotUnblockTheTarget() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setLife(player2, 20);
        declareAttackersAndPrepareBlockers(player1, List.of(1));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1))));

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(attacker.getId()));
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, attacker, Keyword.HASTE)).isTrue();
        assertThat(blocker.isBlocking()).isTrue();

        resolveCombat(player1);

        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The mana ability taps the artifact and adds one mana of the chosen color")
    void manaAbilityAddsChosenColor() {
        Permanent bobblehead = harness.addToBattlefieldAndReturn(player1, new AgilityBobblehead());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, ManaColor.BLUE.name());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(bobblehead.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Can target as many creatures as Bobbleheads you control")
    void targetsUpToTheNumberOfBobbleheadsYouControl() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        harness.addToBattlefield(player1, new AgilityBobblehead());
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, first, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, second, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Can't target more creatures than Bobbleheads you control")
    void rejectsMoreTargetsThanBobbleheadsControlled() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 1, List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A creature without haste can't block the target")
    void onlyHastyCreaturesCanBlockTargetThisTurn() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(attacker.getId()));
        harness.passBothPriorities();
        declareAttackersAndPrepareBlockers(player1, List.of(1));

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(blockerIndex, attackerIndex))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("haste");
    }

    @Test
    @DisplayName("A creature with haste can block the target")
    void hastyCreatureCanBlockTargetThisTurn() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player2, new RagingGoblin());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(attacker.getId()));
        harness.passBothPriorities();
        declareAttackersAndPrepareBlockers(player1, List.of(1));

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIndex, attackerIndex)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Can be activated with no targets")
    void canActivateWithNoTargets() {
        Permanent bobblehead = harness.addToBattlefieldAndReturn(player1, new AgilityBobblehead());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of());
        harness.passBothPriorities();

        assertThat(bobblehead.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can't target a creature an opponent controls")
    void cannotTargetOpponentsCreature() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 1, List.of(opponentCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        Permanent bobblehead = harness.addToBattlefieldAndReturn(player1, new AgilityBobblehead());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 1, List.of(bobblehead.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Bobbleheads an opponent controls don't raise the target limit")
    void opponentsBobbleheadsDoNotIncreaseTargetLimit() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        harness.addToBattlefield(player2, new AgilityBobblehead());
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 1, List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Every chosen target is affected even if the Bobbleheads leave before resolution")
    void removingBobbleheadsBeforeResolutionDoesNotReduceChosenTargets() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new AgilityBobblehead());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new AgilityBobblehead());
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(first.getId(), second.getId()));
        harness.inMutationScope(() -> {
            harness.getPermanentRemovalService().removePermanentToGraveyard(gd, source);
            harness.getPermanentRemovalService().removePermanentToGraveyard(gd, other);
        });
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, first, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, second, Keyword.HASTE)).isTrue();
        assertThat(gd.floatingEffectsOnPermanent(first.getId(), CanBeBlockedOnlyByFilterEffect.class)).hasSize(1);
        assertThat(gd.floatingEffectsOnPermanent(second.getId(), CanBeBlockedOnlyByFilterEffect.class)).hasSize(1);
    }

    @Test
    @DisplayName("The remaining target gets both effects when the other target has left the battlefield")
    void remainingLegalTargetStillReceivesBothEffects() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        harness.addToBattlefield(player1, new AgilityBobblehead());
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(first.getId(), second.getId()));
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToGraveyard(gd, first));
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, second, Keyword.HASTE)).isTrue();
        assertThat(gd.floatingEffectsOnPermanent(second.getId(), CanBeBlockedOnlyByFilterEffect.class)).hasSize(1);
    }

    @Test
    @DisplayName("A creature that just came under your control can attack after gaining haste")
    void grantedHasteAllowsNewCreatureToAttack() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        attacker.setSummoningSick(true);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(attacker.getId()));
        harness.passBothPriorities();
        declareAttackersAndPrepareBlockers(player1, List.of(1));

        assertThat(attacker.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("Haste and the blocking restriction end after the turn")
    void bothEffectsExpireAfterTheTurn() {
        harness.addToBattlefield(player1, new AgilityBobblehead());
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(creature.getId()));
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isTrue();
        assertThat(gd.floatingEffectsOnPermanent(creature.getId(), CanBeBlockedOnlyByFilterEffect.class)).hasSize(1);

        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isFalse();
        assertThat(gd.floatingEffectsOnPermanent(creature.getId(), CanBeBlockedOnlyByFilterEffect.class)).isEmpty();
    }
}
