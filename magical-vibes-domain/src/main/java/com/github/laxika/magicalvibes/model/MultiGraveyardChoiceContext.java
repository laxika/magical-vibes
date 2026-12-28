package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What the cards of a {@link PendingInteraction.MultiGraveyardChoice} are chosen for, where that isn't told by the effect
 * resolving. Held by the choice itself, so it is gone once the choice is answered or given up.
 */
public sealed interface MultiGraveyardChoiceContext {

    /** The parked triggered ability the cards are targets of, {@code null} for any other choice. */
    default StackEntry triggerRecord() {
        return null;
    }

    /** The target cards of {@code triggerRecord}, a triggered ability going on the stack (CR 603.3d). */
    record TriggerTargets(StackEntry triggerRecord) implements MultiGraveyardChoiceContext {
    }

    /**
     * The choice of the target cards in graveyards of a spell whose cast stopped, before it paid anything, to ask for
     * them: one question for each of its target groups, asked in order, the cast then made again with what was chosen.
     *
     * @param spell     what was known of the spell as the cast stopped
     * @param questions its target groups, in the order of {@link GraveyardTargets#groups()}
     * @param cast      the cast to make again
     * @param chosen    the cards chosen for each group so far; the group after them is being asked for
     */
    record SpellTargets(GraveyardTargets spell, List<GraveyardTargets.TargetQuestion> questions,
                        GameData.SpellCastReplay cast, List<List<UUID>> chosen) implements MultiGraveyardChoiceContext {

        public SpellTargets {
            questions = List.copyOf(questions);
            chosen = List.copyOf(chosen);
        }

        /** The group being asked for. */
        public GraveyardTargets.TargetQuestion asked() {
            return questions.get(chosen.size());
        }

        /** This choice with {@code cardIds} chosen for the group being asked for. */
        public SpellTargets choosing(List<UUID> cardIds) {
            List<List<UUID>> all = new ArrayList<>(chosen);
            all.add(List.copyOf(cardIds));
            return new SpellTargets(spell, questions, cast, all);
        }
    }

    /**
     * A cast through the cast session waiting for the cards one of its costs takes, named for that cost's {@code key}:
     * the graveyard cards it exiles for delve when {@code step} is {@link CastStep#DELVE}, else the graveyard or hand
     * cards ({@code zone}) its costs step asks for an additional cost (CR 601.2b, 601.2h). The answer names them by
     * their places in that zone without the card cast, which is out of its zone as the cast pays (CR 601.2a). The cards
     * chosen must have at least {@code minimumCardTypes} card types among them (Nethergoyf's escape), 0 for no such
     * bound. {@code reduction} says how they make the cast's mana less, {@code null} when they don't.
     */
    record CastCostCards(GameData.SpellCastReplay cast, CostKey key, CastStep step, Zone zone, int minimumCardTypes,
                         CardCostReduction reduction) implements MultiGraveyardChoiceContext {
    }

    /**
     * An as-enters graveyard exile choice asked before the permanent enters: the paused {@code entryRequest}, the
     * +1/+1 counters it enters with per exiled card, and the counter types its controller chooses among for each
     * exiled card.
     */
    record AsEntersGraveyardExile(BattlefieldEntryRequest entryRequest, UUID controllerId, int countersPerCard,
                                  List<CounterType> counterTypes) implements MultiGraveyardChoiceContext {

        public AsEntersGraveyardExile {
            counterTypes = List.copyOf(counterTypes);
        }
    }

    /**
     * Ulamog's Despoiler's as-enters exile choice asked before it enters: the paused {@code entryRequest} and the
     * +1/+1 counters it enters with if two cards are put into graveyards.
     */
    record AsEntersOpponentExileToGraveyard(BattlefieldEntryRequest entryRequest, int counterCount)
            implements MultiGraveyardChoiceContext {
    }
}
