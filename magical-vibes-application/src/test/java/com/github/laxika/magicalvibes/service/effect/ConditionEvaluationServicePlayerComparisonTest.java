package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.PlayersMeeting;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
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
import static org.mockito.Mockito.lenient;

/** One player's amount compared with another's, in a game of three. */
@ExtendWith(MockitoExtension.class)
class ConditionEvaluationServicePlayerComparisonTest {

    private static final DynamicAmount LIFE = new ControllerLifeTotal();
    private static final DynamicAmount HAND = new CardsInHand(CountScope.CONTROLLER);

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    private ConditionEvaluationService service;
    private AmountEvaluationService amounts;
    private final UUID you = UUID.randomUUID();
    private final UUID left = UUID.randomUUID();
    private final UUID right = UUID.randomUUID();
    private GameData gd;

    @BeforeEach
    void setUp() {
        service = new ConditionEvaluationService(gameQueryService, predicateEvaluationService);
        amounts = new AmountEvaluationService(predicateEvaluationService, gameQueryService);
        gd = new GameData(UUID.randomUUID(), "test", you, "Player1");
        for (UUID player : List.of(you, left, right)) {
            gd.orderedPlayerIds.add(player);
            gd.playerIds.add(player);
            gd.playerHands.put(player, new ArrayList<>());
            gd.playerDecks.put(player, new ArrayList<>());
        }
        gd.activePlayerId = you;
    }

    private void life(int yours, int lefts, int rights) {
        gd.playerLifeTotals.put(you, yours);
        gd.playerLifeTotals.put(left, lefts);
        gd.playerLifeTotals.put(right, rights);
    }

    private boolean met(Condition condition) {
        return met(condition, ConditionContext.forCasting(you));
    }

    private boolean met(Condition condition, ConditionContext context) {
        return service.isMet(gd, condition, context);
    }

    @Test
    @DisplayName("\"An opponent has more than you\" needs one opponent, whichever it is, and a tie is not more")
    void anOpponentHasMore() {
        life(20, 20, 20);
        assertThat(met(Conditions.anOpponentHasMore(LIFE))).isFalse();
        life(20, 5, 21);
        assertThat(met(Conditions.anOpponentHasMore(LIFE))).isTrue();
        life(20, 21, 5);
        assertThat(met(Conditions.anOpponentHasMore(LIFE))).isTrue();
    }

    @Test
    @DisplayName("\"You have more than an opponent\" needs one opponent with less, \"than each opponent\" all of them")
    void moreThanAnOpponentAndThanEach() {
        life(20, 19, 30);
        assertThat(met(Conditions.anOpponentHasLess(LIFE))).isTrue();
        assertThat(met(Conditions.eachOpponentHasLess(LIFE))).isFalse();
        life(20, 19, 20);
        assertThat(met(Conditions.eachOpponentHasLess(LIFE))).isFalse();
        life(20, 19, 1);
        assertThat(met(Conditions.eachOpponentHasLess(LIFE))).isTrue();
    }

    @Test
    @DisplayName("\"You have less than each opponent\" isn't met while one of them has as little")
    void lessThanEachOpponent() {
        life(5, 6, 5);
        assertThat(met(Conditions.eachOpponentHasMore(LIFE))).isFalse();
        life(5, 6, 7);
        assertThat(met(Conditions.eachOpponentHasMore(LIFE))).isTrue();
    }

    @Test
    @DisplayName("\"At least four more than you\" counts from what you have")
    void atLeastMore() {
        life(3, 6, 6);
        assertThat(met(Conditions.anOpponentHasAtLeastMore(4, LIFE))).isFalse();
        life(3, 6, 7);
        assertThat(met(Conditions.anOpponentHasAtLeastMore(4, LIFE))).isTrue();
    }

    @Test
    @DisplayName("\"A player has more than each other player\" may be anyone, you included, but nobody when two are tied")
    void onePlayerHasMost() {
        life(20, 30, 30);
        assertThat(met(Conditions.onePlayerHasMost(LIFE))).isFalse();
        life(20, 31, 30);
        assertThat(met(Conditions.onePlayerHasMost(LIFE))).isTrue();
        life(40, 31, 30);
        assertThat(met(Conditions.onePlayerHasMost(LIFE))).isTrue();
    }

    @Test
    @DisplayName("The number of opponents who have more than you counts each of them, and never you")
    void playersMeeting() {
        life(20, 21, 22);
        assertThat(count(new PlayersMeeting(Conditions.anOpponentHasMore(LIFE)))).isEqualTo(2);
        life(20, 21, 20);
        assertThat(count(new PlayersMeeting(Conditions.anOpponentHasMore(LIFE)))).isEqualTo(1);
        assertThat(count(new PlayersMeeting(Conditions.anOpponentHasLess(LIFE)))).isZero();
        life(20, 22, 21);
        assertThat(count(new PlayersMeeting(Conditions.anOpponentHasAtLeastMore(2, LIFE)))).isEqualTo(1);
    }

    private int count(DynamicAmount amount) {
        return amounts.evaluate(gd, amount, AmountContext.forCasting(you));
    }

    @Test
    @DisplayName("\"That player\" is the target, the controller of a targeted permanent or that of a targeted spell")
    void targetPlayer() {
        life(20, 25, 5);
        UUID walker = UUID.randomUUID();
        lenient().when(gameQueryService.findPermanentController(gd, walker)).thenReturn(left);
        StackEntry spell = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), right, "spell", List.of());
        gd.stack.add(spell);
        Condition theyHaveMore = Conditions.targetPlayerHasMore(LIFE);
        Condition theyHaveLess = Conditions.targetPlayerHasLess(LIFE);

        assertThat(met(theyHaveMore, target(left))).isTrue();
        assertThat(met(theyHaveMore, target(walker))).isTrue();
        assertThat(met(theyHaveLess, target(spell.getTargetableId()))).isTrue();
        assertThat(met(theyHaveMore, target(right))).isFalse();
    }

    private ConditionContext target(UUID targetId) {
        return ConditionContext.forCasting(you).withTargetId(targetId);
    }

    @Test
    @DisplayName("Nobody has less than you when that player can't be determined, however much you have")
    void lessOfNobody() {
        life(20, 1, 1);
        gd.playerDecks.get(you).add(new Card());
        UUID gone = UUID.randomUUID();

        assertThat(met(Conditions.targetPlayerHasLess(LIFE))).isFalse();
        assertThat(met(Conditions.targetPlayerHasLess(new CardsInLibrary(CountScope.CONTROLLER)), target(gone))).isFalse();
        assertThat(met(Conditions.defendingPlayerHasLess(LIFE))).isFalse();
        gd.activePlayerId = null;
        assertThat(met(Conditions.attackingPlayerHasLess(LIFE))).isFalse();
    }

    @Test
    @DisplayName("Without a controller there is no \"you\" to compare with")
    void withoutController() {
        life(20, 30, 1);
        ConditionContext entering = ConditionContext.forCasting(null);

        assertThat(met(Conditions.anOpponentHasMore(LIFE), entering)).isFalse();
        assertThat(met(Conditions.eachOpponentHasLess(HAND), entering)).isFalse();
        assertThat(amounts.evaluate(gd, new PlayersMeeting(Conditions.anOpponentHasMore(LIFE)),
                AmountContext.forCasting(null))).isZero();
    }

    @Test
    @DisplayName("A player who left the game is no opponent any more and no defending player")
    void playerWhoLeft() {
        life(20, 1, 30);
        gd.orderedPlayerIds.remove(right);
        gd.playerHands.get(you).add(new Card());
        ConditionContext attackingThem = ConditionContext.forCasting(you).withAttackedTargetId(right);
        lenient().when(gameQueryService.defendingPlayerOfAttackTarget(gd, right)).thenReturn(right);

        assertThat(met(Conditions.anOpponentHasMore(LIFE))).isFalse();
        assertThat(met(Conditions.eachOpponentHasLess(LIFE))).isTrue();
        assertThat(met(Conditions.defendingPlayerHasLess(HAND), attackingThem)).isFalse();
        assertThat(met(Conditions.defendingPlayer(Conditions.noCardsInHand()), attackingThem)).isFalse();
    }

    @Test
    @DisplayName("\"You have more than each opponent\" isn't met with no opponent left, nor is \"each opponent has more\"")
    void noOpponentLeft() {
        life(20, 1, 1);
        gd.orderedPlayerIds.removeAll(List.of(left, right));

        assertThat(met(Conditions.eachOpponentHasLess(LIFE))).isFalse();
        assertThat(met(Conditions.eachOpponentHasMore(LIFE))).isFalse();
        assertThat(met(new NotCondition(Conditions.anOpponentHasMore(LIFE)))).isTrue();
    }

    @Test
    @DisplayName("Defending player is the one attacked, not another opponent, and the attacking player the active one")
    void defendingAndAttackingPlayer() {
        life(20, 30, 10);
        lenient().when(gameQueryService.defendingPlayerOfAttackTarget(gd, left)).thenReturn(left);
        lenient().when(gameQueryService.defendingPlayerOfAttackTarget(gd, right)).thenReturn(right);
        ConditionContext attacker = ConditionContext.forPermanent(new Permanent(new Card()), you);

        assertThat(met(Conditions.defendingPlayerHasLess(LIFE), attacker.withAttackedTargetId(left))).isFalse();
        assertThat(met(Conditions.defendingPlayerHasLess(LIFE), attacker.withAttackedTargetId(right))).isTrue();
        assertThat(met(Conditions.defendingPlayerHasMore(LIFE), attacker.withAttackedTargetId(left))).isTrue();

        gd.activePlayerId = right;
        assertThat(met(Conditions.attackingPlayerHasLess(LIFE), attacker)).isTrue();
        gd.activePlayerId = left;
        assertThat(met(Conditions.attackingPlayerHasLess(LIFE), attacker)).isFalse();
    }

    @Test
    @DisplayName("\"Two or more opponents\" counts the other players still in the game")
    void opponentsAtLeast() {
        assertThat(met(Conditions.opponentsAtLeast(2))).isTrue();
        gd.orderedPlayerIds.remove(left);
        assertThat(met(Conditions.opponentsAtLeast(2))).isFalse();
    }

    @Test
    @DisplayName("The log says whose amount is compared with yours")
    void wording() {
        assertThat(Conditions.anOpponentHasMore(LIFE).conditionName())
                .isEqualTo("an opponent: life total greater than yours");
        assertThat(Conditions.anOpponentHasAtLeastMore(4, LIFE).conditionNotMetReason())
                .isEqualTo("an opponent: life total not at least yours plus 4");
    }
}
