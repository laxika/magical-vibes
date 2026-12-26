package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ChoiceContext.CounterDistributionAssignment;
import com.github.laxika.magicalvibes.model.ChoiceContext.CounterDistributionAssignment.ParkedAbility;
import com.github.laxika.magicalvibes.model.ChoiceContext.TriggeredModalChoice;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext.TriggerTargets;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext.TriggerTargetChoice;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A triggered ability waiting for a choice has one record, its parked stack entry, and every question about the ability
 * holds that entry itself. What a question kept beside it (the source, the effects, the triggering permanent, "that
 * player") would be as it was when the question was made: a permanent that leaves meanwhile is stamped on the record
 * alone (CR 608.2h), and so is what the ability's earlier choices were.
 */
class TriggerRecordHolderTest extends BaseCardTest {

    /**
     * Every record that can hold a parked ability, and what it says besides: only what is asked (who answers, what is
     * offered, how many, how far the answer got), or what it asks about when it isn't about a parked ability.
     */
    private static final Map<Class<?>, Set<String>> BESIDE_THE_RECORD = Map.ofEntries(
            Map.entry(TriggerTargetChoice.class, Set.of()),
            Map.entry(TriggeredModalChoice.class, Set.of()),
            Map.entry(ParkedAbility.class, Set.of()),
            Map.entry(TriggerTargets.class, Set.of("minTargets")),
            Map.entry(CounterDistributionAssignment.class, Set.of("counterType", "targetIds", "assignments", "total",
                    "nextTargetIndex", "allowsPartialDistribution")),
            Map.entry(PendingInteraction.PermanentChoice.class,
                    Set.of("playerId", "validPermanentIds", "validPlayerIds", "prompt")),
            Map.entry(PendingInteraction.MultiPermanentChoice.class,
                    Set.of("playerId", "validIds", "validPlayerIds", "validCardIds", "maxCount", "prompt")),
            Map.entry(PendingInteraction.MultiGraveyardChoice.class, Set.of("playerId", "cards", "maxCount", "prompt",
                    "minCount", "minimumTotalManaValue", "maxTotalManaValue", "maxTotalPower")),
            Map.entry(PendingInteraction.ColorChoice.class, Set.of("playerId", "permanentId", "etbTargetId", "choices",
                    "prompt", "disabledOptions")),
            Map.entry(PendingInteraction.XValueChoice.class, Set.of("playerId", "minValue", "maxValue", "prompt",
                    "cardName", "manaPayment", "manaCost", "xColor", "graveyardCastAbility", "lifePayment",
                    "divisionRecipientId", "castStep")));

    /** The components a parked ability is reached through. */
    private static final Set<String> HOLDS_THE_RECORD =
            Set.of("triggerRecord", "pending", "divided", "context", "distribution");

    @Test
    @DisplayName("A question about a parked triggered ability holds the ability's record and copies nothing of it")
    void questionsCopyNothingOfTheRecord() {
        Map<String, Set<String>> components = new TreeMap<>();
        Stream.of(PendingInteraction.class, PermanentChoiceContext.class, MultiPermanentChoiceContext.class,
                        ChoiceContext.class)
                .flatMap(TriggerRecordHolderTest::nested)
                .filter(type -> type.isRecord() && Arrays.stream(type.getDeclaredMethods())
                        .anyMatch(method -> method.getName().equals("triggerRecord")))
                .forEach(type -> components.put(type.getSimpleName(), Arrays.stream(type.getRecordComponents())
                        .map(RecordComponent::getName).filter(name -> !HOLDS_THE_RECORD.contains(name))
                        .collect(Collectors.toCollection(TreeSet::new))));

        assertThat(components)
                .as("read what the ability is, or what its event was, from the question's triggerRecord()")
                .isEqualTo(BESIDE_THE_RECORD.entrySet().stream().collect(Collectors.toMap(
                        entry -> entry.getKey().getSimpleName(), Map.Entry::getValue)));
    }

    private static Stream<Class<?>> nested(Class<?> type) {
        return Arrays.stream(type.getDeclaredClasses()).flatMap(inner -> Stream.concat(Stream.of(inner), nested(inner)));
    }

    private record Question(String name, BiFunction<UUID, StackEntry, PendingInteraction> about) {
        @Override
        public String toString() {
            return name;
        }
    }

    private static Stream<Question> questions() {
        return Stream.of(
                new Question("a target", (player, trigger) -> new PendingInteraction.PermanentChoice(player, List.of(),
                        List.of(player), new TriggerTargetChoice(trigger), "Choose a target.")),
                new Question("up to two targets", (player, trigger) -> new PendingInteraction.MultiPermanentChoice(
                        player, List.of(), List.of(player), 2, new TriggerTargets(new TriggerTargetChoice(trigger), 0),
                        "Choose targets.")),
                new Question("target cards in graveyards", (player, trigger) ->
                        new PendingInteraction.MultiGraveyardChoice(player, List.of(new Forest()), 1,
                                GameText.plain("Choose a card."), 0, null, null, null, trigger)),
                new Question("a mode", (player, trigger) -> new PendingInteraction.ColorChoice(player, null, null,
                        new TriggeredModalChoice(trigger), List.of("Draw a card"), "Choose one.")),
                new Question("a division", (player, trigger) -> new PendingInteraction.ColorChoice(player, null, null,
                        division(player, trigger), List.of("1", "2"), "Divide the counters.")),
                new Question("a number of a division", (player, trigger) ->
                        PendingInteraction.XValueChoice.forDistribution(player, 1, 2,
                                GameText.plain("Divide the counters."), "Grizzly Bears", division(player, trigger))));
    }

    private static CounterDistributionAssignment division(UUID player, StackEntry trigger) {
        return new CounterDistributionAssignment(new ParkedAbility(trigger), CounterType.PLUS_ONE_PLUS_ONE,
                List.of(player), 2, false);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("questions")
    @DisplayName("A permanent that leaves while its ability's question is open is recorded for the ability")
    void openQuestionLearnsHowAPermanentLastExisted(Question question) {
        leavesWhileAsked(question, true);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("questions")
    @DisplayName("A permanent that leaves while its ability's question is queued is recorded for the ability")
    void queuedQuestionLearnsHowAPermanentLastExisted(Question question) {
        leavesWhileAsked(question, false);
    }

    private void leavesWhileAsked(Question question, boolean open) {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        StackEntry trigger = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(), "ability",
                List.of(new DrawCardEffect(1)));
        trigger.setTriggeringPermanentId(bears.getId());
        trigger.setParkedAtStackDoor(true);
        PendingInteraction asked = question.about().apply(player1.getId(), trigger);
        if (open) {
            gd.interaction.beginInteraction(asked);
        } else {
            gd.queueInteraction(asked);
        }

        assertThat(gd.stackEntriesAndTriggerRecords()).anySatisfy(entry -> assertThat(entry).isSameAs(trigger));
        PermanentRemovalService removal = GameTestEngineContext.get().getBean(PermanentRemovalService.class);
        harness.inMutationScope(() -> removal.tryDestroyPermanent(gd, bears));

        assertThat(trigger.getLastKnownPermanentPowers()).containsEntry(bears.getId(), 5);
    }
}
