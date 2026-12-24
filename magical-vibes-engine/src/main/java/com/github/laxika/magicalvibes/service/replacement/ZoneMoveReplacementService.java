package com.github.laxika.magicalvibes.service.replacement;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.model.replacement.MoveRider;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.replacement.ZoneMoveEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * What becomes of a card or permanent that changes zones once replacement effects have changed where it goes. Every
 * step of CR 616.1 for one object is one player's choice, so choosing an order of its replacements is choosing one of
 * the outcomes they can lead to: a move with one outcome is made without a question, and one with several is one
 * question.
 */
@Service
public class ZoneMoveReplacementService {

    private final ReplacementOrderService replacementOrderService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    public ZoneMoveReplacementService(ReplacementOrderService replacementOrderService,
                                      @Lazy InteractionHandlerRegistry interactionHandlerRegistry) {
        this.replacementOrderService = replacementOrderService;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
    }

    /**
     * Every distinct outcome of {@code event}, never empty: the ones that keep the card in a hand or library first,
     * then a plain exile, then the exiles that do more, then the move as it was. Changes nothing.
     */
    public List<MoveOutcome> outcomes(GameData gameData, ZoneMoveEvent event) {
        List<MoveOutcome> outcomes = new ArrayList<>();
        for (Map.Entry<ZoneMoveEvent, List<ReplacementOption>> outcome
                : replacementOrderService.possibleOutcomesWithEffects(gameData, event).entrySet()) {
            outcomes.add(new MoveOutcome("", label(outcome.getKey(), outcome.getValue()),
                    outcome.getKey().destination(), outcome.getKey().riders()));
        }
        outcomes.sort(Comparator.comparingInt(ZoneMoveReplacementService::rank));
        List<MoveOutcome> keyed = new ArrayList<>(outcomes.size());
        Map<GameText, Integer> seen = new HashMap<>();
        for (MoveOutcome outcome : outcomes) {
            int count = seen.merge(outcome.label(), 1, Integer::sum);
            GameText label = count == 1 ? outcome.label()
                    : GameText.builder().append(outcome.label()).text(" (" + count + ")").build();
            keyed.add(new MoveOutcome(String.valueOf(keyed.size()), label, outcome.destination(),
                    outcome.riders()));
        }
        return keyed;
    }

    /** The last effect decides where the object ends up; an earlier one is named too when what it added still happens. */
    private static GameText label(ZoneMoveEvent outcome, List<ReplacementOption> applied) {
        if (applied.isEmpty()) {
            return GameText.empty();
        }
        if (applied.size() == 1 || outcome.riders().isEmpty()) {
            return applied.getLast().label();
        }
        GameText.Builder label = GameText.builder();
        for (int i = 0; i < applied.size(); i++) {
            label.text(i == 0 ? "" : ", then: ").append(applied.get(i).label());
        }
        return label.build();
    }

    private static int rank(MoveOutcome outcome) {
        return switch (outcome.destination()) {
            case Destination.Hand ignored -> 0;
            case Destination.Library library -> switch (library.position()) {
                case FROM_TOP -> 1;
                case ANYWHERE -> 2;
                case BOTTOM -> 3;
            };
            case Destination.Exile exile -> exile.exiledWithId() == null && outcome.riders().isEmpty() ? 4 : 5;
            default -> 6;
        };
    }

    /**
     * Asks {@code chooserId} which of {@code outcomes} happens, after a prompt already open. One a mana ability
     * activated during a payment prompt asks nests in front of that prompt (CR 605.3a).
     */
    public void ask(GameData gameData, UUID chooserId, UUID permanentId, ChoiceContext.ZoneMoveChoice context,
                    GameText prompt) {
        PendingInteraction.ColorChoice choice = new PendingInteraction.ColorChoice(chooserId, permanentId, null,
                context, context.options(), prompt);
        if (gameData.interaction.isAwaitingInput() && !gameData.interaction.nestsNewPrompt()) {
            gameData.queueInteraction(choice);
        } else {
            interactionHandlerRegistry.begin(gameData, choice);
        }
    }

    /** The public log line of {@code card} going where {@code outcome} sent it instead of to {@code intended}. */
    public static GameLogEntry logLine(Card card, Zone intended, MoveOutcome outcome) {
        String done = switch (outcome.destination()) {
            case Destination.Exile ignored -> "exiled";
            case Destination.Hand ignored -> "returned to its owner's hand";
            case Destination.Library library -> switch (library.position()) {
                case FROM_TOP -> "put on top of its owner's library";
                case BOTTOM -> "put on the bottom of its owner's library";
                case ANYWHERE -> "shuffled into its owner's library";
            };
            case Destination.CommandZone ignored -> "put into the command zone";
            default -> throw new IllegalArgumentException("Nothing is put there instead: " + outcome.destination());
        };
        for (MoveRider.Counters counters : outcome.riders(MoveRider.Counters.class)) {
            String kind = counters.type().name().toLowerCase(Locale.ROOT);
            done += counters.count() == 1 ? " with a " + kind + " counter"
                    : " with " + counters.count() + " " + kind + " counters";
        }
        if (!outcome.riders(MoveRider.Rebound.class).isEmpty()) {
            done += " with rebound";
        }
        if (!outcome.riders(MoveRider.Plotted.class).isEmpty()) {
            done += " and becomes plotted";
        }
        if (!outcome.riders(MoveRider.Revealed.class).isEmpty()) {
            done = "revealed and " + done;
        }
        return GameLog.cardThen(card, " is " + done + " instead of " + switch (intended) {
            case GRAVEYARD -> "being put into a graveyard";
            case HAND -> "returning to hand";
            case LIBRARY -> "going to the library";
            case COMMAND -> "going to the command zone";
            case STACK -> "being put on the stack";
            case OUTSIDE_GAME -> "leaving the game";
            default -> throw new IllegalArgumentException("Nothing replaces a move to " + intended);
        } + ".");
    }
}
