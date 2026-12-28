package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.GraveyardTargetOperationState.TargetQuestion;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.SpellGraveyardTargets;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards.Together;
import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards;
import com.github.laxika.magicalvibes.model.effect.GiftEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

/**
 * Which cards in graveyards a spell's target groups may take and how many (CR 601.2c), read from the description its
 * effects give of them ({@link CardEffect#graveyardTargets()}): whether the spell can be cast, whether its caster is
 * asked for them, and how great its X can be. A spell without such groups costs a look at its effects and nothing more.
 */
@Service
@RequiredArgsConstructor
public class GraveyardTargetGroups {

    /** From how many on "up to N" is how a card states "any number of". */
    private static final int ANY_NUMBER_PRINTED = 99;

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;

    /**
     * Why {@code spell} can't choose as many cards as its groups need at least, so it can't be cast (CR 601.2c); empty
     * when it can. While no target player is chosen, a group of theirs is judged by the player who has the most.
     */
    public Optional<GameText> refusal(GameData gameData, SpellGraveyardTargets spell) {
        for (TargetGraveyardCards group : spell.groups()) {
            int needed = fewest(gameData, spell, group);
            if (needed <= 0) {
                continue;
            }
            List<Card> candidates = candidates(gameData, spell, group);
            int most = mostTogether(gameData, spell, group, candidates);
            if (most < needed) {
                return Optional.of(GameText.plain("Not enough matching cards in " + (group.singleGraveyard()
                        && !group.ofTargetPlayer() ? "a single graveyard" : "graveyard") + " (need " + needed + ", have " + most + ")"));
            }
            if (group.together() instanceof Together.CoveringEach(var types)) {
                for (var type : types) {
                    if (candidates.stream().noneMatch(candidate -> gameQueryService.cardHasType(candidate, type,
                            gameData, spell.controllerId()))) {
                        return Optional.of(GameText.plain("No " + type.name().toLowerCase()
                                + " card to target in your graveyard"));
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Whether {@code spell}'s caster is asked for cards of one of its groups: it can be cast and one may take a card. One
     * that takes none ("up to two target cards" with no such card, X cards with X 0) is chosen without asking.
     */
    public boolean asks(GameData gameData, SpellGraveyardTargets spell) {
        if (spell.groups().isEmpty() || refusal(gameData, spell).isPresent()) {
            return false;
        }
        for (TargetGraveyardCards group : spell.groups()) {
            if (most(gameData, spell, group) > 0 && !candidates(gameData, spell, group).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** What {@code spell}'s caster is asked for each of its groups, none of them asked yet. */
    public List<TargetQuestion> questions(GameData gameData, SpellGraveyardTargets spell) {
        return spell.groups().stream().map(group -> new TargetQuestion(group, candidates(gameData, spell, group),
                fewest(gameData, spell, group), most(gameData, spell, group),
                group.together() instanceof Together.TotalManaValueAtMost(DynamicAmount cap)
                        ? (Integer) amount(gameData, spell, cap, spell.xValue()) : null)).toList();
    }

    /**
     * Why {@code cardIds} can't be the cards {@code spell} takes for {@code asked}, one of its groups, the groups before it
     * having taken {@code earlier}: the wrong number of them, a card the group may not take, or cards that can't be chosen
     * together (CR 601.2c). Empty when they can.
     */
    public Optional<GameText> refusal(GameData gameData, SpellGraveyardTargets spell, TargetQuestion asked,
                                      List<List<UUID>> earlier, List<UUID> cardIds) {
        if (cardIds.size() > asked.max()) {
            return refused("Too many cards selected: " + cardIds.size() + " > " + asked.max());
        }
        if (cardIds.size() < asked.min()) {
            return refused("Must choose " + (asked.min() == asked.max() ? "exactly " : "at least ") + asked.min()
                    + " targets, but chose " + cardIds.size());
        }
        if (cardIds.stream().distinct().count() < cardIds.size()) {
            return refused("Duplicate card IDs in selection");
        }
        List<Card> chosen = new ArrayList<>();
        for (UUID cardId : cardIds) {
            Card card = asked.cards().stream().filter(candidate -> candidate.getId().equals(cardId)).findFirst()
                    .orElse(null);
            if (card == null || asked.group().other() && earlier.stream().anyMatch(ids -> ids.contains(cardId))) {
                return refused("Invalid card: " + cardId);
            }
            chosen.add(card);
        }
        long graveyards = cardIds.stream().map(cardId -> gameQueryService.findGraveyardOwnerById(gameData, cardId))
                .distinct().count();
        if (asked.group().singleGraveyard() && graveyards > 1) {
            return refused("All targets must be in a single graveyard");
        }
        String constraint = switch (spell.card().getMultiTargetConstraint()) {
            case AT_MOST_ONE_PER_CONTROLLER, ONE_PER_CONTROLLER_IF_ABLE -> graveyards < chosen.size()
                    ? "May target at most one card per graveyard" : null;
            case DIFFERENT_MANA_VALUES -> chosen.stream().map(gameData::manaValueOf).distinct().count() < chosen.size()
                    ? "The selected cards must have different mana values" : null;
            case DIFFERENT_NAMES -> CardNames.allDifferent(chosen.stream().map(CardNames::of).toList())
                    ? null : "Chosen cards must have different names";
            case null, default -> null;
        };
        return constraint != null ? refused(constraint) : refusalTogether(gameData, spell, asked, chosen);
    }

    private Optional<GameText> refusalTogether(GameData gameData, SpellGraveyardTargets spell, TargetQuestion asked,
                                               List<Card> chosen) {
        return switch (asked.group().together()) {
            case Together.SharingACreatureType ignored -> chosen.stream().allMatch(card -> chosen.stream()
                    .allMatch(other -> other == card || gameQueryService.shareCreatureType(gameData, card, other)))
                    ? Optional.empty() : refused("The selected creature cards must share a creature type");
            case Together.OneForEach(List<CardPredicate> filters) ->
                    fillsOneEach(gameData, spell, chosen, filters, new boolean[filters.size()])
                            ? Optional.empty() : filters.stream().filter(filter -> chosen.stream().filter(card ->
                                    predicateEvaluationService.matchesCardPredicate(card, filter, spell.card().getId(),
                                            gameData)).count() > 1).findFirst()
                                    .map(filter -> "Cannot choose more than one " + label(filter, false))
                                    .or(() -> Optional.of("Each selected card must match a different target group"))
                                    .map(GameText::plain);
            case Together.CoveringEach(Set<CardType> types) ->
                    covers(gameData, spell, chosen, List.copyOf(types), new int[chosen.size()])
                            ? Optional.empty() : refused("Choose a target card for each of: " + types);
            case Together.TotalPowerAtMost(int most) -> chosen.stream()
                    .map(card -> gameQueryService.getEffectiveCardPower(gameData, card))
                    .mapToInt(power -> power == null ? 0 : power).sum() <= most
                    ? Optional.empty() : refused("Selected cards exceed the total power " + most + " limit");
            case Together.TotalManaValueAtMost ignored -> chosen.stream().mapToInt(gameData::manaValueOf).sum()
                    <= asked.mostManaValue() ? Optional.empty()
                    : refused("Selected cards exceed the total mana value " + asked.mostManaValue() + " limit");
            case null -> Optional.empty();
        };
    }

    /** Whether each of {@code cards} can be chosen for a filter of its own, {@code taken} those already given one. */
    private boolean fillsOneEach(GameData gameData, SpellGraveyardTargets spell, List<Card> cards,
                                 List<CardPredicate> filters, boolean[] taken) {
        if (cards.isEmpty()) {
            return true;
        }
        for (int i = 0; i < filters.size(); i++) {
            if (!taken[i] && predicateEvaluationService.matchesCardPredicate(cards.getFirst(), filters.get(i),
                    spell.card().getId(), gameData)) {
                taken[i] = true;
                if (fillsOneEach(gameData, spell, cards.subList(1, cards.size()), filters, taken)) {
                    return true;
                }
                taken[i] = false;
            }
        }
        return false;
    }

    /** Whether each of {@code types} can be given one of {@code cards} so that every card is given to one of them. */
    private boolean covers(GameData gameData, SpellGraveyardTargets spell, List<Card> cards, List<CardType> types,
                           int[] uses) {
        if (types.isEmpty()) {
            return Arrays.stream(uses).allMatch(use -> use > 0);
        }
        for (int i = 0; i < uses.length; i++) {
            if (gameQueryService.cardHasType(cards.get(i), types.getFirst(), gameData, spell.controllerId())) {
                uses[i]++;
                if (covers(gameData, spell, cards, types.subList(1, types.size()), uses)) {
                    return true;
                }
                uses[i]--;
            }
        }
        return false;
    }

    private static Optional<GameText> refused(String why) {
        return Optional.of(GameText.plain(why));
    }

    /** What a card {@code filter} takes, or several of them, is called: "creature cards". */
    private static String label(CardPredicate filter, boolean several) {
        String card = CardPredicateUtils.describeFilter(filter);
        return card.isBlank() ? several ? "cards" : "card"
                : several ? card.replaceFirst("\\bcard\\b", "cards") : card;
    }

    /** What the caster of {@code spell} reads as they are asked for {@code asked}. */
    public String prompt(GameData gameData, SpellGraveyardTargets spell, TargetQuestion asked) {
        TargetGraveyardCards group = asked.group();
        String howMany = asked.min() == asked.max() ? "" + asked.min()
                : asked.min() == 0 ? asked.max() >= ANY_NUMBER_PRINTED ? "any number of" : "up to " + asked.max()
                : asked.min() + (asked.max() == asked.min() + 1 ? " or " : " to ") + asked.max();
        String whose = group.ofTargetPlayer() && spell.targetPlayerId() != null
                ? gameData.playerIdToName.get(spell.targetPlayerId()) + "'s graveyard"
                : switch (group.scope()) {
                    case CONTROLLERS_GRAVEYARD -> "your graveyard";
                    case OPPONENT_GRAVEYARD -> "an opponent's graveyard";
                    case ALL_GRAVEYARDS -> group.singleGraveyard() ? "a single graveyard" : "graveyards";
                };
        String together = switch (group.together()) {
            case Together.SharingACreatureType ignored -> " that share a creature type";
            case Together.TotalPowerAtMost(int most) -> " with total power " + most + " or less";
            case Together.TotalManaValueAtMost ignored -> " with total mana value " + asked.mostManaValue() + " or less";
            case null, default -> "";
        };
        return "Choose " + howMany + (group.other() ? " other" : "") + " target "
                + label(group.filter(), asked.max() != 1) + together + " from "
                + whose + ".";
    }

    /**
     * The greatest X for which {@code spell} can choose the target cards whose number X sets ("X target creature cards from
     * your graveyard", CR 601.2c); empty when no group needs X of them. Its own X is not read.
     */
    public OptionalInt greatestX(GameData gameData, SpellGraveyardTargets spell) {
        OptionalInt greatest = OptionalInt.empty();
        for (TargetGraveyardCards group : spell.groups()) {
            if (group.min() instanceof Fixed) {
                continue;
            }
            int neededForOne = amount(gameData, spell, group.min(), 1);
            if (neededForOne > 0) {
                int most = mostTogether(gameData, spell, group, candidates(gameData, spell, group))
                        / neededForOne;
                greatest = OptionalInt.of(Math.min(most, greatest.orElse(Integer.MAX_VALUE)));
            }
        }
        return greatest;
    }

    /** The cards {@code group} of {@code spell} may take, whatever its other groups take. */
    private List<Card> candidates(GameData gameData, SpellGraveyardTargets spell, TargetGraveyardCards group) {
        UUID controllerId = spell.controllerId();
        List<UUID> owners = group.ofTargetPlayer() && spell.targetPlayerId() != null
                ? List.of(spell.targetPlayerId())
                : group.scope().graveyardOwners(gameData.orderedPlayerIds, controllerId);
        Integer leastPoison = spell.boundGroup() == null ? null
                : ((GraveyardCardPredicateTargetFilter) spell.boundGroup().getFilter()).minimumPoisonCounters();
        int mostManaValue = group.together() instanceof Together.TotalManaValueAtMost(DynamicAmount cap)
                ? amount(gameData, spell, cap, spell.xValue()) : Integer.MAX_VALUE;
        CardSubtypePredicate ofType = spell.creatureType() == null ? null : new CardSubtypePredicate(spell.creatureType());
        List<Card> candidates = new ArrayList<>();
        for (UUID ownerId : owners) {
            if (leastPoison != null && !ownerId.equals(controllerId)
                    && gameData.playerPoisonCounters.getOrDefault(ownerId, 0) < leastPoison) {
                continue;
            }
            for (Card card : gameQueryService.targetableGraveyardCards(gameData, ownerId, controllerId)) {
                // A card on the stack is no target of itself, whether or not it has left its graveyard yet (CR 115.5).
                if (card.getId().equals(spell.card().getId())
                        || mostManaValue != Integer.MAX_VALUE && gameData.manaValueOf(card) > mostManaValue
                        || group.filter() != null && !predicateEvaluationService.matchesCardPredicate(card,
                        group.filter(), spell.card().getId(), gameData, ownerId, null, null, spell.xValue())
                        || ofType != null && !predicateEvaluationService.matchesCardPredicate(card, ofType,
                        spell.card().getId(), gameData, ownerId)) {
                    continue;
                }
                candidates.add(card);
            }
        }
        if (group.together() instanceof Together.SharingACreatureType) {
            List<Card> all = List.copyOf(candidates);
            candidates.removeIf(card -> all.stream().noneMatch(other -> !other.getId().equals(card.getId())
                    && gameQueryService.shareCreatureType(gameData, card, other)));
        }
        return candidates;
    }

    /** The fewest cards {@code group} of {@code spell} takes. */
    private int fewest(GameData gameData, SpellGraveyardTargets spell, TargetGraveyardCards group) {
        TargetGroup bound = spell.boundGroup();
        int own = amount(gameData, spell, group.min(), spell.xValue());
        return bound == null ? own : Math.max(own, spell.giftPromised() ? bound.getGiftPromisedMinTargets()
                : spell.kicked() ? bound.getKickedMinTargets() : bound.getMinTargets());
    }

    /** The most cards {@code group} of {@code spell} may take, however many there are. */
    private int most(GameData gameData, SpellGraveyardTargets spell, TargetGraveyardCards group) {
        TargetGroup bound = spell.boundGroup();
        int own = amount(gameData, spell, group.max(), spell.xValue());
        if (bound == null) {
            return own;
        }
        int most = Math.min(own, spell.kicked() ? bound.getKickedMaxTargets() : bound.getMaxTargets());
        if (!spell.giftPromised()) {
            for (CardEffect effect : spell.card().getStaticEffects()) {
                if (effect instanceof GiftEffect gift) {
                    most = Math.min(most, gift.maxTargetsWithoutGift());
                }
            }
        }
        return most;
    }

    /**
     * How many of {@code candidates} can be chosen for {@code group} at once: from one graveyard where they have to be, and
     * of as many different mana values as there are where the spell wants its targets to differ in them.
     */
    private int mostTogether(GameData gameData, SpellGraveyardTargets spell, TargetGraveyardCards group,
                             List<Card> candidates) {
        if (spell.card().getMultiTargetConstraint() == MultiTargetConstraint.DIFFERENT_MANA_VALUES) {
            return (int) candidates.stream().map(gameData::manaValueOf).distinct().count();
        }
        if (!group.singleGraveyard() || group.scope() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD) {
            return candidates.size();
        }
        int most = 0;
        for (UUID ownerId : gameData.orderedPlayerIds) {
            int here = 0;
            for (Card card : gameData.playerGraveyards.getOrDefault(ownerId, List.of())) {
                if (candidates.contains(card)) {
                    here++;
                }
            }
            most = Math.max(most, here);
        }
        return most;
    }

    private int amount(GameData gameData, SpellGraveyardTargets spell, DynamicAmount amount, int xValue) {
        return amount instanceof Fixed(int value) ? value : Math.max(0, amountEvaluationService.evaluate(gameData, amount,
                new AmountContext(spell.controllerId(), null, spell.targetPlayerId(), xValue, 0)));
    }
}
