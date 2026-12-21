package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuation;
import com.github.laxika.magicalvibes.service.input.choice.ListChoiceContinuation;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every answer to a list choice goes through its context's choice continuation
 * ({@code ChoiceContinuationRegistry}); {@code ChoiceHandlerService} has no other path. So each record the sealed
 * {@link ChoiceContext} permits must have exactly one continuation in the engine's Spring context: none would leave
 * its prompt unanswerable, two would make the answer's meaning depend on registration order.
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
}
