package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingFreeCastLifeLoss;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.TieredManaCost;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.ResolutionPlayFaces;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import com.github.laxika.magicalvibes.service.spell.SplitCards;

/**
 * Casts a queue of exiled cards "without paying their mana costs" one at a time, so a cast that
 * pauses for target selection can resume the remaining ones (Improvisation Capstone, Hazoret's
 * Undying Fury, Brilliant Ultimatum, Spelltwine's two copies).
 *
 * <p>Entries queued through {@link #queueCopiesForFreeCast} are copies rather than real cards: they
 * are cast as copies and cease to exist instead of being put into a zone.</p>
 */
@Component
public class ExileFreeCastQueueSupport {

    private final GameLogService gameLogService;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.spell.CastPayability castPayability;
    private final com.github.laxika.magicalvibes.service.spell.CastTargetSupport castTargetSupport;
    private final InputCompletionService inputCompletionService;
    private final GraveyardService graveyardService;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final SpellCastingService spellCastingService;
    private final CastingPermissionService castingPermissionService;
    @Autowired
    @Lazy
    private InteractionHandlerRegistry interactionHandlerRegistry;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private ResolutionPlayFaces resolutionPlayFaces;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.battlefield.GameQueryService gameQueryService;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService predicateEvaluationService;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private LifeSupport lifeSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.spell.CastSessionService castSessionService;

    // @Lazy mirrors ExileFreeCastSupport: breaks the cycle back through the input services.
    public ExileFreeCastQueueSupport(GameLogService gameLogService,
                                            @Lazy com.github.laxika.magicalvibes.service.spell.CastTargetSupport castTargetSupport,
                                            @Lazy InputCompletionService inputCompletionService,
                                            GraveyardService graveyardService,
                                            AdditionalSpellCostService additionalSpellCostService,
                                            @Lazy SpellCastingService spellCastingService,
                                            CastingPermissionService castingPermissionService) {
        this.gameLogService = gameLogService;
        this.castTargetSupport = castTargetSupport;
        this.inputCompletionService = inputCompletionService;
        this.graveyardService = graveyardService;
        this.additionalSpellCostService = additionalSpellCostService;
        this.spellCastingService = spellCastingService;
        this.castingPermissionService = castingPermissionService;
    }

    /**
     * Whether an exiled card is offered to the queue by an effect whose spells must satisfy {@code faceFits}, and as
     * which face: an adventurer card is offered when the card or its Adventure fits, each judged by its own
     * characteristics (CR 716.3a). When only the Adventure fits it is cast as the Adventure
     * ({@link GameData#pendingFreeCastAdventureIds}); when both do, the caster chooses as the queue reaches it
     * ({@link GameData#pendingFreeCastEitherFaceIds}, CR 716.3). A modal double-faced card is offered when either face
     * fits, each judged alone (CR 712.8c): a back face alone is cast as the back face
     * ({@link GameData#pendingFreeCastAdventureIds}), a front face alone as the front
     * ({@link GameData#pendingFreeCastFrontFaceIds}), and with both the caster picks the face as it is cast.
     */
    public boolean offerFaces(GameData gameData, Card card, java.util.function.Predicate<Card> faceFits) {
        boolean cardFits = faceFits.test(card);
        Card back = modalBackFace(card);
        if (back != null) {
            boolean backFits = faceFits.test(back);
            if (cardFits && !backFits) {
                gameData.pendingFreeCastFrontFaceIds.add(card.getId());
            } else if (backFits && !cardFits) {
                gameData.pendingFreeCastAdventureIds.add(card.getId());
            }
            return cardFits || backFits;
        }
        boolean adventureFits = card.getBackFaceCard() != null
                && card.hasInsetSpell()
                && faceFits.test(card.getBackFaceCard());
        if (cardFits && adventureFits) {
            gameData.pendingFreeCastEitherFaceIds.add(card.getId());
        } else if (adventureFits) {
            gameData.pendingFreeCastAdventureIds.add(card.getId());
        }
        return cardFits || adventureFits;
    }

    /**
     * The smallest mana value {@code card} may be cast with by the queue: the cheaper of an adventurer card's faces
     * the effect allows, else its cheapest split half (CR 716.3a, 709.3a). A shared total mana value limit is checked
     * against it before the faces and halves are chosen.
     */
    public static int smallestFreeCastManaValue(GameData gameData, Card card) {
        Card back = modalBackFace(card);
        if (back != null) {
            if (gameData.pendingFreeCastAdventureIds.contains(card.getId())) {
                return gameData.manaValueOf(back);
            }
            return gameData.pendingFreeCastFrontFaceIds.contains(card.getId())
                    ? gameData.manaValueOf(card) : Math.min(gameData.manaValueOf(card), gameData.manaValueOf(back));
        }
        Card adventure = card.getBackFaceCard();
        if (adventure != null && card.hasInsetSpell()) {
            if (gameData.pendingFreeCastAdventureIds.contains(card.getId())) {
                return gameData.manaValueOf(adventure);
            }
            if (gameData.pendingFreeCastEitherFaceIds.contains(card.getId())) {
                return Math.min(gameData.smallestSpellManaValueOf(card), gameData.manaValueOf(adventure));
            }
        }
        return gameData.smallestSpellManaValueOf(card);
    }

    public void castChosenSpellsWithoutPaying(GameData gameData, Player player, List<UUID> cardIds) {
        gameData.interaction.clearAwaitingInput();

        if (cardIds == null || cardIds.isEmpty()) {
            String logEntry = player.getUsername() + " casts no spells for free.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            finishFreeCastProcess(gameData);
            return;
        }

        gameData.pendingFreeCastQueue.clear();
        gameData.pendingFreeCastQueue.addAll(cardIds);
        castNextFromQueue(gameData, player.getId());
    }

    /**
     * Queues copies sitting in exile to be cast for free, in the given order (CR 608.2g), and starts the chain.
     * Each is cast as a copy, so it ceases to exist on resolution (CR 707.10a).
     */
    public void queueCopiesForFreeCast(GameData gameData, UUID playerId, List<UUID> copyIds) {
        gameData.pendingFreeCastQueue.addAll(copyIds);
        gameData.pendingFreeCastAsCopyIds.addAll(copyIds);
        castNextFromQueue(gameData, playerId);
    }

    /**
     * Moves every still-exiled card tracked in
     * {@link GameData#pendingExileFreeCastRemainderToGraveyard} to its owner's graveyard, then
     * clears the list. No-op when the list is empty (Improvisation Capstone / Hazoret's Undying Fury).
     */
    public void putRemainderIntoOwnersGraveyards(GameData gameData) {
        List<UUID> remainder = new ArrayList<>(gameData.pendingExileFreeCastRemainderToGraveyard);
        gameData.pendingExileFreeCastRemainderToGraveyard.clear();
        gameData.rulesEvents.together(() -> {
            for (UUID cardId : remainder) {
                ExiledCardEntry entry = gameData.findExiledCard(cardId);
                if (entry == null) {
                    continue;
                }
                gameData.removeFromExile(cardId);
                graveyardService.addCardToGraveyard(gameData, entry.ownerId(), entry.card());
                gameLogService.append(gameData, GameLog.cardThen(entry.card(), " is put into its owner's graveyard."));
            }
        });
    }

    /** Moves every still-exiled tracked card into its owner's hand, then clears the list. */
    public void putRemainderIntoOwnersHands(GameData gameData) {
        List<UUID> remainder = new ArrayList<>(gameData.pendingExileFreeCastRemainderToHand);
        gameData.pendingExileFreeCastRemainderToHand.clear();
        for (UUID cardId : remainder) {
            ExiledCardEntry entry = gameData.findExiledCard(cardId);
            if (entry == null || !gameData.removeFromExile(cardId)) {
                continue;
            }
            gameData.playerHands.computeIfAbsent(entry.ownerId(), ignored -> new ArrayList<>()).add(entry.card());
            gameLogService.append(gameData, GameLog.cardThen(entry.card(), " is put into its owner's hand."));
        }
    }

    public void queueRemainderToLibraryBottom(GameData gameData, List<UUID> cardIds) {
        gameData.pendingExileFreeCastRemainderToLibraryBottom.clear();
        gameData.pendingExileFreeCastRemainderToLibraryBottom.addAll(cardIds);
    }

    public void putRemainderIntoLibraryBottom(GameData gameData) {
        List<UUID> remainder = new ArrayList<>(gameData.pendingExileFreeCastRemainderToLibraryBottom);
        gameData.pendingExileFreeCastRemainderToLibraryBottom.clear();
        Map<UUID, List<Card>> cardsByOwner = new HashMap<>();
        for (UUID cardId : remainder) {
            ExiledCardEntry entry = gameData.findExiledCard(cardId);
            if (entry == null || !gameData.removeFromExile(cardId)) {
                continue;
            }
            cardsByOwner.computeIfAbsent(entry.ownerId(), ignored -> new ArrayList<>()).add(entry.card());
        }
        cardsByOwner.forEach((ownerId, cards) -> {
            Collections.shuffle(cards);
            gameData.playerDecks.computeIfAbsent(ownerId, ignored -> new ArrayList<>()).addAll(cards);
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(ownerId)
                    + " puts the uncast cards on the bottom of their library in a random order."));
        });
    }

    /**
     * Whether a card, or a copy of one, in exile may begin to be cast now as {@code face} as a resolution cast, from the
     * zone it is cast from ({@link CastingPermissionService#canCastDuringResolution(GameData, UUID, Card, Zone)}).
     */
    private boolean mayBeCastFromExile(GameData gameData, UUID playerId, Card face) {
        return castingPermissionService.canCastDuringResolution(gameData, playerId, face,
                gameData.exileCastZone(face.getId()));
    }

    /**
     * Casts the next queued exiled spell. When a spell requires a target this pauses for a target
     * choice and returns; the shared target handler resumes the queue via {@link #castNextFromQueue}
     * once the target is chosen.
     *
     * <p>Once the queue drains this ends through the shared {@link InputCompletionService} epilogue,
     * which resumes the stack entry parked in {@code GameData.pendingEffectResolutionEntry} when the
     * cast choice was begun. Ending any other way leaves that entry dangling, which wedges
     * {@code GameData.deferPlayerLossCheck} so no player can ever lose to a state-based action again.
     */
    public void castNextFromQueue(GameData gameData, UUID playerId) {
        if (gameData.pendingFreeCastQueue.isEmpty()) {
            finishFreeCastProcess(gameData);
            return;
        }
        castThroughSession(gameData, playerId, gameData.pendingFreeCastQueue.getFirst());
    }

    /**
     * Casts the queue's first card, {@code cardId}, through the cast session, which asks each step its caster
     * announces (CR 601.2) and goes on with the queue once the cast is made or isn't
     * ({@link #continueAfterSessionCast}). The faces offered are those the effect admits (CR 716.3a, 712.8b, 712.8c)
     * that fit the mana value the queue has left for it and can be cast now with a legal mode or target and a payable
     * additional cost, a split card's halves each judged alone (CR 709.3a). A copy, of a permanent card or of a card
     * with another face too, is cast as a copy (CR 707.12), ceasing to exist if it isn't cast (CR 707.10a). A card
     * with no face to offer isn't cast ({@link #skipUncastableCard}): a land the effect lets its caster play is played
     * instead, with either face up that is a land (CR 712.9). A land card's face that isn't a land, as a land card's
     * Adventure, is offered like any other (CR 305.9 keeps only its land face from being cast); with more than one way
     * to play the card its caster chooses first ({@link ChoiceContext.PlayLandOrCastChoice}).
     */
    private void castThroughSession(GameData gameData, UUID playerId, UUID cardId) {
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        if (exiled == null) {
            gameData.pendingFreeCastQueue.removeFirst();
            forgetQueuedFaces(gameData, cardId);
            castNextFromQueue(gameData, playerId);
            return;
        }
        Card card = exiled.card();
        boolean asCopy = gameData.pendingFreeCastAsCopyIds.contains(cardId);
        // Out of the queue while its faces are judged, so the mana value the queue keeps is kept for the others only.
        gameData.pendingFreeCastQueue.removeFirst();
        int manaValueLeft = manaValueAvailableFor(gameData, cardId);
        java.util.Set<SpellFace> faces = java.util.EnumSet.noneOf(SpellFace.class);
        for (SpellFace face : admittedFaces(gameData, card)) {
            Card characteristics = CastAnnouncer.characteristics(card, face);
            if (characteristics == null || characteristics.hasType(CardType.LAND)
                    || gameData.manaValueOf(characteristics) > manaValueLeft) {
                continue;
            }
            if (mayBeCastFromExile(gameData, playerId, characteristics)
                    && hasLegalModeOrTarget(gameData, playerId, card, face, characteristics)
                    && additionalSpellCostService.satisfiableWithoutManaCost(gameData, playerId, characteristics)) {
                faces.add(face);
            }
        }
        Map<String, SpellFace> landFaces = gameData.pendingFreeCastLandPlayIds.contains(cardId)
                ? resolutionPlayFaces.landFaces(gameData, playerId, card, Zone.EXILE) : Map.of();
        if (landFaces.size() + (faces.isEmpty() ? 0 : 1) > 1) {
            List<String> options = new java.util.ArrayList<>(landFaces.keySet());
            if (!faces.isEmpty()) {
                options.add("Cast " + CastAnnouncer.characteristics(card, faces.iterator().next()).getName());
            }
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(playerId, null, null,
                    new ChoiceContext.PlayLandOrCastChoice(cardId, landFaces), options,
                    "Choose how to play " + card.getName() + "."));
            return;
        }
        if (!landFaces.isEmpty()) {
            playLand(gameData, playerId, card, landFaces.values().iterator().next());
            return;
        }
        if (faces.isEmpty()) {
            skipUncastableCard(gameData, playerId, cardId, card, asCopy);
            return;
        }
        forgetQueuedFaces(gameData, cardId);
        castSessionService.castDuringResolution(gameData, new Player(playerId, gameData.playerIdToName.get(playerId)),
                cardId, new CastSource.ResolutionCast(asCopy, false,
                        GameData.ResolutionCastFollowUp.FREE_CAST_QUEUE_GOES_ON, faces).forGeneric(0), true);
    }

    /** Whether an effect that lets lands be played offers {@code card}: a land, or one with a land on its back. */
    public static boolean hasLandFace(Card card) {
        return card.hasType(CardType.LAND)
                || card.isModalDoubleFaced() && card.getBackFaceCard().hasType(CardType.LAND);
    }

    /**
     * Plays the card {@code cardId} with its face {@code landFace} up, or casts it when that is {@code null}, as
     * chosen when it could be played in more than one way, and goes on with the queue.
     */
    public void playLandOrCast(GameData gameData, UUID playerId, UUID cardId, SpellFace landFace) {
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        if (landFace != null && exiled != null) {
            playLand(gameData, playerId, exiled.card(), landFace);
            return;
        }
        gameData.pendingFreeCastLandPlayIds.remove(cardId);
        gameData.pendingFreeCastQueue.addFirst(cardId);
        castNextFromQueue(gameData, playerId);
    }

    private void playLand(GameData gameData, UUID playerId, Card card, SpellFace landFace) {
        forgetQueuedFaces(gameData, card.getId());
        gameData.pendingFreeCastLandPlayIds.remove(card.getId());
        spellCastingService.playLandFromExileDuringResolution(gameData,
                new Player(playerId, gameData.playerIdToName.get(playerId)), card.getId(),
                landFace == SpellFace.BACK_FACE ? card.getBackFaceCard() : card, false);
        if (!gameData.interaction.isAwaitingInput()) {
            castNextFromQueue(gameData, playerId);
        }
    }

    /** Forgets what the queue kept about how its card {@code cardId} is cast, as it leaves the queue. */
    private static void forgetQueuedFaces(GameData gameData, UUID cardId) {
        gameData.pendingFreeCastAsCopyIds.remove(cardId);
        gameData.pendingFreeCastAdventureIds.remove(cardId);
        gameData.pendingFreeCastEitherFaceIds.remove(cardId);
        gameData.pendingFreeCastFrontFaceIds.remove(cardId);
    }

    /**
     * Leaves the queue's first card {@code card}, already taken out of the queue, uncast, as it has no face to cast
     * now, and goes on with the queue; the log tells why it
     * isn't cast: it is a land that can't be played now, no face may be cast from exile now (CR 601.3), none has a legal mode or target (CR 601.2b, 601.2c),
     * none's additional costs can be paid (CR 601.2h), or none fits the mana value the queue has left. A copy ceases
     * to exist (CR 707.10a); a card stays exiled for the effect to put where it puts the cards it doesn't cast.
     */
    private void skipUncastableCard(GameData gameData, UUID playerId, UUID cardId, Card card, boolean asCopy) {
        java.util.Set<SpellFace> admitted = admittedFaces(gameData, card);
        forgetQueuedFaces(gameData, cardId);
        if (card.hasType(CardType.LAND) && gameData.pendingFreeCastLandPlayIds.contains(cardId)) {
            gameData.pendingFreeCastLandPlayIds.remove(cardId);
            gameLogService.append(gameData, GameLog.cardThenUnlessHidden(gameData, card,
                    " can't be played now and stays exiled."));
            castNextFromQueue(gameData, playerId);
            return;
        }
        int manaValueLeft = manaValueAvailableFor(gameData, cardId);
        List<SpellFace> spellFaces = admitted.stream()
                .filter(face -> CastAnnouncer.characteristics(card, face) != null
                        && !CastAnnouncer.characteristics(card, face).hasType(CardType.LAND))
                .toList();
        List<SpellFace> castable = spellFaces.stream()
                .filter(face -> mayBeCastFromExile(gameData, playerId, CastAnnouncer.characteristics(card, face)))
                .toList();
        List<SpellFace> withinLimit = castable.stream()
                .filter(face -> gameData.manaValueOf(CastAnnouncer.characteristics(card, face)) <= manaValueLeft)
                .toList();
        if (castable.isEmpty()) {
            if (asCopy) {
                gameData.removeFromExile(cardId);
            }
            gameLogService.append(gameData, GameLog.cardThenUnlessHidden(gameData, card,
                    asCopy ? " cannot be cast from exile." : " cannot be cast from exile and stays exiled."));
            castNextFromQueue(gameData, playerId);
        } else if (withinLimit.isEmpty()) {
            if (asCopy) {
                gameData.removeFromExile(cardId);
            }
            gameLogService.append(gameData, GameLog.cardThenUnlessHidden(gameData, card,
                    asCopy ? " isn't cast and ceases to exist." : " isn't cast." + whereUncastCardGoes(gameData,
                            cardId)));
            castNextFromQueue(gameData, playerId);
        } else if (withinLimit.stream().noneMatch(face -> hasLegalModeOrTarget(gameData, playerId, card, face,
                CastAnnouncer.characteristics(card, face)))) {
            if (withinLimit.stream().anyMatch(face -> !SplitCards.isSplitCard(card)
                    && CastAnnouncer.characteristics(card, face).getSpellEffects().stream()
                    .anyMatch(ChooseOneEffect::isCastersModal))) {
                skipCardWithoutLegalMode(gameData, playerId, card, asCopy);
            } else {
                skipWithoutLegalTargets(gameData, playerId, card, asCopy);
            }
        } else {
            skipCardWithUnsupportedCost(gameData, playerId, card, asCopy);
        }
    }

    /**
     * The faces the effect that queued {@code card} lets it be cast as ({@link #offerFaces}): an adventurer card's
     * Adventure alone or either face, a modal double-faced card's front or back face alone or either, a split card's
     * halves, each judged alone (CR 709.3a), else the card, prototyped too when it has prototype (CR 719.3a).
     */
    private static java.util.Set<SpellFace> admittedFaces(GameData gameData, Card card) {
        UUID cardId = card.getId();
        if (SplitCards.isSplitCard(card)) {
            return java.util.EnumSet.of(SpellFace.FIRST_HALF, SpellFace.SECOND_HALF);
        }
        boolean otherFaceOnly = gameData.pendingFreeCastAdventureIds.contains(cardId);
        if (modalBackFace(card) != null) {
            return otherFaceOnly ? java.util.EnumSet.of(SpellFace.BACK_FACE)
                    : gameData.pendingFreeCastFrontFaceIds.contains(cardId) ? java.util.EnumSet.of(SpellFace.CARD)
                    : java.util.EnumSet.of(SpellFace.CARD, SpellFace.BACK_FACE);
        }
        if (card.getBackFaceCard() != null && card.hasInsetSpell()) {
            return otherFaceOnly ? java.util.EnumSet.of(SpellFace.ADVENTURE)
                    : gameData.pendingFreeCastEitherFaceIds.contains(cardId)
                    ? java.util.EnumSet.of(SpellFace.CARD, SpellFace.ADVENTURE) : java.util.EnumSet.of(SpellFace.CARD);
        }
        java.util.Set<SpellFace> faces = java.util.EnumSet.of(SpellFace.CARD);
        CastAnnouncer.addPrototyped(faces, card, prototyped -> true);
        return faces;
    }

    /**
     * Goes on with the queue after the cast session's cast of its card {@code cardId}, made or not ({@code made}): a
     * spell cast spends its mana value from a shared limit and marks its copy's "if you do" rider, done as the queue
     * finishes (CR 608.2c); a card not cast stays in exile for the effect to put where it puts the cards it doesn't
     * cast (a copy has already ceased to exist, CR 707.10a).
     */
    public void continueAfterSessionCast(GameData gameData, UUID playerId, UUID cardId, boolean made) {
        if (made) {
            if (gameData.pendingFreeCastManaValueBudget != null) {
                gameData.stack.stream()
                        .filter(entry -> !entry.getEntryType().isAbility() && entry.getPhysicalCard() != null
                                && cardId.equals(entry.getPhysicalCard().getId()))
                        .reduce((earlier, later) -> later)
                        .ifPresent(spell -> spendManaValueBudget(gameData, gameData.spellManaValueOf(spell)));
            }
        } else {
            ExiledCardEntry exiled = gameData.findExiledCard(cardId);
            if (exiled != null) {
                gameLogService.append(gameData, GameLog.cardThenUnlessHidden(gameData, exiled.card(),
                        " isn't cast." + whereUncastCardGoes(gameData, cardId)));
            }
        }
        castNextFromQueue(gameData, playerId);
    }

    /** Where the effect puts its exiled card {@code cardId} it doesn't cast, as the log tells it. */
    private static String whereUncastCardGoes(GameData gameData, UUID cardId) {
        return gameData.pendingExileFreeCastRemainderToGraveyard.contains(cardId)
                ? " It will be put into the graveyard."
                : gameData.pendingExileFreeCastRemainderToLibraryBottom.contains(cardId)
                ? " It will be put on the bottom of its owner's library."
                : gameData.pendingExileFreeCastRemainderToHand.contains(cardId)
                ? " It will be put into its owner's hand." : " It stays in exile.";
    }

    /**
     * How many modes a free cast chooses (CR 601.2b, 700.2): {@code modeChoice} is the modal as the caster chooses
     * from it, {@code maximumChoices} the most modes, and with {@code requiredOrAllModes} the caster stops only at the
     * number specified or at every mode (entwine, CR 702.42a).
     */
    public record ModeCount(ChooseOneEffect modeChoice, int maximumChoices, boolean requiredOrAllModes) {
    }

    /**
     * How many modes a free cast of {@code cardToCast}'s modal {@code modal} chooses: its kicker, when its number of
     * modes depends on it, and an optional cost that chooses every mode were announced before its modes (CR 601.2b);
     * escalate allows a mode for each payment the caster can make, entwine every mode when it can be paid (CR 702.120a,
     * 702.42a). Null when it can't be cast: an additional cost beside its modes it can't pay, or fewer modes than it
     * must choose.
     *
     * @param cardId the id the cast keeps its announcements by
     */
    public ModeCount modeCount(GameData gameData, UUID playerId, Card cardToCast, UUID cardId,
                               ChooseOneEffect modal) {
        return modeCount(gameData, playerId, cardToCast, cardId, modal, false, Zone.EXILE);
    }

    /**
     * As {@link #modeCount(GameData, UUID, Card, UUID, ChooseOneEffect)}, for a cast from {@code zone} that is
     * {@code kicked} or not.
     */
    public ModeCount modeCount(GameData gameData, UUID playerId, Card cardToCast, UUID cardId,
                               ChooseOneEffect modal, boolean kicked, Zone zone) {
        AdditionalSpellCostService.ExtractedCosts additionalCosts =
                additionalSpellCostService.peek(gameData, playerId, cardToCast);
        if (additionalCosts.hasNonEscalateCost()
                && !modalCostsPayable(gameData, playerId, cardToCast, modal, additionalCosts)) {
            return null;
        }
        boolean additionalModes = additionalModesAllowed(gameData, playerId, modal, kicked);
        ChooseOneEffect modeChoice = additionalModes && modal.anyNumberWhenConditionMet()
                ? modal.withChoiceCount(0, modal.choicesMax()) : modal;
        int maximumChoices = additionalCosts.hasEscalate()
                ? maxEscalateModes(gameData, playerId, cardToCast, additionalCosts, modal, zone)
                : modal.effectiveChoicesMax(additionalModes);
        if (modal.allModesWhenOptionalCostPaid()) {
            // Paying the optional cost that chooses every mode is the modes step's own answer (CR 601.2b).
            maximumChoices = modal.choicesRequired();
            modeChoice = modal;
        }
        boolean requiredOrAllModes = additionalCosts.hasEscalate()
                && additionalCosts.escalateCost().kind() == EscalateCost.Kind.ENTWINE;
        if (modeChoice.choicesRequired() > maximumChoices) {
            return null;
        }
        return new ModeCount(modeChoice, maximumChoices, requiredOrAllModes);
    }

    /**
     * The modes a cast of the modal {@code card} from exile may choose next after {@code chosenModeIndices}, each
     * with a legal selection of targets (CR 601.2c, 700.2).
     */
    public List<Integer> legalNextModeIndices(GameData gameData, Card card, UUID controllerId,
                                              ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                              int maximumChoices) {
        return legalNextModeIndices(gameData, card, controllerId, modal, chosenModeIndices, maximumChoices,
                false);
    }

    /** As above, for a cast that is {@code kicked} or not. */
    public List<Integer> legalNextModeIndices(GameData gameData, Card card, UUID controllerId,
                                              ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                              int maximumChoices, boolean kicked) {
        // Queued spells are cast from exile, never from a hand, so a split card can't be fused. A modal double-faced
        // card's mode casts one face, which the zone restrictions judge alone (CR 712.8c).
        return legalNextModeIndices(gameData, card, controllerId, modal, chosenModeIndices, maximumChoices, kicked,
                unfusedModes(gameData, card, controllerId), Zone.EXILE, "");
    }

    /** The modes of {@code card} but a fused one, and one casting a double-faced card's face that can't be cast. */
    public java.util.function.IntPredicate unfusedModes(GameData gameData, Card card, UUID controllerId) {
        return modeIndex -> !SplitCards.isFusedMode(card, modeIndex)
                && (!card.isModalDoubleFaced() || card.getBackFaceCard() == null
                || mayBeCastFromExile(gameData, controllerId,
                modeIndex == 1 ? card.createRuntimeCopyWithFace(card.getBackFaceCard()) : card));
    }

    /**
     * As above, offering only the modes {@code modeAllowed} admits, for a cast from {@code zone} that pays the mana
     * {@code paidMana} beside what its modes cost, "" when it doesn't pay its mana cost.
     */
    public List<Integer> legalNextModeIndices(GameData gameData, Card card, UUID controllerId,
                                              ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                              int maximumChoices, boolean kicked,
                                              java.util.function.IntPredicate modeAllowed, Zone zone,
                                              String paidMana) {
        return legalNextModeIndices(gameData, card, controllerId, modal, chosenModeIndices, maximumChoices,
                modeAllowed, zone, paidMana, selection -> isLegalModalSelection(gameData, card, controllerId, modal,
                        selection, maximumChoices, kicked));
    }

    /**
     * The modes a free cast of the modal {@code card} may choose next after {@code chosenModeIndices} (CR 700.2): not
     * one already chosen unless modes may repeat, one {@code modeAllowed} admits, one whose spree or tiered mana could
     * be paid from {@code zone} beside {@code paidMana}, the mana the cast pays otherwise
     * ({@code CastPayability.additionalManaPayable}, CR 702.172a, 702.183a), and, once the modes reach the number the
     * spell specifies, a selection {@code selectionAllowed} judges legal (its targets, CR 601.2c).
     */
    public List<Integer> legalNextModeIndices(GameData gameData, Card card, UUID controllerId,
                                              ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                              int maximumChoices, java.util.function.IntPredicate modeAllowed,
                                              Zone zone, String paidMana,
                                              java.util.function.Predicate<List<Integer>> selectionAllowed) {
        List<Integer> legal = new ArrayList<>();
        for (int modeIndex = 0; modeIndex < modal.options().size(); modeIndex++) {
            if (!modal.modesMayRepeat() && chosenModeIndices.contains(modeIndex)) {
                continue;
            }
            if (!modeAllowed.test(modeIndex)) {
                continue;
            }
            List<Integer> trial = new ArrayList<>(chosenModeIndices);
            trial.add(modeIndex);
            // A spree or tiered mode's cost is an additional cost, paid even without the mana cost (CR 702.172a,
            // 702.183a).
            if (!castPayability.additionalManaPayable(gameData, controllerId, card, zone, paidMana,
                    modeCostMana(card.getCastingCosts(), trial))) {
                continue;
            }
            if (trial.size() < modal.choicesRequired() || selectionAllowed.test(trial)) {
                legal.add(modeIndex);
            }
        }
        return legal;
    }

    private boolean isLegalModalSelection(GameData gameData, Card card, UUID controllerId,
                                          ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                          int maximumChoices, boolean kicked) {
        PreparedModalCast prepared = prepareModalCast(
                gameData, card, controllerId, modal, chosenModeIndices, null, maximumChoices, kicked).orElse(null);
        if (prepared == null) {
            return false;
        }
        int manaValue = card.isModalDoubleFaced() && card.getBackFaceCard() != null
                && chosenModeIndices.equals(List.of(1))
                ? gameData.manaValueOf(card.getBackFaceCard()) : gameData.manaValueOf(prepared.card());
        if (manaValue > availableManaValue(gameData)) {
            return false;
        }
        if (!needsCastTarget(prepared.card(), prepared.effects())) {
            return true;
        }
        // Each mode's target group is given its least targets, judged by its own mode (CR 601.2c, 601.2d), a split
        // half's by that half alone (CR 709.3b).
        return castTargetSupport.hasLegalTargets(gameData, prepared.card(), prepared.effects(), controllerId,
                prepared.effectiveXValue(), kicked, () -> castTargetSupport.firstSlotCandidates(
                        gameData, prepared.card(), prepared.effects(), controllerId));
    }

    /**
     * The modes of the split card {@code card}'s modal spell (its halves, then its fused spell) whose spell, as
     * {@code controllerId} would cast it, has the characteristics {@code test} asks for. A permission to cast a spell
     * with certain characteristics considers only the half being cast (CR 709.3a); check while the card is still in its
     * zone, so counts such as the cards in hand are those the permission sees. A permission worded "cast a card with"
     * certain characteristics is not checked here: it looks at the whole card's combined characteristics (CR 709.4),
     * which the card itself reports off the stack.
     */
    public List<Integer> splitModesMatching(GameData gameData, Card card, UUID controllerId,
                                            java.util.function.Predicate<Card> test) {
        ChooseOneEffect modal = com.github.laxika.magicalvibes.service.spell.SplitCards.splitModal(card);
        List<Integer> matching = new ArrayList<>();
        for (int modeIndex = 0; modeIndex < modal.options().size(); modeIndex++) {
            if (prepareModalCast(gameData, card, controllerId, modal, List.of(modeIndex), null, modal.choicesMax(),
                    false).filter(prepared -> test.test(prepared.card())).isPresent()) {
                matching.add(modeIndex);
            }
        }
        return matching;
    }

    /**
     * A runtime copy of {@code card} cast with the chosen modes, at most {@code maximumChoices} of them when that is
     * more than the card's own modal allows, by a cast that is {@code kicked} or not: their effects replace the modal,
     * their targets are declared, and a split half takes that half's characteristics. Empty when those modes can't be
     * chosen ({@code SpellCastingService.checkModalSelection}). {@code castFromOwnHand} says whether the cast is from
     * the owner's hand, where a split card with fuse may cast both halves; {@code null} infers it from whether
     * {@code card} is still in the caster's hand.
     */
    public Optional<PreparedModalCast> prepareModalCast(GameData gameData, Card card, UUID controllerId,
                                                        ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                                        Boolean castFromOwnHand, int maximumChoices, boolean kicked) {
        int mostChoices = Math.max(maximumChoices, modal.choicesMax());
        ChooseOneEffect castModal = mostChoices == modal.choicesMax() ? modal : new ChooseOneEffect(
                modal.options(), modal.optional(), modal.choicesRequired(), mostChoices,
                modal.allModesWhenOptionalCostPaid(), modal.modesMayRepeat(), null,
                modal.modeCosts(), modal.modeBudget(), modal.choicesEqualModalXValue());
        OptionalInt modeEncoding = castModal.encodingOf(chosenModeIndices);
        if (modeEncoding.isEmpty()) {
            return Optional.empty();
        }

        Card runtimeCard = card.createRuntimeCopy();
        List<CardEffect> effects = new ArrayList<>(runtimeCard.getCastingCostsAndSpellEffects());
        if (castModal != modal) {
            int modalIndex = effects.indexOf(modal);
            if (modalIndex >= 0) {
                effects.set(modalIndex, castModal);
            }
        }
        additionalSpellCostService.extractAndRemove(gameData, controllerId, runtimeCard, effects, false);
        if (spellCastingService.checkModalSelection(gameData, controllerId, runtimeCard, effects,
                modeEncoding.getAsInt(), castFromOwnHand, kicked).isPresent()) {
            return Optional.empty();
        }
        int effectiveXValue = spellCastingService.prepareModalSpellCast(gameData, controllerId, runtimeCard, effects,
                modeEncoding.getAsInt(), castFromOwnHand, kicked);
        return Optional.of(new PreparedModalCast(runtimeCard, effects, effectiveXValue));
    }

    /**
     * Leaves the queued {@code physicalCard}, which has no legal targets to be cast with (CR 601.2c), uncast where the
     * effect puts the cards it doesn't cast, and goes on with the queue.
     */
    private void skipWithoutLegalTargets(GameData gameData, UUID playerId, Card physicalCard, boolean asCopy) {
        if (asCopy) {
            gameData.removeFromExile(physicalCard.getId());
        }
        boolean willGoToGraveyard = gameData.pendingExileFreeCastRemainderToGraveyard
                .contains(physicalCard.getId());
        boolean willGoToBottom = gameData.pendingExileFreeCastRemainderToLibraryBottom
                .contains(physicalCard.getId());
        boolean willGoToHand = gameData.pendingExileFreeCastRemainderToHand
                .contains(physicalCard.getId());
        gameLogService.append(gameData, GameLog.cardThenUnlessHidden(gameData, physicalCard, willGoToGraveyard
                ? " has no valid targets and will be put into the graveyard."
                : willGoToBottom ? " has no valid targets and will be put on the bottom of its owner's library."
                : willGoToHand ? " has no valid targets and will be put into its owner's hand."
                : asCopy ? " has no valid targets."
                : " has no valid targets and stays exiled."));
        castNextFromQueue(gameData, playerId);
    }

    /**
     * Whether a free cast of {@code card} can pay its additional costs: it has none, or the caster could pay each now
     * (CR 601.2f, 601.2h). A cast path asks this before the card leaves its zone, so a cost that can't be paid is
     * refused rather than skipped.
     */
    public boolean preparedCastCostsPayable(GameData gameData, UUID playerId, Card card) {
        return preparedEffectsPayable(gameData, playerId, card, new ArrayList<>(card.getCastingCosts()));
    }

    /**
     * Whether the caster could pay now each of the additional costs among {@code effects}, a free cast's casting costs,
     * one after another (CR 118.3, 601.2h).
     */
    public boolean preparedEffectsPayable(GameData gameData, UUID playerId, Card card, List<CardEffect> effects) {
        List<CostEffect> costs = effects.stream().filter(CostEffect.class::isInstance).map(CostEffect.class::cast)
                .toList();
        if (costs.isEmpty()) {
            return true;
        }
        return costs.stream().allMatch(cost -> preparedCostPayable(gameData, playerId, card, cost));
    }

    /**
     * Whether the queue could cast the exiled {@code card} now as a modal spell that may choose more than one mode,
     * which only the queue's mode choice can cast: it may be cast from exile, its additional costs can be paid, and
     * it has a legal mode, with a legal target for a mode that needs one (CR 601.2b, 601.2c).
     */
    public boolean canCastMultiModeSpell(GameData gameData, UUID playerId, Card card) {
        ChooseOneEffect modal = card.getCastingCostsAndSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast).findFirst().orElse(null);
        if (modal == null || modal.choicesMax() <= 1 || !mayBeCastFromExile(gameData, playerId, card)) {
            return false;
        }
        AdditionalSpellCostService.ExtractedCosts costs = additionalSpellCostService.peek(gameData, playerId, card);
        if (costs.hasNonEscalateCost() && !modalCostsPayable(gameData, playerId, card, modal, costs)) {
            return false;
        }
        int maximumChoices = costs.hasEscalate() ? maxEscalateModes(gameData, playerId, card, costs, modal, Zone.EXILE)
                : modal.choicesMax();
        return modal.choicesRequired() <= maximumChoices && hasLegalModeOrTarget(gameData, playerId, card);
    }

    /**
     * Whether the queue can cast the modal {@code card} with its additional costs other than escalate: none of them
     * comes beside escalate, and the caster could pay each now (CR 118.3, 601.2h). A spree or tiered cost is judged by
     * the modes it would be paid for ({@link #legalNextModeIndices}), and an optional cost that chooses every mode is
     * the modes step's own answer. Teamwork, always optional, never keeps it from being cast.
     */
    private boolean modalCostsPayable(GameData gameData, UUID playerId, Card card, ChooseOneEffect modal,
                                      AdditionalSpellCostService.ExtractedCosts costs) {
        if (costs.hasEscalate()) {
            return false;
        }
        List<CardEffect> otherCosts = new ArrayList<>(card.getCastingCosts());
        otherCosts.removeIf(ExileFreeCastQueueSupport::isModePricedCost);
        otherCosts.remove(com.github.laxika.magicalvibes.service.spell.CastPayability.optionalAllModesCost(card));
        otherCosts.removeIf(TeamworkCost.class::isInstance);
        return preparedEffectsPayable(gameData, playerId, card, otherCosts);
    }

    /** Whether {@code effect} is an additional cost priced by the modes chosen: spree or tiered. */
    private static boolean isModePricedCost(CardEffect effect) {
        return effect instanceof SpreeAdditionalManaCost || effect instanceof TieredManaCost;
    }

    /**
     * The mana a spell's spree or tiered cost asks for the modes {@code modeIndices} (CR 702.172a, 702.183a): each
     * chosen spree mode's cost, or the chosen tier's; empty when it has neither.
     */
    public static String modeCostMana(List<? extends CardEffect> castingCosts, List<Integer> modeIndices) {
        StringBuilder mana = new StringBuilder();
        for (CardEffect cost : castingCosts) {
            switch (cost) {
                case SpreeAdditionalManaCost spree -> modeIndices.stream()
                        .filter(index -> index < spree.modeManaCosts().size())
                        .forEach(index -> mana.append(spree.modeManaCosts().get(index)));
                case TieredManaCost tiered -> modeIndices.stream()
                        .filter(index -> index < tiered.additionalManaCosts().size())
                        .forEach(index -> mana.append(tiered.additionalManaCosts().get(index)));
                default -> {
                }
            }
        }
        return mana.toString();
    }

    /**
     * Whether {@code modal}'s condition for more modes ("If this spell was kicked, choose any number instead") is met
     * as a free cast that announced {@code kicked} chooses them (CR 601.2b).
     */
    private boolean additionalModesAllowed(GameData gameData, UUID playerId, ChooseOneEffect modal, boolean kicked) {
        return modal.additionalModesCondition() != null && conditionEvaluationService.isMet(gameData,
                modal.additionalModesCondition(),
                com.github.laxika.magicalvibes.service.effect.ConditionContext.forCasting(playerId, kicked, false));
    }

    private boolean preparedCostPayable(GameData gameData, UUID playerId, Card card, CostEffect cost) {
        boolean handled = switch (cost) {
            case AnyOfCost anyOf -> !anyOf.isLifeOrMana();
            case com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost ignored -> true;
            case DiscardCardTypeCost ignored -> true;
            case PayManaCost ignored -> true;
            case PayLifeCost ignored -> true;
            case PutCounterOnControlledCreatureCost ignored -> true;
            case TapMultiplePermanentsCost ignored -> true;
            case ForageCost ignored -> true;
            case ExileCardsFromGraveyardCost exile -> exile.form() == ExileCardsFromGraveyardCost.Form.EXACTLY;
            case ReturnPermanentToHandCost toHand -> !toHand.multiple();
            case SacrificePermanentCost sacrifice -> !sacrifice.optional()
                    && (!sacrifice.multiple() || sacrifice.allForm() || sacrifice.exactCount());
            default -> false;
        };
        if (!handled) {
            return false;
        }
        if (cost instanceof AnyOfCost anyOf) {
            return !castPayability.payableWays(gameData, playerId, card, anyOf).isEmpty();
        }
        return additionalSpellCostService.alternativeSatisfiable(gameData, playerId, card, cost, true);
    }

    /**
     * The most modes a free cast of an escalate spell may choose: one, plus one for each escalate
     * payment the caster can still make (CR 702.120a); for an entwine spell every mode when the caster
     * can pay entwine, else the number specified (CR 702.42a). The spell is cast from {@code zone},
     * not a hand, so every card in the caster's hand can be discarded.
     */
    private int maxEscalateModes(GameData gameData, UUID playerId, Card card,
                                 AdditionalSpellCostService.ExtractedCosts costs, ChooseOneEffect modal, Zone zone) {
        if (costs.escalateCost().kind() == EscalateCost.Kind.ENTWINE) {
            int allModes = modal.options().size();
            return allModes > modal.choicesRequired() && canPayEscalate(gameData, playerId, card, costs, allModes, zone)
                    ? allModes : modal.choicesRequired();
        }
        int choicesMax = modal.choicesMax();
        int modes = 1;
        while (modes < choicesMax && canPayEscalate(gameData, playerId, card, costs, modes + 1, zone)) {
            modes++;
        }
        return modes;
    }

    private boolean canPayEscalate(GameData gameData, UUID playerId, Card card,
                                   AdditionalSpellCostService.ExtractedCosts costs, int modes, Zone zone) {
        EscalateCost cost = costs.escalateCost();
        if (cost == null) {
            return false;
        }
        int payments = additionalSpellCostService.escalatePayments(card, cost, modes);
        if (cost.discards()) {
            return gameData.playerHands.getOrDefault(playerId, List.of()).size() >= payments;
        }
        if (cost.manaCost() != null) {
            return castPayability.additionalManaPayable(gameData, playerId, card, zone, "",
                    additionalSpellCostService.escalateManaSuffix(card, cost, modes));
        }
        return escalatePermanentCandidates(gameData, playerId, cost).size()
                >= cost.permanentsPerPayment() * payments;
    }

    private List<UUID> escalatePermanentCandidates(GameData gameData, UUID playerId, EscalateCost cost) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, cost.consumedPermanentFilter())
                        && (cost.sacrifices()
                        ? gameQueryService.canChooseToSacrificeForCosts(gameData, permanent)
                        : !permanent.isTapped() && !gameQueryService.cantBeChosen(gameData, permanent)))
                .map(com.github.laxika.magicalvibes.model.Permanent::getId).toList();
    }

    private boolean needsCastTarget(Card card, List<CardEffect> spellEffects) {
        return EffectResolution.needsSpellCastTarget(spellEffects,
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer())
                || EffectResolution.needsSpellTarget(spellEffects);
    }

    /**
     * Whether {@code card} cast as {@code face}, with the characteristics {@code characteristics}, has a legal mode or
     * target: a split card's half is judged as the mode of the split card that casts it (CR 709.3a), else
     * {@link #hasLegalModeOrTarget(GameData, UUID, Card)} judges the face.
     */
    private boolean hasLegalModeOrTarget(GameData gameData, UUID playerId, Card card, SpellFace face,
                                         Card characteristics) {
        if (!SplitCards.isSplitCard(card) || face == SpellFace.CARD) {
            return hasLegalModeOrTarget(gameData, playerId, characteristics);
        }
        ChooseOneEffect modal = card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (modal == null) {
            return hasLegalModeOrTarget(gameData, playerId, characteristics);
        }
        int halfMode = face == SpellFace.FIRST_HALF ? 0 : 1;
        return legalNextModeIndices(gameData, card.createRuntimeCopy(), playerId, modal, List.of(), 1)
                .contains(halfMode);
    }

    /**
     * Whether {@code card} has a mode it may be cast with, and a legal target for a spell that needs one, the graveyard
     * cards it must target among them: what the queue checks as it casts it ({@link #castNextFromQueue}).
     */
    private boolean hasLegalModeOrTarget(GameData gameData, UUID playerId, Card card) {
        List<CardEffect> spellEffects = new ArrayList<>(card.getCastingCostsAndSpellEffects());
        ChooseOneEffect modal = spellEffects.stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (modal != null) {
            // A modal double-faced card's front face is the first mode of the mode choosing its face (CR 712.8c).
            List<Integer> legal = legalNextModeIndices(gameData, card.createRuntimeCopy(), playerId, modal, List.of(),
                    modal.choicesMax());
            return CastAnnouncer.selectsFace(card) ? legal.contains(0) : !legal.isEmpty();
        }
        if (!spellCastingService.hasRequiredGraveyardTargets(gameData, playerId, card, spellEffects, 0, null)) {
            return false;
        }
        if (!needsCastTarget(card, spellEffects)) {
            return true;
        }
        return castTargetSupport.hasLegalTargets(gameData, card, spellEffects, playerId, 0, false,
                () -> castTargetSupport.firstSlotCandidates(gameData, card, spellEffects, playerId));
    }

    /**
     * Whether some spell {@code card} may be cast as without paying its mana cost, its X 0 (CR 107.3b), has a legal
     * mode and the targets it needs, each of its faces judged alone (CR 709.3a, 712.8c, 716.3a).
     */
    public boolean someFaceHasLegalModeOrTarget(GameData gameData, UUID playerId, Card card) {
        return CastAnnouncer.facesWhere(card, face -> !face.hasType(CardType.LAND)).stream()
                .anyMatch(face -> hasLegalModeOrTarget(gameData, playerId, card, face,
                        CastAnnouncer.characteristics(card, face)));
    }

    /** {@code card}'s nonland back face as a runtime copy keeping the card's id, or null for any other card. */
    private static Card modalBackFace(Card card) {
        return card.isModalDoubleFaced() && card.getBackFaceCard() != null
                && !card.getBackFaceCard().hasType(CardType.LAND)
                ? card.createRuntimeCopyWithFace(card.getBackFaceCard()) : null;
    }

    private void skipCardWithUnsupportedCost(GameData gameData, UUID playerId, Card card, boolean asCopy) {
        if (asCopy) {
            gameData.removeFromExile(card.getId());
        }
        boolean willGoToBottom = gameData.pendingExileFreeCastRemainderToLibraryBottom.contains(card.getId());
        boolean willGoToHand = gameData.pendingExileFreeCastRemainderToHand.contains(card.getId());
        gameLogService.append(gameData, GameLog.cardThenUnlessHidden(gameData, card, asCopy
                ? " has an additional cast cost that can't be paid and ceases to exist."
                : willGoToBottom ? " has an additional cast cost that can't be paid and will be put on the bottom of its owner's library."
                : willGoToHand ? " has an additional cast cost that can't be paid and will be put into its owner's hand."
                : " has an additional cast cost that can't be paid and stays exiled."));
        castNextFromQueue(gameData, playerId);
    }

    private void skipCardWithoutLegalMode(GameData gameData, UUID playerId, Card card, boolean asCopy) {
        if (asCopy) {
            gameData.removeFromExile(card.getId());
        }
        boolean willGoToBottom = gameData.pendingExileFreeCastRemainderToLibraryBottom.contains(card.getId());
        boolean willGoToHand = gameData.pendingExileFreeCastRemainderToHand.contains(card.getId());
        gameLogService.append(gameData, GameLog.cardThen(card, asCopy
                ? " has no legal mode and ceases to exist."
                : willGoToBottom ? " has no legal mode and will be put on the bottom of its owner's library."
                : willGoToHand ? " has no legal mode and will be put into its owner's hand."
                : " has no legal mode and stays exiled."));
        castNextFromQueue(gameData, playerId);
    }

    /** A modal spell ready for the stack: its runtime card, chosen effects and X value. */
    public record PreparedModalCast(Card card, List<CardEffect> effects, int effectiveXValue) {
    }

    /**
     * The mana value the spell being cast may have under a shared total limit: what is left after
     * the earlier casts, keeping enough for the cheapest half of every spell still queued
     * (CR 709.3a), and no more than the per-spell cap ({@link GameData#pendingFreeCastSpellManaValueCap}).
     * Unlimited when the casts share no limit and have no cap.
     */
    private static int availableManaValue(GameData gameData) {
        return manaValueAvailableFor(gameData, null);
    }

    /**
     * As {@link #availableManaValue}, for the queued card {@code cardId} while it is still in the queue: what is left
     * after keeping enough for every other queued spell's cheapest face or half.
     */
    private static int manaValueAvailableFor(GameData gameData, UUID cardId) {
        int cap = gameData.pendingFreeCastSpellManaValueCap == null
                ? Integer.MAX_VALUE : gameData.pendingFreeCastSpellManaValueCap;
        if (gameData.pendingFreeCastManaValueBudget == null) {
            return cap;
        }
        int reserved = gameData.pendingFreeCastQueue.stream()
                .filter(id -> !id.equals(cardId))
                .map(gameData::findExiledCard)
                .filter(Objects::nonNull)
                .mapToInt(exiled -> smallestFreeCastManaValue(gameData, exiled.card()))
                .sum();
        return Math.min(cap, gameData.pendingFreeCastManaValueBudget - reserved);
    }

    private static void spendManaValueBudget(GameData gameData, int manaValue) {
        if (gameData.pendingFreeCastManaValueBudget != null) {
            gameData.pendingFreeCastManaValueBudget -= manaValue;
        }
    }

    /**
     * Kefka, Dancing Mad's "Then each player who owns a spell you cast this way loses life equal to its mana value":
     * the losses follow the casts, together, as a step of their own of the parked resolution (CR 608.2c), so a Lich's
     * Duel Mastery sacrifice replacing one has its death replacements chosen before any life is lost (CR 616.1).
     */
    private void applyPendingFreeCastLifeLosses(GameData gameData) {
        List<PendingFreeCastLifeLoss> pending = new ArrayList<>(gameData.pendingFreeCastLifeLosses);
        gameData.pendingFreeCastLifeLosses.clear();
        Map<UUID, Integer> losses = new LinkedHashMap<>();
        String sourceName = null;
        for (PendingFreeCastLifeLoss loss : pending) {
            if (gameData.findExiledCard(loss.cardId()) == null) {
                // The spell's mana value, as the face it was cast as (CR 202.3, 712.8c, 716.3a), not the card's.
                int manaValue = gameData.stack.stream()
                        .filter(entry -> !entry.isCopy() && entry.getPhysicalCard() != null
                                && loss.cardId().equals(entry.getPhysicalCard().getId()))
                        .findFirst()
                        .map(gameData::spellManaValueOf)
                        .orElse(loss.manaValue());
                losses.merge(loss.ownerId(), manaValue, Integer::sum);
                sourceName = loss.sourceName();
            }
        }
        lifeSupport.loseLifeAsStepOfParkedResolution(gameData, losses, sourceName);
    }

    /**
     * Ends the free-cast process. The shared input epilogue resumes the entry parked in
     * {@code GameData.pendingEffectResolutionEntry} — right when the queue was driven from an input
     * handler, wrong when it ran inside a live effect-resolution frame (a cipher trigger's "you may
     * cast a copy", CR 702.99a). That frame still sits on the parked index, so re-entering it re-runs
     * the same {@code MayEffect} and prompts a second time — casting a second copy if accepted. The
     * active frame completes the resolution itself, so skip the epilogue while one is running.
     */
    private void finishFreeCastProcess(GameData gameData) {
        applyPendingFreeCastLifeLosses(gameData);
        gameData.pendingFreeCastManaValueBudget = null;
        gameData.pendingFreeCastSpellManaValueCap = null;
        gameData.pendingFreeCastLandPlayIds.clear();
        gameData.pendingFreeCastAdventureIds.clear();
        gameData.pendingFreeCastEitherFaceIds.clear();
        gameData.pendingFreeCastFrontFaceIds.clear();
        putRemainderIntoOwnersGraveyards(gameData);
        putRemainderIntoLibraryBottom(gameData);
        putRemainderIntoOwnersHands(gameData);
        if (gameData.effectResolutionDepth > 0 && gameData.pendingEffectResolutionEntry != null) {
            return;
        }
        inputCompletionService.finish(gameData);
    }
}
