package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastCostDetermination;
import com.github.laxika.magicalvibes.model.CastCostScope;
import com.github.laxika.magicalvibes.model.CloneOperationState;
import com.github.laxika.magicalvibes.model.CombatDamageState;
import com.github.laxika.magicalvibes.model.CombatRecords;
import com.github.laxika.magicalvibes.model.DungeonProgress;
import com.github.laxika.magicalvibes.model.EntryProgress;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.GameSession;
import com.github.laxika.magicalvibes.model.GraveyardTargetOperationState;
import com.github.laxika.magicalvibes.model.InteractionState;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.rules.PastTurns;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PlayersAsked;
import com.github.laxika.magicalvibes.model.RingState;
import com.github.laxika.magicalvibes.model.rules.RulesEventLog;
import com.github.laxika.magicalvibes.model.rules.TurnHistory;
import com.github.laxika.magicalvibes.model.SimultaneousTokenEntry;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnRecords;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.model.replacement.DamageJournal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * How far a resolving spell or ability has come is kept on its stack entry ({@link StackEntry#progress},
 * {@link PlayersAsked}) or is the steps it still has to do, never a holder of its own on {@link GameData}: there it
 * outlives a resolution that is cut off, and a resolution nested in another overwrites it.
 *
 * <p>A holder is a field of {@code GameData}, or what a collection there holds, whose type is a class of the game with
 * state of its own (records and enums are values, a collection is what it holds), or is named {@code ...State} or
 * {@code ...Progress}. Progress kept as a loose value is told by its field's name, {@code pending...} or
 * {@code chosen...}. The ones there are named with why they belong to the game; a new one that is no progress of a
 * resolution is added with its reason.
 */
class ResolutionProgressArchTest {

    private static final Map<Class<?>, String> BELONGS_TO_THE_GAME = Map.ofEntries(
            entry(CloneOperationState.class, "a replacement of how a permanent enters (CR 614.1c); a land play and a batch "
                    + "of entries have no resolving entry to keep it"),
            entry(GraveyardTargetOperationState.class, "each of its fields for a reason of its own: "
                    + "GRAVEYARD_OPERATION"),
            entry(CombatDamageState.class, "the combat damage step, a turn-based action (CR 510)"),
            entry(RingState.class, "game state: a player's Ring and its bearer"),
            entry(PlanechaseState.class, "game state: the planar deck and the face-up plane"),
            entry(DungeonProgress.class, "game state: where a player's venture marker is"),
            entry(InteractionState.class, "the open question itself, whoever asks it"),
            entry(Card.class, "a game object"),
            entry(Permanent.class, "a game object"),
            entry(StackEntry.class, "a game object, which keeps its own progress"),
            entry(ManaPool.class, "game state: a player's mana"),
            entry(ManaCost.class, "a value: a printed or changed cost"),
            entry(GameRandom.class, "where everything random in the game comes from"),
            entry(GameSession.class, "the game's table, not its state"),
            entry(GameData.class, "the game as the turn began, to go back to"),
            entry(RulesEventLog.class, "the record of what happened"),
            entry(DamageJournal.class, "the record of the damage dealt"),
            entry(PastTurns.class, "the history of the turns that ended"),
            entry(TurnHistory.class, "the record of what happened this turn"),
            entry(TurnRecords.class, "the once-a-turn limits and how far the turn has come"),
            entry(CombatRecords.class, "the once-a-combat limits and how far the combat phase has come"),
            entry(CastCostScope.class, "the cast in progress, which has no entry yet"),
            entry(CastCostDetermination.class, "the cast in progress, which has no entry yet"),
            entry(SimultaneousTokenEntry.class, "an event under way, which nested creations join; it knows the step that "
                    + "paused in it"));

    /**
     * The answers on their way to the effect that asked: one player's one answer, read and cleared as the effect
     * resolves again. What several players answer is kept by the entry.
     */
    private static final List<String> ONE_ANSWER = List.of("chosenXValue", "chosenSpellSubtype", "chosenSpellColor",
            "chosenSpellNumber", "chosenSpellManaValueParity", "chosenSpellCardType", "chosenDeathReplacementsForRerun");

    /** The {@code pending...} fields, by what they wait for. */
    private static final Map<String, List<String>> PENDING = Map.ofEntries(
            entry("the parked resolution itself and the open questions", List.of(
                    "pendingEffectResolutionEntry", "pendingEffectResolutionIndex", "pendingInteractions",
                    "pendingMayAbilities", "pendingLibraryBottomReorders")),
            entry("triggers waiting to go on the stack", List.of(
                    "pendingManaAbilityTriggers", "pendingSpellCastCostTriggers",
                    "pendingActivatedAbilityCostTriggers")),
            entry("casting a spell, activating an ability or a mana ability, before there is an entry", List.of(
                    "pendingActivation", "pendingRevertableManaActivation", "pendingRevealedPowerCostCards",
                    "pendingDiscardedCostCards", "pendingCommandCasts")),
            entry("permanents entering or leaving, which any effect, land play or turn-based action can begin", List.of(
                    "pendingBattlefieldEntryBatch", "pendingBattlefieldEntryRequests",
                    "pendingEntryBatchAsEntersIds", "pendingEntryCopyChoices", "pendingDepartureBatch",
                    "pendingRegenerationControlChanges")),
            entry("an open damage event or the combat damage step", List.of(
                    "pendingCombatDamageState", "pendingCombatDamageFirstStrikePhase",
                    "pendingCombatDamageFirstestStrikePhase", "pendingPreventionRiders",
                    "pendingEyeForAnEyeReflections", "pendingLifelinkGains", "pendingFlooredDamage",
                    "pendingDamageDealt", "pendingProliferateLinks", "pendingDamageCounters",
                    "pendingSimultaneousDamage")),
            entry("an event stopped by a replacement's question", List.of(
                    "pendingReplacementEvents", "pendingCoinFlipChoiceReplay",
                    "pendingDeathReplacementChoiceReplay", "pendingLossReplacement",
                    "pendingTokenCreationReplacement", "pendingTokenCounters", "pendingCardDraws",
                    "pendingDiscards", "pendingDiscardToLibraryChoice", "pendingDiscardToLibraryCardIndex",
                    "pendingDiscardToLibraryDecision")),
            entry("before or between games", List.of(
                    "pendingAncestorTransfers", "pendingGemstoneCavernsChoice")));

    /** The fields of {@link GraveyardTargetOperationState}, by why no stack entry keeps them. */
    private static final Map<String, List<String>> GRAVEYARD_OPERATION = Map.ofEntries(
            entry("the spell being cast or the trigger being put on the stack whose graveyard targets are chosen: its "
                    + "entry is made with them", List.of(
                    "card", "controllerId", "effects", "entryType", "xValue", "spellXValueOverride",
                    "chosenCreatureType", "anyNumber", "giftPromised", "singleGraveyard", "targetPlayerId",
                    "physicalCard", "castWithAdventure", "kicked", "repeatedAdditionalCosts", "spellCounterTargetId",
                    "permanentTargetIds", "handCastCompletion")),
            entry("the graveyard target groups chosen before the one being asked for, before there is an entry", List.of(
                    "independentTargetGroupIndex", "independentTargetCardIds", "independentTargetGroupSizes",
                    "pendingSpellGraveyardChoiceEffects", "activeSpellGraveyardChoiceEffect",
                    "spellGraveyardCardIdsByEffect")),
            entry("a cast stopped for an answer, made again with it", List.of("stoppedCast", "castCostCards")),
            entry("what is chosen as a permanent enters, which any effect, land play or turn-based action can begin",
                    List.of("asEntersExile", "asEntersOpponentExileToGraveyard")));

    @Test
    @DisplayName("GameData holds no progress of a resolving spell or ability")
    void noResolutionProgressOnGameData() {
        assertThat(unexplainedHolders(GameData.class))
                .as("keep it on the resolving StackEntry (PlayersAsked, or a kind of EntryProgress), or write the effect "
                        + "as steps; if it is no progress of a resolution, name it here with the reason")
                .isEmpty();
    }

    @Test
    @DisplayName("GameData holds no chosen answer but the known ones on their way to the effect that asked")
    void noNewLooseAnswers() {
        assertThat(instanceFields(GameData.class).map(Field::getName).filter(name -> name.startsWith("chosen")))
                .as("an answer several players give one after another is kept by the entry (PlayersAsked)")
                .containsExactlyInAnyOrderElementsOf(ONE_ANSWER);
    }

    @Test
    @DisplayName("GameData holds nothing pending but the fields named with what they wait for")
    void noNewLooseProgress() {
        assertThat(instanceFields(GameData.class).map(Field::getName).filter(name -> name.startsWith("pending")))
                .as("what a resolving effect still has to do is its entry's steps or progress; anything else is named here "
                        + "with what it waits for")
                .containsExactlyInAnyOrderElementsOf(PENDING.values().stream().flatMap(List::stream).toList());
    }

    @Test
    @DisplayName("The graveyard target operation holds nothing but the fields named with why no stack entry keeps them")
    void noResolutionProgressInTheGraveyardOperation() {
        assertThat(instanceFields(GraveyardTargetOperationState.class).map(Field::getName))
                .as("the cards a resolving effect asks for are picks of its entry (CardPicks) or, better, a "
                        + "ChooseCardEffect step; anything else is named here with its reason")
                .containsExactlyInAnyOrderElementsOf(
                        GRAVEYARD_OPERATION.values().stream().flatMap(List::stream).toList());
    }

    @Test
    @DisplayName("Every holder with a reason is still on GameData")
    void noStaleReasons() {
        assertThat(instanceFields(GameData.class).flatMap(field -> held(field.getGenericType()).stream())
                .collect(Collectors.toSet())).containsAll(BELONGS_TO_THE_GAME.keySet());
    }

    @Test
    @DisplayName("A new holder is found by its class, by its name when it is a record, in a collection, and as entry progress")
    void findsNewHolders() {
        assertThat(unexplainedHolders(WithNewHolders.class)).containsExactlyInAnyOrder(
                "mutable: Holder", "named: PenaltyState", "perPlayer: PenaltyState", "asked: PlayersAsked");
    }

    private static List<String> unexplainedHolders(Class<?> game) {
        return instanceFields(game).flatMap(field -> held(field.getGenericType()).stream()
                        .filter(type -> isHolder(type) && !BELONGS_TO_THE_GAME.containsKey(type))
                        .map(type -> field.getName() + ": " + type.getSimpleName()))
                .toList();
    }

    private static boolean isHolder(Class<?> type) {
        return EntryProgress.class.isAssignableFrom(type)
                || type.getSimpleName().endsWith("State") || type.getSimpleName().endsWith("Progress")
                || !type.isRecord() && !type.isEnum() && !type.isInterface()
                && !Collection.class.isAssignableFrom(type);
    }

    private static Stream<Field> instanceFields(Class<?> type) {
        return Stream.of(type.getDeclaredFields())
                .filter(field -> !Modifier.isStatic(field.getModifiers()) && !field.isSynthetic());
    }

    /** The game's own types a field of type {@code type} holds, itself or in a collection. */
    private static List<Class<?>> held(Type type) {
        List<Class<?>> held = new ArrayList<>();
        switch (type) {
            case Class<?> plain when plain.isArray() -> held.addAll(held(plain.getComponentType()));
            case Class<?> plain when plain.getName().startsWith("com.github.laxika") -> held.add(plain);
            case ParameterizedType parameterized -> {
                held.addAll(held(parameterized.getRawType()));
                Stream.of(parameterized.getActualTypeArguments()).forEach(argument -> held.addAll(held(argument)));
            }
            case WildcardType wildcard -> Stream.of(wildcard.getUpperBounds()).forEach(bound -> held.addAll(held(bound)));
            default -> { }
        }
        return held;
    }

    private static final class Holder {
    }

    private record PenaltyState(UUID playerId) {
    }

    @SuppressWarnings("unused")
    private static final class WithNewHolders {
        private Holder mutable;
        private PenaltyState named;
        private Map<UUID, List<PenaltyState>> perPlayer;
        private PlayersAsked asked;
        private StackEntry known;
        private Map<UUID, Integer> value;
    }
}
