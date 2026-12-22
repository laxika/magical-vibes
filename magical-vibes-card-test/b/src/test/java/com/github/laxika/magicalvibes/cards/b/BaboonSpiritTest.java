package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.d.Dreamcatcher;
import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import com.github.laxika.magicalvibes.testutil.DelayedPermanentMoves;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BaboonSpirit.class, Dreamcatcher.class, FirdochCore.class, GrizzlyBears.class})
class BaboonSpiritTest extends BaseCardTest {

    @Test
    @DisplayName("Another nontoken Spirit entering creates a restricted Spirit token")
    void anotherSpiritCreatesToken() {
        addReadyBaboon(player1);
        castDreamcatcher();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .singleElement()
                .satisfies(token -> {
                    assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
                    assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
                });
    }

    @Test
    @DisplayName("The created Spirit cannot block or be blocked by non-Spirits")
    void createdSpiritCannotInteractWithNonSpiritsInCombat() {
        addReadyBaboon(player1);
        castDreamcatcher();
        Permanent token = findToken(player1);
        token.setSummoningSick(false);
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        token.setAttacking(true);
        prepareDeclareBlockers(player1);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(bears),
                gd.playerBattlefields.get(player1.getId()).indexOf(token)))))
                .isInstanceOf(IllegalStateException.class);

        token.setAttacking(false);
        bears.setAttacking(true);
        prepareDeclareBlockers(player2);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player1.getId()).indexOf(token),
                gd.playerBattlefields.get(player2.getId()).indexOf(bears)))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The activated ability returns another creature at the next end step")
    void flickersAnotherCreatureUntilNextEndStep() {
        addReadyBaboon(player1);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addActivationMana(player1);

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(DelayedPermanentMoves.waitingExileReturns(gd))
                .anyMatch(action -> action.card().getName().equals("Grizzly Bears"));

        advanceToNextEndStep();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The activated ability only targets another creature you control")
    void rejectsIllegalTargets() {
        Permanent baboon = addReadyBaboon(player1);
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        addActivationMana(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, baboon.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, opponentCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Another nontoken noncreature Spirit entering under your control creates a Spirit token")
    void noncreatureSpiritCreatesToken() {
        addReadyBaboon(player1);

        harness.castFromHand(player1, new FirdochCore(), "{3}");
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gqs.isCreature(gd, findPermanent(player1, "Firdoch Core"))).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1);
    }

    @Test
    @DisplayName("Baboon Spirit entering doesn't trigger its own ability")
    void enteringBaboonDoesNotTriggerForItself() {
        harness.castFromHand(player1, new BaboonSpirit(), "{2}{U}");
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("A non-Spirit you control or an opponent's Spirit entering doesn't create a token")
    void nonSpiritAndOpponentsSpiritDoNotTrigger() {
        addReadyBaboon(player1);
        harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.enterBattlefieldAndReturn(player2, new BaboonSpirit());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("The created Spirit token entering doesn't create another token")
    void createdTokenDoesNotTriggerAnotherToken() {
        addReadyBaboon(player1);
        harness.enterBattlefieldAndReturn(player1, new BaboonSpirit());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1);
    }

    @Test
    @DisplayName("The created Spirit can be blocked by a Spirit")
    void createdSpiritCanBeBlockedBySpirit() {
        addReadyBaboon(player1);
        castDreamcatcher();
        Permanent token = findToken(player1);
        token.setSummoningSick(false);
        token.setAttacking(true);
        Permanent blocker = addReadyBaboon(player2);
        prepareDeclareBlockers(player1);

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(blocker),
                gd.playerBattlefields.get(player1.getId()).indexOf(token))));

        assertThat(blocker.getBlockingTargetIds()).contains(token.getId());
    }

    @Test
    @DisplayName("The created Spirit can block a Spirit")
    void createdSpiritCanBlockSpirit() {
        addReadyBaboon(player1);
        castDreamcatcher();
        Permanent token = findToken(player1);
        Permanent attacker = addReadyBaboon(player2);
        attacker.setAttacking(true);
        prepareDeclareBlockers(player2);

        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player1.getId()).indexOf(token),
                gd.playerBattlefields.get(player2.getId()).indexOf(attacker))));

        assertThat(token.getBlockingTargetIds()).contains(attacker.getId());
    }

    @Test
    @DisplayName("The exiled creature returns through a delayed trigger that uses the stack")
    void returnUsesDelayedTriggerOnStack() {
        addReadyBaboon(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        addActivationMana(player1);
        harness.activateAbility(player1, 0, 0, null, creature.getId());
        harness.passBothPriorities();

        advanceToNextEndStep();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A nontoken Spirit returning from exile creates a Spirit token")
    void returningNontokenSpiritTriggersTokenCreationAgain() {
        addReadyBaboon(player1);
        Permanent spirit = addReadyBaboon(player1);
        addActivationMana(player1);
        harness.activateAbility(player1, 0, 0, null, spirit.getId());
        harness.passBothPriorities();

        advanceToNextEndStep();
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Baboon Spirit")).hasSize(2);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1);
    }

    @Test
    @DisplayName("An exiled Spirit token doesn't return to the battlefield")
    void exiledSpiritTokenDoesNotReturn() {
        addReadyBaboon(player1);
        castDreamcatcher();
        Permanent token = findToken(player1);
        addActivationMana(player1);
        harness.activateAbility(player1, 0, 0, null, token.getId());
        harness.passBothPriorities();

        advanceToNextEndStep();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("A stolen creature returns under its owner's control even after Baboon Spirit has left")
    void stolenCreatureReturnsToOwnerEvenAfterBaboonLeaves() {
        Permanent baboon = addReadyBaboon(player1);
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        gd.playerBattlefields.get(player2.getId()).remove(creature);
        gd.playerBattlefields.get(player1.getId()).add(creature);
        gd.stolenCreatures.put(creature.getId(), player2.getId());
        addActivationMana(player1);
        harness.activateAbility(player1, 0, 0, null, creature.getId());
        harness.passBothPriorities();
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, baboon));

        advanceToNextEndStep();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    private Permanent addReadyBaboon(Player player) {
        return addCreatureReady(player, new BaboonSpirit());
    }

    private void castDreamcatcher() {
        harness.castFromHand(player1, new Dreamcatcher(), "{U}");
        harness.passBothPriorities();
        resolveAllTriggers();
    }

    private Permanent findToken(Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
    }

    private void addActivationMana(Player player) {
        harness.addMana(player, ManaColor.BLUE, 1);
        harness.addMana(player, ManaColor.COLORLESS, 3);
    }

    private void advanceToNextEndStep() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }
}
