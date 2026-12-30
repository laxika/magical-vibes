package com.github.laxika.magicalvibes.service.target;

import java.util.Objects;
import java.util.Iterator;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.GraveyardTargets.TargetQuestion;
import com.github.laxika.magicalvibes.model.GraveyardTargets;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards.Together;
import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards;
import com.github.laxika.magicalvibes.model.effect.GiftEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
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
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Which cards in graveyards the target groups of a spell or ability may take and how many (CR 601.2c, 602.2b), read from
 * the description its effects give of them ({@link CardEffect#graveyardTargets()}): whether a spell can be cast, whether
 * its caster is asked for them, how great its X can be, and whether cards can be its targets as they are chosen, as new
 * ones are (CR 115.7d) and as it resolves (CR 608.2b). One without such groups costs a look at its effects and nothing
 * more.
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
    public Optional<GameText> refusal(GameData gameData, GraveyardTargets spell) {
        for (TargetGraveyardCards group : spell.groups()) {
            int needed = fewest(gameData, spell, group);
            if (needed <= 0) {
                continue;
            }
            List<Card> candidates = candidates(gameData, spell, group);
            int most = mostTogether(gameData, spell, group, candidates);
            if (most < needed) {
                return Optional.of(GameText.plain("Not enough matching cards in " + (group.ofTargetPlayer() ? "graveyard"
                        : group.singleGraveyard() ? "a single graveyard"
                        : group.scope() == GraveyardSearchScope.OPPONENT_GRAVEYARD ? "an opponent's graveyard"
                        : group.scope() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD ? "your graveyard"
                        : "graveyard") + " (need " + needed + ", have " + most + ")"));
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
     * Whether {@code spell} can choose as many cards as its groups need at least, with an X of at most {@code greatestX}
     * when its X is still to be announced (CR 601.2b, 601.2c).
     */
    public boolean enoughCards(GameData gameData, GraveyardTargets spell, int greatestX) {
        if (refusal(gameData, spell).isPresent()) {
            return false;
        }
        return spell.groups().isEmpty() || spell.xValue() != null || IntStream.rangeClosed(0, greatestX)
                .anyMatch(x -> refusal(gameData, spell.withX(x)).isEmpty());
    }

    /**
     * Whether {@code spell}'s caster is asked for cards of one of its groups: it can be cast and one may take a card. One
     * that takes none ("up to two target cards" with no such card, X cards with X 0) is chosen without asking.
     */
    public boolean asks(GameData gameData, GraveyardTargets spell) {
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
    public List<TargetQuestion> questions(GameData gameData, GraveyardTargets spell) {
        return spell.groups().stream().map(group -> new TargetQuestion(group, candidates(gameData, spell, group),
                fewest(gameData, spell, group), most(gameData, spell, group),
                mostManaValue(gameData, spell, group))).toList();
    }

    /** The most mana value the cards {@code group} takes may have together, or {@code null} for no such limit. */
    private Integer mostManaValue(GameData gameData, GraveyardTargets spell, TargetGraveyardCards group) {
        return group.together() instanceof Together.TotalManaValueAtMost(DynamicAmount cap)
                ? (Integer) amount(gameData, spell, cap, xOf(spell)) : null;
    }

    /**
     * Why {@code cardIds} can't be the cards {@code spell} takes for {@code asked}, one of its groups, the groups before it
     * having taken {@code earlier}: the wrong number of them, a card the group may not take, or cards that can't be chosen
     * together (CR 601.2c). Empty when they can.
     */
    public Optional<GameText> refusal(GameData gameData, GraveyardTargets spell, TargetQuestion asked,
                                      List<List<UUID>> earlier, List<UUID> cardIds) {
        if (cardIds.size() > asked.max()) {
            return refused("Too many cards selected: " + cardIds.size() + " > " + asked.max());
        }
        if (cardIds.size() < asked.min()) {
            return refused("Must choose " + (asked.min() == asked.max() ? "exactly " : "at least ") + asked.min()
                    + (asked.min() == 1 ? " target" : " targets") + ", but chose " + cardIds.size());
        }
        // Cards named one for each of several descriptions are targets of their own, so one card can be two (CR 115.3).
        boolean apart = asked.group().together() instanceof Together.OneForEach
                || asked.group().together() instanceof Together.CoveringEach;
        if (!apart && cardIds.stream().distinct().count() < cardIds.size()) {
            return refused("Cannot target the same graveyard card twice");
        }
        List<Card> chosen = new ArrayList<>();
        for (UUID cardId : cardIds) {
            Card card = asked.cards().stream().filter(candidate -> candidate.getId().equals(cardId)).findFirst()
                    .orElse(null);
            if (card == null || asked.group().other() && earlier.stream().anyMatch(ids -> ids.contains(cardId))) {
                return refused(spell.card() == null ? whyNot(gameData, spell, asked.group(), cardId)
                        : "Invalid card: " + cardId);
            }
            chosen.add(card);
        }
        return refusalTogether(gameData, spell, asked.group(), asked.mostManaValue(), chosen, true);
    }

    /**
     * Why {@code cardIds} can't be the cards an ability takes for its groups, given in the order of the groups: too few or
     * too many of them, a card its group may not take, or cards that can't be chosen together. Empty when they can.
     */
    public Optional<GameText> refusal(GameData gameData, GraveyardTargets ability, List<UUID> cardIds) {
        List<List<UUID>> taken = new ArrayList<>();
        int from = 0;
        for (Iterator<TargetQuestion> groups = questions(gameData, ability).iterator(); groups.hasNext(); ) {
            TargetQuestion asked = groups.next();
            int to = groups.hasNext() ? Math.min(cardIds.size(), from + asked.max()) : cardIds.size();
            List<UUID> ids = cardIds.subList(from, to);
            Optional<GameText> refusal = refusal(gameData, ability, asked, taken, ids);
            if (refusal.isPresent()) {
                return refusal;
            }
            taken.add(ids);
            from = to;
        }
        return Optional.empty();
    }

    /** Those of {@code targetId} and {@code targetIds}, the targets a spell is cast with, that are cards in graveyards. */
    public List<UUID> cardsInGraveyards(GameData gameData, UUID targetId, List<UUID> targetIds) {
        return Stream.concat(Stream.ofNullable(targetId), targetIds.stream())
                .filter(id -> gameQueryService.findGraveyardOwnerById(gameData, id) != null).toList();
    }

    /**
     * {@code cardIds}, target cards named without saying for which group, given to the groups {@code questions} ask for:
     * all of them to the only one, else each to a group that may take it. Empty when they can't be.
     */
    public Optional<List<List<UUID>>> byGroup(List<TargetQuestion> questions, List<UUID> cardIds) {
        if (questions.size() == 1) {
            return Optional.of(List.of(cardIds));
        }
        List<List<UUID>> given = new ArrayList<>();
        questions.forEach(question -> given.add(new ArrayList<>()));
        return give(questions, cardIds, given) ? Optional.of(given) : Optional.empty();
    }

    private static boolean give(List<TargetQuestion> questions, List<UUID> cardIds, List<List<UUID>> given) {
        if (cardIds.isEmpty()) {
            return true;
        }
        UUID cardId = cardIds.getFirst();
        for (int i = 0; i < questions.size(); i++) {
            if (given.get(i).size() < questions.get(i).max()
                    && questions.get(i).cards().stream().anyMatch(card -> card.getId().equals(cardId))) {
                given.get(i).add(cardId);
                if (give(questions, cardIds.subList(1, cardIds.size()), given)) {
                    return true;
                }
                given.get(i).removeLast();
            }
        }
        return false;
    }

    /** What keeps {@code cardId} out of the cards {@code group} may take. */
    private String whyNot(GameData gameData, GraveyardTargets ability, TargetGraveyardCards group, UUID cardId) {
        Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
        UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
        return !gameQueryService.canGraveyardCardsBeTargeted(gameData)
                ? "Cards in graveyards can't be the targets of spells or abilities"
                : card == null ? "Target card not found in any graveyard"
                : gameQueryService.isLandCardTargetRestricted(gameData, card, ability.controllerId())
                ? "Land cards in graveyards can't be the targets of spells or abilities opponents control"
                : !owners(gameData, ability, group).contains(ownerId) ? group.scope() == GraveyardSearchScope.OPPONENT_GRAVEYARD
                ? "Target must be in an opponent's graveyard" : "Target must be in your graveyard"
                : "Target card must be a " + label(group.filter(), false);
    }

    /**
     * Why {@code cardIds}, the targets a spell or ability on the stack has with some of them changed, can't be its targets
     * together (CR 115.7d, 707.10c). Each new one is judged by {@link #takes}. A target that left its graveyard may stay,
     * and the others are judged without it.
     */
    public Optional<GameText> refusalOfNewTargets(GameData gameData, GraveyardTargets targets, List<UUID> cardIds) {
        for (TargetGraveyardCards group : targets.groups()) {
            List<UUID> ids = targets.groups().size() == 1 ? cardIds : targets.source().onStack() == null ? List.of()
                    : idsOf(targets, group, cardIds);
            List<Card> cards = ids.stream().map(id -> gameQueryService.findCardInGraveyardById(gameData, id))
                    .filter(Objects::nonNull).toList();
            if (cards.isEmpty()) {
                continue;
            }
            if (group.ofTargetPlayer() && targets.targetPlayerId() != null && cards.stream().anyMatch(card ->
                    !targets.targetPlayerId().equals(gameQueryService.findGraveyardOwnerById(gameData, card.getId())))) {
                return refused("Target cards must be in the target player's graveyard");
            }
            Optional<GameText> refusal = refusalTogether(gameData, targets, group,
                    mostManaValue(gameData, targets, group), cards, cards.size() == ids.size());
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return Optional.empty();
    }

    /**
     * Those of {@code cardIds}, the target cards of a spell or ability on the stack with some changed, that stand where it
     * has the cards of {@code group}.
     */
    private static List<UUID> idsOf(GraveyardTargets targets, TargetGraveyardCards group, List<UUID> cardIds) {
        StackEntry entry = targets.source().onStack();
        List<UUID> current = entry.getTargetCardIds();
        List<UUID> ofGroup = entry.getEffectsToResolve().stream()
                .filter(effect -> effect.graveyardTargets().contains(group))
                .map(effect -> entry.getTargetCardIdsOf(group, effect)).findFirst().orElse(List.of());
        List<UUID> ids = new ArrayList<>();
        for (int i = 0; i < Math.min(current.size(), cardIds.size()); i++) {
            if (ofGroup.contains(current.get(i))) {
                ids.add(cardIds.get(i));
            }
        }
        return ids;
    }

    /** Whether one of the groups of {@code targets} may take the card {@code cardId}, whatever else they take. */
    public boolean takes(GameData gameData, GraveyardTargets targets, UUID cardId) {
        return takes(gameData, targets, cardId, -1);
    }

    /**
     * Whether one of the groups of {@code targets} may take the card {@code cardId}, whatever else they take; for a
     * {@code position} among the target cards of a spell or ability on the stack ({@code -1}: no particular one), the
     * group the card there was chosen for.
     */
    public boolean takes(GameData gameData, GraveyardTargets targets, UUID cardId, int position) {
        Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
        if (card == null || !gameQueryService.canGraveyardCardsBeTargeted(gameData)
                || gameQueryService.isLandCardTargetRestricted(gameData, card, targets.controllerId())) {
            return false;
        }
        UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
        TargetGraveyardCards at = position < 0 || targets.source() == null || targets.source().onStack() == null ? null
                : targets.source().onStack().getTargetCardGroupAt(position);
        for (TargetGraveyardCards group : at != null && targets.groups().contains(at) ? List.of(at) : targets.groups()) {
            if (owners(gameData, targets, group).contains(ownerId)
                    && matches(gameData, targets, filterOf(gameData, targets, group), card, ownerId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Why {@code cardIds} have too much power together for a group of {@code targets}; empty when they don't. As the spell
     * or ability resolves that makes each of them an illegal target (CR 608.2b).
     */
    public Optional<GameText> refusalOfPower(GameData gameData, GraveyardTargets targets, List<UUID> cardIds) {
        for (TargetGraveyardCards group : targets.groups()) {
            if (group.together() instanceof Together.TotalPowerAtMost(int most)
                    && power(gameData, cardIds.stream().map(id -> gameQueryService.findCardInGraveyardById(gameData, id))
                    .filter(Objects::nonNull).toList()) > most) {
                return refused("Target cards' total power cannot exceed " + most);
            }
        }
        return Optional.empty();
    }

    private int power(GameData gameData, List<Card> cards) {
        return cards.stream().map(card -> gameQueryService.getEffectiveCardPower(gameData, card))
                .mapToInt(power -> power == null ? 0 : power).sum();
    }

    /** Why {@code cardIds}, each of them a card {@code group} may take, can't be all it takes. */
    public Optional<GameText> refusalTogether(GameData gameData, GraveyardTargets targets, TargetGraveyardCards group,
                                              Integer mostManaValue, List<UUID> cardIds) {
        return refusalTogether(gameData, targets, group, mostManaValue, cardIds.stream()
                .map(id -> gameQueryService.findCardInGraveyardById(gameData, id)).toList(), true);
    }

    /**
     * Why {@code chosen} can't be taken for {@code group} together. {@code all}: whether they are all it takes, not only
     * those that are still there.
     */
    private Optional<GameText> refusalTogether(GameData gameData, GraveyardTargets spell, TargetGraveyardCards group,
                                               Integer mostManaValue, List<Card> chosen, boolean all) {
        long graveyards = chosen.stream().map(card -> gameQueryService.findGraveyardOwnerById(gameData, card.getId()))
                .distinct().count();
        if (group.singleGraveyard() && graveyards > 1) {
            return refused("All targets must be in a single graveyard");
        }
        String constraint = switch (spell.card() == null ? null : spell.card().getMultiTargetConstraint()) {
            case AT_MOST_ONE_PER_CONTROLLER, ONE_PER_CONTROLLER_IF_ABLE -> graveyards < chosen.size()
                    ? "May target at most one card per graveyard" : null;
            case null, default -> null;
        };
        if (constraint != null) {
            return refused(constraint);
        }
        return switch (group.together()) {
            case Together.SharingACreatureType ignored -> chosen.stream().allMatch(card -> chosen.stream()
                    .allMatch(other -> other == card || gameQueryService.shareCreatureType(gameData, card, other)))
                    ? Optional.empty() : refused("The selected creature cards must share a creature type");
            case Together.OneForEach(List<CardPredicate> filters) ->
                    fillsOneEach(gameData, spell, chosen, filters, new boolean[filters.size()])
                            ? Optional.empty() : filters.stream().filter(filter -> chosen.stream().filter(card ->
                                    matches(gameData, spell, filter, card,
                                            card.getOwnerId())).count() > 1).findFirst()
                                    .map(filter -> "Cannot choose more than one " + label(filter, false))
                                    .or(() -> Optional.of("Each selected card must match a different target group"))
                                    .map(GameText::plain);
            case Together.CoveringEach(Set<CardType> types) ->
                    covers(gameData, spell, chosen, List.copyOf(types), new int[chosen.size()], all)
                            ? Optional.empty() : refused("Choose a target card for each of: " + types);
            case Together.TotalPowerAtMost(int most) -> power(gameData, chosen) <= most
                    ? Optional.empty() : refused("Selected cards exceed the total power " + most + " limit");
            case Together.WithDifferentNames ignored ->
                    CardNames.allDifferent(chosen.stream().map(CardNames::of).toList())
                            ? Optional.empty() : refused("Chosen cards must have different names");
            case Together.WithDifferentManaValues ignored ->
                    chosen.stream().map(gameData::manaValueOf).distinct().count() == chosen.size()
                            ? Optional.empty() : refused("The selected cards must have different mana values");
            case Together.TotalManaValueAtMost ignored -> chosen.stream().mapToInt(gameData::manaValueOf).sum()
                    <= mostManaValue ? Optional.empty()
                    : refused("Selected cards exceed the total mana value " + mostManaValue + " limit");
            // The type was chosen before the cards, so each of them was offered as one of it.
            case Together.OfACreatureTypeOfYourChoice ignored -> Optional.empty();
            case null -> Optional.empty();
        };
    }

    /** Whether each of {@code cards} can be chosen for a filter of its own, {@code taken} those already given one. */
    private boolean fillsOneEach(GameData gameData, GraveyardTargets spell, List<Card> cards,
                                 List<CardPredicate> filters, boolean[] taken) {
        if (cards.isEmpty()) {
            return true;
        }
        for (int i = 0; i < filters.size(); i++) {
            if (!taken[i] && matches(gameData, spell, filters.get(i), cards.getFirst(),
                    cards.getFirst().getOwnerId())) {
                taken[i] = true;
                if (fillsOneEach(gameData, spell, cards.subList(1, cards.size()), filters, taken)) {
                    return true;
                }
                taken[i] = false;
            }
        }
        return false;
    }

    /**
     * Whether each of {@code types} ({@code all}, else any of them) can be given one of {@code cards} so that every card is
     * given to one of them.
     */
    private boolean covers(GameData gameData, GraveyardTargets spell, List<Card> cards, List<CardType> types,
                           int[] uses, boolean all) {
        if (types.isEmpty()) {
            return Arrays.stream(uses).allMatch(use -> use > 0);
        }
        for (int i = 0; i < uses.length; i++) {
            if (gameQueryService.cardHasType(cards.get(i), types.getFirst(), gameData, spell.controllerId())) {
                uses[i]++;
                if (covers(gameData, spell, cards, types.subList(1, types.size()), uses, all)) {
                    return true;
                }
                uses[i]--;
            }
        }
        return !all && covers(gameData, spell, cards, types.subList(1, types.size()), uses, false);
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
    public String prompt(GameData gameData, GraveyardTargets spell, TargetQuestion asked) {
        TargetGraveyardCards group = asked.group();
        String howMany = asked.min() == asked.max() ? "" + asked.min()
                : asked.min() == 0 ? asked.max() >= ANY_NUMBER_PRINTED ? "any number of" : "up to " + asked.max()
                : asked.min() + (asked.max() == asked.min() + 1 ? " or " : " to ") + asked.max();
        String whose = group.ofTargetPlayer() && spell.targetPlayerId() != null
                ? gameData.playerIdToName.get(spell.targetPlayerId()) + "'s graveyard"
                : switch (group.scope()) {
                    case CONTROLLERS_GRAVEYARD -> "your graveyard";
                    case OPPONENT_GRAVEYARD -> "an opponent's graveyard";
                    case THAT_PLAYERS_GRAVEYARD -> "that player's graveyard";
                    case ALL_GRAVEYARDS -> group.singleGraveyard() ? "a single graveyard" : "graveyards";
                };
        String together = switch (group.together()) {
            case Together.SharingACreatureType ignored -> " that share a creature type";
            case Together.OfACreatureTypeOfYourChoice ignored -> " of the chosen creature type";
            case Together.WithDifferentNames ignored -> " with different names";
            case Together.WithDifferentManaValues ignored -> " with different mana values";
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
    public OptionalInt greatestX(GameData gameData, GraveyardTargets spell) {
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
    private List<Card> candidates(GameData gameData, GraveyardTargets spell, TargetGraveyardCards group) {
        UUID controllerId = spell.controllerId();
        Integer leastPoison = spell.boundGroup() == null ? null
                : ((GraveyardCardPredicateTargetFilter) spell.boundGroup().getFilter()).minimumPoisonCounters();
        Integer mostManaValue = mostManaValue(gameData, spell, group);
        CardPredicate filter = filterOf(gameData, spell, group);
        List<Card> candidates = new ArrayList<>();
        for (UUID ownerId : owners(gameData, spell, group)) {
            if (leastPoison != null && !ownerId.equals(controllerId)
                    && gameData.playerPoisonCounters.getOrDefault(ownerId, 0) < leastPoison) {
                continue;
            }
            for (Card card : gameQueryService.targetableGraveyardCards(gameData, ownerId, controllerId)) {
                // A spell is no target of itself, whether or not it has left its graveyard yet (CR 115.5).
                if (spell.card() != null && card.getId().equals(spell.card().getId())
                        || mostManaValue != null && gameData.manaValueOf(card) > mostManaValue
                        || !matches(gameData, spell, filter, card, ownerId)) {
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

    /** The players whose graveyards {@code group} may take cards from. */
    private List<UUID> owners(GameData gameData, GraveyardTargets spell, TargetGraveyardCards group) {
        if (group.ofTargetPlayer() && spell.targetPlayerId() != null) {
            return List.of(spell.targetPlayerId());
        }
        StackEntry onStack = spell.source() == null ? null : spell.source().onStack();
        if (group.scope() == GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD && onStack != null
                && onStack.eventPlayerId() != null) {
            return List.of(onStack.eventPlayerId());
        }
        return group.scope().graveyardOwners(gameData.orderedPlayerIds, spell.controllerId());
    }

    /**
     * What a card has to be for {@code group}: what the group says, its amounts counted now ("with mana value less than or
     * equal to this creature's power"), and of the creature type chosen for the spell; {@code null} for any card.
     */
    private CardPredicate filterOf(GameData gameData, GraveyardTargets spell, TargetGraveyardCards group) {
        CardPredicate filter = AmountEvaluationService.readsAmounts(group.filter())
                ? withAmounts(gameData, spell, group.filter()) : group.filter();
        if (spell.creatureType() == null) {
            return filter;
        }
        CardPredicate ofType = new CardSubtypePredicate(spell.creatureType());
        return filter == null ? ofType : new CardAllOfPredicate(List.of(filter, ofType));
    }

    /**
     * {@code filter} with its amounts counted now. While a cost has yet to set X, a part that X decides ("with mana value X
     * plus 1") keeps no card out: the targets are judged again with the X the chosen cost gives.
     */
    private CardPredicate withAmounts(GameData gameData, GraveyardTargets spell, CardPredicate filter) {
        if (spell.xValue() != null) {
            return amountEvaluationService.bindAmounts(gameData, filter, amountContext(gameData, spell, spell.xValue()));
        }
        if (filter instanceof CardAllOfPredicate all) {
            return new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> withAmounts(gameData, spell, part)).toList());
        }
        CardPredicate withNone = amountEvaluationService.bindAmounts(gameData, filter,
                amountContext(gameData, spell, 0));
        return withNone.equals(amountEvaluationService.bindAmounts(gameData, filter, amountContext(gameData, spell, 1)))
                ? withNone : new CardTruePredicate();
    }

    /** Whether {@code card} in {@code ownerId}'s graveyard matches {@code filter}, {@code null} for any card. */
    private boolean matches(GameData gameData, GraveyardTargets spell, CardPredicate filter, Card card, UUID ownerId) {
        if (filter == null) {
            return true;
        }
        GraveyardTargets.Source source = spell.source();
        if (source == null) {
            return predicateEvaluationService.matchesCardPredicate(card, filter, spell.card().getId(), gameData, ownerId,
                    null, null, spell.xValue());
        }
        StackEntry entry = source.onStack();
        if (entry == null) {
            return predicateEvaluationService.matchesCardPredicate(card, filter, source.cardId(), gameData, ownerId, null,
                    null, spell.xValue(), null, null, source.gainLink());
        }
        // "Target card with the same name as that spell" (Harness the Storm) is judged by the triggering spell, the live
        // one or as it last existed on the stack (CR 608.2h); "another" beside "that creature" (Puca's Covenant) by the card
        // the event was about.
        return predicateEvaluationService.matchesCardPredicate(card, AmountEvaluationService.bindTriggeringCard(
                        AmountEvaluationService.bindTriggeringSpellName(gameData, filter, entry),
                        entry.getTriggeringCardId()), source.cardId(), gameData,
                ownerId, entry.getSourcePermanentId(), entry.getTriggeringPermanentPowerAtTrigger(), spell.xValue(),
                entry.getSourcePermanentSnapshot(),
                entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY ? entry.getEventValue() : null,
                source.gainLink());
    }

    /** The fewest cards {@code group} of {@code spell} takes. */
    private int fewest(GameData gameData, GraveyardTargets spell, TargetGraveyardCards group) {
        TargetGroup bound = spell.boundGroup();
        int own = amount(gameData, spell, group.min(), xOf(spell));
        return bound == null ? own : Math.max(own, spell.giftPromised() ? bound.getGiftPromisedMinTargets()
                : spell.kicked() ? bound.getKickedMinTargets() : bound.getMinTargets());
    }

    /** The most cards {@code group} of {@code spell} may take, however many there are. */
    private int most(GameData gameData, GraveyardTargets spell, TargetGraveyardCards group) {
        TargetGroup bound = spell.boundGroup();
        int own = amount(gameData, spell, group.max(), xOf(spell));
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
     * of as many different mana values as there are where they have to differ in them.
     */
    private int mostTogether(GameData gameData, GraveyardTargets spell, TargetGraveyardCards group,
                             List<Card> candidates) {
        if (group.together() instanceof Together.WithDifferentManaValues) {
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

    private int amount(GameData gameData, GraveyardTargets spell, DynamicAmount amount, int xValue) {
        if (amount instanceof Fixed(int value)) {
            return value;
        }
        return Math.max(0, amountEvaluationService.evaluate(gameData, amount, amountContext(gameData, spell, xValue)));
    }

    /** The X {@code spell} counts with, 0 while none is known. */
    private static int xOf(GraveyardTargets spell) {
        return spell.xValue() == null ? 0 : spell.xValue();
    }

    /** What an amount of {@code spell} is counted by, its X being {@code xValue}. */
    private AmountContext amountContext(GameData gameData, GraveyardTargets spell, int xValue) {
        GraveyardTargets.Source source = spell.source();
        return source != null && source.onStack() != null
                ? AmountContext.forStackEntry(source.onStack(),
                gameQueryService.findPermanentById(gameData, source.onStack().getSourcePermanentId()))
                : new AmountContext(spell.controllerId(), source == null ? null : gameData.playerBattlefields
                .getOrDefault(spell.controllerId(), List.of()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(source.cardId())).findFirst().orElse(null),
                spell.targetPlayerId(), xValue, 0);
    }
}
