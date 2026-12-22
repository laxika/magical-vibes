package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.cards.e.Evacuation;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvenFisher.class, AirElemental.class, Evacuation.class, GrizzlyBears.class, RagingGoblin.class, WrathOfGod.class})
class AvenFisherTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Aven Fisher puts it on the stack and resolves to battlefield")
    void castAndResolve() {
        harness.castFromHand(player1, new AvenFisher(), "{3}{U}");

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Aven Fisher");
    }

    @Test
    @DisplayName("Flying prevents a creature without flying or reach from blocking Aven Fisher")
    void flyingPreventsGroundCreatureFromBlocking() {
        addCreatureReady(player1, new AvenFisher());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("(flying)");
    }

    @Test
    @DisplayName("A creature with flying can block Aven Fisher")
    void flyingCreatureCanBlockAvenFisher() {
        addCreatureReady(player1, new AvenFisher());
        addCreatureReady(player2, new AvenFisher());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatCode(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Aven Fisher dies blocking a bigger creature, accept may ability, draws a card")
    void diesInCombatAsBlockerAcceptDraw() {
        // Aven Fisher (2/2) blocks a 4/4 attacker — it will die
        Permanent fisherPerm = addCreatureReady(player1, new AvenFisher());
        fisherPerm.setBlocking(true);
        fisherPerm.addBlockingTarget(0);

        // Air Elemental can legally block a flying attacker as well.
        AirElemental bears = new AirElemental();
        Permanent attacker = addCreatureReady(player2, bears);
        attacker.setAttacking(true);

        int handSizeBefore = harness.getGameData().playerHands.get(player1.getId()).size();

        // Force to combat damage step
        // Both pass priority — advances to combat damage step
        resolveCombat(player2);

        GameData gd = harness.getGameData();

        // Aven Fisher should be dead
        harness.assertNotOnBattlefield(player1, "Aven Fisher");
        harness.assertInGraveyard(player1, "Aven Fisher");

        // Resolve MayEffect from stack → may prompt
        harness.passBothPriorities();

        // Player1 should be prompted for the may ability
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId()).isEqualTo(player1.getId());

        // Accept — inner effect (DrawCardEffect) resolves inline
        harness.handleMayAbilityChosen(player1, true);

        // Player1 should have drawn a card
        assertThat(gd.playerHands.get(player1.getId()).size()).isEqualTo(handSizeBefore + 1);
    }

    @Test
    @DisplayName("Aven Fisher dies blocking a bigger creature, decline may ability, no card drawn")
    void diesInCombatAsBlockerDeclineDraw() {
        // Aven Fisher (2/2) blocks a 4/4 attacker — it will die
        Permanent fisherPerm = addCreatureReady(player1, new AvenFisher());
        fisherPerm.setBlocking(true);
        fisherPerm.addBlockingTarget(0);

        AirElemental bears = new AirElemental();
        Permanent attacker = addCreatureReady(player2, bears);
        attacker.setAttacking(true);

        int handSizeBefore = harness.getGameData().playerHands.get(player1.getId()).size();

        resolveCombat(player2);

        GameData gd = harness.getGameData();

        // Aven Fisher should be dead
        harness.assertInGraveyard(player1, "Aven Fisher");

        // Resolve MayEffect from stack → may prompt
        harness.passBothPriorities();

        // Decline the may ability
        harness.handleMayAbilityChosen(player1, false);

        // No card drawn
        assertThat(gd.playerHands.get(player1.getId()).size()).isEqualTo(handSizeBefore);
    }

    @Test
    @DisplayName("Aven Fisher dies as attacker blocked by bigger creature, accept may ability, draws a card")
    void diesInCombatAsAttackerAcceptDraw() {
        // Aven Fisher (2/2) attacks, blocked by a 4/4
        Permanent fisherPerm = addCreatureReady(player1, new AvenFisher());
        fisherPerm.setAttacking(true);

        AirElemental bears = new AirElemental();
        Permanent blocker = addCreatureReady(player2, bears);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        int handSizeBefore = harness.getGameData().playerHands.get(player1.getId()).size();

        resolveCombat(player1);

        GameData gd = harness.getGameData();

        // Aven Fisher should be dead
        harness.assertInGraveyard(player1, "Aven Fisher");

        // Resolve MayEffect from stack → may prompt
        harness.passBothPriorities();

        // Accept the may ability — inner effect resolves inline
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId()).isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        // Player1 should have drawn a card
        assertThat(gd.playerHands.get(player1.getId()).size()).isEqualTo(handSizeBefore + 1);
    }

    @Test
    @DisplayName("Aven Fisher dies from Wrath of God, accept may ability, draws a card")
    void diesFromWrathOfGodAcceptDraw() {
        harness.addToBattlefield(player1, new AvenFisher());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.castFromHand(player1, new WrathOfGod(), "{2}{W}{W}");
        harness.passBothPriorities();
        int handSizeAfterCast = harness.getGameData().playerHands.get(player1.getId()).size();

        GameData gd = harness.getGameData();

        // Both creatures should be dead
        harness.assertNotOnBattlefield(player1, "Aven Fisher");
        harness.assertInGraveyard(player1, "Aven Fisher");

        // Resolve MayEffect from stack → may prompt
        harness.passBothPriorities();

        // Player1 should be prompted for Aven Fisher's death trigger
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId()).isEqualTo(player1.getId());

        // Accept — inner effect resolves inline
        harness.handleMayAbilityChosen(player1, true);

        // Hand should be empty (Wrath went to graveyard) + 1 drawn card
        assertThat(gd.playerHands.get(player1.getId()).size()).isEqualTo(handSizeAfterCast + 1);
    }

    @Test
    @DisplayName("Aven Fisher dies from Wrath of God, decline may ability, no card drawn")
    void diesFromWrathOfGodDeclineDraw() {
        harness.addToBattlefield(player1, new AvenFisher());

        harness.castFromHand(player1, new WrathOfGod(), "{2}{W}{W}");
        harness.passBothPriorities();
        int handSizeAfterCast = harness.getGameData().playerHands.get(player1.getId()).size();

        GameData gd = harness.getGameData();

        // Resolve MayEffect from stack → may prompt
        harness.passBothPriorities();

        // Decline the may ability
        harness.handleMayAbilityChosen(player1, false);

        // No card drawn after Wrath has left the hand
        assertThat(gd.playerHands.get(player1.getId()).size()).isEqualTo(handSizeAfterCast);
    }

    @Test
    @DisplayName("Aven Fisher's controller chooses whether to draw when an opponent destroys it")
    void controllerChoosesAfterOpponentDestroysIt() {
        harness.addToBattlefield(player2, new AvenFisher());

        int handSizeBefore = harness.getGameData().playerHands.get(player2.getId()).size();

        harness.castFromHand(player1, new WrathOfGod(), "{2}{W}{W}");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Aven Fisher");

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerHands.get(player2.getId()).size()).isEqualTo(handSizeBefore + 1);
    }

    @Test
    @DisplayName("Aven Fisher survives combat, no death trigger fires")
    void survivesNoCombatDeathTrigger() {
        // Aven Fisher (2/2) blocks a 1/1 — both survive or attacker dies, Fisher lives
        Permanent fisherPerm = addCreatureReady(player1, new AvenFisher());
        fisherPerm.setBlocking(true);
        fisherPerm.addBlockingTarget(0);

        // 1/1 attacker — Aven Fisher survives
        RagingGoblin weakAttacker = new RagingGoblin();
        Permanent attacker = addCreatureReady(player2, weakAttacker);
        attacker.setAttacking(true);

        resolveCombat(player2);

        GameData gd = harness.getGameData();

        // Aven Fisher should still be alive
        harness.assertOnBattlefield(player1, "Aven Fisher");

        // Neither a trigger waiting on the stack nor a may ability prompt
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    @DisplayName("Each Aven Fisher dying simultaneously offers an independent optional draw")
    void simultaneousDeathsOfferIndependentChoices() {
        harness.addToBattlefield(player1, new AvenFisher());
        harness.addToBattlefield(player1, new AvenFisher());
        harness.castFromHand(player1, new WrathOfGod(), "{2}{W}{W}");
        harness.passBothPriorities();

        int handSizeAfterCast = gd.playerHands.get(player1.getId()).size();
        assertThat(gd.stack).hasSize(2);
        harness.assertNotOnBattlefield(player1, "Aven Fisher");

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeAfterCast);

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeAfterCast + 1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Aven Fisher returned to hand does not trigger its death ability")
    void returningToHandDoesNotTriggerDeathAbility() {
        harness.addToBattlefield(player1, new AvenFisher());
        harness.castFromHand(player1, new Evacuation(), "{3}{U}{U}");
        harness.passBothPriorities();

        harness.assertInHand(player1, "Aven Fisher");
        harness.assertNotInGraveyard(player1, "Aven Fisher");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The player who controlled a stolen Aven Fisher draws, while the card goes to its owner's graveyard")
    void lastControllerDrawsWhenStolenAvenFisherDies() {
        Permanent fisher = addCreatureReady(player2, new AvenFisher());
        setOwnerAndController(fisher, player2, player1);

        harness.castFromHand(player1, new WrathOfGod(), "{2}{W}{W}");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Aven Fisher");
        harness.assertNotInGraveyard(player1, "Aven Fisher");
        int controllerHandSize = gd.playerHands.get(player1.getId()).size();
        int ownerHandSize = gd.playerHands.get(player2.getId()).size();

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(controllerHandSize + 1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(ownerHandSize);
    }
}
