package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DepartureResult;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.condition.CardsStillInZone;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.ResolutionCondition;
import com.github.laxika.magicalvibes.model.condition.SacrificedCardMatches;
import com.github.laxika.magicalvibes.model.condition.VoteResult;
import com.github.laxika.magicalvibes.model.condition.WonClash;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;

/** Judges each {@link ResolutionCondition}, a condition about what an earlier step or a cost did. */
@RequiredArgsConstructor
final class ResolutionConditionEvaluator {

    private final ConditionEvaluationService conditions;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;

    boolean isMet(GameData gameData, ResolutionCondition condition, ConditionContext ctx) {
        return switch (condition) {
            case VoteResult c -> voteResult(ctx.resolutionResults().outcome(StepKind.VOTE), c);
            case HappenedThisWay c -> c.died()
                    ? diedThisWay(gameData, ctx, c)
                    : c.shared() != null
                    ? twoCardsShareTypes(gameData, ctx, c)
                    : c.player() != null
                    ? recordedPlayerMatches(ctx, c)
                    : c.kind() == StepKind.REVEAL && c.cardFilter() != null
                    ? revealedCardMatches(gameData, ctx, c)
                    : c.kind() == StepKind.SEARCH && c.cardFilter() != null
                    ? searchedCardMatches(gameData, ctx, c)
                    : c.cardFilter() != null
                    // An exiled permanent is judged as the card it became (Deicide's ruling: the card in exile).
                    ? Stream.concat(ctx.resolutionResults().outcome(c.kind()).objectIds().stream(),
                            ctx.resolutionResults().outcome(c.kind()).movedCards().stream().map(MovedCard::cardId))
                    .map(id -> gameQueryService.findCardById(gameData, id))
                    .anyMatch(card -> card != null && predicateEvaluationService.matchesCardPredicate(
                            card, c.cardFilter(), ctx.sourceCard() == null ? null : ctx.sourceCard().getId(),
                            gameData, gameData.ownerOf(card)))
                    : c.filter() == null
                    ? ctx.resolutionResults().outcome(c.kind()).amount() >= minimumOf(gameData, c, ctx)
                    : ctx.resolutionResults().outcome(c.kind()).objectIds().stream()
                    .map(id -> c.kind() == StepKind.SACRIFICE || c.kind() == StepKind.DESTROY
                            || c.kind() == StepKind.RETURN || c.kind() == StepKind.EXILE
                            ? permanentOrLastKnown(gameData, id) : gameQueryService.findPermanentById(gameData, id))
                    .anyMatch(permanent -> permanent != null
                            && conditions.matchesPermanent(gameData, permanent, c.filter(), ctx));
            case CardsStillInZone c -> cardsStillInZone(gameData, ctx, c);
            case SacrificedCardMatches c -> sacrificedPermanentMatches(gameData, ctx, c);
            case WonClash ignored ->
                    ctx.controllerId() != null
                            && gameData.lastClashWonByController.getOrDefault(ctx.controllerId(), false);
        };
    }

    /**
     * {@code filter} with its amounts read as the condition is judged ("if that card's mana value is less than or equal
     * to the sacrificed artifact's mana value", {@code CardManaValueAtMostAmountPredicate}).
     */
    private CardPredicate boundCardFilter(GameData gameData, ConditionContext ctx, CardPredicate filter) {
        return amountEvaluationService.bindAmounts(gameData, filter, conditions.amountContext(gameData, ctx, null));
    }

    /**
     * The least amount a {@link HappenedThisWay} needs: its counted minimum read as the condition is judged ("sacrifice
     * that many", the entry's event value), else its written one.
     */
    private int minimumOf(GameData gameData, HappenedThisWay happened, ConditionContext ctx) {
        return happened.minimumAmount() == null ? happened.minimum()
                : amountEvaluationService.evaluate(gameData, happened.minimumAmount(),
                conditions.amountContext(gameData, ctx, null));
    }

    /**
     * {@link VoteResult}: the option's votes in the entry's most recent vote against each other option's. The vote is
     * tied when more than one option got the most votes (Plea for Power's ruling); no vote cast at all fails.
     */
    private static boolean voteResult(StepOutcome vote, VoteResult condition) {
        if (vote.votes().isEmpty()) {
            return false;
        }
        Map<String, Integer> tally = new HashMap<>();
        vote.votes().forEach(cast -> tally.merge(cast.choice(), 1, Integer::sum));
        int mine = tally.getOrDefault(condition.option(), 0);
        int most = Collections.max(tally.values());
        long withMost = tally.values().stream().filter(count -> count == most).count();
        boolean moreVotes = mine == most && withMost == 1;
        return switch (condition.reading()) {
            case MORE_VOTES -> moreVotes;
            case MORE_VOTES_OR_TIED -> moreVotes || withMost > 1;
            case ANY_VOTES -> mine > 0;
        };
    }

    /**
     * A card the most recent library search found matches the condition's card filter, judged as it is now wherever the
     * search put it (on the battlefield as its card), with the resolving entry's X ("less than the sacrificed
     * permanent's mana value").
     */
    private boolean searchedCardMatches(GameData gameData, ConditionContext ctx, HappenedThisWay condition) {
        CardPredicate filter = boundCardFilter(gameData, ctx, condition.cardFilter());
        return ctx.resolutionResults().outcome(StepKind.SEARCH).objectIds().stream().anyMatch(id -> {
            Card card = gameQueryService.findCardById(gameData, id);
            return card != null && predicateEvaluationService.matchesCardPredicate(card, filter,
                    ctx.sourceCard() == null ? null : ctx.sourceCard().getId(), gameData, gameData.ownerOf(card),
                    ctx.sourcePermanentId(), null, ctx.xValue(), ctx.sourcePermanent());
        });
    }

    /**
     * "If that creature dies this way": a permanent the condition's destroy or sacrifice step removed was put into a
     * graveyard from the battlefield (CR 700.4), a token included, matching the filter as it last existed (CR 608.2h).
     */
    private boolean diedThisWay(GameData gameData, ConditionContext ctx, HappenedThisWay condition) {
        boolean sacrifice = condition.kind() == StepKind.SACRIFICE;
        Set<UUID> recorded = new HashSet<>(ctx.resolutionResults().outcome(condition.kind()).objectIds());
        for (DepartureResult result : ctx.resolutionResults().departures(condition.kind())) {
            if (!(sacrifice ? result.sacrificed() : result.destroyed()) || !recorded.contains(result.permanentId())) {
                continue;
            }
            Permanent lastKnown = permanentOrLastKnown(gameData, result.permanentId());
            if (!result.died(lastKnown != null && lastKnown.getCard().isToken())) {
                continue;
            }
            if (condition.filter() == null
                    || lastKnown != null && conditions.matchesPermanent(gameData, lastKnown, condition.filter(), ctx)) {
                return true;
            }
        }
        return false;
    }

    /**
     * "If two cards that share a card type are discarded this way", "if two cards that share all their card types were
     * milled this way": two of the cards the step recorded, as each is now wherever it went, share a card type or have
     * exactly the same card types; supertypes and subtypes don't count.
     */
    private boolean twoCardsShareTypes(GameData gameData, ConditionContext ctx, HappenedThisWay condition) {
        StepOutcome outcome = ctx.resolutionResults().outcome(condition.kind());
        List<Set<CardType>> typeSets = Stream.concat(outcome.objectIds().stream(),
                        outcome.movedCards().stream().map(MovedCard::cardId))
                .distinct()
                .map(id -> gameQueryService.findCardById(gameData, id))
                .filter(Objects::nonNull)
                .map(card -> gameQueryService.getCardTypes(card, gameData, card.getOwnerId()))
                .toList();
        for (int i = 0; i < typeSets.size(); i++) {
            for (int j = i + 1; j < typeSets.size(); j++) {
                Set<CardType> first = typeSets.get(i);
                Set<CardType> second = typeSets.get(j);
                boolean shares = condition.shared() == HappenedThisWay.SharedTypes.ALL_CARD_TYPES
                        ? first.equals(second)
                        : first.stream().anyMatch(second::contains);
                if (shares) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * A player the most recent step of the condition's kind recorded has the condition's relation to the controller
     * ("if a player is dealt damage this way", "if you win the bidding").
     */
    private static boolean recordedPlayerMatches(ConditionContext ctx, HappenedThisWay condition) {
        return ctx.resolutionResults().outcome(condition.kind()).playerIds().stream().anyMatch(playerId ->
                switch (condition.player()) {
                    case ANY -> true;
                    case SELF -> playerId.equals(ctx.controllerId());
                    case OPPONENT -> ctx.controllerId() != null && !playerId.equals(ctx.controllerId());
                });
    }

    /** "If it's a land card": one of the cards the reveal step showed matches, judged as it is now where it is. */
    private boolean revealedCardMatches(GameData gameData, ConditionContext ctx, HappenedThisWay condition) {
        return ctx.resolutionResults().outcome(StepKind.REVEAL).movedCards().stream().anyMatch(shown -> {
            Card card = gameQueryService.findCardById(gameData, shown.cardId());
            return card != null && predicateEvaluationService.matchesCardPredicate(card, condition.cardFilter(),
                    ctx.sourceCard() == null ? null : ctx.sourceCard().getId(), gameData, shown.ownerId(),
                    ctx.sourcePermanentId(), null, ctx.xValue(), ctx.sourcePermanent());
        });
    }

    /**
     * "If the sacrificed permanent was …": the permanent as it last existed on the battlefield for a permanent filter
     * (CR 608.2h); for a card filter its card, the snapshot of the permanent's card when the entry recorded no card (a
     * copy refers to the original's sacrificed permanent, CR 707.10).
     */
    private boolean sacrificedPermanentMatches(GameData gameData, ConditionContext ctx, SacrificedCardMatches c) {
        if (c.permanentFilter() != null) {
            return ctx.sacrificedPermanent() != null
                    && conditions.matchesPermanent(gameData, ctx.sacrificedPermanent(), c.permanentFilter(), ctx);
        }
        Card sacrificed = ctx.sacrificedCard() != null ? ctx.sacrificedCard()
                : ctx.sacrificedPermanent() != null ? ctx.sacrificedPermanent().getCard() : null;
        return sacrificed != null && predicateEvaluationService.matchesCardPredicate(
                sacrificed, c.filter(), null, gameData, sacrificed.getOwnerId());
    }

    /** The permanent {@code permanentId} names on the battlefield, else as it last existed there (see below). */
    private Permanent permanentOrLastKnown(GameData gameData, UUID permanentId) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
        return permanent != null ? permanent : ConditionEvaluationService.lastKnownPermanent(gameData, permanentId);
    }

    private boolean cardsStillInZone(GameData gameData, ConditionContext ctx, CardsStillInZone condition) {
        return condition.entryVersions().entrySet().stream().anyMatch(card -> switch (condition.zone()) {
            case HAND -> LayerSystemService.handOf(gameData, ctx.controllerId()).stream()
                    .anyMatch(inHand -> inHand.getId().equals(card.getKey()))
                    && gameData.handEntryVersions.getOrDefault(card.getKey(), 0L).equals(card.getValue());
            case EXILE -> gameData.isInExileStay(card.getKey(), card.getValue());
            default -> throw new IllegalArgumentException("No cards-still-in-zone condition reads " + condition.zone());
        });
    }
}
