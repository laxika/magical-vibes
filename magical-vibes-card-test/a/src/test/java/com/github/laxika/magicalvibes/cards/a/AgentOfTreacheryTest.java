package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.r.RaiseTheAlarm;
import com.github.laxika.magicalvibes.cards.s.SowerOfTemptation;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AgentOfTreachery.class, ActOfTreason.class, Forest.class, GrizzlyBears.class, Pacifism.class,
        RaiseTheAlarm.class, SowerOfTemptation.class, Unsummon.class})
class AgentOfTreacheryTest extends BaseCardTest {

    @Test
    @DisplayName("ETB gains control of any target permanent permanently")
    void etbGainsControlOfAnyPermanentPermanently() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new AgentOfTreachery()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castCreature(player1, 0, 0, forest.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getId().equals(forest.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(forest.getId()));
    }

    @Test
    @DisplayName("Draws three cards at your end step with three permanents you do not own")
    void drawsThreeCardsWithThreePermanentsNotOwned() {
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(
                new SowerOfTemptation(), new SowerOfTemptation(), new AgentOfTreachery()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.addMana(player1, ManaColor.COLORLESS, 9);

        castAndResolveCreature(firstCreature.getId());
        castAndResolveCreature(secondCreature.getId());
        castAndResolveCreature(land.getId());

        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 3);
    }

    @Test
    @DisplayName("Does not draw at your end step with fewer than three permanents you do not own")
    void doesNotDrawWithFewerThanThreePermanentsNotOwned() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new SowerOfTemptation(), new AgentOfTreachery()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        castAndResolveCreature(creature.getId());
        castAndResolveCreature(secondCreature.getId());

        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        advanceToEndStep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
    }

    private void castAndResolveCreature(UUID targetId) {
        harness.castCreature(player1, 0, 0, targetId);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Control of the stolen permanent persists after Agent of Treachery leaves the battlefield")
    void controlPersistsAfterAgentLeavesBattlefield() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new AgentOfTreachery(), new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        castAndResolveCreature(land.getId());

        Permanent agent = findPermanent(player1, "Agent of Treachery");
        harness.castAndResolveInstant(player1, 0, agent.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(land);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(land);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(agent);
    }

    @Test
    @DisplayName("Does not trigger at an opponent's end step")
    void doesNotTriggerOnOpponentsEndStep() {
        stealThreePermanents(false);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of());

        advanceToEndStep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Draws nothing if you no longer control three permanents you don't own as the ability resolves")
    void rechecksOwnershipCountWhenEndStepAbilityResolves() {
        Permanent stolenAgent = stealThreePermanents(true);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of(new Unsummon()));
        advanceToEndStep(player1);
        assertThat(gd.stack).hasSize(4);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, stolenAgent.getId());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId()))
                .anyMatch(card -> card instanceof AgentOfTreachery);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Each Agent of Treachery you control draws three cards, whichever Agent stole the permanents")
    void eachAgentDrawsThreeCardsForPermanentsStolenByOtherAgents() {
        stealThreePermanents(false);
        harness.setLibrary(player1, List.of(
                new Forest(), new Forest(), new Forest(),
                new Forest(), new Forest(), new Forest(),
                new Forest(), new Forest(), new Forest()));

        advanceToEndStep(player1);
        assertThat(gd.stack).hasSize(3);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(9);
    }

    @Test
    @DisplayName("Can target any permanent, itself and your own permanents included")
    void canTargetItself() {
        Permanent ownForest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AgentOfTreachery()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent agent = findPermanent(player1, "Agent of Treachery");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactlyInAnyOrder(agent.getId(), ownForest.getId(), opposingBears.getId());
        harness.handlePermanentChosen(player1, agent.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactlyInAnyOrder(ownForest, agent);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(opposingBears);
    }

    @Test
    @DisplayName("Gaining control of a creature leaves its Aura attached and under its controller's control")
    void doesNotGainControlOfAttachedAura() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent pacifism = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        pacifism.setAttachedTo(bears.getId());
        harness.setHand(player1, List.of(new AgentOfTreachery()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        castAndResolveCreature(bears.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears).doesNotContain(pacifism);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(pacifism);
        assertThat(pacifism.getAttachedTo()).isEqualTo(bears.getId());
    }

    @Test
    @DisplayName("A creature controlled until end of turn still counts at your end step")
    void countsPermanentControlledUntilEndOfTurn() {
        harness.addToBattlefield(player1, new AgentOfTreachery());
        setOwnerAndController(harness.addToBattlefieldAndReturn(player2, new Forest()), player2, player1);
        setOwnerAndController(harness.addToBattlefieldAndReturn(player2, new Forest()), player2, player1);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ActOfTreason()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, bears.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

        advanceToEndStep(player1);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Tokens an opponent created count as permanents you don't own, and your own tokens don't")
    void countsTokensByTheirCreator() {
        harness.addToBattlefield(player1, new AgentOfTreachery());
        setOwnerAndController(harness.addToBattlefieldAndReturn(player2, new Forest()), player2, player1);
        castRaiseTheAlarm(player1);
        castRaiseTheAlarm(player2);
        List<Permanent> opposingTokens = findPermanents(player2, "Soldier");
        harness.setHand(player1, List.of(new AgentOfTreachery(), new AgentOfTreachery()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.setLibrary(player1, Stream.generate(Forest::new).limit(9).toList());

        castAndResolveCreature(opposingTokens.get(0).getId());
        advanceToEndStep(player1);
        assertThat(gd.stack).isEmpty();

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        castAndResolveCreature(opposingTokens.get(1).getId());
        advanceToEndStep(player1);
        assertThat(gd.stack).hasSize(3);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(9);
    }

    private void castRaiseTheAlarm(Player player) {
        harness.setHand(player, List.of(new RaiseTheAlarm()));
        harness.addMana(player, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player, 0);
    }

    private Permanent stealThreePermanents(boolean stealAgent) {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent third = stealAgent
                ? harness.addToBattlefieldAndReturn(player2, new AgentOfTreachery())
                : harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(
                new AgentOfTreachery(), new AgentOfTreachery(), new AgentOfTreachery()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.addMana(player1, ManaColor.COLORLESS, 15);
        castAndResolveCreature(first.getId());
        castAndResolveCreature(second.getId());
        castAndResolveCreature(third.getId());
        return third;
    }

    private void advanceToEndStep(Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player, TurnStep.END_STEP);
    }
}
