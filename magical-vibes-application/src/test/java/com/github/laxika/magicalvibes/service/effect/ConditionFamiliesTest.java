package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.condition.AnotherCreatureDiedThisTurn;
import com.github.laxika.magicalvibes.model.condition.AttackedTargetIsMonarch;
import com.github.laxika.magicalvibes.model.condition.AttackedTargetIsOpponent;
import com.github.laxika.magicalvibes.model.condition.CastCondition;
import com.github.laxika.magicalvibes.model.condition.CombatCondition;
import com.github.laxika.magicalvibes.model.condition.CombinedCondition;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.ControllerIsMonarch;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.condition.HistoryCondition;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.condition.Morbid;
import com.github.laxika.magicalvibes.model.condition.NoMonarch;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.NotControllerTurn;
import com.github.laxika.magicalvibes.model.condition.NotKicked;
import com.github.laxika.magicalvibes.model.condition.PlayerCondition;
import com.github.laxika.magicalvibes.model.condition.ResolutionCondition;
import com.github.laxika.magicalvibes.model.condition.SourceCondition;
import com.github.laxika.magicalvibes.model.condition.SourceIsTapped;
import com.github.laxika.magicalvibes.model.condition.SourceUntapped;
import com.github.laxika.magicalvibes.model.condition.TargetCondition;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIsController;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerTurn;
import com.github.laxika.magicalvibes.model.condition.TriggeringCardMatches;
import com.github.laxika.magicalvibes.model.condition.TriggeringObjectCondition;
import com.github.laxika.magicalvibes.model.condition.TurnCondition;
import com.github.laxika.magicalvibes.model.condition.VoteResult;
import com.github.laxika.magicalvibes.model.condition.WonClash;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.creatureDied;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;

/** {@link ConditionEvaluationService} has each family of conditions judged. */
@ExtendWith(MockitoExtension.class)
class ConditionFamiliesTest {

    private static final CardTruePredicate MATCHED = new CardTruePredicate();

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    private final UUID you = UUID.randomUUID();
    private final UUID opponent = UUID.randomUUID();
    private GameData gd;
    private ConditionContext ctx;
    private ConditionEvaluationService service;

    /**
     * It is your opponent's turn and you are the monarch; your tapped, unkicked source targets the opponent. A creature died
     * and you won a clash.
     */
    @BeforeEach
    void setUp() {
        service = new ConditionEvaluationService(gameQueryService, predicateEvaluationService);
        gd = new GameData(UUID.randomUUID(), "test", you, "Player1");
        for (UUID player : List.of(you, opponent)) {
            gd.orderedPlayerIds.add(player);
            gd.playerIds.add(player);
        }
        gd.activePlayerId = opponent;
        gd.monarchPlayerId = you;
        creatureDied(gd, you);
        gd.lastClashWonByController.put(you, true);
        Permanent source = creature();
        source.tap();
        ctx = ConditionContext.forPermanent(source, you)
                .withTargetId(opponent)
                .withTriggeringCard(creature().getCard());
        lenient().when(predicateEvaluationService.matchesCardPredicate(any(), eq(MATCHED), any(), any(), any(), any(),
                any(), any(), any())).thenReturn(true);
    }

    private static Permanent creature() {
        Card card = new Card();
        card.setName("Test creature");
        card.setType(CardType.CREATURE);
        return new Permanent(card);
    }

    static Stream<Arguments> families() {
        return Stream.of(
                arguments(CombinedCondition.class, new NotCondition(new NoMonarch()),
                        new NotCondition(new NotControllerTurn())),
                arguments(SourceCondition.class, new SourceIsTapped(), new SourceUntapped()),
                arguments(TargetCondition.class, new TargetPlayerTurn(), new TargetPlayerIsController()),
                arguments(TriggeringObjectCondition.class, new TriggeringCardMatches(MATCHED),
                        new TriggeringCardMatches(new CardTypePredicate(CardType.LAND))),
                arguments(CastCondition.class, new NotKicked(), new Kicked()),
                arguments(ResolutionCondition.class, new WonClash(), VoteResult.anyVotes("grace")),
                arguments(HistoryCondition.class, new AnotherCreatureDiedThisTurn(), new Morbid()),
                arguments(CombatCondition.class, new AttackedTargetIsOpponent(), new AttackedTargetIsMonarch()),
                arguments(TurnCondition.class, new NotControllerTurn(), new ControllerTurn()),
                arguments(PlayerCondition.class, new ControllerIsMonarch(), new NoMonarch()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("families")
    @DisplayName("A condition of each family is judged by what the game and the context say")
    void judgesEachFamily(Class<? extends Condition> family, Condition met, Condition unmet) {
        assertThat(family).isAssignableFrom(met.getClass()).isAssignableFrom(unmet.getClass());
        assertThat(service.isMet(gd, met, ctx)).isTrue();
        assertThat(service.isMet(gd, unmet, ctx)).isFalse();
    }

    @Test
    @DisplayName("The families judged here are all there are")
    void coversEveryFamily() {
        assertThat(families().map(family -> family.get()[0]))
                .containsExactlyInAnyOrder((Object[]) Condition.class.getPermittedSubclasses());
    }
}
