package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastExiledCardWithNormalCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayPlayExiledCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.ResolutionPlayFaces;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import com.github.laxika.magicalvibes.service.spell.SplitCards;

/**
 * Resolves {@link CastCardEffect}: offers the cards its subject names, in a graveyard or (a free cast, maybe exiled
 * instead of put into a graveyard, one for its mana cost with an "if you don't", or one for life) in exile, to the caster with a "may", or (a free cast) still revealed in a library in one cast-or-decline choice; a cast "by paying {N}
 * rather than paying its mana cost" offers them in a library, exile, a graveyard or a hand (CR 118.9); without a subject,
 * the controller chooses one matching card in the graveyards of its scope. The play form ({@code CastCardEffect.play})
 * offers a land named in a library or in exile as the caster's land play, and a nonland exiled card for its mana cost.
 */
@Component
@RequiredArgsConstructor
public class CastCardEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final SubjectResolutionService subjectResolutionService;
    private final AmountEvaluationService amountEvaluationService;
    private final CastingPermissionService castingPermissionService;
    private final HandFreeCastOfferSupport handFreeCastOfferSupport;
    private final ResolutionPlayFaces resolutionPlayFaces;
    @Autowired
    @Lazy
    private LibraryChoiceHandlerService libraryChoiceHandlerService;
    @Autowired
    @Lazy
    private ExileResolutionCastSupport exileResolutionCastSupport;
    @Autowired
    @Lazy
    private ExileFreeCastSupport exileFreeCastSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CastCardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CastCardEffect castEffect = (CastCardEffect) effect;
        UUID controllerId = entry.getControllerId();
        // The cast step's result: each spell cast while this resolution waits on the offer adds to it (SpellEvents).
        entry.recordStep(StepKind.CAST, StepOutcome.NONE);

        if (castEffect.cards() != null) {
            offerNamedCards(gameData, entry, castEffect);
            return;
        }

        // A card chosen as the ability went on the stack; a player there is the trigger event's ("that player", the
        // player dealt damage), not a chosen card.
        if (entry.getTargetId() != null && !gameData.playerIds.contains(entry.getTargetId())) {
            Card selectedCard = gameQueryService.findCardInGraveyardById(gameData, entry.getTargetId());
            if (selectedCard == null || !isLegal(gameData, entry, castEffect, selectedCard)) {
                gameLogService.append(gameData, GameLog.text(entry.getDescription()
                        + " fizzles (the chosen card is no longer legal)."));
                return;
            }
            offerCast(gameData, entry, castEffect, selectedCard, controllerId);
            return;
        }

        List<Card> matchingCards = new ArrayList<>();
        for (UUID graveyardOwnerId : castEffect.scope().graveyardOwners(gameData.orderedPlayerIds, controllerId)) {
            List<Card> graveyard = gameData.playerGraveyards.get(graveyardOwnerId);
            if (graveyard != null) {
                matchingCards.addAll(graveyard.stream()
                        .filter(card -> isLegal(gameData, entry, castEffect, card))
                        .toList());
            }
        }

        if (matchingCards.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription()
                    + " — no matching card in the graveyard."));
        } else if (matchingCards.size() == 1) {
            offerCast(gameData, entry, castEffect, matchingCards.getFirst(), controllerId);
        } else {
            entry.setNonTargeting(true);
            gameData.resolvedMayTargetingEntry = entry;
            gameData.rerunCurrentEffectAfterInteraction = true;
            interactionHandlerRegistry.begin(gameData, PendingInteraction.GraveyardChoice.builder(
                            controllerId,
                            IntStream.range(0, matchingCards.size()).boxed().toList(),
                            GraveyardChoiceDestination.MAY_ABILITY_TARGET,
                            "Choose a card from your graveyard to cast.")
                    .cardPool(matchingCards)
                    .mandatory(true)
                    .build());
        }
    }

    /**
     * The cards the effect's subject names that may be cast, offered to the caster (the controller, or the player
     * {@code castBy} names): one is offered with a "may", several as offers of one choice group, of which accepting one
     * withdraws the others, or, {@code offeringEach}, each with a "may" of its own. A card in a graveyard is cast from
     * there; one in exile, whoever owns it, through the exile free-cast offer (a card moved to a public zone can be
     * found there, CR 400.7j). The filter is bound once, as the effect resolves (CR 608.2h).
     */
    private void offerNamedCards(GameData gameData, StackEntry entry, CastCardEffect castEffect) {
        UUID casterId = castEffect.caster() == null ? entry.getControllerId()
                : subjectResolutionService.player(gameData, entry, castEffect, castEffect.caster());
        if (casterId == null) {
            return;
        }
        CastCardEffect bound = castEffect.withFilter(amountEvaluationService.bindAmounts(gameData,
                subjectResolutionService.bindResolutionFilter(gameData, entry, castEffect, castEffect.filter()),
                AmountContext.forStackEntry(entry, entry.getSourcePermanentSnapshot())));
        if (bound.ifNotCastEffect() != null) {
            offerPaidCastFromExile(gameData, entry, bound, casterId);
            return;
        }
        if (bound.landsPlayable()) {
            offerPlays(gameData, entry, bound, casterId);
            return;
        }
        if (bound.lifeEqualToManaValue()) {
            offerLifeCastFromExile(gameData, entry, bound, casterId);
            return;
        }
        boolean paid = bound.alternativeGenericCost() != null;
        if (!paid && !bound.withoutPayingManaCost()
                && bound.cards() instanceof CardSubject.CardsThisWay thisWay && thisWay.kind() == StepKind.EXILE) {
            offerExiledCardsForTheirManaCost(gameData, entry, bound, casterId);
            return;
        }
        List<SubjectResolutionService.LocatedCard> named = new ArrayList<>();
        List<SubjectResolutionService.LocatedCard> inLibrary = new ArrayList<>();
        List<Card> inHands = new ArrayList<>();
        List<SubjectResolutionService.LocatedCard> locatedCards =
                subjectResolutionService.locatedCards(gameData, entry, castEffect, castEffect.cards());
        for (SubjectResolutionService.LocatedCard located : locatedCards) {
            if (located.zone() == Zone.LIBRARY) {
                if (castableFromLibrary(gameData, entry, bound, casterId, located.card())) {
                    inLibrary.add(located);
                }
            } else if (located.zone() == Zone.HAND) {
                if (paid && !located.card().isCastOnlyFromGraveyard()) {
                    inHands.add(located.card());
                }
            } else if (located.zone() == Zone.GRAVEYARD ? isLegal(gameData, entry, bound, located.card())
                    : located.zone() == Zone.EXILE && (paid
                    ? offeredWithoutRiders(gameData, entry, bound, casterId, located.card(), true)
                    : offeredForFreeCast(gameData, entry, bound, casterId, located.card(), true))) {
                named.add(located);
            }
        }
        List<HandFreeCastOfferSupport.HandOffer> handOffers = inHands.isEmpty() ? List.of()
                : handFreeCastOfferSupport.offers(gameData, casterId, inHands, face -> !face.hasType(CardType.LAND)
                && (bound.maxSpellManaValue() == null || gameData.manaValueOf(face) <= bound.maxSpellManaValue())
                && predicateEvaluationService.matchesCardPredicate(face, bound.filter(), entry.getCard().getId(),
                gameData));
        if (named.isEmpty() && handOffers.isEmpty() && !inLibrary.isEmpty()) {
            offerCastFromLibrary(gameData, entry, casterId, inLibrary, baseGenericCost(bound));
            return;
        }
        if (named.isEmpty() && handOffers.isEmpty()) {
            // A target the spell didn't choose ("up to one target") or that is gone (CR 608.2b) names no card: that
            // part of the spell does nothing, while its other parts may still cast a card.
            if (!(castEffect.cards() instanceof CardSubject.TargetCard) || !locatedCards.isEmpty()) {
                gameLogService.append(gameData, GameLog.text(entry.getDescription()
                        + " — no card can be cast this way."));
            }
            return;
        }
        CastCardEffect offer = named.size() + handOffers.size() == 1 || bound.choiceGroupId() != null
                || bound.eachOffered() ? bound : bound.inChoiceGroup(UUID.randomUUID());
        for (HandFreeCastOfferSupport.HandOffer handOffer : handOffers.reversed()) {
            offerCastFromHand(gameData, entry, offer, handOffer, casterId);
        }
        for (SubjectResolutionService.LocatedCard located : named.reversed()) {
            if (located.zone() == Zone.EXILE) {
                offerCastFromExile(gameData, entry, offer, located.card(), casterId);
            } else {
                offerCast(gameData, entry, offer, located.card(), casterId);
            }
        }
    }

    /**
     * A card in a hand offered "by paying {N} rather than paying its mana cost" ({@code byPayingRatherThanManaCost}):
     * through the hand's free-cast offer, as the face or half {@link HandFreeCastOfferSupport} judged castable
     * (CR 709.3a, 712.8c, 716.3a), cast for {N} with its cost increases and reductions (CR 118.9d, 601.2f).
     */
    private void offerCastFromHand(GameData gameData, StackEntry entry, CastCardEffect effect,
                                   HandFreeCastOfferSupport.HandOffer handOffer, UUID casterId) {
        MayCastFromHandWithoutPayingManaCostEffect mayCast = new MayCastFromHandWithoutPayingManaCostEffect(
                true, effect.choiceGroupId(), null, !exilesNothingInstead(effect), effect.afterSuccessfulCastEffect())
                .payingRatherThanManaCost(baseGenericCost(effect));
        mayCast = handOffer.asAdventure() ? mayCast.asAdventure()
                : mayCast.withCastableSplitModes(handOffer.splitModes());
        Card named = handOffer.asAdventure() ? handOffer.card().getBackFaceCard() : handOffer.card();
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(handOffer.card(), casterId,
                List.of(mayCast.thenOffering(effect.nextOffers())),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, entry))
                        .text(" — Cast ")
                        .ref(FaceDownVisibility.ref(gameData, named))
                        .text(costText(effect) + "?")
                        .build(),
                entry.getSourcePermanentId(), (Integer) null));
    }

    /** How an offer says it is paid for: free, by paying {N} (CR 118.9), or (blank) for its mana cost. */
    private static String costText(CastCardEffect effect) {
        return effect.alternativeGenericCost() != null
                ? " by paying {" + effect.alternativeGenericCost() + "} rather than paying its mana cost"
                : effect.withoutPayingManaCost() ? " without paying its mana cost" : "";
    }

    /**
     * A nonland card in exile (or in a library) matching the bound filter, for an offer that is a free cast without
     * graveyard riders: a card a "cast it from your graveyard" offer names that has been exiled instead is a new object
     * and isn't offered (CR 400.7). A card in exile ({@code exileRiderAllowed}) may also carry "if that spell would be
     * put into a graveyard, exile it instead".
     */
    private boolean offeredForFreeCast(GameData gameData, StackEntry entry, CastCardEffect effect, UUID casterId,
                                      Card card, boolean exileRiderAllowed) {
        return effect.withoutPayingManaCost()
                && offeredWithoutRiders(gameData, entry, effect, casterId, card, exileRiderAllowed);
    }

    /**
     * {@link #offeredForFreeCast}, the cast free or ({@code byPayingRatherThanManaCost}) for generic mana rather than
     * its mana cost, an alternative cost too (CR 118.9). A filter that judges the spell
     * ({@code ifTheSpellMatchesFilter}) offers a card one face or split half of which it admits, each judged alone
     * (CR 601.3e, 709.3a, 712.8c, 716.3a).
     */
    private boolean offeredWithoutRiders(GameData gameData, StackEntry entry, CastCardEffect effect, UUID casterId,
                                        Card card, boolean exileRiderAllowed) {
        return effect.afterSuccessfulCastEffect() == null && !effect.anyManaType()
                && !effect.allowAdventure()
                && (exileRiderAllowed || exilesNothingInstead(effect))
                && (effect.filterJudgesSpell()
                ? exileFreeCastSupport.admitsSomeSpell(gameData, casterId, card, face -> predicateEvaluationService
                .matchesCardPredicate(face, effect.filter(), entry.getCard().getId(), gameData))
                : !card.hasType(CardType.LAND) && predicateEvaluationService.matchesCardPredicate(card,
                effect.filter(), entry.getCard().getId(), gameData));
    }

    /**
     * A nonland card still revealed in a library ("reveal cards until you reveal a nonland card. You may cast that
     * card", CR 701.20b) matching the bound filter, for a free cast without graveyard riders, that could be cast now: a
     * spell that can't be cast is no option (CR 608.2d). A split card's halves, and the faces of an adventurer or a
     * modal double-faced card, are judged as one is chosen.
     */
    private boolean castableFromLibrary(GameData gameData, StackEntry entry, CastCardEffect effect, UUID casterId,
                                        Card card) {
        return (effect.withoutPayingManaCost() || effect.alternativeGenericCost() != null)
                && offeredWithoutRiders(gameData, entry, effect, casterId, card, false)
                && (card.getBackFaceCard() != null || SplitCards.isSplitCard(card)
                || libraryChoiceHandlerService.canCastFromLibraryWithoutPaying(gameData, casterId, card,
                Integer.MAX_VALUE, baseGenericCost(effect)));
    }

    /** The generic mana the cast is for rather than the card's mana cost (CR 118.9); 0 for a free cast. */
    private static int baseGenericCost(CastCardEffect effect) {
        return effect.alternativeGenericCost() == null ? 0 : effect.alternativeGenericCost();
    }

    /**
     * The library cards offered as one choice of which the caster may cast one, from the library they are revealed in
     * and during the resolution (CR 608.2g), without paying its mana cost (CR 118.9). The cards stay where they are
     * until then, and nothing moves a card not cast: a later step reads them ({@code Subjects.revealedThisWay()}). The
     * cast resumes the resolution with the next step. A subject naming cards in several libraries offers those in the
     * first one's.
     */
    private void offerCastFromLibrary(GameData gameData, StackEntry entry, UUID casterId,
                                      List<SubjectResolutionService.LocatedCard> inLibrary, int baseGenericCost) {
        UUID libraryOwnerId = inLibrary.getFirst().ownerId();
        List<Card> offered = inLibrary.stream()
                .filter(located -> libraryOwnerId.equals(located.ownerId()))
                .map(SubjectResolutionService.LocatedCard::card)
                .toList();
        String prompt = entry.getCard().getName() + " — You may cast "
                + (offered.size() == 1 ? offered.getFirst().getName() : "one of these cards")
                + (baseGenericCost > 0 ? " by paying {" + baseGenericCost + "} rather than paying its mana cost."
                : " without paying its mana cost.");
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(casterId, offered)
                        .targetPlayerId(libraryOwnerId.equals(casterId) ? null : libraryOwnerId)
                        .reveals(true)
                        .canFailToFind(true)
                        .sourceCards(new ArrayList<>(offered))
                        .reorderRemainingToBottom(false)
                        .reorderRemainingToTop(true)
                        .shuffleAfterSelection(false)
                        .prompt(prompt)
                        .destination(LibrarySearchDestination.CAST_WITHOUT_PAYING)
                        .castBaseGenericCost(baseGenericCost)
                        .build(),
                prompt,
                true));
    }

    /**
     * "You may play that card" ({@code CastCardEffect.play}): the first card the subject names in a library or in exile
     * is offered, or each of them in turn ("you may play them", {@code offeringEach}). A land is offered with a "may" as
     * the caster's land play, only when they could play it now (CR 305.2a, 305.3; {@code MayCastHandlerService.handlePlayLandFromLibraryChoice} plays a library land,
     * {@code MayCastExiledCardWithNormalCostHandler} an exiled one), and so is a nonland card with a land back face,
     * whose player then picks the face (CR 712.9); any other nonland library card is offered as the free cast
     * of a library card, a nonland exiled card for its mana cost or, free, as the exile free-cast offer. A card that can
     * be neither stays where it is.
     */
    private void offerPlays(GameData gameData, StackEntry entry, CastCardEffect effect, UUID casterId) {
        List<SubjectResolutionService.LocatedCard> named = subjectResolutionService
                .locatedCards(gameData, entry, effect, effect.cards()).stream()
                .filter(card -> card.zone() == Zone.LIBRARY || card.zone() == Zone.EXILE)
                .toList();
        if (named.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription()
                    + " — no card can be played this way."));
            return;
        }
        if (!effect.eachOffered()) {
            offerPlay(gameData, entry, effect, casterId, named.getFirst());
            return;
        }
        named.reversed().forEach(card -> offerPlay(gameData, entry, effect, casterId, card));
    }

    private void offerPlay(GameData gameData, StackEntry entry, CastCardEffect effect, UUID casterId,
                           SubjectResolutionService.LocatedCard located) {
        Card card = located.card();
        boolean playableAsLand = resolutionPlayFaces.playableAsLand(gameData, casterId, card, located.zone());
        // A land card with an Adventure may be cast as that Adventure even when no land may be played (CR 716.3).
        if (card.hasType(CardType.LAND) && !playableAsLand && ResolutionPlayFaces.adventureOf(card) == null) {
            gameLogService.append(gameData, GameLog.cardThen(card, " can't be played now."));
            return;
        }
        if (card.hasType(CardType.LAND) || playableAsLand
                && (located.zone() == Zone.LIBRARY || !effect.withoutPayingManaCost())) {
            List<CardEffect> offer = located.zone() == Zone.EXILE
                    ? List.of(MayCastExiledCardWithNormalCostEffect.toPlay())
                    : List.of(effect);
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(card, casterId, offer,
                    GameText.builder()
                            .ref(FaceDownVisibility.ref(gameData, entry))
                            .text(" — Play ")
                            .ref(FaceDownVisibility.ref(gameData, card))
                            .text("?")
                            .build(), card.getId()));
            return;
        }
        if (located.zone() == Zone.EXILE) {
            if (effect.withoutPayingManaCost()) {
                offerCastFromExile(gameData, entry, effect, card, casterId);
                return;
            }
            offerNormalCostCast(gameData, entry, card, casterId,
                    new MayCastExiledCardWithNormalCostEffect(UUID.randomUUID(), false));
            return;
        }
        if (!castableFromLibrary(gameData, entry, effect, casterId, card)) {
            gameLogService.append(gameData, GameLog.cardThen(card, " can't be cast now."));
            return;
        }
        offerCastFromLibrary(gameData, entry, casterId, List.of(located), 0);
    }

    /**
     * "You may cast it. If you don't, X": the first card the subject names in exile that the bound filter lets be cast,
     * as a nonland card or as its Adventure (a land card's included, CR 716.3a), is offered for its mana cost
     * ({@code ExileResolutionCastSupport} casts it on acceptance, CR 608.2g); with none, X is put next in this
     * resolution at once.
     */
    private void offerPaidCastFromExile(GameData gameData, StackEntry entry, CastCardEffect effect, UUID casterId) {
        Card offered = subjectResolutionService.locatedCards(gameData, entry, effect, effect.cards()).stream()
                .filter(located -> located.zone() == Zone.EXILE)
                .map(SubjectResolutionService.LocatedCard::card)
                .filter(card -> exileResolutionCastSupport.offers(gameData, entry.getCard().getId(),
                        effect.filter(), card))
                .findFirst()
                .orElse(null);
        if (offered == null) {
            entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), List.of(effect.ifNotCastEffect()), false);
            return;
        }
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(offered, casterId, List.of(effect),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, entry))
                        .text(" — Cast ")
                        .ref(FaceDownVisibility.ref(gameData, offered))
                        .text(" for its mana cost?")
                        .build(),
                offered.getId()));
    }

    /**
     * "Exile that card. You may cast the exiled card", "you may cast a Vehicle or artifact creature spell from among
     * them": each nonland card the subject names in exile that the bound filter admits is offered for its mana cost,
     * cast during the resolution (CR 608.2g); of several offers one may be accepted.
     */
    private void offerExiledCardsForTheirManaCost(GameData gameData, StackEntry entry, CastCardEffect effect,
                                                  UUID casterId) {
        List<Card> offered = subjectResolutionService.locatedCards(gameData, entry, effect, effect.cards()).stream()
                .filter(located -> located.zone() == Zone.EXILE)
                .map(SubjectResolutionService.LocatedCard::card)
                .filter(card -> offeredWithoutRiders(gameData, entry, effect, casterId, card, false))
                .toList();
        if (offered.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription()
                    + " — no card can be cast this way."));
            return;
        }
        MayCastExiledCardWithNormalCostEffect offer = new MayCastExiledCardWithNormalCostEffect(UUID.randomUUID(),
                false, false, null, effect.filterJudgesSpell() ? effect.filter() : null);
        offered.reversed().forEach(card -> offerNormalCostCast(gameData, entry, card, casterId, offer));
    }

    private void offerNormalCostCast(GameData gameData, StackEntry entry, Card card, UUID casterId,
                                     MayCastExiledCardWithNormalCostEffect offer) {
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(card, casterId, List.of(offer),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, entry))
                        .text(" — Cast ")
                        .ref(FaceDownVisibility.ref(gameData, card))
                        .text("?")
                        .build(), card.getId()));
    }

    private static boolean exilesNothingInstead(CastCardEffect effect) {
        return effect.exileInsteadOfGraveyardFilter() instanceof CardAnyOfPredicate none
                && none.predicates().isEmpty();
    }

    /**
     * "You may cast that card by paying life equal to the spell's mana value rather than paying its mana cost": the
     * first nonland card the subject names in exile that matches the bound filter is offered to the caster, cast during
     * the resolution (CR 608.2g) under a play permission for life that the offer's answer ends, so a declined card can't
     * be cast later.
     */
    private void offerLifeCastFromExile(GameData gameData, StackEntry entry, CastCardEffect effect, UUID casterId) {
        Card offered = subjectResolutionService.locatedCards(gameData, entry, effect, effect.cards()).stream()
                .filter(located -> located.zone() == Zone.EXILE)
                .map(SubjectResolutionService.LocatedCard::card)
                .filter(card -> !card.hasType(CardType.LAND)
                        && predicateEvaluationService.matchesCardPredicate(card, effect.filter(),
                        entry.getCard().getId(), gameData))
                .findFirst()
                .orElse(null);
        if (offered == null) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription()
                    + " — no card can be cast this way."));
            return;
        }
        gameData.grantExilePlayPermission(offered.getId(), casterId, Duration.PERMANENT);
        gameData.updateExilePlayPermission(offered.getId(), granted -> granted.withForLifeEqualToManaValue(true));
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(offered, casterId,
                List.of(new MayCastExiledCardWithNormalCostEffect(UUID.randomUUID(), false)),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, entry))
                        .text(" — Cast ")
                        .ref(FaceDownVisibility.ref(gameData, offered))
                        .text(" by paying life equal to its mana value?")
                        .build(),
                offered.getId(), null, entry.getSourcePermanentId()));
    }

    private void offerCastFromExile(GameData gameData, StackEntry entry, CastCardEffect effect,
                                    Card card, UUID casterId) {
        if (!exilesNothingInstead(effect) && predicateEvaluationService.matchesCardPredicate(card,
                effect.exileInsteadOfGraveyardFilter(), entry.getCard().getId(), gameData)) {
            // "If that spell would be put into a graveyard, exile it instead" (CR 614.1a): it follows the card onto
            // the stack as it is cast, and ends if the card leaves exile any other way (CR 400.7).
            gameData.exileInsteadOfGraveyard(entry, card.getId());
        }
        MayPlayExiledCardWithoutPayingManaCostEffect exileOffer = (effect.choiceGroupId() != null
                ? MayPlayExiledCardWithoutPayingManaCostEffect.inChoiceGroup(effect.choiceGroupId(),
                effect.maxSpellManaValue(), effect.nextOffers())
                : new MayPlayExiledCardWithoutPayingManaCostEffect(false, false, effect.maxSpellManaValue()))
                .payingRatherThanManaCost(baseGenericCost(effect));
        if (effect.filterJudgesSpell()) {
            // "If the spell's mana value is …": only a face or half the filter admits is cast (CR 601.3e, 709.3a).
            exileOffer = exileOffer.castingOnly(effect.filter());
        }
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(card, casterId, List.of(exileOffer),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, entry))
                        .text(" — Cast ")
                        .ref(FaceDownVisibility.ref(gameData, card))
                        .text(costText(effect) + "?")
                        .build(),
                card.getId()));
    }

    private boolean isLegal(GameData gameData, StackEntry entry,
                            CastCardEffect effect, Card card) {
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        Card adventureFace = card.getBackFaceCard();
        return graveyardOwnerId != null
                && effect.scope().graveyardOwners(gameData.orderedPlayerIds, entry.getControllerId())
                        .contains(graveyardOwnerId)
                && (predicateEvaluationService.matchesCardPredicate(
                        card, effect.filter(), entry.getCard().getId(), gameData, graveyardOwnerId,
                        entry.getSourcePermanentId(), entry.getTriggeringPermanentPowerAtTrigger(), entry.getXValue())
                || (effect.allowAdventure() && isCastableAdventure(card)
                && predicateEvaluationService.matchesCardPredicate(
                        adventureFace, effect.filter(), entry.getCard().getId(), gameData, graveyardOwnerId,
                        entry.getSourcePermanentId(), entry.getTriggeringPermanentPowerAtTrigger(), entry.getXValue())));
    }

    private boolean isCastableAdventure(Card card) {
        Card adventureFace = card.getBackFaceCard();
        return !card.hasType(CardType.LAND)
                && card.hasInsetSpell()
                && adventureFace != null
                && (adventureFace.hasType(CardType.INSTANT) || adventureFace.hasType(CardType.SORCERY));
    }

    private void offerCast(GameData gameData, StackEntry entry,
                           CastCardEffect effect, Card card, UUID casterId) {
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                card,
                casterId,
                List.of(effect),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, entry))
                        .text(" — Cast ")
                        .ref(FaceDownVisibility.ref(gameData, card))
                        .text(" from " + graveyardName(gameData, casterId, card) + costText(effect) + "?")
                        .build(),
                entry.getSourcePermanentId(),
                entry.getTriggeringPermanentPowerAtTrigger(),
                entry.getXValue()));
    }

    private String graveyardName(GameData gameData, UUID casterId, Card card) {
        UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        return ownerId == null || ownerId.equals(casterId)
                ? "your graveyard" : gameData.playerIdToName.get(ownerId) + "'s graveyard";
    }
}
