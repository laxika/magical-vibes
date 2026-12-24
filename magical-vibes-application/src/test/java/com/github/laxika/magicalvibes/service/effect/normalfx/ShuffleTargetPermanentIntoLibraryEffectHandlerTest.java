package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ShuffleTargetPermanentIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.model.rules.RulesEventBatch;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.testutil.TestDepartures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShuffleTargetPermanentIntoLibraryEffectHandlerTest {

    @Mock private GameLogService gameLogService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private EffectHandlerRegistry effectHandlerRegistry;
    @Mock private SubjectResolutionService subjectResolutionService;

    private final DepartureService departureService = TestDepartures.moving();
    private ShuffleTargetPermanentIntoLibraryEffectHandler handler;
    private GameData gd;
    private UUID casterId;
    private UUID opponentId;

    @BeforeEach
    void setUp() {
        handler = new ShuffleTargetPermanentIntoLibraryEffectHandler(gameLogService,
                permanentRemovalService, departureService, effectHandlerRegistry, subjectResolutionService);
        casterId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", casterId, "Player1");
        for (UUID playerId : List.of(casterId, opponentId)) {
            gd.orderedPlayerIds.add(playerId);
            gd.playerIds.add(playerId);
            gd.playerBattlefields.put(playerId, new ArrayList<>());
            gd.playerDecks.put(playerId, new ArrayList<>());
        }
    }

    private List<UUID> shuffledLibraries() {
        return gd.rulesEvents.pending().stream()
                .map(RulesEventBatch::events)
                .flatMap(List::stream)
                .filter(LibraryEvent.Shuffled.class::isInstance)
                .map(event -> ((LibraryEvent.Shuffled) event).playerId())
                .toList();
    }

    private Permanent onBattlefield(UUID controllerId) {
        Permanent permanent = new Permanent(new Card());
        gd.playerBattlefields.get(controllerId).add(permanent);
        return permanent;
    }

    private StackEntry resolving(ShuffleTargetPermanentIntoLibraryEffect shuffle, List<Permanent> named) {
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, new Card(), casterId, "Source",
                new ArrayList<>(List.of(shuffle)));
        entry.setResolvingEffectIndex(0);
        when(subjectResolutionService.permanents(gd, entry, shuffle, shuffle.subject())).thenReturn(named);
        return entry;
    }

    @Test
    @DisplayName("Records the permanents shuffled in, how many each owner shuffled, and each one's controller as it left")
    void recordsThePermanentsAndTheirControllers() {
        Permanent stolen = onBattlefield(casterId);
        gd.stolenCreatures.put(stolen.getId(), opponentId);
        Permanent opponents = onBattlefield(opponentId);
        ShuffleTargetPermanentIntoLibraryEffect shuffle = ShuffleTargetPermanentIntoLibraryEffect.of(
                Subjects.target());
        StackEntry entry = resolving(shuffle, List.of(stolen, opponents));

        handler.resolve(gd, entry, shuffle);

        StepOutcome outcome = entry.getResolutionResults().outcome(StepKind.SHUFFLE_INTO_LIBRARY);
        assertThat(outcome.objectIds()).containsExactly(stolen.getId(), opponents.getId());
        assertThat(outcome.amount()).isEqualTo(2);
        assertThat(outcome.playerIds()).containsExactly(opponentId);
        assertThat(outcome.amountByPlayer()).containsEntry(opponentId, 2);
        assertThat(entry.lastKnownPermanentController(stolen.getId())).isEqualTo(casterId);
        assertThat(entry.lastKnownPermanentController(opponents.getId())).isEqualTo(opponentId);
    }

    @Test
    @DisplayName("The owner of a permanent exiled instead still shuffles, but it isn't recorded as shuffled in")
    void ownerOfAPermanentExiledInsteadShuffles() {
        Permanent exiled = onBattlefield(opponentId);
        ShuffleTargetPermanentIntoLibraryEffect shuffle = ShuffleTargetPermanentIntoLibraryEffect.of(
                Subjects.target());
        StackEntry entry = resolving(shuffle, List.of(exiled));
        doAnswer(invocation -> {
            invocation.<DepartureService.Hooks>getArgument(2).afterEach().departed(
                    invocation.<DepartureBatch>getArgument(1).intents().getFirst(), exiled,
                    new DepartureSnapshot(exiled, opponentId, true, Map.of(), List.of()), Zone.EXILE);
            return null;
        }).when(departureService).departNow(any(), any(), any());

        handler.resolve(gd, entry, shuffle);

        StepOutcome outcome = entry.getResolutionResults().outcome(StepKind.SHUFFLE_INTO_LIBRARY);
        assertThat(shuffledLibraries()).containsExactly(opponentId);
        assertThat(outcome.happened()).isFalse();
        assertThat(entry.lastKnownPermanentController(exiled.getId())).isEqualTo(opponentId);
    }

    @Test
    @DisplayName("Records the library each shuffled card went into, and none for a token")
    void recordsTheCardsThatReachedALibrary() {
        Permanent creature = onBattlefield(opponentId);
        Card tokenCard = new Card();
        tokenCard.setToken(true);
        Permanent token = new Permanent(tokenCard);
        gd.playerBattlefields.get(opponentId).add(token);
        ShuffleTargetPermanentIntoLibraryEffect shuffle = ShuffleTargetPermanentIntoLibraryEffect.of(
                Subjects.target());
        StackEntry entry = resolving(shuffle, List.of(creature, token));

        handler.resolve(gd, entry, shuffle);

        StepOutcome outcome = entry.getResolutionResults().outcome(StepKind.SHUFFLE_INTO_LIBRARY);
        assertThat(outcome.objectIds()).containsExactly(creature.getId(), token.getId());
        assertThat(outcome.movedCards()).containsExactly(
                new MovedCard(creature.getId(), creature.getCard().getId(), Zone.LIBRARY, opponentId));
    }

    @Test
    @DisplayName("Every player an owned-by set names shuffles their library, even with nothing to shuffle in")
    void shufflesEveryOwnersLibrary() {
        ShuffleTargetPermanentIntoLibraryEffect shuffle = ShuffleTargetPermanentIntoLibraryEffect.of(
                Subjects.ownedBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate()));
        StackEntry entry = resolving(shuffle, List.of());
        when(subjectResolutionService.players(gd, entry, shuffle, Subjects.eachPlayer()))
                .thenReturn(List.of(casterId, opponentId));

        handler.resolve(gd, entry, shuffle);

        assertThat(shuffledLibraries()).containsExactly(casterId, opponentId);
        assertThat(entry.getResolutionResults().outcome(StepKind.SHUFFLE_INTO_LIBRARY).happened()).isFalse();
    }
}
