package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * The payment actions of the costs paid with graveyard cards and exiled cards, shared by their {@link CostHandler}s:
 * which graveyard cards could pay, exiling them or putting them on the bottom of their owners' libraries, and putting
 * an exiled card into its owner's graveyard.
 *
 * <p>The cards of one payment leave their graveyards together, as one graveyard-leave batch, so a "whenever one or more
 * cards leave your graveyard" ability triggers once (CR 603.2c, 603.10a). A card exiled to pay the cost of a
 * permanent's activated ability is exiled with that permanent, and one a spell's delve or "exile any number" cost exiles
 * with the spell, so the linked "cards exiled with this" finds it (CR 607.2a: Kylox's Voltstrider, Gorex, Murktide
 * Regent); the spell's other graveyard costs (escape, flashback, splice, exile N or X) link nothing, nor does a resolving
 * effect's cost or an ability activated from a graveyard, which has no permanent to be exiled with.
 */
@Component
public class GraveyardCardPaymentSupport {

    private final GraveyardService graveyardService;
    private final ExileService exileService;
    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;

    public GraveyardCardPaymentSupport(GraveyardService graveyardService, ExileService exileService,
                                       GameLogService gameLogService,
                                       PredicateEvaluationService predicateEvaluationService) {
        this.graveyardService = graveyardService;
        this.exileService = exileService;
        this.gameLogService = gameLogService;
        this.predicateEvaluationService = predicateEvaluationService;
    }

    /**
     * The cards of {@code ownerId}'s graveyard that could pay a cost, in graveyard order: never the spell being cast (it
     * leaves the graveyard before its costs are paid, CR 601.2a), and only those matching {@code predicate}
     * ({@code null}: any card), judged with the cost's source as "this" ("another" excludes it).
     */
    public List<Card> graveyardCards(CostContext context, UUID ownerId, CardPredicate predicate) {
        List<Card> graveyard = context.gameData().playerGraveyards.getOrDefault(ownerId, List.of());
        UUID sourceCardId = context.source() == null ? null : context.source().getId();
        List<Card> cards = new ArrayList<>();
        for (Card card : graveyard) {
            if (context.purpose() == CostPurpose.SPELL_CAST && card.getId().equals(sourceCardId)) {
                continue;
            }
            if (predicate == null || predicateEvaluationService.matchesCardPredicate(
                    card, predicate, sourceCardId, context.gameData(), ownerId)) {
                cards.add(card);
            }
        }
        return cards;
    }

    /**
     * Exiles {@code cards} from their graveyards as one graveyard-leave batch, each exiled with the cost's spell or
     * permanent where it has one, and logs each ("P exiles C from their graveyard to cast S."). Returns the cards.
     */
    public List<Card> exile(CostContext context, List<Card> cards) {
        return exile(context, cards, context::endLogLine);
    }

    /**
     * As {@link #exile(CostContext, List)}, each card's log line ("P exiles C from their graveyard") ended by
     * {@code logEnd}, for a cost whose line names what it pays for in its own words ("for delve on S.").
     */
    public List<Card> exile(CostContext context, List<Card> cards, UnaryOperator<GameLog.Builder> logEnd) {
        return exile(context, cards, logEnd, false);
    }

    /**
     * As {@link #exile(CostContext, List, UnaryOperator)}, for a spell's cost whose cards its own "exiled with" ability
     * reads (delve, Gorex's "exile any number"): each card is exiled linked to the spell's card, a link that
     * moves onto the permanent it becomes (CR 607.2a).
     */
    public List<Card> exileLinkedToSpell(CostContext context, List<Card> cards,
                                         UnaryOperator<GameLog.Builder> logEnd) {
        return exile(context, cards, logEnd, true);
    }

    private List<Card> exile(CostContext context, List<Card> cards, UnaryOperator<GameLog.Builder> logEnd,
                             boolean linkedToSpell) {
        if (cards.isEmpty()) {
            return List.of();
        }
        GameData gameData = context.gameData();
        Map<Card, UUID> owners = ownersOf(gameData, cards);
        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            removeFromGraveyards(gameData, owners);
            groupByOwner(owners).forEach((ownerId, leaving) ->
                    graveyardService.notifyCardsExiledFromGraveyard(gameData, ownerId, leaving));
            for (Card card : cards) {
                exileLinked(context, owners.get(card), card, linkedToSpell);
            }
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }
        for (Card card : cards) {
            gameLogService.append(gameData, logEnd.apply(GameLog.builder()
                    .text(context.payer().getUsername() + " exiles ")
                    .card(card)
                    .text(" from " + graveyardWords(context, owners.get(card)))).build());
        }
        return List.copyOf(cards);
    }

    /**
     * Puts {@code cards} from their graveyards on the bottom of their owners' libraries, in that order, as one
     * graveyard-leave batch, and logs each. Returns the cards.
     */
    public List<Card> putOnBottomOfLibrary(CostContext context, List<Card> cards) {
        if (cards.isEmpty()) {
            return List.of();
        }
        GameData gameData = context.gameData();
        Map<Card, UUID> owners = ownersOf(gameData, cards);
        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            removeFromGraveyards(gameData, owners);
            for (Card card : cards) {
                graveyardService.notifyCardLeftGraveyard(gameData, owners.get(card), card);
                gameData.playerDecks.get(owners.get(card)).addLast(card);
            }
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }
        for (Card card : cards) {
            boolean own = context.payerId().equals(owners.get(card));
            gameLogService.append(gameData, context.endLogLine(GameLog.builder()
                    .text(context.payer().getUsername() + " puts ")
                    .card(card)
                    .text(own ? " on the bottom of their library" : " on the bottom of its owner's library")).build());
        }
        return List.copyOf(cards);
    }

    /** Puts {@code exiled} into its owner's graveyard from exile and logs it. Returns its card. */
    public Card putExiledCardIntoGraveyard(CostContext context, ExiledCardEntry exiled) {
        GameData gameData = context.gameData();
        if (!gameData.removeFromExile(exiled.card().getId())) {
            throw new IllegalStateException("Card is no longer in exile");
        }
        graveyardService.addCardToGraveyard(gameData, exiled.ownerId(), exiled.card(), Zone.EXILE);
        gameLogService.append(gameData, context.endLogLine(GameLog.builder()
                .text(context.payer().getUsername() + " puts ")
                .card(exiled.card())
                .text(" into its owner's graveyard")).build());
        return exiled.card();
    }

    private void exileLinked(CostContext context, UUID ownerId, Card card, boolean linkedToSpell) {
        GameData gameData = context.gameData();
        if (context.purpose() == CostPurpose.SPELL_CAST) {
            if (linkedToSpell && context.source() != null) {
                // Linked to the spell's card: the link moves onto the permanent it becomes.
                gameData.addToExile(ownerId, card, context.source().getId());
            } else {
                exileService.exileCard(gameData, ownerId, card);
            }
        } else if (context.purpose() == CostPurpose.ACTIVATION && context.sourcePermanentId() != null) {
            exileService.exileCard(gameData, ownerId, card, context.sourcePermanentId());
        } else {
            exileService.exileCard(gameData, ownerId, card);
        }
    }

    private Map<Card, UUID> ownersOf(GameData gameData, List<Card> cards) {
        Map<Card, UUID> owners = new LinkedHashMap<>();
        for (Card card : cards) {
            UUID ownerId = graveyardOwnerOf(gameData, card);
            if (ownerId == null || owners.put(card, ownerId) != null) {
                throw new IllegalStateException(card.getName() + " is not in a graveyard to pay the cost");
            }
        }
        return owners;
    }

    private static void removeFromGraveyards(GameData gameData, Map<Card, UUID> owners) {
        groupByOwner(owners).forEach((ownerId, leaving) -> {
            List<Card> graveyard = gameData.playerGraveyards.get(ownerId);
            graveyard.removeIf(held -> leaving.stream().anyMatch(card -> card == held));
        });
    }

    private static Map<UUID, List<Card>> groupByOwner(Map<Card, UUID> owners) {
        Map<UUID, List<Card>> byOwner = new LinkedHashMap<>();
        owners.forEach((card, ownerId) -> byOwner.computeIfAbsent(ownerId, id -> new ArrayList<>()).add(card));
        return byOwner;
    }

    private String graveyardWords(CostContext context, UUID ownerId) {
        if (context.payerId().equals(ownerId)) {
            return "their graveyard";
        }
        String owner = context.gameData().playerIdToName.get(ownerId);
        return owner == null ? "a graveyard" : owner + "'s graveyard";
    }

    /** The player whose graveyard holds {@code card} (this very object), or {@code null} when none does. */
    public static UUID graveyardOwnerOf(GameData gameData, Card card) {
        for (Map.Entry<UUID, List<Card>> graveyard : gameData.playerGraveyards.entrySet()) {
            if (graveyard.getValue().stream().anyMatch(held -> held == card)) {
                return graveyard.getKey();
            }
        }
        return null;
    }
}
