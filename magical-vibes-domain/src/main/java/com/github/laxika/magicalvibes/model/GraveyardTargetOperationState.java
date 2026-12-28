package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import java.util.List;
import java.util.UUID;

/** What the player choosing cards in graveyards chooses them for. */
@InCopies(InCopies.Treatment.COPIED)
public class GraveyardTargetOperationState {
    /**
     * The spell whose caster is choosing the cards in graveyards it targets (CR 601.2c); {@code null} when none is asked
     * for.
     */
    public SpellTargetChoice spellTargets;

    /**
     * The choice of the target cards in graveyards of a spell whose cast stopped, before it paid anything, to ask for
     * them: one question for each of its target groups, asked in order, the cast then made again with what was chosen.
     * Immutable, so a simulation copy shares it.
     *
     * @param spell     what was known of the spell as the cast stopped
     * @param questions its target groups, in the order of {@link SpellGraveyardTargets#groups()}
     * @param cast      the cast to make again
     * @param chosen    the cards chosen for each group so far; the group after them is being asked for
     */
    public record SpellTargetChoice(SpellGraveyardTargets spell, List<TargetQuestion> questions,
                                    GameData.SpellCastReplay cast, List<List<UUID>> chosen) {
        public SpellTargetChoice {
            questions = List.copyOf(questions);
            chosen = List.copyOf(chosen);
        }

        /** The group being asked for. */
        public TargetQuestion asked() {
            return questions.get(chosen.size());
        }

        /** This choice with {@code cardIds} chosen for the group being asked for. */
        public SpellTargetChoice choosing(List<UUID> cardIds) {
            List<List<UUID>> all = new ArrayList<>(chosen);
            all.add(List.copyOf(cardIds));
            return new SpellTargetChoice(spell, questions, cast, all);
        }
    }

    /**
     * One target group of a spell as its caster chooses for it.
     *
     * @param group         the group
     * @param cards         the cards it may take
     * @param min           the fewest of them it takes
     * @param max           the most of them it may take, however many there are
     * @param mostManaValue the most their mana values may add up to, or {@code null} for no cap
     */
    public record TargetQuestion(CardSubject.TargetGraveyardCards group, List<Card> cards, int min, int max,
                                 Integer mostManaValue) {
        public TargetQuestion {
            cards = List.copyOf(cards);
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
    public record CastCostCards(GameData.SpellCastReplay cast, CostKey key, CastStep step, Zone zone,
                                int minimumCardTypes, CardCostReduction reduction) {
    }

    /**
     * The cast that stopped before paying anything to ask which cards one of its costs takes: the graveyard cards it
     * exiles for delve (CR 702.66a), or those an additional cost exiles or discards (CR 601.2b); the answer makes it
     * again with them named. Null otherwise.
     */
    public CastCostCards castCostCards;
    /**
     * As-enters graveyard exile choice. When set,
     * {@code GraveyardChoiceHandlerService.handleMultipleCardsChosen} exiles the chosen cards
     * tracked with the entering permanent and then resumes the entry by running its ETB triggers,
     * instead of pushing a new stack entry. Set by
     * {@code BattlefieldEntryService.handleCreatureEnteredBattlefield}.
     */
    public AsEntersGraveyardExileContext asEntersExile;
    /** As-enters choice that moves two opponent-owned exiled cards to their owners' graveyards. */
    public AsEntersOpponentExileToGraveyardContext asEntersOpponentExileToGraveyard;

    /**
     * An as-enters graveyard exile choice asked before the permanent enters: the paused {@code entryRequest}, the
     * +1/+1 counters it enters with per exiled card, and the counter types its controller chooses among for each
     * exiled card.
     */
    public record AsEntersGraveyardExileContext(BattlefieldEntryRequest entryRequest, UUID controllerId,
                                                int countersPerCard, List<CounterType> counterTypes) {
        public AsEntersGraveyardExileContext {
            counterTypes = List.copyOf(counterTypes);
        }
    }

    /**
     * Ulamog's Despoiler's as-enters exile choice asked before it enters: the paused {@code entryRequest} and the
     * +1/+1 counters it enters with if two cards are put into graveyards.
     */
    public record AsEntersOpponentExileToGraveyardContext(BattlefieldEntryRequest entryRequest, UUID controllerId,
                                                           int counterCount) {}
}
