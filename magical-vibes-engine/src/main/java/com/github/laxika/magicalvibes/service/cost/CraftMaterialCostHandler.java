package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureCause;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CraftMaterialCost;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.ability.ActivationSources;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Pays {@link CraftMaterialCost}, the materials of a craft ability (CR 702.167a): other permanents its payer controls
 * and cards in their graveyard that the cost allows, as many as it takes, together meeting its required subtypes (one
 * material for each) and its shared card type. They are exiled, linked to the crafting permanent, and they alone are
 * "the exiled cards used to craft it" (CR 702.167c).
 */
@Component
public class CraftMaterialCostHandler implements CostHandler<CraftMaterialCost> {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ActivationSources activationSources;
    private final DepartureService departureService;
    private final GraveyardService graveyardService;
    private final ExileService exileService;
    private final GameLogService gameLogService;

    public CraftMaterialCostHandler(@Lazy GameQueryService gameQueryService,
                                    @Lazy PredicateEvaluationService predicateEvaluationService,
                                    @Lazy ActivationSources activationSources,
                                    @Lazy DepartureService departureService,
                                    @Lazy GraveyardService graveyardService, @Lazy ExileService exileService,
                                    @Lazy GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.activationSources = activationSources;
        this.departureService = departureService;
        this.graveyardService = graveyardService;
        this.exileService = exileService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<CraftMaterialCost> costType() {
        return CraftMaterialCost.class;
    }

    @Override
    public boolean canPay(CostContext context, CraftMaterialCost cost, int xValue) {
        return !payingMaterials(context, materialCards(context, cost), cost).isEmpty();
    }

    /** The other permanents the payer controls and the cards in their graveyard that may be materials. */
    @Override
    public CostObjects candidates(CostContext context, CraftMaterialCost cost, int xValue) {
        GameData gameData = context.gameData();
        List<UUID> permanents = new ArrayList<>();
        if (!cost.graveyardOnly()) {
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(context.payerId(), List.of())) {
                if (!permanent.getId().equals(context.sourcePermanentId()) && matches(gameData, permanent, cost)) {
                    permanents.add(permanent.getId());
                }
            }
        }
        List<Card> graveyardCards = gameData.playerGraveyards.getOrDefault(context.payerId(), List.of()).stream()
                .filter(card -> matches(gameData, card, cost))
                .toList();
        return new CostObjects(permanents, List.of(), graveyardCards);
    }

    /** The cards of every material that may be chosen, as few as pay the cost before the others. */
    public List<Card> candidateCards(CostContext context, CraftMaterialCost cost) {
        List<Card> cards = materialCards(context, cost);
        Set<Card> ordered = new LinkedHashSet<>(payingMaterials(context, cards, cost));
        ordered.addAll(cards);
        return List.copyOf(ordered);
    }

    /** Each permanent's card, then each graveyard card. */
    private List<Card> materialCards(CostContext context, CraftMaterialCost cost) {
        CostObjects candidates = candidates(context, cost, 0);
        List<Card> cards = new ArrayList<>();
        for (UUID permanentId : candidates.permanentIds()) {
            cards.add(gameQueryService.findPermanentById(context.gameData(), permanentId).getCard());
        }
        cards.addAll(candidates.graveyardCards());
        return cards;
    }

    /**
     * The materials {@code cardIds} names by card: a permanent the payer controls by its card's id, else a card in
     * their graveyard.
     *
     * @throws IllegalStateException when a card is neither
     */
    public CostObjects materialsNamed(CostContext context, List<UUID> cardIds) {
        GameData gameData = context.gameData();
        List<UUID> permanents = new ArrayList<>();
        List<Card> graveyardCards = new ArrayList<>();
        for (UUID cardId : cardIds) {
            Permanent permanent = gameData.playerBattlefields.getOrDefault(context.payerId(), List.of()).stream()
                    .filter(candidate -> candidate.getCard().getId().equals(cardId))
                    .findFirst()
                    .orElse(null);
            if (permanent != null) {
                permanents.add(permanent.getId());
                continue;
            }
            Card card = gameData.playerGraveyards.getOrDefault(context.payerId(), List.of()).stream()
                    .filter(candidate -> candidate.getId().equals(cardId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Selected card is not a legal craft material"));
            graveyardCards.add(card);
        }
        return new CostObjects(permanents, List.of(), graveyardCards);
    }

    @Override
    public Optional<GameText> check(CostContext context, CraftMaterialCost cost, int xValue, CostObjects objects) {
        GameData gameData = context.gameData();
        int count = objects.permanentIds().size() + objects.graveyardCards().size();
        if (count < cost.minimumCount() || (!cost.allowsAdditionalMaterials() && count > cost.minimumCount())
                || new HashSet<>(objects.permanentIds()).size() != objects.permanentIds().size()
                || new HashSet<>(objects.graveyardCards()).size() != objects.graveyardCards().size()) {
            return Optional.of(GameText.plain("Not enough distinct craft materials selected"));
        }
        List<Card> materials = new ArrayList<>();
        List<Set<CardSubtype>> subtypes = new ArrayList<>();
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(context.payerId(), List.of());
        for (UUID permanentId : objects.permanentIds()) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent == null || permanentId.equals(context.sourcePermanentId())
                    || !context.payerId().equals(gameQueryService.findPermanentController(gameData, permanentId))
                    || !matches(gameData, permanent, cost)) {
                return Optional.of(GameText.plain("Selected card is not a legal craft material"));
            }
            materials.add(permanent.getCard());
            subtypes.add(subtypesOf(gameData, permanent, cost));
        }
        for (Card card : objects.graveyardCards()) {
            if (!graveyard.contains(card) || !matches(gameData, card, cost)) {
                return Optional.of(GameText.plain("Selected card is not a legal craft material"));
            }
            materials.add(card);
            subtypes.add(subtypesOf(gameData, card, cost));
        }
        if (!canAssignSubtypes(subtypes, cost.requiredSubtypes(), 0, new boolean[subtypes.size()])
                || cost.requiresSharedCardType()
                && twoSharingCardType(gameData, materials, context.payerId()).isEmpty()) {
            return Optional.of(GameText.plain(cannotPayMessage(cost)));
        }
        return Optional.empty();
    }

    /**
     * Exiles the materials, in the one event the activation pays the cost in, linked to the crafting permanent
     * (CR 702.167c).
     */
    @Override
    public PaidCost pay(CostContext context, CraftMaterialCost cost, int xValue, CostObjects objects) {
        GameData gameData = context.gameData();
        UUID playerId = context.payerId();
        String name = context.payer().getUsername();
        List<Card> exiled = new ArrayList<>();
        List<Permanent> permanents = objects.permanentIds().stream()
                .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                .filter(Objects::nonNull)
                .toList();
        permanents.forEach(material -> exiled.addAll(material.cardsLeavingBattlefield()));
        departureService.departNow(gameData, DepartureBatch.of(permanents.stream()
                        .map(material -> new DepartureIntent(material.getId(), DepartureCause.CRAFT,
                                Destination.exiledWith(context.sourcePermanentId())))
                        .toList()),
                DepartureService.Hooks.afterEach((intent, material, snapshot, leftFor) ->
                        gameLogService.append(gameData, GameLog.textCardText(
                                name + " exiles ", material.getCard(), " as a craft material."))));
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, new ArrayList<>());
        for (Card material : objects.graveyardCards()) {
            graveyard.remove(material);
            graveyardService.notifyCardsExiledFromGraveyard(gameData, playerId, material);
            exileService.exileCard(gameData, playerId, material, context.sourcePermanentId());
            exiled.add(material);
            gameLogService.append(gameData, GameLog.textCardText(
                    name + " exiles ", material, " from graveyard as a craft material."));
        }
        for (Card material : exiled) {
            gameData.linkExiledCardToAbility(material.getId(), CardSubject.ExiledWithSource.CRAFT);
        }
        return PaidCost.ofCards(exiled);
    }

    /** What the payer is asked to choose for {@code cost}. */
    public String prompt(CraftMaterialCost cost) {
        if (cost.requiresSharedCardType()) {
            return "two craft materials that share a card type to exile as craft materials";
        }
        if (!cost.requiredSubtypes().isEmpty()) {
            return "one of each required creature type to exile as craft materials";
        }
        return cost.minimumCount() + " " + label(cost) + " to exile as craft materials";
    }

    /** Why {@code cost} can't be paid. */
    public String cannotPayMessage(CraftMaterialCost cost) {
        if (cost.requiresSharedCardType()) {
            return "Must have two craft materials that share a card type";
        }
        if (!cost.requiredSubtypes().isEmpty()) {
            return "Must have one of each required creature type to exile as craft materials";
        }
        if (cost.minimumCount() == 1 && cost.requiredType() == CardType.ARTIFACT
                && !cost.nonlandOnly() && !cost.requireActivatedAbility()) {
            return "Must exile another artifact you control or an artifact card from your graveyard";
        }
        return "Must have at least " + cost.minimumCount() + " " + label(cost) + " to exile as craft materials";
    }

    private static String label(CraftMaterialCost cost) {
        if (!cost.requiredSubtypes().isEmpty()) {
            return cost.requiredSubtypes().stream()
                    .map(subtype -> "a " + subtype.name().toLowerCase())
                    .collect(Collectors.joining(", "));
        }
        if (cost.requireActivatedAbility() && cost.nonlandOnly()) {
            return "nonlands with activated abilities";
        }
        if (cost.requiredType() != null) {
            return cost.requiredType().name().toLowerCase() + "s";
        }
        if (cost.graveyardOnly()) {
            return "matching cards from your graveyard";
        }
        return "matching craft materials";
    }

    private boolean matches(GameData gameData, Permanent permanent, CraftMaterialCost cost) {
        if (cost.graveyardOnly()) {
            return false;
        }
        if (cost.nonlandOnly() && gameQueryService.isLand(gameData, permanent)) {
            return false;
        }
        if (cost.requiredType() != null
                && (cost.requiredType() == CardType.CREATURE
                ? !gameQueryService.isCreature(gameData, permanent)
                : !gameQueryService.hasEffectiveCardType(gameData, permanent, cost.requiredType()))) {
            return false;
        }
        if (cost.requiredSubtype() != null && !predicateEvaluationService.matchesPermanentPredicate(
                gameData, permanent, new PermanentHasSubtypePredicate(cost.requiredSubtype()))) {
            return false;
        }
        if (!cost.requiredSubtypes().isEmpty() && cost.requiredSubtypes().stream().noneMatch(subtype ->
                predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, new PermanentHasSubtypePredicate(subtype)))) {
            return false;
        }
        if (cost.requiredCardPredicate() != null && !predicateEvaluationService.matchesCardPredicate(
                permanent.getCard(), cost.requiredCardPredicate(), null,
                gameData, gameQueryService.findPermanentController(gameData, permanent.getId()))) {
            return false;
        }
        return !cost.requireActivatedAbility()
                || !activationSources.battlefieldAbilities(gameData, permanent).isEmpty()
                || !permanent.getCard().getActivatedAbilities(Zone.HAND).isEmpty();
    }

    private boolean matches(GameData gameData, Card card, CraftMaterialCost cost) {
        if (cost.nonlandOnly() && card.hasType(CardType.LAND)) {
            return false;
        }
        if (cost.requiredType() != null && !gameQueryService.cardHasType(card, cost.requiredType(), gameData)) {
            return false;
        }
        if (cost.requiredSubtype() != null && !predicateEvaluationService.matchesCardPredicate(
                card, new CardSubtypePredicate(cost.requiredSubtype()), card.getId(), gameData)) {
            return false;
        }
        if (!cost.requiredSubtypes().isEmpty() && cost.requiredSubtypes().stream().noneMatch(
                gameQueryService.getCardSubtypes(card, gameData, card.getOwnerId())::contains)) {
            return false;
        }
        if (cost.requiredCardPredicate() != null && !predicateEvaluationService.matchesCardPredicate(
                card, cost.requiredCardPredicate(), null, gameData)) {
            return false;
        }
        return !cost.requireActivatedAbility()
                || !ManaAbilities.withIntrinsic(card).isEmpty()
                || !card.getActivatedAbilities(Zone.HAND).isEmpty();
    }

    /** As few of {@code candidates} as pay {@code cost}, or none when they can't. */
    private List<Card> payingMaterials(CostContext context, List<Card> candidates, CraftMaterialCost cost) {
        GameData gameData = context.gameData();
        if (candidates.size() < cost.minimumCount()) {
            return List.of();
        }
        if (cost.requiresSharedCardType()) {
            return twoSharingCardType(gameData, candidates, context.payerId());
        }
        if (cost.requiredSubtypes().isEmpty()) {
            return candidates.subList(0, cost.minimumCount());
        }
        List<Set<CardSubtype>> candidateSubtypes = candidates.stream()
                .map(card -> {
                    Permanent permanent = permanentOf(gameData, card.getId());
                    return permanent == null ? subtypesOf(gameData, card, cost) : subtypesOf(gameData, permanent, cost);
                })
                .toList();
        boolean[] used = new boolean[candidates.size()];
        if (!canAssignSubtypes(candidateSubtypes, cost.requiredSubtypes(), 0, used)) {
            return List.of();
        }
        return IntStream.range(0, used.length).filter(index -> used[index]).mapToObj(candidates::get).toList();
    }

    /** The first two of {@code candidates} that share a card type, or none. */
    private List<Card> twoSharingCardType(GameData gameData, List<Card> candidates, UUID playerId) {
        for (int first = 0; first < candidates.size(); first++) {
            Set<CardType> firstTypes = cardTypes(gameData, candidates.get(first), playerId);
            for (int second = first + 1; second < candidates.size(); second++) {
                if (cardTypes(gameData, candidates.get(second), playerId).stream().anyMatch(firstTypes::contains)) {
                    return List.of(candidates.get(first), candidates.get(second));
                }
            }
        }
        return List.of();
    }

    private Set<CardType> cardTypes(GameData gameData, Card card, UUID playerId) {
        Permanent permanent = permanentOf(gameData, card.getId());
        if (permanent != null) {
            return gameQueryService.getEffectiveCardTypes(gameData, permanent);
        }
        return gameQueryService.getCardTypes(card, gameData, playerId);
    }

    private static Permanent permanentOf(GameData gameData, UUID cardId) {
        return gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> permanent.getCard().getId().equals(cardId))
                .findFirst()
                .orElse(null);
    }

    private Set<CardSubtype> subtypesOf(GameData gameData, Permanent permanent, CraftMaterialCost cost) {
        return cost.requiredSubtypes().stream()
                .filter(subtype -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, new PermanentHasSubtypePredicate(subtype)))
                .collect(Collectors.toSet());
    }

    private Set<CardSubtype> subtypesOf(GameData gameData, Card card, CraftMaterialCost cost) {
        return cost.requiredSubtypes().stream()
                .filter(gameQueryService.getCardSubtypes(card, gameData, card.getOwnerId())::contains)
                .collect(Collectors.toSet());
    }

    private static boolean canAssignSubtypes(List<Set<CardSubtype>> candidateSubtypes,
                                             List<CardSubtype> requiredSubtypes, int requiredIndex,
                                             boolean[] usedCandidates) {
        if (requiredIndex == requiredSubtypes.size()) {
            return true;
        }
        CardSubtype requiredSubtype = requiredSubtypes.get(requiredIndex);
        for (int candidateIndex = 0; candidateIndex < candidateSubtypes.size(); candidateIndex++) {
            if (!usedCandidates[candidateIndex] && candidateSubtypes.get(candidateIndex).contains(requiredSubtype)) {
                usedCandidates[candidateIndex] = true;
                if (canAssignSubtypes(candidateSubtypes, requiredSubtypes, requiredIndex + 1, usedCandidates)) {
                    return true;
                }
                usedCandidates[candidateIndex] = false;
            }
        }
        return false;
    }
}
