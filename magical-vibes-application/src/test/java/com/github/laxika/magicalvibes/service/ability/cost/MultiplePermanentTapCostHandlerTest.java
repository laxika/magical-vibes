package com.github.laxika.magicalvibes.service.ability.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.rules.CrewEvent;
import com.github.laxika.magicalvibes.model.rules.RulesEvent;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MultiplePermanentTapCostHandler")
class MultiplePermanentTapCostHandlerTest {

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private GameLogService gameLogService;

    private final TapMultiplePermanentsCost oneCreature =
            new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate()).withDescription("creature");

    private GameData gameData;
    private Player player;
    private UUID playerId;
    private Permanent source;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        player = new Player(playerId, "TestPlayer");
        gameData = new GameData(UUID.randomUUID(), "test", playerId, "TestPlayer");
        gameData.playerBattlefields.put(playerId, new ArrayList<>());
        source = permanent("Source Spacecraft");
    }

    private MultiplePermanentTapCostHandler handler(TapMultiplePermanentsCost cost, int count) {
        return new MultiplePermanentTapCostHandler(cost, count, predicateEvaluationService, gameQueryService,
                gameLogService, source.getId());
    }

    private void matches(Permanent permanent, TapMultiplePermanentsCost cost, boolean matches) {
        lenient().when(predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, cost.filter()))
                .thenReturn(matches);
    }

    @Nested
    @DisplayName("Count and prompt")
    class CountAndPrompt {

        @Test
        @DisplayName("Reports the cost it pays and the count it was built with")
        void reportsCostAndCount() {
            MultiplePermanentTapCostHandler handler = handler(oneCreature, 1);

            assertThat(handler.costEffect()).isSameAs(oneCreature);
            assertThat(handler.requiredCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("Prompt names the described kind of permanent and the remaining count")
        void promptNamesDescription() {
            assertThat(handler(oneCreature, 1).getPromptMessage(1))
                    .isEqualTo("Choose untapped creature to tap (1 remaining).");
        }

        @Test
        @DisplayName("Prompt reads permanent when the cost has no description")
        void promptWithoutDescription() {
            TapMultiplePermanentsCost cost = new TapMultiplePermanentsCost(2, new PermanentIsCreaturePredicate());

            assertThat(handler(cost, 2).getPromptMessage(2))
                    .isEqualTo("Choose an untapped permanent to tap (2 remaining).");
        }
    }

    @Nested
    @DisplayName("Choices and payability")
    class ChoicesAndPayability {

        @Test
        @DisplayName("Offers only untapped permanents matching the filter")
        void offersUntappedMatching() {
            Permanent match = permanent("Bear");
            Permanent mismatch = permanent("Wall");
            Permanent tapped = permanent("Tapped Bear");
            tapped.tap();
            gameData.playerBattlefields.get(playerId).addAll(List.of(match, mismatch, tapped));
            matches(match, oneCreature, true);
            matches(mismatch, oneCreature, false);

            assertThat(handler(oneCreature, 1).getValidChoiceIds(gameData, playerId))
                    .containsExactly(match.getId());
        }

        @Test
        @DisplayName("Offers the source itself unless the cost excludes it")
        void sourceExclusion() {
            gameData.playerBattlefields.get(playerId).add(source);
            TapMultiplePermanentsCost another = new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true);
            matches(source, oneCreature, true);
            matches(source, another, true);

            assertThat(handler(oneCreature, 1).getValidChoiceIds(gameData, playerId)).containsExactly(source.getId());
            assertThat(handler(another, 1).getValidChoiceIds(gameData, playerId)).isEmpty();
        }

        @Test
        @DisplayName("Offers nothing for a player without a battlefield")
        void noBattlefield() {
            assertThat(handler(oneCreature, 1).getValidChoiceIds(gameData, UUID.randomUUID())).isEmpty();
        }

        @Test
        @DisplayName("Can't be paid with fewer matching untapped permanents than the count")
        void cannotPayWithTooFew() {
            Permanent bear = permanent("Bear");
            gameData.playerBattlefields.get(playerId).add(bear);
            TapMultiplePermanentsCost two = new TapMultiplePermanentsCost(2, new PermanentIsCreaturePredicate());
            matches(bear, two, true);

            assertThatThrownBy(() -> handler(two, 2).validateCanPay(gameData, playerId))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough untapped permanents to tap (need 2, have 1)");
        }

        @Test
        @DisplayName("Can be paid when enough matching untapped permanents exist")
        void canPay() {
            Permanent bear = permanent("Bear");
            gameData.playerBattlefields.get(playerId).add(bear);
            matches(bear, oneCreature, true);

            handler(oneCreature, 1).validateCanPay(gameData, playerId);
        }
    }

    @Nested
    @DisplayName("Paying")
    class Paying {

        @Test
        @DisplayName("Rejects an already tapped permanent without tapping anything")
        void rejectsTapped() {
            Permanent bear = permanent("Bear");
            bear.tap();

            assertThatThrownBy(() -> handler(oneCreature, 1).validateAndPay(gameData, player, bear))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Permanent is already tapped");
            assertThat(rulesEvents()).noneMatch(TapEvent.BecameTapped.class::isInstance);
        }

        @Test
        @DisplayName("Rejects a permanent outside the filter")
        void rejectsMismatch() {
            Permanent wall = permanent("Wall");
            matches(wall, oneCreature, false);

            assertThatThrownBy(() -> handler(oneCreature, 1).validateAndPay(gameData, player, wall))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Permanent does not match the required predicate");
            assertThat(wall.isTapped()).isFalse();
        }

        @Test
        @DisplayName("Rejects the source when the cost excludes it")
        void rejectsExcludedSource() {
            TapMultiplePermanentsCost another = new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true);

            assertThatThrownBy(() -> handler(another, 1).validateAndPay(gameData, player, source))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Cannot tap the source permanent for this cost");
        }

        @Test
        @DisplayName("Taps the chosen permanent, reports it tapped as a cost and logs it")
        void tapsAndLogs() {
            Permanent bear = permanent("Bear");
            matches(bear, oneCreature, true);

            handler(oneCreature, 1).validateAndPay(gameData, player, bear);

            assertThat(bear.isTapped()).isTrue();
            assertThat(rulesEvents()).contains(new TapEvent.BecameTapped(bear, null, true));
            assertThat(rulesEvents()).noneMatch(CrewEvent.CreatureStations.class::isInstance);
            verify(gameLogService).append(eq(gameData),
                    argThat((GameLogEntry e) -> e.plainText().equals("TestPlayer taps Bear as a cost.")));
        }

        @Test
        @DisplayName("A station cost reports the tapped creature as stationing the source")
        void stationCostReportsStationing() {
            TapMultiplePermanentsCost station = new TapMultiplePermanentsCost(
                    1, new PermanentIsCreaturePredicate(), true, true).asStation();
            Permanent bear = permanent("Bear");
            matches(bear, station, true);
            when(gameQueryService.findPermanentById(any(), eq(source.getId()))).thenReturn(source);

            handler(station, 1).validateAndPay(gameData, player, bear);

            assertThat(rulesEvents()).contains(new CrewEvent.CreatureStations(source, bear, playerId));
        }
    }

    private static Permanent permanent(String name) {
        Card card = new Card();
        card.setName(name);
        card.setManaCost("{0}");
        return new Permanent(card);
    }

    private List<RulesEvent> rulesEvents() {
        return gameData.rulesEvents.pending().stream().flatMap(batch -> batch.events().stream()).toList();
    }
}
