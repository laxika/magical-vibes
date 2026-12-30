package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CountWords;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Pays {@link ExileCardsFromGraveyardCost} in every form: exactly N matching cards of the payer's graveyard (or of any
 * one graveyard, Night Soil), X of them, any number up to a maximum, or the whole graveyard. The cards leave as one
 * graveyard-leave batch ({@link GraveyardCardPaymentSupport#exile}).
 *
 * <p>The X of a spell's X form is the number of cards it names, so its caller passes that number as {@code xValue};
 * an activation passes its announced X. One card from your graveyard may give an X: its power (Corpse Lunge, read as
 * the card last existed in the graveyard) or its mana value; the X form gives its number of cards. A cost that
 * imprints its card leaves the imprint to its caller, which records it before the ability's mana cost is paid.
 */
@Component
public class ExileCardsFromGraveyardCostHandler implements CostHandler<ExileCardsFromGraveyardCost> {

    private final GraveyardCardPaymentSupport support;
    private final GameQueryService gameQueryService;

    public ExileCardsFromGraveyardCostHandler(GraveyardCardPaymentSupport support, GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<ExileCardsFromGraveyardCost> costType() {
        return ExileCardsFromGraveyardCost.class;
    }

    @Override
    public boolean canPay(CostContext context, ExileCardsFromGraveyardCost cost, int xValue) {
        return switch (cost.form()) {
            case ALL -> true;
            case ANY_NUMBER -> cost.minCardTypes() == 0
                    || hasCardTypes(context, cost, candidates(context, cost, xValue).graveyardCards());
            case X -> candidates(context, cost, xValue).graveyardCards().size()
                    >= Math.max(xValue, cost.requireAtLeastOne() ? 1 : 0);
            case EXACTLY -> candidates(context, cost, xValue).graveyardCards().size() >= cost.count();
        };
    }

    /** Whether {@code cards} have as many card types among them as {@code cost} needs. */
    private boolean hasCardTypes(CostContext context, ExileCardsFromGraveyardCost cost, List<Card> cards) {
        return gameQueryService.cardTypesAmong(cards, context.gameData(), context.payerId()).size()
                >= cost.minCardTypes();
    }

    @Override
    public int cardsTaken(ExileCardsFromGraveyardCost cost, int xValue) {
        return switch (cost.form()) {
            case EXACTLY -> cost.count();
            case X -> Math.max(xValue, cost.requireAtLeastOne() ? 1 : 0);
            case ALL, ANY_NUMBER -> 0;
        };
    }

    @Override
    public CostObjects candidates(CostContext context, ExileCardsFromGraveyardCost cost, int xValue) {
        if (cost.allForm()) {
            return CostObjects.graveyardCards(support.graveyardCards(context, context.payerId(), null));
        }
        if (cost.fromSingleGraveyard()) {
            List<Card> cards = new ArrayList<>();
            for (UUID ownerId : context.gameData().orderedPlayerIds) {
                List<Card> matching = matching(context, cost, xValue, ownerId);
                if (matching.size() >= cost.count()) {
                    cards.addAll(matching);
                }
            }
            return CostObjects.graveyardCards(cards);
        }
        return CostObjects.graveyardCards(matching(context, cost, xValue, context.payerId()));
    }

    /**
     * The cards of {@code ownerId}'s graveyard of the cost's type and predicate; an X cost's cards never include its
     * source, and with {@link ExileCardsFromGraveyardCost.OneCardRider#ITS_MANA_VALUE_IS_X} only those of mana value X.
     */
    private List<Card> matching(CostContext context, ExileCardsFromGraveyardCost cost, int xValue, UUID ownerId) {
        GameData gameData = context.gameData();
        return support.graveyardCards(context, ownerId, cost.predicate()).stream()
                .filter(card -> cost.requiredType() == null
                        || gameQueryService.cardHasType(card, cost.requiredType(), gameData))
                .filter(card -> !cost.xForm() || card != context.source())
                .filter(card -> !cost.manaValueEqualsX() || gameData.manaValueOf(card) == xValue)
                .toList();
    }

    /** Whether the number of cards exiled for {@code cost} is what gives the X: that of an activated ability. */
    private static boolean givesX(CostContext context, ExileCardsFromGraveyardCost cost) {
        return cost.xForm() && context.purpose() == CostPurpose.ACTIVATION;
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, ExileCardsFromGraveyardCost cost, int xValue) {
        if (cost.anyNumberForm() || cost.allForm()) {
            return Optional.of(GameText.plain(
                    "Exiling any number of graveyard cards or a whole graveyard is not an activation cost"));
        }
        if (canPay(context, cost, xValue)) {
            return Optional.empty();
        }
        String kind = kindOf(cost);
        return Optional.of(GameText.plain(cost.oneFromYourGraveyard() ? "No " + kind + "card in graveyard to exile"
                : cost.fromSingleGraveyard() ? "Not enough matching cards in a single graveyard to exile"
                : "Not enough matching " + kind + "cards in graveyard to exile (need " + cardsTaken(cost, xValue)
                + ")"));
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, ExileCardsFromGraveyardCost cost, int xValue) {
        CostObjects candidates = candidates(context, cost, xValue);
        String use = "to exile from your graveyard";
        if (cost.anyNumberForm()) {
            if (cost.minCardTypes() > 0) {
                return Optional.of(new CostQuestion(candidates, 1, cost.maxCards(), 0, null, cost.minCardTypes(),
                        "cards with " + CountWords.of(cost.minCardTypes()) + " or more card types among them", use));
            }
            return Optional.of(CostQuestion.between(0, cost.maxCards(), candidates,
                    cost.maxCards() == 1 ? "a card" : "cards",
                    cost.genericReductionPerCard() == 0 ? use
                            : use + ", " + (cost.maxCards() == 1 ? "reducing" : "each reducing") + " the cost by {"
                            + cost.genericReductionPerCard() + "},"));
        }
        if (givesX(context, cost)) {
            return Optional.of(CostQuestion.between(cost.requireAtLeastOne() ? 1 : 0, Integer.MAX_VALUE, candidates,
                    "cards", use));
        }
        int count = cost.allForm() ? candidates.size() : cost.xForm() ? xValue : cost.count();
        return Optional.of(CostQuestion.exactly(count, candidates,
                count == 1 ? "a card" : CountWords.of(count) + " cards",
                cost.fromSingleGraveyard() ? "to exile from a single graveyard" : use));
    }

    /** An X as large as the graveyard cards that could be exiled. */
    @Override
    public Optional<XBounds> xBounds(CostContext context, ExileCardsFromGraveyardCost cost, CostObjects free) {
        return cost.xForm() ? Optional.of(new XBounds(cost.requireAtLeastOne() ? 1 : 0, free.graveyardCards().size()))
                : Optional.empty();
    }

    @Override
    public Optional<GameText> check(CostContext context, ExileCardsFromGraveyardCost cost, int xValue, CostObjects objects) {
        if (cost.allForm()) {
            return Optional.empty();
        }
        List<Card> cards = objects.graveyardCards();
        Set<Card> distinct = identitySet(cards);
        if (distinct.size() != cards.size()) {
            return Optional.of(GameText.plain("Duplicate graveyard cards chosen to exile" + suffix(context)));
        }
        switch (cost.form()) {
            case EXACTLY -> {
                if (cards.size() != cost.count()) {
                    return Optional.of(GameText.plain(mustExile(context, cost, "exactly " + cost.count())));
                }
            }
            case X -> {
                int required = givesX(context, cost) ? cards.size() : xValue;
                if (cards.size() != required || (cost.requireAtLeastOne() && cards.isEmpty())) {
                    return Optional.of(GameText.plain(mustExile(context, cost,
                            cost.requireAtLeastOne() && required < 1 ? "one or more" : "exactly " + required)));
                }
            }
            case ANY_NUMBER -> {
                if (cards.size() > cost.maxCards()) {
                    return Optional.of(GameText.plain("Cannot exile more than " + cost.maxCards()
                            + " card(s) from your graveyard" + suffix(context)));
                }
            }
            default -> throw new IllegalStateException("Unexpected form " + cost.form());
        }
        if (!identitySet(candidates(context, cost, xValue).graveyardCards()).containsAll(distinct)) {
            return Optional.of(GameText.plain(mustExile(context, cost, "")));
        }
        if (cost.fromSingleGraveyard() && cards.stream()
                .map(card -> GraveyardCardPaymentSupport.graveyardOwnerOf(context.gameData(), card)).distinct().count() > 1) {
            return Optional.of(GameText.plain("The cards chosen to exile must come from a single graveyard"));
        }
        if (cost.minCardTypes() > 0 && !hasCardTypes(context, cost, cards)) {
            return Optional.of(GameText.plain("Must exile cards with at least " + cost.minCardTypes()
                    + " card types among them from your graveyard" + suffix(context)));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, ExileCardsFromGraveyardCost cost, int xValue, CostObjects objects) {
        List<Card> cards = cost.allForm()
                ? support.graveyardCards(context, context.payerId(), null)
                : objects.graveyardCards();
        Integer x = null;
        if (cost.trackExiledPower() && !cards.isEmpty()) {
            Integer power = gameQueryService.getEffectiveCardPower(context.gameData(), cards.getFirst());
            x = power == null ? 0 : power;
        } else if (cost.trackExiledManaValue() && !cards.isEmpty()) {
            x = context.gameData().manaValueOf(cards.getFirst());
        } else if (cost.xForm()) {
            x = cards.size();
        }
        // An optional "exile any number" cost of a spell is read by its own "exiled with" ability (Gorex, the Tombshell).
        List<Card> exiled = cost.form() == ExileCardsFromGraveyardCost.Form.ANY_NUMBER && cost.minCardTypes() == 0
                ? support.exileLinkedToSpell(context, cards, context::endLogLine)
                : support.exile(context, cards);
        if (context.entry() != null) {
            context.entry().recordStep(StepKind.EXILE, StepOutcome.ofObjects(
                    cards.stream().map(Card::getId).toList(), List.of(context.payerId())));
        }
        return new PaidCost(exiled, List.of(), x);
    }


    /**
     * The words naming the cards {@code cost} takes, with a trailing space ("creature ", "Elf ", "instant or
     * sorcery "), or nothing for any card: a subtype or an any-of-types predicate names itself, otherwise the type.
     */
    public static String kindOf(ExileCardsFromGraveyardCost cost) {
        CardPredicate predicate = cost.predicate();
        if (predicate instanceof CardSubtypePredicate subtype) {
            return subtype.subtype().getDisplayName() + " ";
        }
        if (predicate instanceof CardAnyOfPredicate anyOf && !anyOf.predicates().isEmpty()
                && anyOf.predicates().stream().allMatch(CardTypePredicate.class::isInstance)) {
            return anyOf.predicates().stream()
                    .map(type -> ((CardTypePredicate) type).cardType().name().toLowerCase())
                    .collect(Collectors.joining(" or ")) + " ";
        }
        return cost.requiredType() == null ? "" : cost.requiredType().name().toLowerCase() + " ";
    }

    private static Set<Card> identitySet(List<Card> cards) {
        Set<Card> set = Collections.newSetFromMap(new IdentityHashMap<>());
        set.addAll(cards);
        return set;
    }

    /** "Must exile exactly 2 creature cards from your graveyard to cast S.", "Must exile creature cards from ...". */
    private static String mustExile(CostContext context, ExileCardsFromGraveyardCost cost, String howMany) {
        String type = cost.requiredType() != null ? cost.requiredType().name().toLowerCase() + " "
                : cost.predicate() != null ? "matching " : "";
        String from = cost.fromSingleGraveyard() ? "a single graveyard" : "your graveyard";
        return "Must exile " + (howMany.isEmpty() ? "" : howMany + " ") + type + "cards from " + from + suffix(context);
    }

    /** " to cast S" for a spell's cost, nothing otherwise. */
    static String suffix(CostContext context) {
        return context.purpose() == CostPurpose.SPELL_CAST && context.source() != null
                ? " to cast " + context.source().getName() : "";
    }
}
