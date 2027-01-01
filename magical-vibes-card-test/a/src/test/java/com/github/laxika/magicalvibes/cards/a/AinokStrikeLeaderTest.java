package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.d.DihadaBinderOfWills;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.OtrimiTheEverPlayful;
import com.github.laxika.magicalvibes.cards.z.ZurgoStormrender;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AinokStrikeLeader.class, GrizzlyBears.class, ZurgoStormrender.class, OtrimiTheEverPlayful.class,
        DihadaBinderOfWills.class, QueenAllenalOfRuadach.class, ParallelLives.class})
class AinokStrikeLeaderTest extends BaseCardTest {

    @org.junit.jupiter.api.BeforeEach
    void keepAttackTriggersInCombat() {
        gd.playerAutoStopSteps.put(player1.getId(), java.util.Set.of(TurnStep.DECLARE_ATTACKERS));
        gd.playerAutoStopSteps.put(player2.getId(), java.util.Set.of(TurnStep.DECLARE_ATTACKERS));
    }

    @Test
    @DisplayName("Attacking with Ainok Strike Leader creates a tapped and attacking Goblin")
    void leaderAttackCreatesGoblin() {
        addCreatureReady(player1, new AinokStrikeLeader());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        Permanent goblin = findPermanents(player1, "Goblin").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(goblin.isTapped()).isTrue();
        assertThat(goblin.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("Attacking with your commander creates a Goblin even if the leader stays back")
    void commanderAttackCreatesGoblin() {
        addCreatureReady(player1, new AinokStrikeLeader());
        Permanent commander = addCreatureReady(player1, new ZurgoStormrender());
        gd.makeCommander(player1.getId(), commander.getCard());

        declareAttackers(List.of(1));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Goblin"))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1);
    }

    @Test
    @DisplayName("Attacking with both the leader and your commander creates only one Goblin per opponent")
    void leaderAndCommanderAttackTriggersOnlyOnce() {
        addCreatureReady(player1, new AinokStrikeLeader());
        Permanent commander = addCreatureReady(player1, new ZurgoStormrender());
        gd.makeCommander(player1.getId(), commander.getCard());

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Goblin")).hasSize(1);
        Permanent goblin = findPermanent(player1, "Goblin");
        assertThat(goblin.isTapped()).isTrue();
        assertThat(goblin.isAttacking()).isTrue();
        assertThat(goblin.getAttackTarget()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Sacrificing the attacking leader does not stop its trigger or protect later tokens")
    void sacrificingLeaderInResponseStillCreatesUnprotectedGoblin() {
        addCreatureReady(player1, new AinokStrikeLeader());

        declareAttackers(List.of(0));
        harness.activateAbility(player1, 0, null, null);
        harness.assertInGraveyard(player1, "Ainok Strike Leader");
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Goblin")).hasSize(1);
        Permanent goblin = findPermanent(player1, "Goblin");
        assertThat(goblin.isTapped()).isTrue();
        assertThat(goblin.isAttacking()).isTrue();
        assertThat(goblin.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(gqs.hasKeyword(gd, goblin, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("An opponent attacking with their commander does not trigger your leader")
    void opponentsCommanderDoesNotTriggerLeader() {
        addCreatureReady(player1, new AinokStrikeLeader());
        Permanent commander = addCreatureReady(player2, new ZurgoStormrender());
        gd.makeCommander(player2.getId(), commander.getCard());

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Goblin")).isEmpty();
    }

    @Test
    @DisplayName("Attacking with a stolen opponent's commander does not trigger the leader")
    void stolenCommanderDoesNotTriggerLeader() {
        addCreatureReady(player1, new AinokStrikeLeader());
        Permanent commander = addCreatureReady(player2, new ZurgoStormrender());
        gd.makeCommander(player2.getId(), commander.getCard());
        setOwnerAndController(commander, player2, player1);

        declareAttackers(List.of(1));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Goblin")).isEmpty();
    }

    @Test
    @CardUsed({AinokStrikeLeader.class, GrizzlyBears.class, OtrimiTheEverPlayful.class})
    @DisplayName("Attacking with a creature your commander mutated onto creates a Goblin")
    void mergedCommanderAttackCreatesGoblin() {
        addCreatureReady(player1, new AinokStrikeLeader());
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        OtrimiTheEverPlayful commander = new OtrimiTheEverPlayful();
        gd.makeCommander(player1.getId(), commander);
        harness.setHand(player1, List.of(commander));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castWithAlternateCost(player1, 0, host.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "TOP");
        assertThat(host.getCard().getName()).isEqualTo("Otrimi, the Ever-Playful");

        declareAttackers(List.of(1));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Goblin")).hasSize(1);
    }

    @Test
    @CardUsed({AinokStrikeLeader.class, DihadaBinderOfWills.class})
    @DisplayName("The Goblin attacks the opponent even if the leader attacks a planeswalker")
    void goblinAttacksPlayerWhenLeaderAttacksPlaneswalker() {
        addCreatureReady(player1, new AinokStrikeLeader());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new DihadaBinderOfWills());
        planeswalker.setCounterCount(CounterType.LOYALTY, 5);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0), Map.of(0, planeswalker.getId()));
        resolveAllTriggers();

        Permanent goblin = findPermanent(player1, "Goblin");
        assertThat(goblin.isAttacking()).isTrue();
        assertThat(goblin.getAttackTarget()).isEqualTo(player2.getId());
    }

    @Test
    @CardUsed({AinokStrikeLeader.class})
    @DisplayName("Sacrificing the leader does not grant indestructible to an opponent's creature tokens")
    void sacrificeDoesNotProtectOpponentsTokens() {
        addCreatureReady(player1, new AinokStrikeLeader());
        addCreatureReady(player2, new AinokStrikeLeader());
        declareAttackers(player2, List.of(0));
        resolveAllTriggers();
        Permanent goblin = findPermanent(player2, "Goblin");

        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Ainok Strike Leader");
        assertThat(gqs.hasKeyword(gd, goblin, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("An unrelated creature attack does not trigger Ainok Strike Leader")
    void unrelatedAttackDoesNotCreateGoblin() {
        addCreatureReady(player1, new AinokStrikeLeader());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(1));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Goblin")).isEmpty();
    }

    @Test
    @DisplayName("Sacrificing the leader grants indestructible to your creature tokens until end of turn")
    void sacrificeProtectsCreatureTokens() {
        Permanent leader = addCreatureReady(player1, new AinokStrikeLeader());
        Permanent nonToken = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        Permanent token = findPermanents(player1, "Goblin").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(leader), null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, token, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, nonToken, Keyword.INDESTRUCTIBLE)).isFalse();
        harness.assertInGraveyard(player1, "Ainok Strike Leader");

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, token, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @CardUsed({AinokStrikeLeader.class, QueenAllenalOfRuadach.class, ParallelLives.class})
    @DisplayName("Goblins created after their controller orders the token replacements attack the opponent")
    void goblinsCreatedAfterReplacementOrderAttackTheOpponent() {
        addCreatureReady(player1, new AinokStrikeLeader());
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        chooseReplacement(player1, "Parallel Lives");

        assertThat(findPermanents(player1, "Goblin")).filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(2).allSatisfy(goblin -> {
                    assertThat(goblin.isAttacking()).isTrue();
                    assertThat(goblin.getAttackTarget()).isEqualTo(player2.getId());
                });
    }

    @Test
    @CardUsed({AinokStrikeLeader.class, QueenAllenalOfRuadach.class, ParallelLives.class})
    @DisplayName("With two opponents and an order to choose, each opponent is attacked by the tokens of one creation")
    void eachOpponentsGoblinsAreCreatedOnce() {
        Player player3 = harness.addOpponent("Charlie");
        addCreatureReady(player1, new AinokStrikeLeader());
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_ATTACKERS);
            harness.clearPriorityPassed();
            harness.beginAttackerDeclarationInput();
            gs.declareAttackers(gd, player1, List.of(0), Map.of(0, player2.getId()));
            resolveAllTriggers();
            chooseReplacement(player1, "Parallel Lives");
            assertThat(findPermanents(player1, "Goblin")).isEmpty();
            chooseReplacement(player1, "Parallel Lives");
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Goblin")).extracting(Permanent::getAttackTarget)
                .containsExactlyInAnyOrder(player2.getId(), player2.getId(), player3.getId(), player3.getId());
    }

    private void chooseReplacement(Player player, String optionPrefix) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player.getId());
        harness.handleListChoice(player, choice.options().stream()
                .filter(option -> option.startsWith(optionPrefix)).findFirst().orElseThrow());
    }
}
