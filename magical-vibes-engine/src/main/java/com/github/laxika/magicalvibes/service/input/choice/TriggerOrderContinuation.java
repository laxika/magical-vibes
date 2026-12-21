package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A player puts the objects they put on the stack at the same time (their triggered abilities, or copies of a
 * spell) there in the order they choose, one pick at a time: each pick asks for the next until one object is left,
 * then the stack is reordered to match.
 */
@Component
@RequiredArgsConstructor
public class TriggerOrderContinuation implements ListChoiceContinuation<ChoiceContext.TriggerOrder> {

    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Set<Class<? extends ChoiceContext.TriggerOrder>> contextTypes() {
        return Set.of(ChoiceContext.TriggerOrder.class);
    }

    /** Ends with nothing while the next pick is asked; once the order is complete, as the default does. */
    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.TriggerOrder order, ListAnswer answer) {
        int index = answer.index();
        List<UUID> remaining = new ArrayList<>(order.remainingIds());
        List<UUID> ordered = new ArrayList<>(order.orderedIds());
        ordered.add(remaining.remove(index));
        // The options the prompt was opened with (a trigger's, or a spell copy's with its target), renumbered.
        List<ChoiceOption> rest = new ArrayList<>(answer.choice().choices());
        rest.remove(index);
        if (remaining.size() > 1) {
            List<ChoiceOption> options = IntStream.range(0, remaining.size())
                    .mapToObj(i -> renumberedTriggerOption(rest.get(i), i + 1)).toList();
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    player.getId(), null, null,
                    new ChoiceContext.TriggerOrder(remaining, ordered), options,
                    GameText.plain("Choose the next object to put on the stack.")));
            return Epilogue.NONE;
        }
        ordered.addAll(remaining);
        Map<UUID, StackEntry> entries = gameData.stack.stream()
                .filter(entry -> ordered.contains(entry.getTargetableId()))
                .collect(Collectors.toMap(StackEntry::getTargetableId, entry -> entry));
        int stackIndex = 0;
        for (int i = 0; i < gameData.stack.size(); i++) {
            if (entries.containsKey(gameData.stack.get(i).getTargetableId())) {
                gameData.stack.set(i, entries.get(ordered.get(stackIndex++)));
            }
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /**
     * A trigger-order option ("2: Name ...") numbered {@code number} instead. An option that reads as its key is
     * renumbered as plain text; one that names an object keeps its key and references.
     */
    static ChoiceOption renumberedTriggerOption(ChoiceOption option, int number) {
        List<GameText.Segment> segments = new ArrayList<>(option.label().segments());
        if (!segments.isEmpty() && segments.getFirst() instanceof GameText.Plain first
                && first.value().contains(": ")) {
            segments.set(0, new GameText.Plain(number + ": " + first.value().substring(first.value().indexOf(": ") + 2)));
        }
        GameText label = new GameText(segments);
        return option.readsAsKey() ? ChoiceOption.plain(label.renderPublic()) : new ChoiceOption(option.key(), label);
    }
}
