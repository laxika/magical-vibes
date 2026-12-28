package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.cards.d.DoomBlade;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.cards.s.Snakeform;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@CardUsed({AngelicArbiter.class, RuneclawBear.class, LightningBolt.class, Forest.class})
class AngelicArbiterTest extends BaseCardTest {

    @Test
    @CardUsed({DoomBlade.class})
    @DisplayName("Opponent who destroys Arbiter with a spell can then attack")
    void canAttackAfterDestroyingArbiterWithSpell() {
        Permanent arbiter = harness.addToBattlefieldAndReturn(player2, new AngelicArbiter());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        creature.setSummoningSick(false);
        harness.setHand(player1, List.of(new DoomBlade()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castInstant(player1, 0, arbiter.getId());
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player2, "Angelic Arbiter");

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0), null, null);

        assertThat(creature.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Arbiter entering later still counts an earlier spell")
    void earlierSpellPreventsAttackingAfterArbiterEnters() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        creature.setSummoningSick(false);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.addToBattlefield(player2, new AngelicArbiter());
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(0), null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @CardUsed({ActOfTreason.class})
    @DisplayName("Player who gains control of Arbiter with a spell can attack with it")
    void newControllerCanAttackAfterCasting() {
        Permanent arbiter = harness.addToBattlefieldAndReturn(player2, new AngelicArbiter());
        harness.setHand(player1, List.of(new ActOfTreason()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castSorcery(player1, 0, arbiter.getId());
        harness.passBothPriorities();

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(gd.playerBattlefields.get(player1.getId()).indexOf(arbiter)), null, null);

        assertThat(arbiter.isTapped()).isTrue();
    }

    @Test
    @CardUsed({ProdigalPyromancer.class})
    @DisplayName("Opponent who attacked can still activate abilities")
    void canActivateAbilityAfterAttacking() {
        harness.addToBattlefield(player2, new AngelicArbiter());
        Permanent pyromancer = harness.addToBattlefieldAndReturn(player1, new ProdigalPyromancer());
        pyromancer.setSummoningSick(false);
        CombatHistoryFixtures.attacked(gd, player1.getId());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Opponent who cast a spell this turn cannot attack")
    void cantAttackIfCastSpell() {
        // Player2 controls Angelic Arbiter
        harness.addToBattlefield(player2, new AngelicArbiter());

        // Player1 has a creature to attack with
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        creature.setSummoningSick(false);

        // Player1 casts a spell this turn
        castEarlierThisTurn(gd, player1.getId(), new RuneclawBear());

        // Try to attack
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        // Should throw because player cast a spell and opponent has Angelic Arbiter
        assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(0), null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("Opponent who did not cast a spell can still attack")
    void canAttackIfNoSpellCast() {
        // Player2 controls Angelic Arbiter
        harness.addToBattlefield(player2, new AngelicArbiter());

        // Player1 has a creature to attack with
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        creature.setSummoningSick(false);

        // Player1 has NOT cast a spell this turn

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        // Should succeed — no spell was cast. The call not throwing proves the creature can attack.
        gs.declareAttackers(gd, player1, List.of(0), null, null);
    }

    @Test
    @DisplayName("Opponent who attacked this turn cannot cast spells")
    void cantCastIfAttacked() {
        // Player2 controls Angelic Arbiter
        harness.addToBattlefield(player2, new AngelicArbiter());

        // Player1 has attacked this turn
        CombatHistoryFixtures.attacked(gd, player1.getId());

        // Player1 has a spell in hand
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        GameActionAvailabilityService gbs = harness.getGameActionAvailabilityService();
        List<Integer> playable = gbs.getPlayableCardIndices(gd, player1.getId());

        // LightningBolt should NOT be playable because player attacked this turn
        assertThat(playable).isEmpty();
    }

    @Test
    @DisplayName("Opponent who did not attack can still cast spells")
    void canCastIfDidNotAttack() {
        // Player2 controls Angelic Arbiter
        harness.addToBattlefield(player2, new AngelicArbiter());

        // Player1 has NOT attacked this turn

        // Player1 has a spell in hand
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        GameActionAvailabilityService gbs = harness.getGameActionAvailabilityService();
        List<Integer> playable = gbs.getPlayableCardIndices(gd, player1.getId());

        // LightningBolt should be playable — no attack was declared
        assertThat(playable).contains(0);
    }

    @Test
    @DisplayName("Controller of Angelic Arbiter can attack after casting a spell")
    void controllerCanAttackAfterCasting() {
        // Player1 controls Angelic Arbiter
        harness.addToBattlefield(player1, new AngelicArbiter());

        // Player1 has a creature to attack with
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        creature.setSummoningSick(false);

        // Player1 cast a spell this turn
        castEarlierThisTurn(gd, player1.getId(), new RuneclawBear());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        // Angelic Arbiter is at index 0 (summoning sick), RuneclawBear is at index 1
        // The call succeeding proves the controller is not restricted by their own Arbiter
        gs.declareAttackers(gd, player1, List.of(1), null, null);
    }

    @Test
    @DisplayName("Controller of Angelic Arbiter can cast spells after attacking")
    void controllerCanCastAfterAttacking() {
        // Player1 controls Angelic Arbiter
        harness.addToBattlefield(player1, new AngelicArbiter());

        // Player1 attacked this turn
        CombatHistoryFixtures.attacked(gd, player1.getId());

        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        GameActionAvailabilityService gbs = harness.getGameActionAvailabilityService();
        List<Integer> playable = gbs.getPlayableCardIndices(gd, player1.getId());

        // LightningBolt should be playable — the restriction only applies to opponents
        assertThat(playable).contains(0);
    }

    @Test
    @CardUsed({Snakeform.class})
    @DisplayName("Arbiter that lost all abilities does not prevent attacks after casting")
    void canAttackAfterArbiterLosesAbilities() {
        Permanent arbiter = harness.addToBattlefieldAndReturn(player2, new AngelicArbiter());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        creature.setSummoningSick(false);
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of(new Snakeform()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castInstant(player1, 0, arbiter.getId());
        harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0), null, null);
    }

    @Test
    @DisplayName("Casting restriction ends when Arbiter leaves the battlefield")
    void canCastAfterArbiterLeaves() {
        harness.addToBattlefield(player2, new AngelicArbiter());
        CombatHistoryFixtures.attacked(gd, player1.getId());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).isEmpty();

        gd.playerBattlefields.get(player2.getId()).clear();

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Arbiter entering later still counts an earlier attack")
    void earlierAttackPreventsCastingAfterArbiterEnters() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        creature.setSummoningSick(false);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0), null, null);

        harness.addToBattlefield(player2, new AngelicArbiter());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).isEmpty();
        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Attack restriction ends when Arbiter leaves the battlefield")
    void canAttackAfterArbiterLeaves() {
        harness.addToBattlefield(player2, new AngelicArbiter());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        creature.setSummoningSick(false);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        gd.playerBattlefields.get(player2.getId()).clear();

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0), null, null);
    }

    @Test
    @DisplayName("Declaring no attackers does not prevent casting spells")
    void canCastAfterDeclaringNoAttackers() {
        harness.addToBattlefield(player2, new AngelicArbiter());
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(), null, null);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Opponent who attacked can still play lands")
    void canPlayLandAfterAttacking() {
        // Player2 controls Angelic Arbiter
        harness.addToBattlefield(player2, new AngelicArbiter());

        // Player1 attacked this turn
        CombatHistoryFixtures.attacked(gd, player1.getId());

        // Player1 has a land in hand
        harness.setHand(player1, List.of(new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        GameActionAvailabilityService gbs = harness.getGameActionAvailabilityService();
        List<Integer> playable = gbs.getPlayableCardIndices(gd, player1.getId());

        // Land should still be playable
        assertThat(playable).contains(0);
    }
}
