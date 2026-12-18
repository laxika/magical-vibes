package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.DiscardFollowUp;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingFreeCastLifeLoss;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.MayPayModeManaForFreeCastEffect;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TieredManaCost;
import com.github.laxika.magicalvibes.model.rules.LifeEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.spell.SpellCastFinalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
@Component
public class ExileFreeCastQueueSupport {

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport freeCastTargetSupport;

    private final GameLogService gameLogService;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private FreeCastCostAnnouncementSupport freeCastCostAnnouncementSupport;
    private final PlayerInputService playerInputService;
    private final SpellCastFinalizer spellCastFinalizer;
    private final ExileCastTargetSupport exileCastTargetSupport;
    private final InputCompletionService inputCompletionService;
    private final GraveyardService graveyardService;
    private final CopySupport copySupport;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final SpellCastingService spellCastingService;
    private final CastingPermissionService castingPermissionService;
    private final OutsideGameNormalCostCastSupport outsideGameNormalCostCastSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private BrilliantUltimatumSupport brilliantUltimatumSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.battlefield.GameQueryService gameQueryService;
    @org.springframework.beans.factory.annotation.Autowired
    private com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService predicateEvaluationService;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private LifeSupport lifeSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.battlefield.DepartureService departureService;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private FreeCastCostIncreaseSupport freeCastCostIncreaseSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private RippleFreeCastSupport rippleFreeCastSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.spell.CastSessionService castSessionService;

    // @Lazy mirrors ExileFreeCastSupport: breaks the cycle back through the input services.
    public ExileFreeCastQueueSupport(GameLogService gameLogService,
                                            PlayerInputService playerInputService,
                                            SpellCastFinalizer spellCastFinalizer,
                                            ExileCastTargetSupport exileCastTargetSupport,
                                            @Lazy InputCompletionService inputCompletionService,
                                            GraveyardService graveyardService,
                                            CopySupport copySupport,
                                            AdditionalSpellCostService additionalSpellCostService,
                                            @Lazy SpellCastingService spellCastingService,
                                            CastingPermissionService castingPermissionService,
                                            @Lazy OutsideGameNormalCostCastSupport outsideGameNormalCostCastSupport) {
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.spellCastFinalizer = spellCastFinalizer;
        this.exileCastTargetSupport = exileCastTargetSupport;
        this.inputCompletionService = inputCompletionService;
        this.graveyardService = graveyardService;
        this.copySupport = copySupport;
        this.additionalSpellCostService = additionalSpellCostService;
        this.spellCastingService = spellCastingService;
        this.castingPermissionService = castingPermissionService;
        this.outsideGameNormalCostCastSupport = outsideGameNormalCostCastSupport;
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
                && card.getCastingOption(AdventureCast.class).isPresent()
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
        if (adventure != null && card.getCastingOption(AdventureCast.class).isPresent()) {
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

    /** Casts the selected copies in the order chosen by their caster (CR 608.2g). */
    public void castChosenCopiesWithoutPaying(GameData gameData, UUID playerId, List<UUID> copyIds) {
        gameData.interaction.clearAwaitingInput();
        queueCopiesForFreeCast(gameData, playerId, copyIds);
    }

    /**
     * Queues copies sitting in exile to be cast for free, in the given order, and starts the chain.
     * Each is cast as a copy, so it ceases to exist on resolution (CR 707.10a).
     */
    public void queueCopiesForFreeCast(GameData gameData, UUID playerId, List<UUID> copyIds) {
        queueCopiesForFreeCast(gameData, playerId, copyIds, 0);
    }

    /** As above, for copies whose X was announced and paid for when the cast was offered (CR 107.3). */
    public void queueCopiesForFreeCast(GameData gameData, UUID playerId, List<UUID> copyIds, int xValue) {
        if (xValue > 0) {
            copyIds.forEach(id -> gameData.pendingFreeCastXValues.put(id, xValue));
        }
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
        for (UUID cardId : remainder) {
            ExiledCardEntry entry = gameData.findExiledCard(cardId);
            if (entry == null) {
                continue;
            }
            gameData.removeFromExile(cardId);
            graveyardService.addCardToGraveyard(gameData, entry.ownerId(), entry.card());
            gameLogService.append(gameData, GameLog.cardThen(entry.card(), " is put into its owner's graveyard."));
        }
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
     * Whether a card, or a copy of one, in exile may begin to be cast now as a resolution cast (CR 601.3, CR 608.2g):
     * no casting prohibition applies, no zone restriction stops it from the zone it is cast from
     * ({@link GameData#exileCastZone}: Soulless Jailer, Drannith Magistrate), and its own "cast this spell only during
     * ..." restriction holds. {@code card} is the face cast: an Adventure is judged as the Adventure (CR 716.3a). The
     * effect ignores the timing of the card's type, not that restriction (the Chandra, Torch of Defiance, Elite Arcanist
     * and Mizzix's Mastery rulings). The free-cast queue, the may-cast-a-copy accept paths and the other resolution
     * casts from exile ask this before they begin.
     */
    public boolean castableFromExile(GameData gameData, UUID playerId, Card card) {
        return !card.isCastOnlyFromGraveyard()
                && gameQueryService.canCastSpellFromZone(gameData, card, gameData.exileCastZone(card.getId()), playerId)
                && castingPermissionService.canCastDuringResolution(gameData, playerId, card)
                && castingPermissionService.canCastWithSpellTimingRestriction(gameData, playerId, card);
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
        if (castThroughSession(gameData, playerId, gameData.pendingFreeCastQueue.getFirst())) {
            return;
        }

        if (asksForFace(gameData, playerId, gameData.pendingFreeCastQueue.getFirst())
                || asksForAnnouncement(gameData, playerId, gameData.pendingFreeCastQueue.getFirst())
                || asksForCostIncreaseMana(gameData, playerId, gameData.pendingFreeCastQueue.getFirst())) {
            return;
        }
        UUID cardId = gameData.pendingFreeCastQueue.removeFirst();
        boolean asCopy = gameData.pendingFreeCastAsCopyIds.remove(cardId);
        int announcedXValue = gameData.pendingFreeCastXValues.getOrDefault(cardId, 0);
        gameData.pendingFreeCastXValues.remove(cardId);
        ExiledCardEntry exiledEntry = gameData.findExiledCard(cardId);
        if (exiledEntry == null) {
            castNextFromQueue(gameData, playerId);
            return;
        }

        Card card = exiledEntry.card();
        if (card.hasType(CardType.LAND) && gameData.pendingFreeCastLandPlayIds.remove(cardId)) {
            brilliantUltimatumSupport.playLandFromExile(gameData, playerId, card);
            if (!gameData.interaction.isAwaitingInput()) castNextFromQueue(gameData, playerId);
            return;
        }
        if (!castableFromExile(gameData, playerId, queuedFace(gameData, exiledEntry))
                && !backFaceCastableFromExile(gameData, playerId, card)) {
            if (asCopy) {
                gameData.removeFromExile(cardId);
            }
            gameLogService.append(gameData, GameLog.cardThenUnlessHidden(gameData, card,
                    asCopy ? " cannot be cast from exile." : " cannot be cast from exile and stays exiled."));
            castNextFromQueue(gameData, playerId);
            return;
        }
        boolean backFaceOnly = modalBackFace(card) != null && gameData.pendingFreeCastAdventureIds.contains(cardId);
        boolean frontFaceOnly = gameData.pendingFreeCastFrontFaceIds.remove(cardId);
        // A modal double-faced card whose spell chooses its face as a mode is cast as its back face through that mode;
        // a copy of one may be cast as its back face too (CR 712.8b).
        boolean asAdventure = gameData.pendingFreeCastAdventureIds.remove(cardId)
                && card.getBackFaceCard() != null
                && (!asCopy && card.getCastingOption(AdventureCast.class).isPresent()
                || ExileFreeCastSupport.castsModalBackFaceWithoutMode(card));
        Card face = asAdventure ? card.createRuntimeCopyWithFace(card.getBackFaceCard()) : card;
        Card cardToCast = asCopy && !face.hasType(CardType.INSTANT) && !face.hasType(CardType.SORCERY)
                ? copySupport.createTokenCopyCard(face) : face;
        if (asAdventure && cardToCast == face) {
            cardToCast.freeze();
        }
        StackEntryType spellType = exileCastTargetSupport.mapCardTypeToSpellType(cardToCast);
        List<CardEffect> spellEffects = new ArrayList<>(cardToCast.getCastingCostsAndSpellEffects());
        ChooseOneEffect modal = spellEffects.stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElse(null);
        AdditionalSpellCostService.ExtractedCosts additionalCosts =
                additionalSpellCostService.peek(gameData, playerId, cardToCast);

        if (modal != null) {
            ModeCount count = modeCount(gameData, playerId, cardToCast, cardId, modal);
            if (count == null) {
                skipCardWithUnsupportedCost(gameData, playerId, card, asCopy);
                return;
            }
            ChooseOneEffect modeChoice = count.modeChoice();
            int maximumChoices = count.maximumChoices();
            boolean requiredOrAllModes = count.requiredOrAllModes();
            Card runtimeCard = cardToCast.createRuntimeCopy();
            List<Integer> offeredModes = new ArrayList<>(legalNextModeIndices(
                    gameData, runtimeCard, playerId, modeChoice, List.of(), maximumChoices));
            if (card.isModalDoubleFaced() && card.getBackFaceCard() != null) {
                // Only the faces the effect offered may be cast (CR 712.8c).
                offeredModes.removeIf(modeIndex -> modeIndex == 0 ? backFaceOnly : frontFaceOnly);
            }
            if (offeredModes.isEmpty()) {
                skipCardWithoutLegalMode(gameData, playerId, card, asCopy);
                return;
            }
            playerInputService.beginExileFreeCastModeChoice(
                    gameData, playerId, runtimeCard, modeChoice, spellType,
                    List.of(), offeredModes, maximumChoices, asCopy, false, requiredOrAllModes);
            return;
        }

        spendManaValueBudget(gameData, asAdventure
                ? gameData.manaValueOf(card.getBackFaceCard()) : gameData.manaValueOf(cardToCast));
        // What it announced (CR 601.2b): the way it pays an "[A] or [B]" cost and, kicked, its kicker's other costs.
        List<CardEffect> announcedEffects = freeCastCostAnnouncementSupport.announcedEffects(gameData, playerId,
                cardToCast, cardId, spellEffects);
        if (announcedEffects.stream().anyMatch(CostEffect.class::isInstance)) {
            if (!preparedEffectsPayable(gameData, playerId, cardToCast, announcedEffects)) {
                skipCardWithUnsupportedCost(gameData, playerId, card, asCopy);
                return;
            }
            castPreparedSpell(gameData, playerId, card, cardToCast, announcedEffects, spellType, asCopy,
                    additionalCosts.any() ? 0 : announcedXValue);
            return;
        }

        castPreparedSpell(gameData, playerId, card, cardToCast, spellEffects, spellType, asCopy, announcedXValue);
    }

    /**
     * Casts the queue's first card, {@code cardId}, through the cast session, which asks each step its caster
     * announces (CR 601.2) and goes on with the queue once the cast is made or isn't
     * ({@link #continueAfterSessionCast}). The faces offered are those the effect admits (CR 716.3a, 712.8c) that fit
     * the mana value the queue has left for it and can be cast now with a legal mode or target and a payable
     * additional cost, a split card's halves each judged alone (CR 709.3a). Returns false, leaving the card to the
     * queue's own cast, for a land, a modal double-faced card whose spell chooses its face as a mode, a copy of a permanent card or of a card with
     * another face, a card whose X, kicker or cost way its offer announced already, a face with a cost the session
     * doesn't ask ({@link SpellCastingService#sessionAsksEveryCastCost}), and a card with no face to offer, which the
     * queue skips with its reason.
     */
    private boolean castThroughSession(GameData gameData, UUID playerId, UUID cardId) {
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        if (exiled == null || gameData.pendingFreeCastXValues.containsKey(cardId)
                || announcedBeforeQueued(gameData, cardId)) {
            return false;
        }
        Card card = exiled.card();
        boolean asCopy = gameData.pendingFreeCastAsCopyIds.contains(cardId);
        if (card.hasType(CardType.LAND)
                || card.isModalDoubleFaced() && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)
                || asCopy && (card.getBackFaceCard() != null
                || !card.hasType(CardType.INSTANT) && !card.hasType(CardType.SORCERY))) {
            return false;
        }
        int manaValueLeft = manaValueAvailableFor(gameData, cardId);
        java.util.Set<SpellFace> faces = java.util.EnumSet.noneOf(SpellFace.class);
        for (SpellFace face : admittedFaces(gameData, card)) {
            Card characteristics = CastAnnouncer.characteristics(card, face);
            if (characteristics == null || characteristics.hasType(CardType.LAND)
                    || gameData.manaValueOf(characteristics) > manaValueLeft) {
                continue;
            }
            if (!SpellCastingService.sessionAsksEveryCastCost(characteristics)) {
                return false;
            }
            if (castableFromExile(gameData, playerId, characteristics)
                    && hasLegalModeOrTarget(gameData, playerId, characteristics)
                    && additionalSpellCostService.satisfiableWithoutManaCost(gameData, playerId, characteristics)) {
                faces.add(face);
            }
        }
        if (faces.isEmpty()) {
            return false;
        }
        gameData.pendingFreeCastQueue.removeFirst();
        gameData.pendingFreeCastAsCopyIds.remove(cardId);
        gameData.pendingFreeCastAdventureIds.remove(cardId);
        gameData.pendingFreeCastEitherFaceIds.remove(cardId);
        gameData.pendingFreeCastFrontFaceIds.remove(cardId);
        castSessionService.castDuringResolution(gameData, new Player(playerId, gameData.playerIdToName.get(playerId)),
                cardId, new CastSource.ResolutionCast(asCopy, false,
                        GameData.ResolutionCastFollowUp.FREE_CAST_QUEUE_GOES_ON, faces).forGeneric(0), true);
        return true;
    }

    /**
     * Whether the effect that queued the card {@code cardId} had its caster announce part of its cast already, as it
     * offered it (a copy's kicker, Soundwave, Sonic Spy): the queue's own cast goes on with that announcement.
     */
    private static boolean announcedBeforeQueued(GameData gameData, UUID cardId) {
        return gameData.freeCastKickerDecidedIds.contains(cardId) || gameData.freeCastKickedIds.contains(cardId)
                || gameData.freeCastKickerXValues.containsKey(cardId)
                || gameData.freeCastAnnouncedCostWays.containsKey(cardId)
                || gameData.freeCastModeManaPaidIds.contains(cardId);
    }

    /**
     * The faces the effect that queued {@code card} lets it be cast as ({@link #offerFaces}): an adventurer card's
     * Adventure alone or either face, a modal double-faced card's front or back face alone or either, a split card's
     * halves, each judged alone (CR 709.3a), else the card.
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
        if (card.getBackFaceCard() != null && card.getCastingOption(AdventureCast.class).isPresent()) {
            return otherFaceOnly ? java.util.EnumSet.of(SpellFace.ADVENTURE)
                    : gameData.pendingFreeCastEitherFaceIds.contains(cardId)
                    ? java.util.EnumSet.of(SpellFace.CARD, SpellFace.ADVENTURE) : java.util.EnumSet.of(SpellFace.CARD);
        }
        return java.util.EnumSet.of(SpellFace.CARD);
    }

    /**
     * Goes on with the queue after the cast session's cast of its card {@code cardId}, made or not ({@code made}): a
     * spell cast spends its mana value from a shared limit and marks its copy's "if you do" rider, done as the queue
     * finishes (CR 608.2c); a card not cast stays in exile for the effect to put where it puts the cards it doesn't
     * cast (a copy has already ceased to exist, CR 707.10a).
     */
    public void continueAfterSessionCast(GameData gameData, UUID playerId, UUID cardId, boolean made) {
        if (made) {
            gameData.freeCastCopyRiders.computeIfPresent(cardId, (id, rider) -> rider.casted());
            if (gameData.pendingFreeCastManaValueBudget != null) {
                gameData.stack.stream()
                        .filter(entry -> !entry.getEntryType().isAbility() && entry.getPhysicalCard() != null
                                && cardId.equals(entry.getPhysicalCard().getId()))
                        .reduce((earlier, later) -> later)
                        .ifPresent(spell -> spendManaValueBudget(gameData, gameData.spellManaValueOf(spell)));
            }
        } else {
            forgetUncastAnnouncement(gameData, cardId);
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
        return modeCount(gameData, playerId, cardToCast, cardId, modal, gameData.freeCastKickedIds.contains(cardId));
    }

    /** As {@link #modeCount(GameData, UUID, Card, UUID, ChooseOneEffect)}, for a cast that is {@code kicked} or not. */
    public ModeCount modeCount(GameData gameData, UUID playerId, Card cardToCast, UUID cardId,
                               ChooseOneEffect modal, boolean kicked) {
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
                ? maxEscalateModes(gameData, playerId, cardToCast, additionalCosts, modal)
                : modal.effectiveChoicesMax(additionalModes);
        if (modal.allModesWhenOptionalCostPaid()) {
            boolean paid = FreeCastCostAnnouncementSupport.optionalAllModesCostPaid(gameData, cardToCast, cardId);
            maximumChoices = paid ? modal.options().size() : modal.choicesRequired();
            modeChoice = paid ? modal.withChoiceCount(maximumChoices, maximumChoices) : modal;
        }
        boolean requiredOrAllModes = additionalCosts.hasEscalate()
                && additionalCosts.escalateCost().kind() == EscalateCost.Kind.ENTWINE;
        if (modeChoice.choicesRequired() > maximumChoices) {
            return null;
        }
        return new ModeCount(modeChoice, maximumChoices, requiredOrAllModes);
    }

    public void handleModeChoice(GameData gameData, Player player, String chosenLabel,
                                 ChoiceContext.ExileFreeCastModeChoice context) {
        if (!player.getId().equals(context.controllerId())) {
            throw new IllegalStateException("Not your mode choice");
        }

        List<Integer> chosenModeIndices = new ArrayList<>(context.chosenModeIndices());
        if (ChooseOneEffect.FINISH_MODE_SELECTION.equals(chosenLabel)) {
            if (chosenModeIndices.size() < context.effect().choicesRequired()) {
                throw new IllegalArgumentException("Not enough modes chosen");
            }
            if (!context.mayStopAt(chosenModeIndices.size())) {
                throw new IllegalArgumentException("Choose " + context.effect().choicesRequired()
                        + " modes or every mode");
            }
            gameData.interaction.clearAwaitingInput();
            finishModalCast(gameData, player, context, chosenModeIndices, chosenLabel);
            return;
        }

        Integer chosenModeIndex = null;
        for (Integer offeredModeIndex : context.offeredModeIndices()) {
            if (context.effect().options().get(offeredModeIndex).label().equals(chosenLabel)) {
                chosenModeIndex = offeredModeIndex;
                break;
            }
        }
        if (chosenModeIndex == null) {
            throw new IllegalArgumentException("Invalid mode: " + chosenLabel);
        }
        chosenModeIndices.add(chosenModeIndex);
        gameData.interaction.clearAwaitingInput();

        if (chosenModeIndices.size() >= context.maximumChoices()) {
            finishModalCast(gameData, player, context, chosenModeIndices, chosenLabel);
            return;
        }

        List<Integer> offeredModes = legalNextModeIndices(
                gameData, context.cardToCast(), context.controllerId(), context.effect(),
                chosenModeIndices, context.maximumChoices());
        if (offeredModes.isEmpty()) {
            if (!context.mayStopAt(chosenModeIndices.size())) {
                skipCardWithoutLegalMode(gameData, context.controllerId(), context.cardToCast(), context.copy());
            } else {
                finishModalCast(gameData, player, context, chosenModeIndices, chosenLabel);
            }
            return;
        }

        playerInputService.beginExileFreeCastModeChoice(
                gameData, context.controllerId(), context.cardToCast(), context.effect(), context.spellType(),
                chosenModeIndices, offeredModes, context.maximumChoices(), context.copy(), context.payManaCost(),
                context.requiredOrAllModes());
    }

    /**
     * Casts the queued modal spell with its modes chosen. A free cast announces the way it pays an "[A] or [B]"
     * additional cost after its modes and before its targets (CR 601.2b), each answer completing the last mode choice
     * again ({@link PayFreeCastCostIncreaseEffect.AfterModes}); its additional costs other than escalate are then paid
     * after its targets, as any queued spell's ({@link #beginSacrificeCostIfNeeded}), a spree or tiered cost as the
     * mana its chosen modes ask for ({@link #pricedModeCosts}).
     *
     * @param chosenLabel the answer that completed the mode choice
     */
    private void finishModalCast(GameData gameData, Player player,
                                 ChoiceContext.ExileFreeCastModeChoice context,
                                 List<Integer> chosenModeIndices, String chosenLabel) {
        if (context.payManaCost()) {
            outsideGameNormalCostCastSupport.castPreparedModalCard(
                    gameData, player, context, chosenModeIndices);
            return;
        }
        if (offersModeMana(gameData, context, chosenModeIndices, chosenLabel)) {
            return;
        }
        boolean modeManaPaid = gameData.freeCastModeManaPaidIds.contains(context.cardToCast().getId());
        PreparedModalCast prepared = prepareModalCast(
                gameData, context.cardToCast(), context.controllerId(), context.effect(), chosenModeIndices);
        Card castCard = prepared.card();
        List<CardEffect> castEffects = prepared.effects();
        StackEntryType castSpellType = context.spellType();
        int castXValue = prepared.effectiveXValue();
        // A modal double-faced card whose back-face option was chosen is cast as that face (encoded as 1,
        // as in the library-search cast path), so the back face's spell and permanent are the ones created.
        Card backFace = context.cardToCast().getBackFaceCard();
        if (context.cardToCast().isModalDoubleFaced() && backFace != null && castXValue == 1) {
            castCard = backFace;
            castEffects = new ArrayList<>(backFace.getCastingCostsAndSpellEffects());
            castSpellType = exileCastTargetSupport.mapCardTypeToSpellType(backFace);
            castXValue = 0;
        } else if (!additionalSpellCostService.peek(gameData, context.controllerId(), castCard).hasEscalate()) {
            if (freeCastCostAnnouncementSupport.asksBeforeTargets(gameData, context.controllerId(),
                    context.cardToCast(), context.cardToCast().getId(),
                    gameData.exileCastZone(context.cardToCast().getId()),
                    new PayFreeCastCostIncreaseEffect.AfterModes(new PayFreeCastCostIncreaseEffect.QueueCast(),
                            context, chosenLabel))) {
                return;
            }
            // Its additional costs were taken out as its modes were prepared; what it announced is paid after its
            // targets (CR 601.2h).
            List<CardEffect> announcedCosts = pricedModeCosts(context.cardToCast().getCastingCosts(),
                    modeManaPaid ? List.of() : chosenModeIndices);
            if (!FreeCastCostAnnouncementSupport.optionalAllModesCostPaid(gameData, context.cardToCast(),
                    context.cardToCast().getId())) {
                announcedCosts.remove(FreeCastCostAnnouncementSupport.optionalAllModesCost(context.cardToCast()));
            }
            List<CardEffect> withCosts = new ArrayList<>(freeCastCostAnnouncementSupport.announcedEffects(gameData,
                    context.controllerId(), context.cardToCast(), context.cardToCast().getId(), announcedCosts));
            withCosts.addAll(castEffects);
            castEffects = withCosts;
        }
        spendManaValueBudget(gameData, gameData.manaValueOf(castCard));
        if (chosenModeIndices.size() > 1
                && additionalSpellCostService.peek(gameData, context.controllerId(), castCard).hasEscalate()) {
            gameData.freeCastEscalateModeCounts.put(castCard.getId(), chosenModeIndices.size());
        }
        List<String> labels = chosenModeIndices.stream()
                .map(context.effect().options()::get)
                .map(ChooseOneEffect.ChooseOneOption::label)
                .toList();
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " chooses " + labels + " for ", castCard, "."));
        castPreparedSpell(gameData, context.controllerId(), context.cardToCast(), castCard,
                castEffects, castSpellType, context.copy(), castXValue);
    }

    /**
     * The mana the chosen modes of the queued modal spell cost (spree, tiered, mana escalate, CR 702.172a, 702.183a,
     * 702.120a): offered for payment when the caster's pool can't pay it, during which mana abilities may be activated
     * (CR 601.2g); its answer completes the mode choice again ({@link #completeModeManaOffer}).
     *
     * @return whether the payment was offered
     */
    private boolean offersModeMana(GameData gameData, ChoiceContext.ExileFreeCastModeChoice context,
                                   List<Integer> chosenModeIndices, String chosenLabel) {
        return offersModeMana(gameData, context, context.cardToCast(), context.controllerId(), chosenModeIndices,
                chosenLabel);
    }

    /**
     * As the queue's own offer, for any free cast's mode choice {@code modeChoice} of {@code card}: its answer
     * completes {@code modeChoice} again with {@code chosenLabel}, the mana paid.
     *
     * @return whether the payment was offered
     */
    public boolean offersModeMana(GameData gameData, ChoiceContext modeChoice, Card card, UUID controllerId,
                                  List<Integer> chosenModeIndices, String chosenLabel) {
        UUID cardId = card.getId();
        String mana = modeMana(gameData, controllerId, card, chosenModeIndices);
        if (mana.isEmpty() || gameData.freeCastModeManaPaidIds.contains(cardId)
                || spellCastingService.canPayFreeCastAdditionalMana(gameData, controllerId, card, mana)) {
            return false;
        }
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(card, controllerId,
                List.of(new MayPayModeManaForFreeCastEffect(modeChoice, chosenLabel)),
                com.github.laxika.magicalvibes.model.text.GameText.builder()
                        .text("Pay " + mana + " for the modes chosen for ")
                        .ref(com.github.laxika.magicalvibes.service.FaceDownVisibility.ref(gameData, card))
                        .text("?")
                        .build(), cardId, mana));
        if (!gameData.interaction.isAwaitingInput()) {
            playerInputService.processNextMayAbility(gameData);
        }
        return true;
    }

    /**
     * Answers the payment {@link #offersModeMana} offered: paid from the pool, the mode choice is completed again and
     * the cast pays the mana no more; otherwise the card isn't cast and the queue goes on.
     */
    public void completeModeManaOffer(GameData gameData, Player player, PendingMayAbility ability,
                                      MayPayModeManaForFreeCastEffect offer, boolean accepted) {
        ChoiceContext.ExileFreeCastModeChoice context = (ChoiceContext.ExileFreeCastModeChoice) offer.modeChoice();
        if (!payModeMana(gameData, player, ability, accepted)) {
            skipCardWithUnsupportedCost(gameData, context.controllerId(), context.cardToCast(), context.copy());
            return;
        }
        handleModeChoice(gameData, player, offer.chosenLabel(), context);
    }

    /**
     * Pays the mana {@link #offersModeMana} offered for the modes chosen for the pending ability's card, from the pool,
     * when it was accepted and the pool can pay it, and keeps that the cast paid it: whether it was paid.
     */
    public boolean payModeMana(GameData gameData, Player player, PendingMayAbility ability, boolean accepted) {
        com.github.laxika.magicalvibes.model.ManaPool pool = gameData.playerManaPools.get(player.getId());
        com.github.laxika.magicalvibes.model.ManaCost cost =
                new com.github.laxika.magicalvibes.model.ManaCost(ability.manaCost());
        if (!accepted || pool == null) {
            return false;
        }
        com.github.laxika.magicalvibes.model.ManaSpendContext context = ManaSpendRules.contextFor(manaSpendRules,
                gameData, player.getId(), pool, new ManaPaidFor.Spell(ability.sourceCard()));
        if (!cost.canPay(pool, context, 0)) {
            return false;
        }
        cost.pay(pool, context, 0);
        gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " pays " + ability.manaCost()
                + " for the modes chosen for ", ability.sourceCard(), "."));
        gameData.freeCastModeManaPaidIds.add(ability.sourceCard().getId());
        return true;
    }

    /** The mana the modes {@code chosenModeIndices} of {@code card} cost: spree, tiered and mana escalate. */
    private String modeMana(GameData gameData, UUID playerId, Card card, List<Integer> chosenModeIndices) {
        String mana = modeCostMana(card.getCastingCosts(), chosenModeIndices);
        EscalateCost escalate = additionalSpellCostService.peek(gameData, playerId, card).escalateCost();
        if (escalate != null && escalate.manaCost() != null && chosenModeIndices.size() > 1) {
            mana = mana + additionalSpellCostService.escalateManaSuffix(card, escalate, chosenModeIndices.size());
        }
        return mana;
    }

    /**
     * The modes a cast of the modal {@code card} from exile may choose next after {@code chosenModeIndices}, each
     * with a legal selection of targets (CR 601.2c, 700.2).
     */
    public List<Integer> legalNextModeIndices(GameData gameData, Card card, UUID controllerId,
                                              ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                              int maximumChoices) {
        return legalNextModeIndices(gameData, card, controllerId, modal, chosenModeIndices, maximumChoices,
                gameData.freeCastKickedIds.contains(card.getId()));
    }

    /** As above, for a cast that is {@code kicked} or not. */
    public List<Integer> legalNextModeIndices(GameData gameData, Card card, UUID controllerId,
                                              ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                              int maximumChoices, boolean kicked) {
        // Queued spells are cast from exile, never from a hand, so a split card can't be fused. A modal double-faced
        // card's mode casts one face, which the zone restrictions judge alone (CR 712.8c).
        return legalNextModeIndices(gameData, card, controllerId, modal, chosenModeIndices, maximumChoices, kicked,
                modeIndex -> !SplitCards.isFusedMode(card, modeIndex)
                        && (!card.isModalDoubleFaced() || card.getBackFaceCard() == null
                        || castableFromExile(gameData, controllerId,
                        modeIndex == 1 ? card.createRuntimeCopyWithFace(card.getBackFaceCard()) : card)));
    }

    /** As above, offering only the modes {@code modeAllowed} admits. */
    public List<Integer> legalNextModeIndices(GameData gameData, Card card, UUID controllerId,
                                              ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                              int maximumChoices, boolean kicked,
                                              java.util.function.IntPredicate modeAllowed) {
        return legalNextModeIndices(gameData, card, controllerId, modal, chosenModeIndices, maximumChoices,
                modeAllowed, selection -> isLegalModalSelection(gameData, card, controllerId, modal, selection,
                        maximumChoices, kicked));
    }

    /**
     * The modes a free cast of the modal {@code card} may choose next after {@code chosenModeIndices} (CR 700.2): not
     * one already chosen unless modes may repeat, one {@code modeAllowed} admits, one whose spree or tiered mana could
     * be paid (CR 702.172a, 702.183a), and, once the modes reach the number the spell specifies, a selection
     * {@code selectionAllowed} judges legal (its targets, CR 601.2c).
     */
    public List<Integer> legalNextModeIndices(GameData gameData, Card card, UUID controllerId,
                                              ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                              int maximumChoices, java.util.function.IntPredicate modeAllowed,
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
            String trialMana = modeCostMana(card.getCastingCosts(), trial);
            if (!spellCastingService.canPayFreeCastAdditionalMana(gameData, controllerId, card, trialMana)
                    && !freeCastCostIncreaseSupport.manaPayableWithManaAbilities(gameData, controllerId,
                    new ManaPaidFor.Spell(card), new com.github.laxika.magicalvibes.model.ManaCost(trialMana))) {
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
        try {
            PreparedModalCast prepared = prepareModalCast(
                    gameData, card, controllerId, modal, chosenModeIndices, null, maximumChoices, kicked);
            int manaValue = card.isModalDoubleFaced() && card.getBackFaceCard() != null
                    && chosenModeIndices.equals(List.of(1))
                    ? gameData.manaValueOf(card.getBackFaceCard()) : gameData.manaValueOf(prepared.card());
            if (manaValue > availableManaValue(gameData)) {
                return false;
            }
            if (!needsCastTarget(prepared.card(), prepared.effects())) {
                return true;
            }
            if (prepared.card().getMaxTargets() > 1) {
                // Each target is judged by the modes chosen, as a cast of them judges it: a split half's targets are
                // that half's alone (CR 709.3b).
                return exileCastTargetSupport.hasLegalTargetSet(gameData, prepared.card(), controllerId,
                        selectionEncoding(modal, chosenModeIndices, maximumChoices));
            }
            return !exileCastTargetSupport.firstSlotCandidates(
                    gameData, prepared.card(), prepared.effects(), controllerId).isEmpty();
        } catch (IllegalStateException | IllegalArgumentException ignored) {
            return false;
        }
    }

    /** The encoding of {@code chosenModeIndices} of {@code modal}, a cast that may choose up to {@code maximumChoices}. */
    private static int selectionEncoding(ChooseOneEffect modal, List<Integer> chosenModeIndices, int maximumChoices) {
        maximumChoices = Math.max(maximumChoices, modal.choicesMax());
        int[] indices = chosenModeIndices.stream().mapToInt(Integer::intValue).toArray();
        if (!modal.modesMayRepeat()) {
            return ChooseOneEffect.encodeModeSelection(modal.choicesRequired(), maximumChoices, indices);
        }
        ChooseOneEffect castModal = maximumChoices == modal.choicesMax() ? modal : new ChooseOneEffect(
                modal.options(), modal.optional(), modal.choicesRequired(), maximumChoices,
                modal.allModesWhenOptionalCostPaid(), modal.modesMayRepeat(), null,
                modal.modeCosts(), modal.modeBudget(), modal.choicesEqualModalXValue());
        return castModal.encodeRepeatedSelection(indices);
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
            try {
                if (test.test(prepareModalCast(gameData, card, controllerId, modal, List.of(modeIndex)).card())) {
                    matching.add(modeIndex);
                }
            } catch (IllegalStateException | IllegalArgumentException ignored) {
                // A mode that can't be prepared from here can't be cast from here either.
            }
        }
        return matching;
    }

    /**
     * Prepares a runtime copy of {@code card} cast with the chosen modes: their effects replace the
     * modal, their targets are declared, and a split half takes that half's characteristics.
     */
    public PreparedModalCast prepareModalCast(GameData gameData, Card card, UUID controllerId,
                                               ChooseOneEffect modal, List<Integer> chosenModeIndices) {
        return prepareModalCast(gameData, card, controllerId, modal, chosenModeIndices, null);
    }

    /**
     * As {@link #prepareModalCast(GameData, Card, UUID, ChooseOneEffect, List)}, for a cast that says
     * whether it is from the owner's hand, where a split card with fuse may cast both halves.
     * {@code null} infers it from whether {@code card} is still in the caster's hand.
     */
    public PreparedModalCast prepareModalCast(GameData gameData, Card card, UUID controllerId,
                                               ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                               Boolean castFromOwnHand) {
        return prepareModalCast(gameData, card, controllerId, modal, chosenModeIndices, castFromOwnHand,
                modal.choicesMax());
    }

    /**
     * As {@link #prepareModalCast(GameData, Card, UUID, ChooseOneEffect, List, Boolean)}, for a cast
     * that may choose up to {@code maximumChoices} modes, more than the card's own modal allows.
     */
    public PreparedModalCast prepareModalCast(GameData gameData, Card card, UUID controllerId,
                                               ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                               Boolean castFromOwnHand, int maximumChoices) {
        return prepareModalCast(gameData, card, controllerId, modal, chosenModeIndices, castFromOwnHand,
                maximumChoices, gameData.freeCastKickedIds.contains(card.getId()));
    }

    /** As above, for a cast that is {@code kicked} or not. */
    public PreparedModalCast prepareModalCast(GameData gameData, Card card, UUID controllerId,
                                               ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                               Boolean castFromOwnHand, int maximumChoices, boolean kicked) {
        maximumChoices = Math.max(maximumChoices, modal.choicesMax());
        ChooseOneEffect castModal = maximumChoices == modal.choicesMax() ? modal : new ChooseOneEffect(
                modal.options(), modal.optional(), modal.choicesRequired(), maximumChoices,
                modal.allModesWhenOptionalCostPaid(), modal.modesMayRepeat(), null,
                modal.modeCosts(), modal.modeBudget(), modal.choicesEqualModalXValue());
        int modeEncoding = selectionEncoding(modal, chosenModeIndices, maximumChoices);

        Card runtimeCard = card.createRuntimeCopy();
        List<CardEffect> effects = new ArrayList<>(runtimeCard.getCastingCostsAndSpellEffects());
        if (castModal != modal) {
            int modalIndex = effects.indexOf(modal);
            if (modalIndex >= 0) {
                effects.set(modalIndex, castModal);
            }
        }
        additionalSpellCostService.extractAndRemove(gameData, controllerId, runtimeCard, effects, false);
        int effectiveXValue = spellCastingService.prepareModalSpellCast(
                gameData, controllerId, runtimeCard, effects, modeEncoding, castFromOwnHand, kicked);
        return new PreparedModalCast(runtimeCard, effects, effectiveXValue);
    }

    private void castPreparedSpell(GameData gameData, UUID playerId, Card physicalCard,
                                   Card cardToCast, List<CardEffect> spellEffects,
                                   StackEntryType spellType, boolean asCopy, int effectiveXValue) {
        String playerName = gameData.playerIdToName.get(playerId);
        boolean castWithAdventure = !asCopy && cardToCast != physicalCard
                && physicalCard.getBackFaceCard() != null
                && physicalCard.getCastingOption(AdventureCast.class).isPresent();
        // A modal double-faced card cast as its back face is that face on the stack and the whole card in exile, as
        // a hand cast's is (CR 712.8c): the entry keeps the card it came from.
        boolean castAsModalBackFace = !asCopy && cardToCast != physicalCard && physicalCard.isModalDoubleFaced();
        ExiledCardEntry exiledEntry = gameData.findExiledCard(physicalCard.getId());
        UUID ownerId = exiledEntry == null ? physicalCard.getOwnerId() : exiledEntry.ownerId();

        // A spell that can't choose the graveyard cards it must target can't be cast (CR 601.2c).
        if (!spellCastingService.hasRequiredGraveyardTargets(gameData, playerId, cardToCast, spellEffects,
                effectiveXValue, null)) {
            skipWithoutLegalTargets(gameData, playerId, physicalCard, asCopy);
            return;
        }
        if (needsCastTarget(cardToCast, spellEffects)) {
            List<UUID> firstCandidates = exileCastTargetSupport.firstSlotCandidates(
                    gameData, cardToCast, spellEffects, playerId);
            boolean multiTarget = cardToCast.getMaxTargets() > 1;
            boolean hasLegalTargets = multiTarget
                    ? exileCastTargetSupport.hasLegalTargetSet(gameData, cardToCast, playerId)
                    : !firstCandidates.isEmpty();

            if (!hasLegalTargets) {
                skipWithoutLegalTargets(gameData, playerId, physicalCard, asCopy);
                return;
            }

            // Its cost increases are paid after its targets are chosen (CR 601.2c, 601.2g): when the pool can't pay
            // them, the target choice asks.
            if (freeCastCostIncreaseSupport.payOrDefer(gameData, playerId, cardToCast, cardToCast.getId(),
                    gameData.exileCastZone(physicalCard.getId()), new PayFreeCastCostIncreaseEffect.QueueCast())
                    == FreeCastCostIncreaseSupport.Payment.UNPAYABLE) {
                logUnpaidCostIncrease(gameData, physicalCard, asCopy);
                castNextFromQueue(gameData, playerId);
                return;
            }
            if (asCopy) {
                // A copy exists only as the spell being cast, so it leaves exile as casting begins; it is
                // carried by the target-choice context from here on.
                gameData.removeFromExile(physicalCard.getId());
            }
            freeCastTargetSupport.begin(gameData, playerId, castWithAdventure || castAsModalBackFace
                    ? new PermanentChoiceContext.ExileCastSpellTarget(
                            cardToCast, playerId, spellEffects, spellType, false, List.of(), 0, false, 0,
                            false, false, null, null, 0, physicalCard)
                    : new PermanentChoiceContext.ExileCastSpellTarget(
                            cardToCast, playerId, spellEffects, spellType, asCopy),
                    cardToCast, spellEffects, 0, kickedFreeCast(gameData, cardToCast, physicalCard), firstCandidates,
                    "Choose a target for " + physicalCard.getName() + ".");
            gameLogService.append(gameData, GameLog.textCardText(playerName + " casts ", physicalCard,
                    " without paying its mana cost — choosing target."));
            return;
        }

        StackEntry entry = new StackEntry(
                spellType, cardToCast, playerId, cardToCast.getName(),
                spellEffects, effectiveXValue, (UUID) null, null
        );
        entry.setCopy(asCopy);
        entry.setCastCopy(asCopy);
        if (castWithAdventure) {
            entry.setPhysicalCard(physicalCard);
            entry.setCastWithAdventure(true);
        } else if (castAsModalBackFace) {
            entry.setPhysicalCard(physicalCard);
        }
        if (!asCopy) {
            entry.setSourceZone(Zone.EXILE);
            entry.setOwnerIdOverride(ownerId);
        }
        // A modal spell's modes are chosen before its cost increases are paid (CR 601.2b, 601.2g), so the payment of
        // one the pool can't cover is asked here; any other spell's was asked as the queue reached it. A spell whose
        // graveyard card targets are chosen as it is cast pays once they are (CR 601.2c, 601.2h).
        FreeCastCostIncreaseSupport.Payment payment = spellCastingService.choosesGraveyardTargetsAsCast(gameData,
                playerId, cardToCast, spellEffects, effectiveXValue)
                ? freeCastCostIncreaseSupport.payOrDefer(gameData, playerId, cardToCast, cardToCast.getId(),
                        gameData.exileCastZone(physicalCard.getId()), new PayFreeCastCostIncreaseEffect.QueueCast())
                : freeCastCostIncreaseSupport.payOrAsk(gameData, playerId, cardToCast, cardToCast.getId(),
                        gameData.exileCastZone(physicalCard.getId()),
                        new PayFreeCastCostIncreaseEffect.QueueEntryCast(entry, physicalCard));
        if (payment == FreeCastCostIncreaseSupport.Payment.ASKED) {
            return;
        }
        if (payment == FreeCastCostIncreaseSupport.Payment.UNPAYABLE) {
            logUnpaidCostIncrease(gameData, physicalCard, asCopy);
            castNextFromQueue(gameData, playerId);
            return;
        }
        putPreparedSpellOnStack(gameData, entry, physicalCard);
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
        forgetUncastAnnouncement(gameData, physicalCard.getId());
        castNextFromQueue(gameData, playerId);
    }

    /** Whether the free cast of {@code cardToCast}, the face of {@code physicalCard} cast, announced its kicker. */
    private static boolean kickedFreeCast(GameData gameData, Card cardToCast, Card physicalCard) {
        return gameData.freeCastKickedIds.contains(cardToCast.getId())
                || gameData.freeCastKickedIds.contains(physicalCard.getId());
    }

    private void putPreparedSpellOnStack(GameData gameData, StackEntry entry, Card physicalCard) {
        UUID playerId = entry.getControllerId();
        if (beginSacrificeCostIfNeeded(gameData, entry)) return;
        gameData.removeFromExile(physicalCard.getId());
        CastOfferRounds.cast(gameData, entry);
        gameData.stack.add(entry);
        spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(entry, Zone.EXILE)
                .logged(GameLog.textCardText(gameData.playerIdToName.get(playerId) + " casts ",
                        physicalCard, " without paying its mana cost.")));
        gameData.freeCastCopyRiders.computeIfPresent(physicalCard.getId(), (id, rider) -> rider.casted());
        castNextFromQueue(gameData, playerId);
    }

    /**
     * Answers the payment question of a queued modal spell with its modes chosen ({@link #castPreparedSpell}): paid,
     * it is put onto the stack, paying from the pool; otherwise it is skipped as an uncast card and the queue goes on.
     */
    public void resumePreparedCastAfterCostIncreaseDecision(GameData gameData,
                                                            PayFreeCastCostIncreaseEffect.QueueEntryCast cast,
                                                            Zone zone, boolean paid) {
        StackEntry entry = cast.entry();
        if (paid && spellCastingService.payFreeCastCostIncreases(gameData, entry.getControllerId(), entry.getCard(),
                zone)) {
            putPreparedSpellOnStack(gameData, entry, cast.physicalCard());
            return;
        }
        logUnpaidCostIncrease(gameData, cast.physicalCard(), entry.isCopy());
        castNextFromQueue(gameData, entry.getControllerId());
    }

    /**
     * Pays a prepared free cast's additional costs once its targets are chosen (CR 601.2h), one after another, each
     * asking for what pays it: the costs after the one being paid wait in {@link GameData#freeCastCostsLeftToPay} and
     * are taken up again as it is paid ({@link #completeCastAfterDiscard}). A spell whose kicker was announced
     * ({@link FreeCastCostAnnouncementSupport}) is kicked.
     *
     * @return whether the cast paused for a choice; otherwise every cost it could pay is paid
     */
    public boolean beginSacrificeCostIfNeeded(GameData gameData, StackEntry entry) {
        return beginGraveyardTargetsThenCosts(gameData, entry);
    }

    /**
     * As {@link #beginSacrificeCostIfNeeded(GameData, StackEntry)}, for a cast of a revealed card after which the other
     * revealed cards not cast go on the bottom of {@code ownerId}'s library (ripple, CR 702.60a). When the cast pauses
     * to pay a cost, they wait in {@link GameData#freeCastRevealedCardsToBottom} and go there once it is cast
     * ({@link #completeCastAfterDiscard}); otherwise the caller puts them there.
     *
     * @param cardsToBottom the revealed cards not cast, or null when there are none to put there
     */
    public boolean beginSacrificeCostIfNeeded(GameData gameData, StackEntry entry, UUID ownerId,
                                              List<Card> cardsToBottom) {
        UUID cardId = entry.getCard().getId();
        if (cardsToBottom != null) {
            gameData.freeCastRevealedCardsToBottom.put(cardId,
                    new GameData.RevealedCardsToBottom(ownerId, cardsToBottom));
        }
        boolean paused = beginGraveyardTargetsThenCosts(gameData, entry);
        if (!paused) {
            gameData.freeCastRevealedCardsToBottom.remove(cardId);
        }
        return paused;
    }

    /**
     * Asks for the graveyard cards the prepared spell targets, when they are chosen as it is cast (CR 601.2c), before
     * its costs are paid (CR 601.2h); the answer goes on through {@link #completeCastAfterGraveyardTargets}. When
     * there are none to ask for, its costs are paid at once ({@link #payCostsAfterTargets}).
     */
    private boolean beginGraveyardTargetsThenCosts(GameData gameData, StackEntry entry) {
        return spellCastingService.beginResolutionCastGraveyardTargetChoice(gameData, entry)
                || payCostsAfterTargets(gameData, entry);
    }

    /**
     * Goes on with the prepared spell that paused to ask for its graveyard targets, once {@code chosenCardIds} are
     * chosen ({@link SpellCastingService#beginResolutionCastGraveyardTargetChoice}): it pays its costs
     * ({@link #payCostsAfterTargets}) and is put onto the stack.
     */
    public void completeCastAfterGraveyardTargets(GameData gameData, StackEntry entry, List<UUID> chosenCardIds) {
        if (chosenCardIds != null) {
            entry.setTargetCardIds(new ArrayList<>(chosenCardIds));
        }
        if (payCostsAfterTargets(gameData, entry)) {
            return;
        }
        putPausedCastOnStack(gameData, entry);
    }

    /**
     * Pays the prepared spell's costs once all its targets are chosen (CR 601.2c, 601.2h): the cost increases its
     * target choice left for them ({@link FreeCastCostIncreaseSupport#askAfterGraveyardTargets}), the mana a graveyard
     * cast ({@link GameData#pausedGraveyardCasts}) is cast for, then its additional costs. Mana its caster's pool
     * doesn't cover is asked for first, so mana abilities may be activated (CR 601.2g,
     * {@link FreeCastCostIncreaseSupport#askGraveyardCastMana}); the answer goes on through
     * {@link #resumeGraveyardCastAfterManaDecision}. A graveyard cast that can't pay its costs isn't cast
     * ({@link #abandonGraveyardCast}).
     *
     * @return whether the cast paused for a choice or was abandoned; otherwise every cost is paid
     */
    private boolean payCostsAfterTargets(GameData gameData, StackEntry entry) {
        PaymentSnapshot beforeIncrease = beforePayment(gameData, entry.getControllerId());
        if (freeCastCostIncreaseSupport.askAfterGraveyardTargets(gameData, entry)) {
            return true;
        }
        recordCostIncreasePaid(gameData, entry.getCard().getId(), entry.getControllerId(), beforeIncrease);
        GameData.PausedGraveyardCast pausedGraveyardCast = pausedGraveyardCast(gameData, entry);
        if (pausedGraveyardCast != null && pausedGraveyardCast.manaUnpaid()
                && !payGraveyardCastMana(gameData, entry, pausedGraveyardCast)) {
            if (!freeCastCostIncreaseSupport.askGraveyardCastMana(gameData, entry, pausedGraveyardCast.cast())) {
                abandonGraveyardCast(gameData, pausedGraveyardCast.cast(),
                        " can't be cast because its mana cost can't be paid.");
            }
            return true;
        }
        return beginCostsOrAbandon(gameData, entry);
    }

    /**
     * Casts the graveyard spell {@code gct}, prepared as {@code entry} without targets chosen yet, that pays mana (its
     * mana cost, or a chosen tier's cost): its graveyard card targets are chosen, then its mana and additional costs
     * are paid ({@link #payCostsAfterTargets}), and it is put onto the stack as the graveyard cast it is
     * ({@link #finishGraveyardCast}). The card has left its graveyard; a cast that can't be finished puts it back.
     */
    public void castGraveyardSpellPayingMana(GameData gameData, StackEntry entry,
                                             PermanentChoiceContext.GraveyardCastSpellTarget gct) {
        gameData.pausedGraveyardCasts.put(gct.cardToCast().getId(), new GameData.PausedGraveyardCast(gct, null, true));
        if (beginGraveyardTargetsThenCosts(gameData, entry)) {
            return;
        }
        putPausedCastOnStack(gameData, entry);
    }

    /**
     * Answers the mana question of a graveyard cast prepared as {@code entry}
     * ({@link FreeCastCostIncreaseSupport#askGraveyardCastMana}), its caster having activated the mana abilities they
     * chose (CR 601.2g): accepted, its mana is paid from the pool, then its additional costs, and it is put onto the
     * stack; declined, or with mana the pool still doesn't cover, it isn't cast ({@link #abandonGraveyardCast}).
     */
    public void resumeGraveyardCastAfterManaDecision(GameData gameData, StackEntry entry, boolean accepted) {
        GameData.PausedGraveyardCast pausedGraveyardCast = pausedGraveyardCast(gameData, entry);
        if (pausedGraveyardCast == null) {
            throw new IllegalStateException("No paused graveyard cast for " + entry.getCard().getName());
        }
        if (!accepted) {
            abandonGraveyardCast(gameData, pausedGraveyardCast.cast(), " remains in its owner's graveyard.");
            return;
        }
        if (!payGraveyardCastMana(gameData, entry, pausedGraveyardCast)) {
            abandonGraveyardCast(gameData, pausedGraveyardCast.cast(),
                    " can't be cast because its mana cost can't be paid.");
            return;
        }
        if (beginCostsOrAbandon(gameData, entry)) {
            return;
        }
        putPausedCastOnStack(gameData, entry);
    }

    /**
     * As {@link #beginCosts}; a graveyard cast whose additional cost can't be paid isn't cast
     * ({@link #abandonGraveyardCast}), and counts as paused.
     */
    private boolean beginCostsOrAbandon(GameData gameData, StackEntry entry) {
        try {
            return beginCosts(gameData, entry);
        } catch (IllegalStateException unpayable) {
            GameData.PausedGraveyardCast pausedGraveyardCast = pausedGraveyardCast(gameData, entry);
            if (pausedGraveyardCast == null) {
                throw unpayable;
            }
            abandonGraveyardCast(gameData, pausedGraveyardCast.cast(),
                    " can't be cast because its additional cost can't be paid.");
            return true;
        }
    }

    /**
     * The state a payment is about to change: a copy of its payer's mana pool, null when they have none, and the stack,
     * to find the abilities the payment triggers ({@link #triggeredSince}).
     */
    public record PaymentSnapshot(ManaPool pool, List<StackEntry> stack) {
    }

    /** The state before {@code casterId} makes a payment ({@link PaymentSnapshot}). */
    public static PaymentSnapshot beforePayment(GameData gameData, UUID casterId) {
        ManaPool pool = gameData.playerManaPools.get(casterId);
        return new PaymentSnapshot(pool == null ? null : new ManaPool(pool), new ArrayList<>(gameData.stack));
    }

    /**
     * Records on the paused graveyard cast of the card with id {@code cardId}, if there is one, the cost increases its
     * caster just paid out of the pool {@code beforeIncrease} holds ({@link #beforePayment}) and the abilities that
     * payment triggered (a tax paid, Tax Taker), to be undone if the cast can't be finished
     * ({@link #abandonGraveyardCast}). Nothing is recorded when nothing was paid.
     */
    public static void recordCostIncreasePaid(GameData gameData, UUID cardId, UUID casterId,
                                              PaymentSnapshot beforeIncrease) {
        ManaPool pool = gameData.playerManaPools.get(casterId);
        if (beforeIncrease.pool() != null && pool != null
                && beforeIncrease.pool().getTotalAllMana() > pool.getTotalAllMana()) {
            List<StackEntry> triggers = triggeredSince(gameData, beforeIncrease.stack());
            gameData.pausedGraveyardCasts.computeIfPresent(cardId,
                    (id, paused) -> paused.withCostIncreasePaid(beforeIncrease.pool(), triggers));
        }
    }

    /** The stack entries added since the stack was {@code stackBefore}. */
    private static List<StackEntry> triggeredSince(GameData gameData, List<StackEntry> stackBefore) {
        return gameData.stack.stream()
                .filter(stacked -> stackBefore.stream().noneMatch(before -> before == stacked))
                .toList();
    }

    /** The graveyard cast the prepared spell is, while it waits to be put on the stack, or null. */
    private static GameData.PausedGraveyardCast pausedGraveyardCast(GameData gameData, StackEntry entry) {
        return entry.getSourceZone() == Zone.GRAVEYARD
                ? gameData.pausedGraveyardCasts.get(entry.getCard().getId()) : null;
    }

    /**
     * Pays from the pool the mana the graveyard cast is cast for: its mana cost, or the generic mana it is cast for
     * instead (CR 118.9), with a chosen tier's cost, an additional cost paid even for a free cast (CR 702.183a). The
     * Phyrexian mana paid with life is recorded on {@code entry}, the prepared spell, and the pool, the life and the
     * triggers of the payment on its paused record, to be undone if the cast can't be finished.
     *
     * @return whether it was paid
     */
    private boolean payGraveyardCastMana(GameData gameData, StackEntry entry,
                                         GameData.PausedGraveyardCast pausedGraveyardCast) {
        PermanentChoiceContext.GraveyardCastSpellTarget gct = pausedGraveyardCast.cast();
        Card spellCard = gct.castWithAdventure() ? gct.cardToCast().getBackFaceCard() : gct.cardToCast();
        PaymentSnapshot beforeMana = beforePayment(gameData, gct.controllerId());
        int lifeBeforeMana = gameData.getLife(gct.controllerId());
        try {
            // The cost its caster named before its targets: its mana cost or a permanent's alternative cost (CR 118.9a).
            entry.setPhyrexianManaPaidWithLife(spellCastingService.payingAnnouncedAlternativeCost(gameData,
                    FreeCastCostAnnouncementSupport.announcedAlternativeCostId(gameData, gct.cardToCast().getId()),
                    () -> spellCastingService.paySpellManaCostFromNonHandZone(gameData,
                            gct.controllerId(), spellCard, gct.xValue(), Zone.GRAVEYARD, gct.anyManaType(),
                            gct.withoutPayingManaCost() ? "{" + gct.baseGenericCost() + "}" : null,
                            gct.tieredManaCost() == null ? "" : gct.tieredManaCost())));
        } catch (IllegalStateException unpayable) {
            return false;
        }
        gameData.pausedGraveyardCasts.put(gct.cardToCast().getId(),
                pausedGraveyardCast.withManaPaid(beforeMana.pool(), triggeredSince(gameData, beforeMana.stack()),
                        Math.max(0, lifeBeforeMana - gameData.getLife(gct.controllerId()))));
        if (gct.castWithAdventure()) {
            int manaSpent = gameData.getSpellCastManaSpent(spellCard.getId());
            gameData.clearSpellCastManaSpent(spellCard.getId());
            gameData.addSpellCastManaSpent(gct.cardToCast().getId(), manaSpent);
        }
        return true;
    }

    /**
     * Abandons the graveyard cast {@code gct} before it reaches the stack, logged with {@code reason}: it forgets the
     * cast, its paused record included, the mana it paid (its cost increases too) goes back to its caster's pool and
     * the life it paid to their life total as the payment is canceled, the abilities that payment triggered are taken
     * off the stack and what it granted the spell is forgotten (CR 734.1), the card goes back to its owner's graveyard
     * and the resolution goes on.
     */
    public void abandonGraveyardCast(GameData gameData, PermanentChoiceContext.GraveyardCastSpellTarget gct,
                                     String reason) {
        GameData.PausedGraveyardCast paused = gameData.pausedGraveyardCasts.remove(gct.cardToCast().getId());
        if (paused != null && paused.poolBeforeMana() != null) {
            gameData.playerManaPools.put(gct.controllerId(), new ManaPool(paused.poolBeforeMana()));
            gameData.stack.removeIf(stacked -> paused.manaPaymentTriggers().stream()
                    .anyMatch(trigger -> trigger == stacked));
        }
        if (paused != null && paused.lifePaid() > 0) {
            gameData.playerLifeTotals.merge(gct.controllerId(), paused.lifePaid(), Integer::sum);
            gameData.rulesEvents.emit(new LifeEvent.LossCanceled(gct.controllerId(), paused.lifePaid()));
        }
        gameData.forgetUndoneCast(gct.cardToCast().getId());
        if (gct.castWithAdventure()) {
            gameData.forgetUndoneCast(gct.cardToCast().getBackFaceCard().getId());
        }
        FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, gct.cardToCast().getId());
        if (gameQueryService.findCardInGraveyardById(gameData, gct.physicalCard().getId()) == null) {
            UUID ownerId = gct.ownerId() != null ? gct.ownerId() : gct.controllerId();
            graveyardService.addCardToGraveyard(gameData, ownerId, gct.physicalCard());
        }
        gameLogService.append(gameData, GameLog.cardThen(gct.cardToCast(), reason));
        copySupport.flushDeferredGraveyardCastCopies(gameData);
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    private boolean beginCosts(GameData gameData, StackEntry entry) {
        markAnnouncedKicker(gameData, entry);
        Integer escalateModes = gameData.freeCastEscalateModeCounts.remove(entry.getCard().getId());
        if (escalateModes != null) {
            return beginEscalateCost(gameData, entry, escalateModes);
        }
        while (true) {
            parkLaterCosts(gameData, entry);
            if (beginOneCost(gameData, entry)) {
                return true;
            }
            boolean unpaidCostLeft = entry.getEffectsToResolve().stream().anyMatch(CostEffect.class::isInstance);
            if (!restoreNextCost(gameData, entry) || unpaidCostLeft) {
                break;
            }
        }
        forgetAnnouncement(gameData, entry.getCard().getId());
        gameData.freeCastKickerDecidedIds.remove(entry.getCard().getId());
        return false;
    }

    /**
     * The spell is kicked when its kicker was accepted as it was announced, for its card or the physical card, and a
     * kicker with {X} gives it the X announced (CR 601.2b).
     */
    private static void markAnnouncedKicker(GameData gameData, StackEntry entry) {
        boolean kicked = gameData.freeCastKickedIds.remove(entry.getCard().getId());
        Integer kickerX = gameData.freeCastKickerXValues.remove(entry.getCard().getId());
        if (entry.getPhysicalCard() != null) {
            kicked |= gameData.freeCastKickedIds.remove(entry.getPhysicalCard().getId());
            Integer physicalX = gameData.freeCastKickerXValues.remove(entry.getPhysicalCard().getId());
            kickerX = kickerX != null ? kickerX : physicalX;
        }
        if (kicked) {
            entry.setKicked(true);
        }
        if (kickerX != null && entry.isKicked()) {
            entry.setXValue(kickerX);
        }
    }

    /** Keeps only the first of the entry's additional costs on it; the others wait to be paid after it. */
    private static void parkLaterCosts(GameData gameData, StackEntry entry) {
        List<CardEffect> costs = entry.getEffectsToResolve().stream().filter(CostEffect.class::isInstance).toList();
        if (costs.size() < 2) {
            return;
        }
        List<CardEffect> later = new ArrayList<>(costs.subList(1, costs.size()));
        List<CardEffect> kept = new ArrayList<>(entry.getEffectsToResolve());
        for (CardEffect cost : later) {
            for (int i = 0; i < kept.size(); i++) {
                if (kept.get(i) == cost) {
                    kept.remove(i);
                    break;
                }
            }
        }
        entry.replaceEffectsToResolve(kept);
        List<CardEffect> waiting = new ArrayList<>(later);
        waiting.addAll(gameData.freeCastCostsLeftToPay.getOrDefault(entry.getCard().getId(), List.of()));
        gameData.freeCastCostsLeftToPay.put(entry.getCard().getId(), List.copyOf(waiting));
    }

    /** Puts the costs waiting after the one just paid back onto the entry: whether there were any. */
    private static boolean restoreNextCost(GameData gameData, StackEntry entry) {
        List<CardEffect> waiting = gameData.freeCastCostsLeftToPay.remove(entry.getCard().getId());
        if (waiting == null || waiting.isEmpty()) {
            return false;
        }
        List<CardEffect> effects = new ArrayList<>(entry.getEffectsToResolve());
        effects.addAll(waiting);
        entry.replaceEffectsToResolve(effects);
        return true;
    }

    /** Forgets what the free cast of {@code cardId} announced, once it is cast or isn't (CR 601.2b). */
    private static void forgetAnnouncement(GameData gameData, UUID cardId) {
        gameData.freeCastModeManaPaidIds.remove(cardId);
        gameData.freeCastAnnouncedCostWays.remove(cardId);
        gameData.freeCastKickedIds.remove(cardId);
        gameData.freeCastKickerXValues.remove(cardId);
        gameData.freeCastCostsLeftToPay.remove(cardId);
        gameData.resolutionCastAlternativeCostIds.remove(cardId);
    }

    /**
     * Asks for, or pays, the entry's one additional cost.
     *
     * @return whether the cast paused for a choice or a death replacement question
     */
    private boolean beginOneCost(GameData gameData, StackEntry entry) {
        List<CardEffect> costs = entry.getEffectsToResolve().stream().filter(CostEffect.class::isInstance).toList();
        UUID controllerId = entry.getControllerId();
        if (costs.size() == 1 && costs.getFirst() instanceof AnyOfCost anyOf) {
            List<FreeCastCostAnnouncementSupport.CostWay> ways = freeCastCostAnnouncementSupport.payableWays(
                    gameData, controllerId, entry.getCard(), anyOf);
            if (ways.isEmpty()) throw new IllegalStateException("Nothing can pay the additional cost");
            if (ways.size() == 1) {
                return payFreeCastAlternative(gameData, entry, anyOf, ways.getFirst());
            }
            askHowToPay(gameData, entry, ways);
            return true;
        }
        if (costs.size() == 1 && costs.getFirst() instanceof ForageCost forage) {
            String announced = gameData.freeCastAnnouncedCostWays.remove(entry.getCard().getId());
            List<FreeCastCostAnnouncementSupport.CostWay> ways = freeCastCostAnnouncementSupport.payableForageWays(
                    gameData, controllerId, entry.getCard(), forage);
            if (ways.isEmpty()) throw new IllegalStateException("Nothing can pay the forage");
            String way = ways.stream().map(FreeCastCostAnnouncementSupport.CostWay::label)
                    .filter(label -> label.equals(announced)).findFirst()
                    .orElse(ways.size() == 1 ? ways.getFirst().label() : null);
            if (way == null) {
                askHowToPay(gameData, entry, ways);
            } else if (way.equals(FreeCastCostAnnouncementSupport.FORAGE_FOOD)) {
                gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.FreeCastSacrificeCost(entry));
                playerInputService.beginPermanentChoice(gameData, controllerId,
                        freeCastCostAnnouncementSupport.foodCandidates(gameData, controllerId, forage),
                        "Choose a Food to sacrifice to forage for " + entry.getCard().getName() + ".");
            } else {
                beginFreeCastGraveyardExile(gameData, entry, forage.consumedGraveyardCardCount(), true,
                        freeCastCostAnnouncementSupport.graveyardCandidates(gameData, controllerId, entry.getCard()));
            }
            return true;
        }
        if (costs.size() == 1 && costs.getFirst() instanceof ExileCardsFromGraveyardCost exileCost
                && exileCost.form() == ExileCardsFromGraveyardCost.Form.EXACTLY) {
            beginFreeCastGraveyardExile(gameData, entry, exileCost.count(), false,
                    freeCastCostAnnouncementSupport.graveyardCandidates(gameData, controllerId, entry.getCard())
                            .stream().filter(card -> exileCost.requiredType() == null
                                    || card.hasType(exileCost.requiredType()))
                            .filter(card -> exileCost.predicate() == null
                                    || predicateEvaluationService.matchesCardPredicate(
                                    card, exileCost.predicate(), null, gameData, controllerId))
                            .toList());
            return true;
        }
        if (costs.size() == 1 && costs.getFirst() instanceof PayLifeCost lifeCost) {
            if (askFreeCastLifeCostFirst(gameData, entry, lifeCost.fixedAmount())) {
                return true;
            }
            spellCastingService.payAdditionalCostsForFreeCast(gameData, entry,
                    AdditionalSpellCostService.CostSelection.none());
            return false;
        }
        if (costs.size() == 1 && costs.getFirst() instanceof SacrificePermanentCost sacrificeCost
                && sacrificeCost.multiple() && sacrificeCost.exactCount() && !sacrificeCost.optional()) {
            List<UUID> candidates = gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                    .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                            gameData, permanent, sacrificeCost.filter())
                            && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                    .map(com.github.laxika.magicalvibes.model.Permanent::getId).toList();
            if (candidates.size() < sacrificeCost.count()) {
                throw new IllegalStateException("Not enough permanents to pay the sacrifice cost");
            }
            playerInputService.beginMultiPermanentChoice(gameData, controllerId, candidates, sacrificeCost.count(),
                    new MultiPermanentChoiceContext.FreeCastTapCost(entry, sacrificeCost.count()),
                    "Choose " + sacrificeCost.description() + " to sacrifice to cast "
                            + entry.getCard().getName() + ".");
            return true;
        }
        if (costs.size() == 1 && costs.getFirst() instanceof com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost) {
            List<UUID> candidates = gameQueryService.choosablePermanentIds(gameData,
                    spellCastingService.beholdCostCandidates(gameData, entry));
            if (candidates.isEmpty()) throw new IllegalStateException("No object can pay the behold cost");
            gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.FreeCastBeholdCost(entry));
            playerInputService.beginPermanentChoice(gameData, entry.getControllerId(), candidates,
                    "Choose a permanent or hand card to behold for " + entry.getCard().getName() + ".");
            return true;
        }
        if (costs.size() == 1 && costs.getFirst() instanceof DiscardCardTypeCost) {
            beginFreeCastDiscard(gameData, entry);
            return true;
        }
        if (costs.size() == 1 && costs.getFirst() instanceof PayManaCost) {
            // Only the alternative's own mana is paid when the spell's mana cost isn't (CR 601.2f).
            spellCastingService.payAdditionalCostsForFreeCast(gameData, entry,
                    AdditionalSpellCostService.CostSelection.none());
            return false;
        }
        if (costs.size() == 1 && costs.getFirst() instanceof PutCounterOnControlledCreatureCost) {
            beginFreeCastCounters(gameData, entry, gameData.playerBattlefields
                    .getOrDefault(entry.getControllerId(), List.of()).stream()
                    .map(com.github.laxika.magicalvibes.model.Permanent::getId)
                    .filter(id -> canPutCountersAsFreeCastCost(gameData, entry, id))
                    .toList());
            return true;
        }
        if (costs.size() == 1 && costs.getFirst() instanceof TapMultiplePermanentsCost tapCost) {
            List<UUID> candidates = gameData.playerBattlefields.getOrDefault(entry.getControllerId(), List.of())
                    .stream()
                    .filter(permanent -> !permanent.isTapped()
                            && predicateEvaluationService.matchesPermanentPredicate(
                            gameData, permanent, tapCost.filter())
                            && !gameQueryService.cantBeChosen(gameData, permanent))
                    .map(com.github.laxika.magicalvibes.model.Permanent::getId).toList();
            // A spell cast without paying its mana cost announces X = 0.
            int required = tapCost.count() instanceof com.github.laxika.magicalvibes.model.amount.Fixed fixed
                    ? fixed.value() : 0;
            if (candidates.size() < required) {
                throw new IllegalStateException("Not enough untapped permanents to pay the tap cost");
            }
            playerInputService.beginMultiPermanentChoice(gameData, entry.getControllerId(), candidates,
                    required, new MultiPermanentChoiceContext.FreeCastTapCost(entry, required),
                    "Choose " + required + " untapped permanents to tap to cast "
                            + entry.getCard().getName() + ".");
            return true;
        }
        if (costs.size() == 1 && costs.getFirst() instanceof ReturnPermanentToHandCost returnCost
                && !returnCost.multiple()) {
            // "As an additional cost to cast this spell, return a land you control to its owner's hand"
            // (Devour in Flames) still has to be paid when the spell is cast without paying its mana cost.
            List<UUID> candidates = gameData.playerBattlefields.getOrDefault(entry.getControllerId(), List.of()).stream()
                    .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                            gameData, permanent, returnCost.filter())
                            && !gameQueryService.cantBeChosen(gameData, permanent))
                    .map(com.github.laxika.magicalvibes.model.Permanent::getId).toList();
            if (candidates.isEmpty()) throw new IllegalStateException("Nothing can pay the return-to-hand cost");
            gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.FreeCastSacrificeCost(entry));
            playerInputService.beginPermanentChoice(gameData, entry.getControllerId(), candidates,
                    "Choose a permanent to return to its owner's hand to cast " + entry.getCard().getName() + ".");
            return true;
        }
        if (costs.size() == 1 && costs.getFirst() instanceof SacrificePermanentCost sacrificeCost
                && !sacrificeCost.optional() && !sacrificeCost.multiple()) {
            List<UUID> candidates = gameData.playerBattlefields.getOrDefault(entry.getControllerId(), List.of()).stream()
                    .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                            gameData, permanent, sacrificeCost.filter())
                            && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent)
                            && !(sacrificeCost.excludeSource()
                            && permanent.getCard().getId().equals(entry.getCard().getId())))
                    .map(com.github.laxika.magicalvibes.model.Permanent::getId).toList();
            beginFreeCastSacrifice(gameData, entry, candidates, sacrificeCost.description());
            return true;
        }
        if (entry.getEffectsToResolve().stream()
                .anyMatch(effect -> effect instanceof SacrificePermanentCost sacrifice && sacrifice.allForm())) {
            if (spellCastingService.askFreeCastSacrificeAllFirst(gameData, entry)) {
                // CR 616.1: a creature it sacrifices needs its death replacement chosen first. The cast is paused
                // like a chosen sacrifice and completed as one, with no permanent chosen, once every answer is in.
                gameData.pendingDeathReplacementChoiceReplay = new GameData.PermanentChoiceReplay(
                        new com.github.laxika.magicalvibes.model.PendingInteraction.PermanentChoice(
                                entry.getControllerId(), List.of(), List.of(),
                                new PermanentChoiceContext.FreeCastSacrificeCost(entry), ""), null);
                return true;
            }
            spellCastingService.payAdditionalCostsForFreeCast(gameData, entry,
                    AdditionalSpellCostService.CostSelection.none());
            return false;
        }
        return false;
    }

    /**
     * Whether a free cast of {@code card} can pay its additional costs through {@link #beginSacrificeCostIfNeeded}:
     * it has none, or only costs that method asks for and pays, and the caster could pay them now (CR 601.2f, 601.2h).
     * A cast path that prepares its entry with {@code card}'s costs asks this before the card leaves its zone, so a
     * cost the path can't take is refused rather than skipped.
     */
    public boolean preparedCastCostsPayable(GameData gameData, UUID playerId, Card card) {
        return preparedEffectsPayable(gameData, playerId, card, new ArrayList<>(card.getCastingCosts()));
    }

    /**
     * Whether the additional costs among {@code effects}, a free cast's casting costs with what it announced
     * ({@link FreeCastCostAnnouncementSupport#announcedEffects}), are all costs {@link #beginSacrificeCostIfNeeded} asks
     * for and pays, one after another, and the caster could pay each now (CR 118.3, 601.2h).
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
        if (modal == null || modal.choicesMax() <= 1 || !castableFromExile(gameData, playerId, card)) {
            return false;
        }
        AdditionalSpellCostService.ExtractedCosts costs = additionalSpellCostService.peek(gameData, playerId, card);
        if (costs.hasNonEscalateCost() && !modalCostsPayable(gameData, playerId, card, modal, costs)) {
            return false;
        }
        int maximumChoices = costs.hasEscalate() ? maxEscalateModes(gameData, playerId, card, costs, modal)
                : modal.choicesMax();
        return modal.choicesRequired() <= maximumChoices && hasLegalModeOrTarget(gameData, playerId, card);
    }

    /**
     * Whether the queue can cast the modal {@code card} with its additional costs other than escalate: none of them
     * comes beside escalate, and the caster could pay each now through {@link #beginSacrificeCostIfNeeded} (CR 118.3,
     * 601.2h). A spree or tiered cost is judged by the modes it would be paid for ({@link #legalNextModeIndices}), and
     * an optional cost that chooses every mode is asked before the modes
     * ({@link FreeCastCostAnnouncementSupport#asksOptionalCostBeforeModes}).
     */
    private boolean modalCostsPayable(GameData gameData, UUID playerId, Card card, ChooseOneEffect modal,
                                      AdditionalSpellCostService.ExtractedCosts costs) {
        if (costs.hasEscalate()) {
            return false;
        }
        List<CardEffect> otherCosts = new ArrayList<>(card.getCastingCosts());
        otherCosts.removeIf(ExileFreeCastQueueSupport::isModePricedCost);
        otherCosts.remove(FreeCastCostAnnouncementSupport.optionalAllModesCost(card));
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
     * {@code castingCosts} with a spree or tiered cost replaced by the mana it asks for the modes {@code modeIndices},
     * an additional cost the free cast pays after its targets (CR 601.2h), or left out when that is none.
     */
    public static List<CardEffect> pricedModeCosts(List<? extends CardEffect> castingCosts,
                                                   List<Integer> modeIndices) {
        List<CardEffect> priced = new ArrayList<>();
        for (CardEffect cost : castingCosts) {
            if (!isModePricedCost(cost)) {
                priced.add(cost);
                continue;
            }
            String mana = modeCostMana(List.of(cost), modeIndices);
            if (!mana.isEmpty()) {
                priced.add(new PayManaCost(mana));
            }
        }
        return priced;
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
            return !freeCastCostAnnouncementSupport.payableWays(gameData, playerId, card, anyOf).isEmpty();
        }
        return additionalSpellCostService.alternativeSatisfiable(gameData, playerId, card, cost, true);
    }

    /**
     * The most modes a free cast of an escalate spell may choose: one, plus one for each escalate
     * payment the caster can still make (CR 702.120a); for an entwine spell every mode when the caster
     * can pay entwine, else the number specified (CR 702.42a). The spell is cast from exile, so every
     * card in the caster's hand can be discarded.
     */
    private int maxEscalateModes(GameData gameData, UUID playerId, Card card,
                                 AdditionalSpellCostService.ExtractedCosts costs, ChooseOneEffect modal) {
        if (costs.escalateCost().kind() == EscalateCost.Kind.ENTWINE) {
            int allModes = modal.options().size();
            return allModes > modal.choicesRequired() && canPayEscalate(gameData, playerId, card, costs, allModes)
                    ? allModes : modal.choicesRequired();
        }
        int choicesMax = modal.choicesMax();
        int modes = 1;
        while (modes < choicesMax && canPayEscalate(gameData, playerId, card, costs, modes + 1)) {
            modes++;
        }
        return modes;
    }

    private boolean canPayEscalate(GameData gameData, UUID playerId, Card card,
                                   AdditionalSpellCostService.ExtractedCosts costs, int modes) {
        EscalateCost cost = costs.escalateCost();
        if (cost == null) {
            return false;
        }
        int payments = additionalSpellCostService.escalatePayments(card, cost, modes);
        if (cost.discards()) {
            return gameData.playerHands.getOrDefault(playerId, List.of()).size() >= payments;
        }
        if (cost.manaCost() != null) {
            return spellCastingService.canPayFreeCastEscalateMana(gameData, playerId, card, cost, modes)
                    || freeCastCostIncreaseSupport.manaPayableWithManaAbilities(gameData, playerId,
                    new ManaPaidFor.Spell(card), new com.github.laxika.magicalvibes.model.ManaCost(
                            additionalSpellCostService.escalateManaSuffix(card, cost, modes)));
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

    /**
     * Pays the escalate cost of a free cast whose caster chose {@code modes} modes, after its targets
     * were chosen (CR 601.2h). Mana comes from the caster's mana pool; a discard, sacrifice or tap
     * pauses for the caster to choose what pays it. Returns whether the cast is paused.
     */
    private boolean beginEscalateCost(GameData gameData, StackEntry entry, int modes) {
        UUID playerId = entry.getControllerId();
        Card card = entry.getCard();
        entry.setModalModeCount(modes);
        AdditionalSpellCostService.ExtractedCosts costs = additionalSpellCostService.peek(gameData, playerId, card);
        EscalateCost escalateCost = costs.escalateCost();
        if (escalateCost == null) {
            return false;
        }
        int payments = additionalSpellCostService.escalatePayments(card, escalateCost, modes);
        if (escalateCost.manaCost() != null) {
            // Its mana was paid as it was offered when the pool couldn't pay it (offersModeMana).
            if (!gameData.freeCastModeManaPaidIds.remove(card.getId())) {
                spellCastingService.payFreeCastEscalateMana(gameData, entry, escalateCost, modes);
            }
            return false;
        }
        if (escalateCost.discards()) {
            List<Integer> candidates = new ArrayList<>();
            for (int i = 0; i < gameData.playerHands.getOrDefault(playerId, List.of()).size(); i++) {
                candidates.add(i);
            }
            if (candidates.size() < payments) {
                throw new IllegalStateException("Not enough cards to pay " + escalateCost.verb());
            }
            playerInputService.beginDiscardChoice(gameData, playerId, candidates,
                    "Choose " + payments + (payments == 1 ? " card" : " cards") + " to discard to "
                            + escalateCost.verb() + " " + card.getName() + ".", payments,
                    DiscardFollowUp.NONE.withPendingSpellCast(entry));
            return true;
        }
        List<UUID> candidates = escalatePermanentCandidates(gameData, playerId, escalateCost);
        int required = escalateCost.permanentsPerPayment() * payments;
        String verb = escalateCost.sacrifices() ? "sacrifice" : "tap";
        if (candidates.size() < required) {
            throw new IllegalStateException("Not enough permanents to pay " + escalateCost.verb());
        }
        List<CardEffect> effects = new ArrayList<>(entry.getEffectsToResolve());
        effects.add(escalateCost);
        entry.replaceEffectsToResolve(effects);
        playerInputService.beginMultiPermanentChoice(gameData, playerId, candidates, required,
                new MultiPermanentChoiceContext.FreeCastTapCost(entry, required),
                "Choose " + required + " permanents to " + verb + " to " + escalateCost.verb() + " "
                        + card.getName() + ".");
        return true;
    }

    private boolean canPutCountersAsFreeCastCost(GameData gameData, StackEntry entry, UUID permanentId) {
        PutCounterOnControlledCreatureCost cost = entry.getEffectsToResolve().stream()
                .filter(PutCounterOnControlledCreatureCost.class::isInstance)
                .map(PutCounterOnControlledCreatureCost.class::cast)
                .findFirst().orElseThrow();
        try {
            additionalSpellCostService.validatePutCounterOnControlledCreatureCost(gameData,
                    new Player(entry.getControllerId(), gameData.playerIdToName.get(entry.getControllerId())),
                    entry.getCard(), cost, permanentId);
            return true;
        } catch (IllegalStateException ex) {
            return false;
        }
    }

    private void beginFreeCastCounters(GameData gameData, StackEntry entry, List<UUID> candidates) {
        if (candidates.isEmpty()) throw new IllegalStateException("Nothing can pay the counter cost");
        gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.FreeCastSacrificeCost(entry));
        playerInputService.beginPermanentChoice(gameData, entry.getControllerId(), candidates,
                "Choose a creature you control to put counters on to cast " + entry.getCard().getName() + ".");
    }

    private void beginFreeCastSacrifice(GameData gameData, StackEntry entry, List<UUID> candidates,
                                        String description) {
        if (candidates.isEmpty()) throw new IllegalStateException("Nothing can pay the sacrifice cost");
        gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.FreeCastSacrificeCost(entry));
        playerInputService.beginPermanentChoice(gameData, entry.getControllerId(), candidates,
                "Choose " + description + " to sacrifice to cast " + entry.getCard().getName() + ".");
    }

    private void beginFreeCastDiscard(GameData gameData, StackEntry entry) {
        DiscardCardTypeCost discardCost = entry.getEffectsToResolve().stream()
                .filter(DiscardCardTypeCost.class::isInstance).map(DiscardCardTypeCost.class::cast)
                .findFirst().orElseThrow();
        List<Integer> candidates = additionalSpellCostService.validDiscardCostIndices(
                gameData, entry.getControllerId(), entry.getCard(), discardCost);
        if (candidates == null || candidates.isEmpty()) throw new IllegalStateException("No card can pay the discard cost");
        int count = entry.getEffectsToResolve().stream().filter(DiscardCardTypeCost.class::isInstance)
                .map(DiscardCardTypeCost.class::cast).mapToInt(DiscardCardTypeCost::count).sum();
        if (count == 0) count = 1;
        entry.replaceEffectsToResolve(entry.getEffectsToResolve().stream()
                .filter(effect -> !(effect instanceof DiscardCardTypeCost)).toList());
        playerInputService.beginDiscardChoice(gameData, entry.getControllerId(), candidates,
                "Choose a card to discard to cast " + entry.getCard().getName() + ".", count,
                DiscardFollowUp.NONE.withPendingSpellCast(entry));
    }

    /**
     * Asks how a prepared free cast pays its "[A] or [B]" additional cost or its forage, after its targets, when the
     * cast didn't announce it: a free-cast flow that doesn't ask before its targets.
     */
    private void askHowToPay(GameData gameData, StackEntry entry,
                             List<FreeCastCostAnnouncementSupport.CostWay> ways) {
        interactionHandlerRegistry.begin(gameData, new com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice(
                entry.getControllerId(), null, null, new ChoiceContext.FreeCastAdditionalCostChoice(entry),
                ways.stream().map(FreeCastCostAnnouncementSupport.CostWay::label).toList(),
                "Choose how to pay the additional cost."));
    }

    /**
     * Pays the chosen way of a prepared free cast's sole "[A] or [B]" additional cost (CR 601.2b, 601.2h): the
     * alternative takes the cost's place on the spell and is asked for or paid like that cost standing alone.
     *
     * @return whether the cast paused for a choice or a death replacement question
     */
    private boolean payFreeCastAlternative(GameData gameData, StackEntry entry, AnyOfCost anyOf,
                                           FreeCastCostAnnouncementSupport.CostWay way) {
        CostEffect chosen = way.alternative();
        entry.replaceEffectsToResolve(entry.getEffectsToResolve().stream()
                .map(effect -> effect == anyOf ? chosen : effect).toList());
        if (chosen instanceof ForageCost) {
            gameData.freeCastAnnouncedCostWays.put(entry.getCard().getId(), way.label());
        }
        if (chosen instanceof PayLifeCost lifeCost) {
            if (askFreeCastLifeCostFirst(gameData, entry, lifeCost.fixedAmount())) {
                return true;
            }
            spellCastingService.payAdditionalCostsForFreeCast(gameData, entry,
                    AdditionalSpellCostService.CostSelection.none());
            return false;
        }
        return beginCosts(gameData, entry);
    }

    /** Resumes a prepared spell after choosing how to pay its additional cost, or how to forage. */
    public void completeAdditionalCostChoice(GameData gameData, String choice,
                                              ChoiceContext.FreeCastAdditionalCostChoice context) {
        gameData.interaction.clearAwaitingInput();
        StackEntry entry = context.entry();
        UUID controllerId = entry.getControllerId();
        AnyOfCost anyOf = entry.getEffectsToResolve().stream().filter(AnyOfCost.class::isInstance)
                .map(AnyOfCost.class::cast).findFirst().orElse(null);
        if (anyOf == null) {
            ForageCost forage = entry.getEffectsToResolve().stream().filter(ForageCost.class::isInstance)
                    .map(ForageCost.class::cast).findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "The free cast has no additional cost to choose how to pay"));
            if (freeCastCostAnnouncementSupport.payableForageWays(gameData, controllerId, entry.getCard(), forage)
                    .stream().noneMatch(way -> way.label().equals(choice))) {
                throw new IllegalStateException("Not a way to forage: " + choice);
            }
            gameData.freeCastAnnouncedCostWays.put(entry.getCard().getId(), choice);
            if (!beginCosts(gameData, entry)) {
                completeCastAfterDiscard(gameData, entry);
            }
            return;
        }
        FreeCastCostAnnouncementSupport.CostWay chosen = freeCastCostAnnouncementSupport
                .payableWays(gameData, controllerId, entry.getCard(), anyOf).stream()
                .filter(way -> way.label().equals(choice)).findFirst()
                .orElseThrow(() -> new IllegalStateException("Not a way to pay the additional cost: " + choice));
        if (!payFreeCastAlternative(gameData, entry, anyOf, chosen)) {
            completeCastAfterDiscard(gameData, entry);
        }
    }

    /**
     * Asks its caster which {@code count} of {@code candidates}, cards of their graveyard, a prepared free cast's
     * additional cost exiles: an "exile N cards from your graveyard" cost, or a forage when {@code forage}
     * (CR 701.61a). The answer is {@link #completeGraveyardExileCost}.
     */
    private void beginFreeCastGraveyardExile(GameData gameData, StackEntry entry, int count, boolean forage,
                                             List<Card> candidates) {
        if (candidates.size() < count) throw new IllegalStateException("Not enough graveyard cards to pay the cost");
        gameData.graveyardTargetOperation.freeCastGraveyardExile =
                new com.github.laxika.magicalvibes.model.GraveyardTargetOperationState.FreeCastGraveyardExileContext(
                        entry, count, forage);
        playerInputService.beginMultiGraveyardChoice(gameData, entry.getControllerId(), candidates, count, count,
                "Choose " + count + " cards from your graveyard to exile to "
                        + (forage ? "forage for " : "cast ") + entry.getCard().getName() + ".");
    }

    /** Exiles the graveyard cards chosen to pay a prepared free cast's cost, and the cast goes on. */
    public void completeGraveyardExileCost(GameData gameData, List<UUID> cardIds,
            com.github.laxika.magicalvibes.model.GraveyardTargetOperationState.FreeCastGraveyardExileContext context) {
        StackEntry entry = context.entry();
        if (cardIds.size() != context.count()) {
            throw new IllegalStateException("Choose exactly " + context.count() + " cards");
        }
        gameData.graveyardTargetOperation.freeCastGraveyardExile = null;
        gameData.interaction.clearAwaitingInput();
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(entry.getControllerId(), List.of());
        List<Integer> indices = new ArrayList<>();
        for (UUID cardId : cardIds) {
            int index = java.util.stream.IntStream.range(0, graveyard.size())
                    .filter(i -> graveyard.get(i).getId().equals(cardId)).findFirst()
                    .orElseThrow(() -> new IllegalStateException("The card is no longer in the graveyard"));
            indices.add(index);
        }
        spellCastingService.payAdditionalCostsForFreeCast(gameData, entry,
                new AdditionalSpellCostService.CostSelection(null, indices, null, -1));
        completeCastAfterDiscard(gameData, entry);
    }

    /**
     * CR 601.2h and CR 616.1: before a prepared free cast pays {@code lifeCost} life for its "discard a card or pay
     * life" cost, asks the death replacement questions of the Lich's Duel Mastery that payment would sacrifice instead
     * (paying life is losing it, CR 119.4). The cast is made while something resolves, so it is paused, not stopped
     * and made again, and is completed with the life paid once every answer is in
     * ({@link #completeLifeCostAfterAnswers}); nothing is asked inside a rerun window, whose completion asks as the
     * Mastery leaves.
     *
     * @return whether the cast paused to ask
     */
    private boolean askFreeCastLifeCostFirst(GameData gameData, StackEntry entry, int lifeCost) {
        if (gameData.deathReplacementsCanRerunEffect || lifeCost <= 0) {
            return false;
        }
        List<com.github.laxika.magicalvibes.model.DepartureIntent> sacrifices =
                lifeSupport.successiveLifeLossSacrifices(gameData, entry.getControllerId(), 1);
        if (sacrifices.isEmpty()) {
            return false;
        }
        UUID previousCauseControllerId = gameData.currentlyResolvingControllerId;
        boolean asked;
        try {
            gameData.currentlyResolvingControllerId = entry.getControllerId();
            asked = departureService.askBeforePayment(gameData,
                    com.github.laxika.magicalvibes.model.DepartureBatch.of(sacrifices));
        } finally {
            gameData.currentlyResolvingControllerId = previousCauseControllerId;
        }
        if (asked) {
            gameData.pendingDeathReplacementChoiceReplay =
                    new GameData.FreeCastLifeCostReplay(entry);
        }
        return asked;
    }

    /**
     * Pays the life cost of the free cast {@link #askFreeCastLifeCostFirst} paused and finishes the cast, once every
     * death replacement it asked about is chosen.
     */
    public void completeLifeCostAfterAnswers(GameData gameData, GameData.FreeCastLifeCostReplay replay) {
        spellCastingService.payAdditionalCostsForFreeCast(gameData, replay.entry(),
                AdditionalSpellCostService.CostSelection.none());
        // The life payment was asked its Mastery's death replacements first (CR 616.1); nothing after it is redone.
        gameData.deathReplacementsCanRerunEffect = false;
        completeCastAfterDiscard(gameData, replay.entry());
    }

    public void completeSacrificeCost(GameData gameData, UUID permanentId,
                                      PermanentChoiceContext.FreeCastSacrificeCost context) {
        spellCastingService.paySacrificeCostForFreeCast(gameData, context.entry(), permanentId);
        // The sacrifice was asked its death replacements first (CR 616.1); nothing after it is redone.
        gameData.deathReplacementsCanRerunEffect = false;
        completeCastAfterDiscard(gameData, context.entry());
    }

    public void completeTapCost(GameData gameData, List<UUID> permanentIds,
                                MultiPermanentChoiceContext.FreeCastTapCost context) {
        spellCastingService.payAdditionalCostsForFreeCast(gameData, context.entry(),
                new AdditionalSpellCostService.CostSelection(null, null, null, null,
                        Objects.requireNonNullElse(context.entry().getModalModeCount(), 0), -1,
                        List.copyOf(permanentIds), null, null, List.of(), List.of()));
        // An escalate sacrifice was asked its death replacements first (CR 616.1); nothing after it is redone.
        gameData.deathReplacementsCanRerunEffect = false;
        completeCastAfterDiscard(gameData, context.entry());
    }

    public void completeBeholdCost(GameData gameData, UUID objectId,
                                  PermanentChoiceContext.FreeCastBeholdCost context) {
        spellCastingService.payBeholdCostForPreparedCast(gameData, context.entry(), objectId);
        completeCastAfterDiscard(gameData, context.entry());
    }

    /** Adds a spell to the stack only after its queued discard cost has been paid. */
    public void completeCastAfterDiscard(GameData gameData, StackEntry entry) {
        if (restoreNextCost(gameData, entry) && beginCostsOrAbandon(gameData, entry)) {
            return;
        }
        putPausedCastOnStack(gameData, entry);
    }

    /**
     * Puts the prepared spell whose cast paused for a choice onto the stack, its costs paid, and goes on. A graveyard
     * cast that paused ({@link GameData#pausedGraveyardCasts}) finishes as the graveyard cast it is
     * ({@link #finishGraveyardCast}) rather than going on with a free-cast queue.
     */
    private void putPausedCastOnStack(GameData gameData, StackEntry entry) {
        forgetAnnouncement(gameData, entry.getCard().getId());
        gameData.freeCastKickerDecidedIds.remove(entry.getCard().getId());
        GameData.PausedGraveyardCast pausedGraveyardCast = entry.getSourceZone() == Zone.GRAVEYARD
                ? gameData.pausedGraveyardCasts.remove(entry.getCard().getId()) : null;
        if (pausedGraveyardCast != null) {
            finishGraveyardCast(gameData, entry, pausedGraveyardCast.cast(),
                    withGraveyardCardTargets(gameData, pausedGraveyardCast.targetName(), entry));
            gameData.putSpellCastCostTriggersOnStack();
            copySupport.flushDeferredGraveyardCastCopies(gameData);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        UUID playerId = entry.getControllerId();
        gameData.removeFromExile(entry.getCard().getId());
        CastOfferRounds.cast(gameData, entry);
        gameData.stack.add(entry);
        spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(entry,
                        entry.getSourceZone() != null ? entry.getSourceZone() : Zone.HAND)
                .logged(GameLog.textCardText(gameData.playerIdToName.get(playerId) + " casts ",
                        entry.getCard(), ".")));
        GameData.RevealedCardsToBottom revealed = gameData.freeCastRevealedCardsToBottom.remove(entry.getCard().getId());
        if (revealed != null) {
            rippleFreeCastSupport.beginBottomReorder(gameData, revealed.ownerId(), revealed.cards());
        }
        gameData.freeCastCopyRiders.computeIfPresent(entry.getCard().getId(), (id, rider) -> rider.casted());
        if (entry.getPhysicalCard() != null) {
            gameData.freeCastCopyRiders.computeIfPresent(entry.getPhysicalCard().getId(),
                    (id, rider) -> rider.casted());
        }
        castNextFromQueue(gameData, playerId);
    }

    /**
     * Puts the spell of the graveyard cast {@code gct}, its targets chosen and its costs paid, onto the stack, and it
     * becomes cast (CR 601.2i): it is copied as many times as the cast asks, the "if you do" that follows its cast is
     * done, a spell cast as an Adventure has that face's characteristics, its targets are logged as
     * {@code targetName} (null for a spell without targets), and the abilities that trigger on its cast or on its
     * targets becoming targets trigger.
     */
    public void finishGraveyardCast(GameData gameData, StackEntry entry,
                                    PermanentChoiceContext.GraveyardCastSpellTarget gct, GameText targetName) {
        Card spellCard = gct.castWithAdventure() ? gct.cardToCast().getBackFaceCard() : gct.cardToCast();
        CastOfferRounds.cast(gameData, gct.physicalCard().getId());
        gameData.stack.add(entry);

        copySupport.copyGraveyardCastSpell(gameData, entry, gct.cardToCast(), gct.controllerId(), gct.copyCount());

        exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, gct.cardToCast(), gct.controllerId(),
                gct.sourcePermanentId(), gct.afterSuccessfulCastEffect());

        Card castCharacteristics = gct.castWithAdventure()
                ? gct.cardToCast().createRuntimeCopyWithFace(spellCard) : gct.cardToCast();
        if (gct.castWithAdventure()) {
            castCharacteristics.freeze();
        }
        if (gct.restrictAdditionalSpellsThisTurn()) {
            gameData.preventAdditionalSpellCastsThisTurn(gct.cardToCast().getName(), gct.controllerId());
        }
        GameLogEntry castLog;
        if (targetName == null) {
            String castLabel = !gct.withoutPayingManaCost() ? " from the graveyard."
                    : gct.baseGenericCost() > 0 ? " from the graveyard by paying {" + gct.baseGenericCost() + "}."
                    : " from the graveyard without paying its mana cost.";
            castLog = GameLog.builder()
                    .text(gameData.playerIdToName.get(gct.controllerId()) + " casts ").card(castCharacteristics)
                    .text(castLabel).build();
        } else {
            castLog = GameLog.builder().card(castCharacteristics).text(" targets ").text(targetName).text(".")
                    .build();
        }
        spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(entry, Zone.GRAVEYARD)
                .logged(castLog));
    }

    /**
     * {@code targetName} followed by the graveyard cards {@code entry} targets, chosen after its other targets; null
     * when it has no targets at all ({@code targetName} null and no such cards).
     */
    private GameText withGraveyardCardTargets(GameData gameData, GameText targetName, StackEntry entry) {
        List<UUID> cardIds = entry.getTargetCardIds();
        if (cardIds == null || cardIds.isEmpty()) {
            return targetName;
        }
        GameText.Builder names = GameText.builder();
        if (targetName != null) {
            names.append(targetName);
        }
        boolean first = targetName == null || targetName.segments().isEmpty();
        for (UUID cardId : cardIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
            if (card != null) {
                names.text(first ? "" : ", ").text(card.getName());
                first = false;
            }
        }
        return names.build();
    }

    private boolean needsCastTarget(Card card, List<CardEffect> spellEffects) {
        return EffectResolution.needsSpellCastTarget(spellEffects,
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer())
                || EffectResolution.needsSpellTarget(spellEffects);
    }

    /**
     * Before the next queued spell is cast: when the pool can't cover its cost increases (CR 601.2f) but the mana its
     * caster's untapped sources could make can, the queue pauses with the card still first on the payment question,
     * during which mana abilities may be activated (CR 601.2g, 608.2g). Its answer is
     * {@link #resumeAfterCostIncreaseDecision}. A spell that can't be cast, or has no legal mode or target to be cast
     * with (CR 601.2c), is skipped as the queue reaches it, never asked for mana it can't use. A modal or targeted
     * spell, or one whose graveyard card targets are chosen as it is cast, is asked once its modes and targets are
     * chosen instead.
     */
    private boolean asksForCostIncreaseMana(GameData gameData, UUID playerId, UUID cardId) {
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        if (exiled == null || exiled.card().hasType(CardType.LAND)
                || choosesModeOrTargetFirst(queuedFace(gameData, exiled))
                || spellCastingService.choosesGraveyardTargetsAsCast(gameData, playerId, queuedFace(gameData, exiled),
                queuedFace(gameData, exiled).getCastingCostsAndSpellEffects(),
                gameData.pendingFreeCastXValues.getOrDefault(cardId, 0))
                || spellCastingService.canPayFreeCastCostIncreases(gameData, playerId, queuedFace(gameData, exiled),
                gameData.exileCastZone(cardId))
                || !castableFromExile(gameData, playerId, queuedFace(gameData, exiled))
                || !hasLegalModeOrTarget(gameData, playerId, queuedFace(gameData, exiled))) {
            return false;
        }
        return freeCastCostIncreaseSupport.payOrAsk(gameData, playerId, queuedFace(gameData, exiled), cardId,
                gameData.exileCastZone(cardId), new PayFreeCastCostIncreaseEffect.QueueCast())
                == FreeCastCostIncreaseSupport.Payment.ASKED;
    }

    /**
     * Before the next queued spell is cast, what it announces (CR 601.2b): its kicker and the way it pays an
     * "[A] or [B]" additional cost, each asked when its caster has a choice
     * ({@link FreeCastCostAnnouncementSupport#asksBeforeTargets}); the answer casts the queue's first card again. A
     * spell the queue will skip isn't asked. A modal one announces them after its modes, except a kicker its number
     * of modes depends on, asked before them ({@link FreeCastCostAnnouncementSupport#asksKickerBeforeModes}).
     */
    private boolean asksForAnnouncement(GameData gameData, UUID playerId, UUID cardId) {
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        if (exiled == null
                || exiled.card().hasType(CardType.LAND) && gameData.pendingFreeCastLandPlayIds.contains(cardId)) {
            return false;
        }
        Card face = queuedFace(gameData, exiled);
        if (!castableFromExile(gameData, playerId, face) || !hasLegalModeOrTarget(gameData, playerId, face)) {
            return false;
        }
        ChooseOneEffect modal = face.getCastingCostsAndSpellEffects().stream().filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast).findFirst().orElse(null);
        if (modal != null) {
            if (freeCastCostAnnouncementSupport.asksKickerBeforeModes(gameData, playerId, face, cardId,
                    gameData.exileCastZone(cardId), new PayFreeCastCostIncreaseEffect.QueueCast())) {
                return true;
            }
            // Its optional cost that chooses every mode is offered only when every mode could be chosen (CR 601.2c).
            List<Integer> everyMode = java.util.stream.IntStream.range(0, modal.options().size()).boxed().toList();
            Card copy = face.createRuntimeCopy();
            return isLegalModalSelection(gameData, copy, playerId, modal, everyMode, modal.options().size(),
                    gameData.freeCastKickedIds.contains(copy.getId()))
                    && freeCastCostAnnouncementSupport.asksOptionalCostBeforeModes(gameData, playerId, face, cardId,
                    gameData.exileCastZone(cardId), new PayFreeCastCostIncreaseEffect.QueueCast());
        }
        return freeCastCostAnnouncementSupport.asksBeforeTargets(gameData, playerId, face, cardId,
                gameData.exileCastZone(cardId), new PayFreeCastCostIncreaseEffect.QueueCast());
    }

    /**
     * Whether {@code card}'s modes or targets are chosen before its cost increases are paid (CR 601.2b, 601.2c,
     * 601.2g): {@link #castPreparedSpell} pays them once they are, so the queue doesn't ask as it reaches the card.
     */
    private boolean choosesModeOrTargetFirst(Card card) {
        List<CardEffect> spellEffects = card.getCastingCostsAndSpellEffects();
        return spellEffects.stream().anyMatch(ChooseOneEffect::isCastersModal) || needsCastTarget(card, spellEffects);
    }

    /**
     * Whether {@code card} has a mode it may be cast with, and a legal target for a spell that needs one, the graveyard
     * cards it must target among them: what the queue checks as it casts it ({@link #castNextFromQueue},
     * {@link #castPreparedSpell}).
     */
    private boolean hasLegalModeOrTarget(GameData gameData, UUID playerId, Card card) {
        List<CardEffect> spellEffects = new ArrayList<>(card.getCastingCostsAndSpellEffects());
        ChooseOneEffect modal = spellEffects.stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (modal != null) {
            return !legalNextModeIndices(gameData, card.createRuntimeCopy(), playerId, modal, List.of(),
                    modal.choicesMax()).isEmpty();
        }
        if (!spellCastingService.hasRequiredGraveyardTargets(gameData, playerId, card, spellEffects, 0, null)) {
            return false;
        }
        if (!needsCastTarget(card, spellEffects)) {
            return true;
        }
        return card.getMaxTargets() > 1
                ? exileCastTargetSupport.hasLegalTargetSet(gameData, card, playerId)
                : !exileCastTargetSupport.firstSlotCandidates(gameData, card, spellEffects, playerId).isEmpty();
    }

    /**
     * Settles which face the queue's first card is cast as when the effect allows both an adventurer card's faces, or
     * both spell faces of a modal double-faced card whose spell has no mode choosing its face: those that can be cast
     * now within the shared mana value limit are offered and the caster chooses (CR 716.3, 712.8b); when only one can,
     * it is the one cast. The choice's answer is {@link #completeFaceChoice}.
     */
    private boolean asksForFace(GameData gameData, UUID playerId, UUID cardId) {
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        boolean eitherModalFace = exiled != null && ExileFreeCastSupport.castsModalBackFaceWithoutMode(exiled.card())
                && !exiled.card().hasType(CardType.LAND)
                && !gameData.pendingFreeCastAdventureIds.contains(cardId)
                && !gameData.pendingFreeCastFrontFaceIds.contains(cardId);
        if (!gameData.pendingFreeCastEitherFaceIds.remove(cardId) && !eitherModalFace || exiled == null) {
            return false;
        }
        Card card = exiled.card();
        Card adventure = card.createRuntimeCopyWithFace(card.getBackFaceCard());
        int budget = manaValueAvailableFor(gameData, cardId);
        boolean cardCastable = gameData.manaValueOf(card) <= budget && castableFromExile(gameData, playerId, card)
                && hasLegalModeOrTarget(gameData, playerId, card);
        boolean adventureCastable = gameData.manaValueOf(card.getBackFaceCard()) <= budget
                && castableFromExile(gameData, playerId, adventure)
                && hasLegalModeOrTarget(gameData, playerId, adventure);
        if (!cardCastable && adventureCastable) {
            gameData.pendingFreeCastAdventureIds.add(cardId);
        }
        if (!cardCastable || !adventureCastable) {
            return false;
        }
        Map<String, Boolean> faces = new LinkedHashMap<>();
        faces.put("Cast " + card.getName(), false);
        faces.put("Cast " + card.getBackFaceCard().getName(), true);
        interactionHandlerRegistry.begin(gameData, new com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice(
                playerId, null, null, new com.github.laxika.magicalvibes.model.ChoiceContext.FreeCastQueueFaceChoice(
                        cardId, faces),
                new ArrayList<>(faces.keySet()), "Choose which spell to cast."));
        return true;
    }

    /** Casts the queue's first card as the face its caster chose ({@link #asksForFace}). */
    public void completeFaceChoice(GameData gameData, UUID playerId, String choice,
                                   com.github.laxika.magicalvibes.model.ChoiceContext.FreeCastQueueFaceChoice context) {
        Boolean adventure = context.faces().get(choice);
        if (adventure == null) {
            throw new IllegalStateException("Invalid spell face choice");
        }
        gameData.interaction.clearAwaitingInput();
        // The face chosen is recorded so the queue doesn't ask again (a modal double-faced card's front face too).
        (adventure ? gameData.pendingFreeCastAdventureIds : gameData.pendingFreeCastFrontFaceIds).add(context.cardId());
        castNextFromQueue(gameData, playerId);
    }

    /**
     * Whether {@code card} is a modal double-faced card whose nonland back face may be cast from exile now, judged by
     * the back face's own characteristics (CR 712.8c, 601.3): its front face's restrictions don't decide that cast.
     */
    private boolean backFaceCastableFromExile(GameData gameData, UUID playerId, Card card) {
        Card back = modalBackFace(card);
        return back != null && castableFromExile(gameData, playerId, back);
    }

    /** {@code card}'s nonland back face as a runtime copy keeping the card's id, or null for any other card. */
    private static Card modalBackFace(Card card) {
        return card.isModalDoubleFaced() && card.getBackFaceCard() != null
                && !card.getBackFaceCard().hasType(CardType.LAND)
                ? card.createRuntimeCopyWithFace(card.getBackFaceCard()) : null;
    }

    /**
     * The face the queued card will be cast as: its Adventure, or the back face of a modal double-faced card whose
     * spell has no mode choosing its face, when the queue says so; else the card.
     */
    private static Card queuedFace(GameData gameData, ExiledCardEntry exiled) {
        Card card = exiled.card();
        return gameData.pendingFreeCastAdventureIds.contains(card.getId()) && card.getBackFaceCard() != null
                && (card.getCastingOption(AdventureCast.class).isPresent()
                || ExileFreeCastSupport.castsModalBackFaceWithoutMode(card))
                ? card.createRuntimeCopyWithFace(card.getBackFaceCard()) : card;
    }

    /**
     * Answers the payment question of the queue's first spell: paid, the queue goes on and casts it with the mana now
     * in the pool; otherwise that card is skipped as an uncast one and the queue goes on.
     */
    public void resumeAfterCostIncreaseDecision(GameData gameData, UUID playerId, UUID cardId, boolean paid) {
        if (!paid && !gameData.pendingFreeCastQueue.isEmpty()
                && gameData.pendingFreeCastQueue.getFirst().equals(cardId)) {
            gameData.pendingFreeCastQueue.removeFirst();
            boolean asCopy = gameData.pendingFreeCastAsCopyIds.remove(cardId);
            gameData.pendingFreeCastXValues.remove(cardId);
            gameData.pendingFreeCastAdventureIds.remove(cardId);
            gameData.pendingFreeCastEitherFaceIds.remove(cardId);
            gameData.pendingFreeCastFrontFaceIds.remove(cardId);
            ExiledCardEntry exiled = gameData.findExiledCard(cardId);
            if (exiled != null) {
                logUnpaidCostIncrease(gameData, exiled.card(), asCopy);
            }
        }
        castNextFromQueue(gameData, playerId);
    }

    /**
     * Pays the spell's cost increases (CR 601.2f) through the one free-cast payment once nothing else can stop the
     * cast. When the pool can't cover them the card is skipped as an uncast one (a copy ceases to exist) and the
     * queue goes on.
     */
    private boolean payCostIncreasesOrSkip(GameData gameData, UUID playerId, Card physicalCard, Card cardToCast,
                                           boolean asCopy) {
        if (spellCastingService.payFreeCastCostIncreases(gameData, playerId, cardToCast,
                gameData.exileCastZone(physicalCard.getId()))) {
            return true;
        }
        logUnpaidCostIncrease(gameData, physicalCard, asCopy);
        castNextFromQueue(gameData, playerId);
        return false;
    }

    private void logUnpaidCostIncrease(GameData gameData, Card physicalCard, boolean asCopy) {
        forgetUncastAnnouncement(gameData, physicalCard.getId());
        if (asCopy) {
            gameData.removeFromExile(physicalCard.getId());
        }
        boolean willGoToGraveyard = gameData.pendingExileFreeCastRemainderToGraveyard.contains(physicalCard.getId());
        boolean willGoToBottom = gameData.pendingExileFreeCastRemainderToLibraryBottom.contains(physicalCard.getId());
        boolean willGoToHand = gameData.pendingExileFreeCastRemainderToHand.contains(physicalCard.getId());
        gameLogService.append(gameData, GameLog.cardThenUnlessHidden(gameData, physicalCard, asCopy
                ? " isn't cast: its cost increase isn't paid. It ceases to exist."
                : willGoToGraveyard ? " isn't cast: its cost increase isn't paid. It will be put into the graveyard."
                : willGoToBottom ? " isn't cast: its cost increase isn't paid. It will be put on the bottom of its owner's library."
                : willGoToHand ? " isn't cast: its cost increase isn't paid. It will be put into its owner's hand."
                : " isn't cast: its cost increase isn't paid. It stays exiled."));
    }

    private void skipCardWithUnsupportedCost(GameData gameData, UUID playerId, Card card, boolean asCopy) {
        forgetUncastAnnouncement(gameData, card.getId());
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
        forgetUncastAnnouncement(gameData, card.getId());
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
     * Ends the free-cast process. The shared input epilogue resumes the entry parked in
     * {@code GameData.pendingEffectResolutionEntry} — right when the queue was driven from an input
     * handler, wrong when it ran inside a live effect-resolution frame (a cipher trigger's "you may
     * cast a copy", CR 702.99a). That frame still sits on the parked index, so re-entering it re-runs
     * the same {@code MayEffect} and prompts a second time — casting a second copy if accepted. The
     * active frame completes the resolution itself, so skip the epilogue while one is running.
     */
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
        Map<UUID, GameData.CopyCastRider> riders = new LinkedHashMap<>(gameData.freeCastCopyRiders);
        gameData.freeCastCopyRiders.clear();
        for (GameData.CopyCastRider rider : riders.values()) {
            if (!rider.cast()) {
                continue;
            }
            // "If you do" follows the cast as part of the ability that offered it (CR 608.2c).
            exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, rider.copy(), rider.controllerId(),
                    rider.sourcePermanentId(), rider.afterCastEffect());
            if (rider.lifeLoss() > 0) {
                losses.merge(rider.controllerId(), rider.lifeLoss(), Integer::sum);
                sourceName = rider.copy().getName();
            }
        }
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

    /** Forgets what a queued card that isn't cast announced, its kicker answer included. */
    private static void forgetUncastAnnouncement(GameData gameData, UUID cardId) {
        FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardId);
    }

    private void finishFreeCastProcess(GameData gameData) {
        applyPendingFreeCastLifeLosses(gameData);
        gameData.pendingFreeCastManaValueBudget = null;
        gameData.pendingFreeCastSpellManaValueCap = null;
        gameData.pendingFreeCastLandPlayIds.clear();
        gameData.pendingFreeCastAdventureIds.clear();
        gameData.pendingFreeCastEitherFaceIds.clear();
        gameData.pendingFreeCastFrontFaceIds.clear();
        gameData.freeCastEscalateModeCounts.clear();
        putRemainderIntoOwnersGraveyards(gameData);
        putRemainderIntoLibraryBottom(gameData);
        putRemainderIntoOwnersHands(gameData);
        if (gameData.effectResolutionDepth > 0 && gameData.pendingEffectResolutionEntry != null) {
            return;
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }
}
