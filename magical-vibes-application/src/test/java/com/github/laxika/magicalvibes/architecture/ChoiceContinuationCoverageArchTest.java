package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardOrderContext;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.service.input.choice.CardChoiceContinuation;
import com.github.laxika.magicalvibes.service.input.choice.CardOrderContinuation;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuation;
import com.github.laxika.magicalvibes.service.input.choice.ListChoiceContinuation;
import com.github.laxika.magicalvibes.service.input.choice.MultiPermanentChoiceContinuation;
import com.github.laxika.magicalvibes.service.input.choice.PermanentChoiceContinuation;
import com.github.laxika.magicalvibes.service.input.choice.YesNoChoiceContinuation;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every answer to a list, permanent or multi-permanent choice goes through its context's choice continuation
 * ({@code ChoiceContinuationRegistry}); {@code ChoiceHandlerService}, {@code PermanentChoiceHandlerService} and
 * {@code MultiPermanentChoiceHandlerService} have no other path. So each record the sealed {@link ChoiceContext},
 * {@link PermanentChoiceContext} and {@link MultiPermanentChoiceContext} permit must have exactly one continuation of
 * its kind in the engine's Spring context: none would leave its prompt unanswerable, two would make the answer's
 * meaning depend on registration order.
 */
@DisplayName("Choice continuation coverage")
class ChoiceContinuationCoverageArchTest {

    @Test
    @DisplayName("Every list choice context has exactly one choice continuation")
    void everyChoiceContextHasExactlyOneContinuation() {
        Collection<ChoiceContinuation> continuations =
                GameTestEngineContext.get().getBeansOfType(ChoiceContinuation.class).values();
        List<? extends ChoiceContinuation<?, ?>> listContinuations = continuations.stream()
                .filter(ListChoiceContinuation.class::isInstance)
                .map(continuation -> (ChoiceContinuation<?, ?>) continuation)
                .toList();

        Map<String, Long> wrongCounts = new TreeMap<>();
        for (Class<?> context : ChoiceContext.class.getPermittedSubclasses()) {
            long count = listContinuations.stream()
                    .filter(continuation -> continuation.contextTypes().contains(context))
                    .count();
            if (count != 1) {
                wrongCounts.put(context.getSimpleName(), count);
            }
        }

        assertThat(wrongCounts).as("ChoiceContext records without exactly one list continuation").isEmpty();
    }

    @Test
    @DisplayName("A list choice continuation names only list choice contexts")
    void listContinuationsNameOnlyChoiceContexts() {
        List<Class<?>> permitted = Arrays.asList(ChoiceContext.class.getPermittedSubclasses());
        List<String> strays = GameTestEngineContext.get().getBeansOfType(ChoiceContinuation.class).values().stream()
                .filter(ListChoiceContinuation.class::isInstance)
                .flatMap(continuation -> ((ChoiceContinuation<?, ?>) continuation).contextTypes().stream()
                        .filter(type -> !permitted.contains(type))
                        .map(type -> continuation.getClass().getSimpleName() + " -> " + type.getName()))
                .toList();

        assertThat(strays).isEmpty();
    }

    /**
     * Permanent choice records that are never the context of an answered prompt: they wait in a trigger queue and the
     * stack door begins its own prompts from them.
     */
    private static final Set<Class<?>> QUEUE_ONLY_PERMANENT_CONTEXTS = Set.of(
            PermanentChoiceContext.SagaChapterGraveyardTarget.class,
            PermanentChoiceContext.SpellGraveyardTargetTrigger.class,
            PermanentChoiceContext.TriggeredModalTrigger.class);

    @Test
    @DisplayName("Every permanent choice context but the queue-only ones has exactly one choice continuation")
    void everyPermanentChoiceContextHasExactlyOneContinuation() {
        List<? extends ChoiceContinuation<?, ?>> permanentContinuations = continuationsOfKind(
                PermanentChoiceContinuation.class);

        Map<String, Long> wrongCounts = new TreeMap<>();
        for (Class<?> context : PermanentChoiceContext.class.getPermittedSubclasses()) {
            long count = permanentContinuations.stream()
                    .filter(continuation -> continuation.contextTypes().contains(context))
                    .count();
            long expected = QUEUE_ONLY_PERMANENT_CONTEXTS.contains(context) ? 0 : 1;
            if (count != expected) {
                wrongCounts.put(context.getSimpleName(), count);
            }
        }

        assertThat(wrongCounts).as("PermanentChoiceContext records without the expected number of continuations")
                .isEmpty();
    }

    @Test
    @DisplayName("A permanent choice continuation names only permanent choice contexts")
    void permanentContinuationsNameOnlyPermanentChoiceContexts() {
        List<Class<?>> permitted = Arrays.asList(PermanentChoiceContext.class.getPermittedSubclasses());
        List<String> strays = continuationsOfKind(PermanentChoiceContinuation.class).stream()
                .flatMap(continuation -> continuation.contextTypes().stream()
                        .filter(type -> !permitted.contains(type))
                        .map(type -> continuation.getClass().getSimpleName() + " -> " + type.getName()))
                .toList();

        assertThat(strays).isEmpty();
    }

    @Test
    @DisplayName("Every multi-permanent choice context has exactly one choice continuation")
    void everyMultiPermanentChoiceContextHasExactlyOneContinuation() {
        List<? extends ChoiceContinuation<?, ?>> multiPermanentContinuations = continuationsOfKind(
                MultiPermanentChoiceContinuation.class);

        Map<String, Long> wrongCounts = new TreeMap<>();
        for (Class<?> context : MultiPermanentChoiceContext.class.getPermittedSubclasses()) {
            long count = multiPermanentContinuations.stream()
                    .filter(continuation -> continuation.contextTypes().contains(context))
                    .count();
            if (count != 1) {
                wrongCounts.put(context.getSimpleName(), count);
            }
        }

        assertThat(wrongCounts).as("MultiPermanentChoiceContext records without exactly one continuation").isEmpty();
    }

    @Test
    @DisplayName("A multi-permanent choice continuation names only multi-permanent choice contexts")
    void multiPermanentContinuationsNameOnlyMultiPermanentChoiceContexts() {
        List<Class<?>> permitted = Arrays.asList(MultiPermanentChoiceContext.class.getPermittedSubclasses());
        List<String> strays = continuationsOfKind(MultiPermanentChoiceContinuation.class).stream()
                .flatMap(continuation -> continuation.contextTypes().stream()
                        .filter(type -> !permitted.contains(type))
                        .map(type -> continuation.getClass().getSimpleName() + " -> " + type.getName()))
                .toList();

        assertThat(strays).isEmpty();
    }

    @Test
    @DisplayName("Every yes/no, card and card order context has exactly one choice continuation, which names no other kind")
    void everyYesNoCardAndCardOrderContextHasExactlyOneContinuation() {
        assertThat(contextsAnsweredBy(YesNoChoiceContinuation.class))
                .containsExactlyInAnyOrder(YesNoContext.class.getPermittedSubclasses());
        assertThat(contextsAnsweredBy(CardChoiceContinuation.class))
                .containsExactlyInAnyOrder(CardChoiceContext.class.getPermittedSubclasses());
        assertThat(contextsAnsweredBy(CardOrderContinuation.class))
                .containsExactlyInAnyOrder(CardOrderContext.class.getPermittedSubclasses());
    }

    private static List<Class<?>> contextsAnsweredBy(Class<?> kind) {
        List<Class<?>> contexts = new ArrayList<>();
        continuationsOfKind(kind).forEach(continuation -> contexts.addAll(continuation.contextTypes()));
        return contexts;
    }

    private static List<? extends ChoiceContinuation<?, ?>> continuationsOfKind(Class<?> kind) {
        return GameTestEngineContext.get().getBeansOfType(ChoiceContinuation.class).values().stream()
                .filter(kind::isInstance)
                .map(continuation -> (ChoiceContinuation<?, ?>) continuation)
                .toList();
    }
}
