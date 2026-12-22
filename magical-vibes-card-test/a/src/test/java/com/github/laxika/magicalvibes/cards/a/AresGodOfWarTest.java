package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Player;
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

@CardUsed({AresGodOfWar.class, GrizzlyBears.class})
class AresGodOfWarTest extends BaseCardTest {

    @Test
    @DisplayName("Ares must attack each combat when able")
    void mustAttackWhenAble() {
        addReady(new AresGodOfWar(), player1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must attack");
    }

    @Test
    @DisplayName("Returns an attacking creature you control to its owner's hand")
    void returnsAttackingAllyToHand() {
        addReady(new AresGodOfWar(), player1);
        Permanent attacker = addReady(new GrizzlyBears(), player1);
        attacker.setAttacking(true);

        putIntoGraveyard(attacker);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(attacker.getCard());
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(attacker.getCard());
    }

    @Test
    @DisplayName("Returns Ares to its owner's hand when Ares dies attacking")
    void returnsSelfToHandWhenAttacking() {
        Permanent ares = addReady(new AresGodOfWar(), player1);
        ares.setAttacking(true);

        putIntoGraveyard(ares);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(ares.getCard());
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(ares.getCard());
    }

    @Test
    @DisplayName("Does not return a creature that dies without attacking")
    void doesNotReturnNonattackingCreature() {
        addReady(new AresGodOfWar(), player1);
        Permanent creature = addReady(new GrizzlyBears(), player1);

        putIntoGraveyard(creature);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(creature.getCard());
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(creature.getCard());
    }

    @Test
    @DisplayName("Ares with summoning sickness doesn't have to attack")
    void summoningSickAresDoesNotHaveToAttack() {
        Permanent ares = harness.addToBattlefieldAndReturn(player1, new AresGodOfWar());
        ares.setSummoningSick(true);
        addReady(new GrizzlyBears(), player1);
        harness.setLife(player2, 20);

        declareAttackers(List.of(1));
        resolveCombat();

        assertThat(ares.isTapped()).isFalse();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Attackers that die with Ares in combat all return, but creatures blocking for another Ares don't")
    void returnsAllAttackersDyingInTheSameCombatDamage() {
        Permanent ares = addReady(new AresGodOfWar(), player1);
        Permanent attacker = addReady(new GrizzlyBears(), player1);
        Permanent blockingAres = addReady(new AresGodOfWar(), player2);
        Permanent blocker = addReady(new GrizzlyBears(), player2);

        declareAttackersAndPrepareBlockers(List.of(0, 1));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 1)));
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).contains(ares.getCard(), attacker.getCard());
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(ares.getCard(), attacker.getCard());
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(blockingAres.getCard(), blocker.getCard());
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(blockingAres.getCard(), blocker.getCard());
    }

    @Test
    @DisplayName("Does not return Ares when it dies without attacking")
    void doesNotReturnNonattackingAres() {
        Permanent ares = addReady(new AresGodOfWar(), player1);

        putIntoGraveyard(ares);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ares.getCard());
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(ares.getCard());
    }

    @Test
    @DisplayName("Does not return an opponent's attacking creature")
    void doesNotReturnOpponentsAttackingCreature() {
        addReady(new AresGodOfWar(), player1);
        Permanent attacker = addReady(new GrizzlyBears(), player2);
        attacker.setAttacking(true);

        putIntoGraveyard(attacker);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(attacker.getCard());
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(attacker.getCard());
    }

    @Test
    @DisplayName("Returns an attacking creature you control but don't own to its owner's hand")
    void returnsStolenAttackingCreatureToItsOwner() {
        addReady(new AresGodOfWar(), player1);
        Permanent attacker = addReady(new GrizzlyBears(), player1);
        gd.stolenCreatures.put(attacker.getId(), player2.getId());
        attacker.setAttacking(true);

        putIntoGraveyard(attacker);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).contains(attacker.getCard());
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(attacker.getCard());
        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(attacker.getCard());
    }

    @Test
    @DisplayName("Does not return an attacker whose card left the graveyard before the ability resolves")
    void doesNotReturnAttackerThatLeavesGraveyardBeforeResolution() {
        addReady(new AresGodOfWar(), player1);
        Permanent attacker = addReady(new GrizzlyBears(), player1);
        attacker.setAttacking(true);
        putIntoGraveyard(attacker);

        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(attacker.getCard()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(attacker.getCard());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(attacker.getCard());
    }

    private Permanent addReady(Card card, Player player) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, card);
        permanent.setSummoningSick(false);
        return permanent;
    }

    @Test
    @DisplayName("Does not return an attacker's card that came back and died again without attacking")
    void oldAllyTriggerDoesNotReturnCardThatDiedAgainWithoutAttacking() {
        addReady(new AresGodOfWar(), player1);
        Permanent attacker = addReady(new GrizzlyBears(), player1);
        attacker.setAttacking(true);
        putIntoGraveyard(attacker);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removeCardFromGraveyardById(gd, attacker.getCard().getId()));
        Permanent returned = harness.addToBattlefieldAndReturn(player1, attacker.getCard());
        putIntoGraveyard(returned);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(attacker.getCard());
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(attacker.getCard());
    }

    @Test
    @DisplayName("Does not return Ares when its card came back and died again without attacking")
    void oldSelfTriggerDoesNotReturnAresThatDiedAgainWithoutAttacking() {
        Permanent ares = addReady(new AresGodOfWar(), player1);
        ares.setAttacking(true);
        putIntoGraveyard(ares);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removeCardFromGraveyardById(gd, ares.getCard().getId()));
        Permanent returned = harness.addToBattlefieldAndReturn(player1, ares.getCard());
        putIntoGraveyard(returned);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ares.getCard());
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(ares.getCard());
    }

    private void putIntoGraveyard(Permanent permanent) {
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, permanent));
    }
}
