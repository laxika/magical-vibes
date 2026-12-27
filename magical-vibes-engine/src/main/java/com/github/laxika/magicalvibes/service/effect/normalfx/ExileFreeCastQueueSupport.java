package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.spell.FreeCastChecks;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingFreeCastLifeLoss;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.ResolutionPlayFaces;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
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
    private final InputCompletionService inputCompletionService;
    private final GraveyardService graveyardService;
    private final SpellCastingService spellCastingService;
    private final FreeCastChecks freeCastChecks;
    @Autowired
    @Lazy
    private InteractionHandlerRegistry interactionHandlerRegistry;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private ResolutionPlayFaces resolutionPlayFaces;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private LifeSupport lifeSupport;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.spell.CastSessionService castSessionService;

    // @Lazy mirrors ExileFreeCastSupport: breaks the cycle back through the input services.
    public ExileFreeCastQueueSupport(GameLogService gameLogService,
                                            @Lazy InputCompletionService inputCompletionService,
                                            GraveyardService graveyardService,
                                            @Lazy SpellCastingService spellCastingService,
                                            @Lazy FreeCastChecks freeCastChecks) {
        this.gameLogService = gameLogService;
        this.inputCompletionService = inputCompletionService;
        this.graveyardService = graveyardService;
        this.spellCastingService = spellCastingService;
        this.freeCastChecks = freeCastChecks;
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
        java.util.Set<SpellFace> faces = freeCastChecks.castableFromExile(gameData, playerId, card,
                face -> gameData.manaValueOf(face) <= manaValueLeft);
        faces.retainAll(admittedFaces(gameData, card));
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
     * Leaves the queue's first card {@code card}, already taken out of the queue, uncast, as it has no face to cast or
     * play now, and goes on with the queue. A copy ceases to exist (CR 707.10a); a card
     * stays exiled for the effect to put where it puts the cards it doesn't cast.
     */
    private void skipUncastableCard(GameData gameData, UUID playerId, UUID cardId, Card card, boolean asCopy) {
        forgetQueuedFaces(gameData, cardId);
        gameData.pendingFreeCastLandPlayIds.remove(cardId);
        if (asCopy) {
            gameData.removeFromExile(cardId);
        }
        gameLogService.append(gameData, GameLog.cardThenUnlessHidden(gameData, card, asCopy
                ? " can't be cast and ceases to exist." : " isn't cast." + whereUncastCardGoes(gameData, cardId)));
        castNextFromQueue(gameData, playerId);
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

    /** {@code card}'s nonland back face as a runtime copy keeping the card's id, or null for any other card. */
    private static Card modalBackFace(Card card) {
        return card.isModalDoubleFaced() && card.getBackFaceCard() != null
                && !card.getBackFaceCard().hasType(CardType.LAND)
                ? card.createRuntimeCopyWithFace(card.getBackFaceCard()) : null;
    }

    /**
     * The mana value the queued card {@code cardId} may be cast with: what is left of a shared limit after keeping
     * enough for every other queued spell's cheapest face or half (CR 709.3a), and no more than the per-spell cap.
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
