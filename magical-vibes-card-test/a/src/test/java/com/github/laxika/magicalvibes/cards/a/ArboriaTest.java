package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.b.BanisherPriest;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.w.WordOfSeizing;
import com.github.laxika.magicalvibes.cards.e.EdgarCharmedGroom;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.d.DurkwoodBoars;
import com.github.laxika.magicalvibes.cards.e.EldraziDisplacer;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@CardUsed({Arboria.class, DurkwoodBoars.class, EldraziDisplacer.class, Forest.class,
        Clone.class, EdgarCharmedGroom.class, WordOfSeizing.class, Murder.class, BanisherPriest.class, Shock.class})
class ArboriaTest extends BaseCardTest {

    @Test
    @DisplayName("Creatures can't attack a player who did not act during their last turn")
    void cannotAttackPlayerWhoDidNotActDuringLastTurn() {
        harness.addToBattlefield(player1, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());

        assertThatThrownBy(() -> declareAttackers(List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("A player who cast a spell during their last turn can be attacked")
    void canAttackPlayerWhoCastSpellDuringLastTurn() {
        harness.addToBattlefield(player1, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());
        gd.activePlayerId = player2.getId();
        castEarlierThisTurn(gd, player2.getId(), new DurkwoodBoars());
        gd.snapshotPlayerActionsForLastTurn(player2.getId());

        declareAttackers(List.of(1));
    }

    @Test
    @DisplayName("Arboria does not restrict attacks against planeswalkers")
    void doesNotRestrictAttacksAgainstPlaneswalkers() {
        harness.addToBattlefield(player2, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());
        Permanent planeswalker = addPlaneswalker(player2, 4);

        beginAttack(player1);

        gs.declareAttackers(gd, player1, List.of(0), Map.of(0, planeswalker.getId()));
    }

    @Test
    @DisplayName("Putting a nontoken permanent onto the battlefield during a turn qualifies")
    void puttingNontokenPermanentOntoBattlefieldQualifies() {
        harness.addToBattlefield(player1, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());
        gd.activePlayerId = player2.getId();
        harness.enterBattlefieldAndReturn(player2, new DurkwoodBoars());
        gd.snapshotPlayerActionsForLastTurn(player2.getId());

        declareAttackers(List.of(1));
    }

    @Test
    @DisplayName("Putting a token onto the battlefield does not qualify")
    void puttingTokenOntoBattlefieldDoesNotQualify() {
        harness.addToBattlefield(player1, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());
        Card token = new Card();
        token.setName("Test Token");
        token.setType(CardType.CREATURE);
        token.setToken(true);
        gd.activePlayerId = player2.getId();
        harness.enterBattlefieldAndReturn(player2, token);
        gd.snapshotPlayerActionsForLastTurn(player2.getId());

        assertThatThrownBy(() -> declareAttackers(List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("An action during another player's turn does not qualify")
    void actionDuringAnotherPlayersTurnDoesNotQualify() {
        harness.addToBattlefield(player1, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());
        gd.activePlayerId = player1.getId();
        castEarlierThisTurn(gd, player2.getId(), new DurkwoodBoars());
        gd.snapshotPlayerActionsForLastTurn(player2.getId());

        assertThatThrownBy(() -> declareAttackers(List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("A nontoken permanent still qualifies if it leaves before turn end")
    void puttingNontokenPermanentOntoBattlefieldStillQualifiesIfItLeaves() {
        harness.addToBattlefield(player1, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());
        gd.activePlayerId = player2.getId();
        Permanent entered = harness.enterBattlefieldAndReturn(player2, new DurkwoodBoars());
        gd.playerBattlefields.get(player2.getId()).remove(entered);
        gd.snapshotPlayerActionsForLastTurn(player2.getId());

        declareAttackers(List.of(1));
    }

    @Test
    @DisplayName("A face-down Arboria does not restrict attacks")
    void faceDownArboriaDoesNotRestrictAttacks() {
        Permanent arboria = harness.addToBattlefieldAndReturn(player2, new Arboria());
        arboria.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        addCreatureReady(player1, new DurkwoodBoars());

        declareAttackers(List.of(0));
    }

    @Test
    @DisplayName("Protection returns after the player's next turn without a qualifying action")
    void protectionReturnsAfterInactiveTurn() {
        harness.addToBattlefield(player1, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());
        harness.forceActivePlayer(player2);
        castEarlierThisTurn(gd, player2.getId(), new DurkwoodBoars());
        gd.snapshotPlayerActionsForLastTurn(player2.getId());
        gd.snapshotPlayerActionsForLastTurn(player2.getId());

        assertThatThrownBy(() -> declareAttackers(List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("Arboria stops protecting players when it leaves the battlefield")
    void leavingBattlefieldEndsProtection() {
        Permanent arboria = harness.addToBattlefieldAndReturn(player2, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());
        gd.playerBattlefields.get(player2.getId()).remove(arboria);

        declareAttackers(List.of(0));
    }

    @Test
    @DisplayName("An off-turn nontoken permanent does not qualify")
    void nontokenPermanentDuringAnotherPlayersTurnDoesNotQualify() {
        harness.addToBattlefield(player1, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());
        harness.forceActivePlayer(player1);
        harness.enterBattlefieldAndReturn(player2, new DurkwoodBoars());
        gd.snapshotPlayerActionsForLastTurn(player2.getId());

        assertThatThrownBy(() -> declareAttackers(List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("A player who only played a land during their last turn can be attacked")
    void canAttackPlayerWhoPlayedLandDuringLastTurn() {
        harness.addToBattlefield(player1, new Arboria());
        Permanent attacker = addCreatureReady(player1, new DurkwoodBoars());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Forest()));
        harness.playLand(player2, 0);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);

        declareAttackers(List.of(1));

        assertThat(attacker.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A player who returned an opponent's creature to the battlefield under its owner's control can be attacked")
    void returningOpponentsCreatureUnderOwnersControlQualifies() {
        harness.addToBattlefield(player1, new Arboria());
        Permanent attacker = addCreatureReady(player1, new DurkwoodBoars());
        Permanent flickered = addCreatureReady(player1, new DurkwoodBoars());
        addCreatureReady(player2, new EldraziDisplacer());
        activateDisplacerDuringPlayer2sTurn(player2, 0, flickered);
        assertThat(findPermanents(player1, "Durkwood Boars")).hasSize(2).doesNotContain(flickered);
        gd.snapshotPlayerActionsForLastTurn(player2.getId());

        declareAttackers(List.of(1));

        assertThat(attacker.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A player whose creature an opponent returned to the battlefield during their last turn can't be attacked")
    void opponentReturningPlayersCreatureDoesNotQualify() {
        harness.addToBattlefield(player1, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());
        addCreatureReady(player1, new EldraziDisplacer());
        Permanent flickered = addCreatureReady(player2, new DurkwoodBoars());
        activateDisplacerDuringPlayer2sTurn(player1, 2, flickered);
        assertThat(findPermanents(player2, "Durkwood Boars")).hasSize(1).doesNotContain(flickered);
        gd.snapshotPlayerActionsForLastTurn(player2.getId());

        assertThatThrownBy(() -> declareAttackers(List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    private void activateDisplacerDuringPlayer2sTurn(Player activator, int displacerIndex, Permanent target) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(activator, ManaColor.COLORLESS, 3);
        harness.activateAbility(activator, displacerIndex, null, target.getId());
        harness.passBothPriorities();
    }

    private void beginAttack(Player attacker) {
        harness.forceActivePlayer(attacker);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
    }

    private Permanent addPlaneswalker(Player player, int loyalty) {
        Card card = new Card();
        card.setName("Test Planeswalker");
        card.setType(CardType.PLANESWALKER);
        card.setLoyalty(loyalty);
        Permanent permanent = new Permanent(card);
        permanent.setCounterCount(CounterType.LOYALTY, loyalty);
        gd.playerBattlefields.get(player.getId()).add(permanent);
        return permanent;
    }

    @Test
    @DisplayName("A player whose Clone an opponent returned during their last turn can't be attacked")
    void opponentReturningPlayersCloneDoesNotQualify() {
        harness.addToBattlefield(player1, new Arboria());
        Permanent boars = addCreatureReady(player1, new DurkwoodBoars());
        addCreatureReady(player1, new EldraziDisplacer());
        Permanent flickered = addCreatureReady(player2, new Clone());
        flickered.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        activateDisplacerDuringPlayer2sTurn(player1, 2, flickered);
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, boars.getId());
        assertThat(findPermanent(player2, "Durkwood Boars").isTapped()).isTrue();

        assertPlayer2CannotBeAttackedByPermanentAt(1);
    }

    @Test
    @DisplayName("A player whose card an opponent returned transformed during their last turn can't be attacked")
    void opponentReturningPlayersCardTransformedDoesNotQualify() {
        harness.addToBattlefield(player1, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());
        Permanent edgar = addCreatureReady(player2, new EdgarCharmedGroom());
        startPlayer2sMainPhase();
        harness.setHand(player1, List.of(new WordOfSeizing(), new Murder()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0, edgar.getId());
        harness.castAndResolveInstant(player1, 0, edgar.getId());
        resolveAllTriggers();
        harness.assertOnBattlefield(player2, "Edgar Markov's Coffin");

        assertPlayer2CannotBeAttackedByPermanentAt(1);
    }

    @Test
    @DisplayName("A player whose creature came back as an opponent's exile ended during their last turn can't be attacked")
    void opponentsEndedExileDoesNotQualify() {
        harness.addToBattlefield(player1, new Arboria());
        addCreatureReady(player1, new DurkwoodBoars());
        Permanent exiled = addCreatureReady(player2, new DurkwoodBoars());
        Permanent priest = harness.enterBattlefieldAndReturn(player1, new BanisherPriest());
        harness.handlePermanentChosen(player1, exiled.getId());
        resolveAllTriggers();
        harness.assertNotOnBattlefield(player2, "Durkwood Boars");
        startPlayer2sMainPhase();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, priest.getId());
        harness.assertOnBattlefield(player2, "Durkwood Boars");

        assertPlayer2CannotBeAttackedByPermanentAt(1);
    }

    private void startPlayer2sMainPhase() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void assertPlayer2CannotBeAttackedByPermanentAt(int attackerIndex) {
        gd.snapshotPlayerActionsForLastTurn(player2.getId());

        assertThatThrownBy(() -> declareAttackers(List.of(attackerIndex)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }
}
