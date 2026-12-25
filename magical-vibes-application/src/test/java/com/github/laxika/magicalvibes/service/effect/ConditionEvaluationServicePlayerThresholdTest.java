package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.amount.CardsInExile;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.UnspentMana;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

/** The {@link Conditions} factories as {@link ConditionEvaluationService} judges them for "you" and for other players. */
@ExtendWith(MockitoExtension.class)
class ConditionEvaluationServicePlayerThresholdTest {

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    private ConditionEvaluationService service;
    private UUID you;
    private UUID opponent;
    private GameData gd;

    @BeforeEach
    void setUp() {
        service = new ConditionEvaluationService(gameQueryService, predicateEvaluationService);
        you = UUID.randomUUID();
        opponent = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", you, "Player1");
        for (UUID player : List.of(you, opponent)) {
            gd.orderedPlayerIds.add(player);
            gd.playerIds.add(player);
            gd.playerHands.put(player, new ArrayList<>());
            gd.playerDecks.put(player, new ArrayList<>());
            gd.playerGraveyards.put(player, new ArrayList<>());
        }
        lenient().when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any())).thenReturn(true);
        lenient().when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any()))
                .thenReturn(true);
    }

    private boolean met(Condition condition) {
        return met(condition, ConditionContext.forCasting(you));
    }

    private boolean met(Condition condition, ConditionContext context) {
        return service.isMet(gd, condition, context);
    }

    @Test
    @DisplayName("A life total not recorded yet is the starting life total")
    void unsetLifeIsStartingLife() {
        assertThat(met(AmountComparison.exactly(
                new ControllerLifeTotal(), gd.startingLife()))).isTrue();
        assertThat(met(Conditions.lifeBelowStartingLife())).isFalse();
        assertThat(met(Conditions.lifeAboveStartingLifeAtLeast(0))).isTrue();
        assertThat(met(Conditions.lifeAboveStartingLifeAtLeast(1))).isFalse();
    }

    @Test
    @DisplayName("Half the starting life total: exactly half is \"at most\" half but not \"less than\" half")
    void halfStartingLife() {
        gd.playerLifeTotals.put(you, 10);
        assertThat(met(Conditions.lifeAtMostHalfStartingLife())).isTrue();
        assertThat(met(Conditions.lifeBelowHalfStartingLife())).isFalse();

        gd.playerLifeTotals.put(you, 9);
        assertThat(met(Conditions.lifeBelowHalfStartingLife())).isTrue();
    }

    @Test
    @DisplayName("\"An opponent\" reads each opponent and never you")
    void anOpponent() {
        gd.playerLifeTotals.put(you, 3);
        gd.playerLifeTotals.put(opponent, 20);
        assertThat(met(Conditions.anOpponent(Conditions.lifeAtMost(10)))).isFalse();

        gd.playerLifeTotals.put(opponent, 10);
        assertThat(met(Conditions.anOpponent(Conditions.lifeAtMost(10)))).isTrue();
    }

    @Test
    @DisplayName("\"A player\" needs one player to meet it, \"each player\" all of them")
    void anyAndEachPlayer() {
        gd.playerHands.get(you).add(new Card());

        assertThat(met(Conditions.anyPlayer(Conditions.noCardsInHand()))).isTrue();
        assertThat(met(Conditions.eachPlayer(Conditions.noCardsInHand()))).isFalse();
    }

    @Test
    @DisplayName("\"That player\" is the target, or the controller of a targeted permanent")
    void targetPlayer() {
        gd.playerLifeTotals.put(you, 20);
        gd.playerLifeTotals.put(opponent, 5);
        UUID walker = UUID.randomUUID();
        lenient().when(gameQueryService.findPermanentController(gd, walker)).thenReturn(opponent);
        Condition fiveOrLess = Conditions.targetPlayer(Conditions.lifeAtMost(5));

        assertThat(met(fiveOrLess, ConditionContext.forCasting(you).withTargetId(opponent))).isTrue();
        assertThat(met(fiveOrLess, ConditionContext.forCasting(you).withTargetId(walker))).isTrue();
        assertThat(met(fiveOrLess, ConditionContext.forCasting(you).withTargetId(you))).isFalse();
    }

    @Test
    @DisplayName("\"That player has N or fewer\" isn't met when there is no such player")
    void upperBoundWithoutThatPlayer() {
        assertThat(met(Conditions.targetPlayer(Conditions.noCardsInHand()))).isFalse();
        assertThat(met(Conditions.targetPlayer(Conditions.lifeAtMost(99)))).isFalse();
        gd.activePlayerId = null;
        assertThat(met(Conditions.activePlayer(Conditions.cardsInHandAtMost(2)))).isFalse();
        assertThat(met(Conditions.defendingPlayer(Conditions.cardsInHandAtMost(2)))).isFalse();
    }

    @Test
    @DisplayName("\"You have N or fewer\" isn't met while the source has no controller yet, nor is \"an opponent has\"")
    void upperBoundWithoutController() {
        ConditionContext entering = ConditionContext.forCasting(null);

        assertThat(met(Conditions.noCardsInHand(), entering)).isFalse();
        assertThat(met(Conditions.lifeAtMost(5), entering)).isFalse();
        assertThat(met(Conditions.lifeBelowStartingLife(), entering)).isFalse();
        assertThat(met(Conditions.cardsInHandAtLeast(1), entering)).isFalse();
        assertThat(met(Conditions.anOpponent(Conditions.noCardsInHand()), entering)).isFalse();
    }

    @Test
    @DisplayName("\"Defending player\" is the player who would be attacked while nothing attacks yet")
    void defendingPlayerBeforeAttack() {
        gd.activePlayerId = you;
        lenient().when(gameQueryService.getOpponentId(gd, you)).thenReturn(opponent);
        ConditionContext context = ConditionContext.forStaticEffect(new Permanent(new Card()), you);
        Condition poisoned = Conditions.defendingPlayer(Conditions.poisonCountersAtLeast(1));
        assertThat(met(poisoned, context)).isFalse();

        gd.playerPoisonCounters.put(opponent, 1);
        assertThat(met(poisoned, context)).isTrue();
    }

    @Test
    @DisplayName("Your first turns are counted only on your own turn")
    void yourTurnNumber() {
        gd.turnsTakenByPlayer.put(you, 3);
        gd.activePlayerId = you;
        assertThat(met(Conditions.yourTurnNumberAtMost(3))).isTrue();
        assertThat(met(Conditions.yourTurnNumberAtMost(2))).isFalse();

        gd.activePlayerId = opponent;
        assertThat(met(Conditions.yourTurnNumberAtMost(3))).isFalse();
    }

    @Test
    @DisplayName("Unspent mana of any kind counts every color and colorless")
    void unspentManaOfAnyKind() {
        ManaPool pool = new ManaPool();
        pool.add(ManaColor.GREEN, 2);
        pool.add(ManaColor.COLORLESS, 1);
        gd.playerManaPools.put(you, pool);

        assertThat(met(AmountComparison.exactly(UnspentMana.ofAnyKind(), 3))).isTrue();
        assertThat(met(AmountComparison.exactly(new UnspentMana(ManaColor.GREEN), 2))).isTrue();
    }

    @Test
    @DisplayName("Tokens in exile aren't cards")
    void tokensInExileAreNotCards() {
        Card token = new Card();
        token.setToken(true);
        gd.exiledCards.add(new ExiledCardEntry(new Card(), opponent, null));
        gd.exiledCards.add(new ExiledCardEntry(token, you, null));

        assertThat(met(AmountComparison.exactly(new CardsInExile(null, CountScope.ANY_PLAYER), 1))).isTrue();
    }

    @Test
    @DisplayName("The log names what is counted and for whom")
    void wording() {
        Condition condition = Conditions.anOpponent(Conditions.lifeAtMost(10));

        assertThat(condition.conditionName()).isEqualTo("an opponent: life total at most 10");
        assertThat(Conditions.energyAtLeast(3).conditionNotMetReason())
                .isEqualTo("energy counters not at least 3");
    }
}
