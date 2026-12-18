package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastForMiracleCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastSpellWithSuspendCostFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromSideboardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.model.effect.PlayTargetCardFromGraveyardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostIncreaseSupport;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.CastOfferRounds;
import com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport;
import com.github.laxika.magicalvibes.service.spell.SpellCastFinalizer;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.effect.normalfx.AlternativeCostPaymentSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostAnnouncementSupport;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import com.github.laxika.magicalvibes.service.spell.SplitCards;

@Slf4j
@Service
@RequiredArgsConstructor
public class MayCastHandlerService {

    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostIncreaseSupport freeCastCostIncreaseSupport;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.spell.CastSessionService castSessionService;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport freeCastTargetSupport;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private AlternativeCostPaymentSupport alternativeCostPaymentSupport;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.RippleFreeCastSupport rippleFreeCastSupport;

    /**
     * CR 601.2h and CR 616.1: before an accepted "you may cast it" of an untargeted spell pays any cost, asks the death
     * replacement questions of the Lich's Duel Mastery that its {@code lifeCost} life payment would sacrifice instead
     * ({@link AlternativeCostPaymentSupport#asksLifeCostFirst}). A spell that chooses targets asks once they are
     * chosen, as its payment follows them ({@link AlternativeCostPaymentSupport#pay}).
     *
     * @return {@code true} when the cast stopped to ask
     */
    private boolean askCastLifeCostFirst(GameData gameData, Player player, int lifeCost,
                                         GameData.DeathReplacementChoiceReplay replay) {
        return alternativeCostPaymentSupport.asksLifeCostFirst(gameData, player.getId(), lifeCost, replay);
    }
    private final AdditionalSpellCostService additionalSpellCostService;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.DealDividedDamageSupport dealDividedDamageSupport;
    private final InputCompletionService inputCompletionService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GraveyardService graveyardService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;
    private final BattlefieldEntryService battlefieldEntryService;
    private final ExileService exileService;
    private final ExileFreeCastSupport exileFreeCastSupport;
    private final com.github.laxika.magicalvibes.service.cast.PotentialManaService potentialManaService;
    private final SpellCastingService spellCastingService;
    private final com.github.laxika.magicalvibes.service.cast.CastingCostService castingCostService;
    private final com.github.laxika.magicalvibes.service.cast.CastingPermissionService castingPermissionService;
    private final TargetLegalityService targetLegalityService;
    private final CopySupport copySupport;
    private final ValidTargetService validTargetService;
    private final LifeSupport lifeSupport;
    private final com.github.laxika.magicalvibes.service.GameActionAvailabilityService gameActionAvailabilityService;

    /**
     * "The player plays that card if able": declining is not allowed while the chosen card can be
     * played with the mana of lands the controlled player controls.
     */
    public void requireWordOfCommandPlayIfAble(GameData gameData, PendingMayAbility ability) {
        Card card = ability.sourceCard();
        UUID playerId = ability.controllerId();
        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null || indexOfCard(hand, card.getId()) < 0 || card.isCastOnlyFromGraveyard()) {
            return;
        }
        if (gameActionAvailabilityService.isCardPlayable(gameData, playerId, card,
                potentialManaService.buildLandManaPool(gameData, playerId), 0)) {
            throw new IllegalStateException(card.getName() + " must be played if able");
        }
    }

    /**
     * Plays the card Word of Command chose, as its accepted offer says: a land is played (CR 305.1), any other card is
     * cast by the controlled player from their hand through the cast session (CR 608.2g), every step asked of that
     * player, whose choices Word of Command's controller makes (CR 724.2, 724.3). It is cast if able: its caster may
     * leave it uncast only when the mana of the lands they control can't pay for it. Not cast, it stays in the hand
     * and Word of Command finishes resolving.
     */
    public void handleWordOfCommandPlay(GameData gameData, Player player, boolean accepted,
                                         PendingMayAbility ability) {
        Card card = ability.sourceCard();
        UUID playerId = ability.controllerId();
        List<Card> hand = gameData.playerHands.get(playerId);
        int cardIndex = hand == null ? -1 : indexOfCard(hand, card.getId());

        if (!accepted || cardIndex < 0 || card.isCastOnlyFromGraveyard()) {
            if (cardIndex < 0) {
                gameLogService.append(gameData, GameLog.cardThen(card, " is no longer in hand."));
            } else if (card.isCastOnlyFromGraveyard()) {
                gameLogService.append(gameData, GameLog.cardThen(card, " can't be played from hand."));
            } else {
                gameLogService.append(gameData, GameLog.textCardText(
                        player.getUsername() + " declines to play ", card, "."));
            }
            gameData.wordOfCommandCastingCard = false;
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        makeWordOfCommandPlayerActive(gameData, playerId);
        Player controlled = new Player(playerId, gameData.playerIdToName.get(playerId));
        if (card.hasType(CardType.LAND)) {
            try {
                spellCastingService.playCard(gameData, controlled,
                        CastRequest.forCard(cardIndex).damageAssignments(Map.of()).build());
            } catch (IllegalArgumentException | IllegalStateException failure) {
                log.info("Game {} - Word of Command could not play {}: {}", gameData.id,
                        card.getName(), failure.getMessage());
            }
            gameData.wordOfCommandCastingCard = false;
            if (!gameData.interaction.isAwaitingInput()) {
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }
        if (everyFaceProhibited(gameData, playerId, card)) {
            gameLogService.append(gameData, GameLog.cardThen(card, " can't be cast right now and stays in hand."));
            gameData.wordOfCommandCastingCard = false;
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        castSessionService.castFromHand(gameData, controlled, playerId, card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.HAND,
                                playerId, null), asTheCard(card)).castIfAble(), false);
    }

    private static int indexOfCard(List<Card> hand, UUID cardId) {
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).getId().equals(cardId)) return i;
        }
        return -1;
    }

    /**
     * Whether {@code playerId} can't cast {@code card} during this resolution: something prohibits it (CR 608.2g: the
     * cast follows the casting steps, which a "can't" stops, CR 601.3), or it can't choose the graveyard cards it must
     * target (CR 601.2c).
     */
    private boolean resolutionCastProhibited(GameData gameData, UUID playerId, Card card) {
        return !castingPermissionService.mayBeginCastDuringResolution(gameData, playerId, card)
                || !spellCastingService.hasRequiredGraveyardTargets(gameData, playerId, card,
                card.getCastingCostsAndSpellEffects(), 0, null);
    }

    /**
     * Whether {@code playerId} can't cast {@code card} as any spell it may be cast as during this resolution
     * ({@link #resolutionCastProhibited}), a modal double-faced card's faces each judged alone (CR 712.8c).
     */
    private boolean everyFaceProhibited(GameData gameData, UUID playerId, Card card) {
        return spellFaces(card).stream().allMatch(face -> resolutionCastProhibited(gameData, playerId, face));
    }

    /**
     * Whether the spell's graveyard return is "up to" (minimum zero targets), so it can be cast with
     * zero targets even when no card in a graveyard can be chosen.
     */
    private static boolean choosesUpToZeroGraveyardTargets(Card card) {
        return card.getSpellEffects().stream()
                .anyMatch(effect -> effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnEffect
                        && returnEffect.minTargets() == 0 && !returnEffect.xScaled());
    }

    private void makeWordOfCommandPlayerActive(GameData gameData, UUID playerId) {
        gameData.priorityPassedBy.clear();
        if (!playerId.equals(gameData.activePlayerId)) {
            gameData.priorityPassedBy.add(gameData.activePlayerId);
        }
    }

    /**
     * The answer to {@code CastCardEffect.play}'s offer of a land in a library: an accepted land, still in that library
     * and still playable (CR 305.2a, 305.3), is played as the player's land play. The resolution then goes on.
     */
    public void handlePlayLandFromLibraryChoice(GameData gameData, Player player, boolean accepted,
                                                PendingMayAbility ability) {
        Card land = ability.sourceCard();
        List<Card> deck = gameData.playerDecks.values().stream()
                .filter(library -> library.stream().anyMatch(card -> card.getId().equals(land.getId())))
                .findFirst().orElse(null);
        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " declines to play ", land,
                    "."));
        } else if (deck == null) {
            gameLogService.append(gameData, GameLog.cardThen(land, " is no longer in the library."));
        } else if (!castingPermissionService.canPlayLandDuringResolution(gameData, player.getId(), land)
                || gameQueryService.isCardBlockedFromEnteringFromZone(gameData, land, Zone.LIBRARY)) {
            gameLogService.append(gameData, GameLog.cardThen(land, " can't be played now."));
        } else {
            playLandFromLibrary(gameData, player, land, deck);
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /** Plays {@code land} from {@code deck} as {@code player}'s land play, counted toward this turn's (CR 305.2a). */
    private void playLandFromLibrary(GameData gameData, Player player, Card land, List<Card> deck) {
        deck.removeIf(card -> card.getId().equals(land.getId()));
        Permanent permanent = new Permanent(land);
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, player.getId(), permanent);
        boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(player.getId(), List.of()).contains(permanent);

        gameLogService.append(gameData,
                GameLog.playerPlays(player.getUsername(), land, " without paying its mana cost."));
        log.info("Game {} - {} plays {} (land) from library", gameData.id, player.getUsername(), land.getName());

        battlefieldEntryService.processLandETBEffects(gameData, player.getId(), land);
        if (landEntered) {
            ActionEvents.landPlayed(gameData, player.getId(), land, Zone.LIBRARY);
        }
    }

    public void handleLookAtTopCardMayPlayLandOrCastFreeChoice(GameData gameData, Player player,
                                                                boolean accepted,
                                                                PendingMayAbility ability) {
        handlePlayFromLibraryOrExileChoice(gameData, player, accepted, ability,
                LookDestination.HAND, false);
    }

    private void handlePlayFromLibraryOrExileChoice(GameData gameData, Player player, boolean accepted,
                                                     PendingMayAbility ability,
                                                     LookDestination notPlayedDestination,
                                                     boolean publiclyRevealed) {
        Card cardToPlay = ability.sourceCard();
        String playerName = player.getUsername();
        UUID libraryOwnerId = player.getId();
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);

        if (!accepted) {
            declinePlayFromLibrary(gameData, player, ability, notPlayedDestination, publiclyRevealed, true);
            return;
        }

        // Verify the card is still on top of the library
        if (deck.isEmpty() || !deck.getFirst().getId().equals(cardToPlay.getId())) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " is no longer on top of the library."));
            log.info("Game {} - {} no longer on top of library for play-from-library", gameData.id, cardToPlay.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cannotPlayFromLibrary(gameData, player.getId(), cardToPlay)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay,
                    " cannot be cast from the library."));
            handlePlayFromLibraryOrExileChoice(gameData, player, false, ability,
                    notPlayedDestination, publiclyRevealed);
            return;
        }

        if (cardToPlay.hasType(CardType.LAND)) {
            playLandFromLibrary(gameData, player, cardToPlay, deck);
        } else {
            castLibraryTopThroughSession(gameData, player, cardToPlay, notPlayedDestination);
            return;
        }

        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Casts {@code card}, on top of {@code player}'s library, that a "you may cast it without paying its mana cost"
     * offer was accepted for, through the cast session (CR 608.2g, 118.9): as the card; not cast, it goes where
     * {@code notPlayedDestination} puts it (Ziatora's Envoy: into its owner's hand); the offer has refused a card
     * whose additional costs can't be paid ({@link #cannotPlayFromLibrary}).
     */
    private void castLibraryTopThroughSession(GameData gameData, Player player, Card card,
                                                 LookDestination notPlayedDestination) {
        PayFreeCastCostIncreaseEffect.IfNotCast ifNotCast = switch (notPlayedDestination) {
            case HAND -> PayFreeCastCostIncreaseEffect.IfNotCast.HAND;
            case BOTTOM_OF_LIBRARY, BOTTOM_OF_LIBRARY_RANDOM -> PayFreeCastCostIncreaseEffect.IfNotCast.LIBRARY_BOTTOM;
            case TOP_OF_LIBRARY -> PayFreeCastCostIncreaseEffect.IfNotCast.LIBRARY_TOP;
            case GRAVEYARD -> PayFreeCastCostIncreaseEffect.IfNotCast.GRAVEYARD;
            case EXILE -> PayFreeCastCostIncreaseEffect.IfNotCast.EXILED;
            case SHUFFLE_INTO_LIBRARY -> PayFreeCastCostIncreaseEffect.IfNotCast.LIBRARY_SHUFFLED_IN;
        };
        castSessionService.castFromLibrary(gameData, player, player.getId(), card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(ifNotCast, player.getId(), null),
                        asTheCard(card)).forGeneric(0));
    }

    /**
     * Whether {@code card} can legally be cast without paying its mana cost right now: nothing prohibits the cast
     * (CR 601.3), its required creature sacrifice (an additional cost, not waived by a free cast) and its cost
     * increases (CR 601.2f, with the mana abilities its caster may activate) must be payable, and a targeted
     * non-split spell needs at least one legal target (CR 601.2c). Split cards are left to their own
     * half-selection flow and are reported as castable when the player may cast spells.
     */
    public boolean hasLegalFreeCastTarget(GameData gameData, Player player, Card card) {
        if (resolutionCastProhibited(gameData, player.getId(), card)) {
            return false;
        }
        if (SplitCards.isSplitCard(card)) {
            return true;
        }
        if (!freeCastCostIncreaseSupport.payableWithManaAbilities(gameData, player.getId(), card, Zone.LIBRARY)) {
            return false;
        }
        boolean permanentSpell = card.hasType(CardType.CREATURE)
                || card.hasType(CardType.ARTIFACT)
                || card.hasType(CardType.ENCHANTMENT)
                || card.hasType(CardType.PLANESWALKER);
        List<CardEffect> spellEffects = permanentSpell
                ? List.of()
                : new ArrayList<>(card.getCastingCostsAndSpellEffects());
        if (!canPayFreeCastCreatureSacrifice(gameData, player, spellEffects)) {
            return false;
        }
        if (!EffectResolution.needsTarget(card) && !EffectResolution.needsSpellTarget(card)) {
            return true;
        }
        return !buildValidSpellTargets(gameData, card, spellEffects, player.getId()).isEmpty();
    }

    private boolean canPayFreeCastCreatureSacrifice(GameData gameData, Player player, List<CardEffect> spellEffects) {
        if (spellEffects.stream().noneMatch(effect -> effect instanceof SacrificePermanentCost sacrifice
                && sacrifice.sacrificesChosenCreature())) {
            return true;
        }
        return gameData.playerBattlefields.getOrDefault(player.getId(), List.of()).stream()
                .anyMatch(permanent -> gameQueryService.isCreature(gameData, permanent)
                        && !gameQueryService.cantBeSacrificed(gameData, permanent));
    }

    /**
     * Casts {@code card}, revealed from {@code ownerId}'s library and held outside every zone, without paying its mana
     * cost through the cast session's revealed-card source (CR 608.2g, 118.9), made inline as its caller goes on by
     * itself. The revealed cards not cast go to the bottom of that library in an order its owner chooses
     * ({@code cardsToBottom}, the rest of a ripple reveal, or a ripple offer still to answer, CR 702.60a), else into the
     * graveyard (scrycast).
     */
    public void castRevealedCardWithoutPaying(GameData gameData, Player player, Card card, UUID ownerId,
                                              List<Card> cardsToBottom) {
        boolean toBottom = cardsToBottom != null || rippleFreeCastSupport.hasPendingOffers(gameData);
        List<Card> held = new ArrayList<>(cardsToBottom == null ? List.of() : cardsToBottom);
        held.add(card);
        castSessionService.castRevealed(gameData, player, ownerId, card,
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(toBottom
                                        ? PayFreeCastCostIncreaseEffect.IfNotCast.LIBRARY_BOTTOM
                                        : PayFreeCastCostIncreaseEffect.IfNotCast.GRAVEYARD, ownerId, null)
                                .withHeldCards(held),
                        asTheCard(card)).forGeneric(0), true);
    }

    /**
     * Builds a list of valid target UUIDs for a targeted spell, including permanents, players, and
     * spells on the stack as appropriate based on the spell's effects and target filter.
     */
    List<UUID> buildValidSpellTargets(GameData gameData, Card card, List<CardEffect> spellEffects) {
        return buildValidSpellTargets(gameData, card, spellEffects, card.getOwnerId());
    }

    List<UUID> buildValidSpellTargets(GameData gameData, Card card, List<CardEffect> spellEffects,
                                      UUID controllerId) {
        return buildValidSpellTargets(gameData, card, spellEffects, controllerId, 0, false);
    }

    /**
     * As {@link #buildValidSpellTargets(GameData, Card, List, UUID)}; for a single-choice modal card {@code xValue}
     * is the chosen mode's index, so the targets are judged by that mode's target filter, not the first mode's.
     */
    List<UUID> buildValidSpellTargets(GameData gameData, Card card, List<CardEffect> spellEffects,
                                      UUID controllerId, int xValue, boolean castForMadnessCost) {
        List<UUID> validTargets = new ArrayList<>();
        List<UUID> legalPermanentTargets = validTargetService.computeValidTargetsForSpell(
                gameData, card, controllerId, List.of(), xValue, null).validPermanentIds();
        boolean canTargetPermanent = spellEffects.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PERMANENT))
                || card.getTargetFilter() instanceof PermanentPredicateTargetFilter;
        if (canTargetPermanent) {
            // An effect-declared restriction ("any target", ...) is already applied to legalPermanentTargets.
            var declaredPermanentRestriction = EffectResolution.declaredPermanentRestriction(spellEffects);
            for (UUID pid : gameData.orderedPlayerIds) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
                if (battlefield == null) continue;
                for (Permanent p : battlefield) {
                    if (!legalPermanentTargets.contains(p.getId())) continue;
                    if (card.getTargetFilter() instanceof PermanentPredicateTargetFilter filter) {
                        FilterContext filterContext = FilterContext.of(gameData)
                                .withSourceCardId(card.getId())
                                .withSourceControllerId(controllerId)
                                .withXValue(xValue)
                                .withMadness(castForMadnessCost);
                        if (predicateEvaluationService.matchesPermanentPredicate(p, filter.predicate(), filterContext)) {
                            validTargets.add(p.getId());
                        }
                    } else if (gameQueryService.isCreature(gameData, p)
                            || declaredPermanentRestriction.isPresent()
                            || gameQueryService.isPlaneswalker(gameData, p)
                            && spellEffects.stream().anyMatch(e -> e instanceof com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect divided
                            && (divided.canTargetPlayers() || divided.canTargetPlaneswalkers()))) {
                        validTargets.add(p.getId());
                    }
                }
            }
        }
        boolean canTargetPlayer = spellEffects.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PLAYER))
                || card.isEnchantPlayer()
                || card.getTargetFilter() instanceof com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
        if (canTargetPlayer) {
            validTargets.addAll(validTargetService.computeValidTargetsForSpell(
                    gameData, card, controllerId, List.of(), xValue, null).validPlayerIds());
        }
        boolean canTargetSpell = spellEffects.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.SPELL));
        if (canTargetSpell) {
            for (StackEntry stackEntry : gameData.stack) {
                UUID targetId = stackEntry.getTargetableId();
                if (targetLegalityService.checkSpellTargetOnStack(
                        gameData, targetId, card.getTargetFilter(), controllerId, null).isEmpty()) {
                    validTargets.add(targetId);
                }
            }
        }
        boolean canTargetGraveyard = spellEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
        if (canTargetGraveyard) {
            validTargets.addAll(validTargetService.computeValidTargetsForSpell(
                    gameData, card, controllerId, List.of(), xValue, null).validGraveyardCardIds());
        }
        return validTargets;
    }

    private void bottomTopCardOfLibrary(GameData gameData, List<Card> deck, Card card, String playerName) {
        if (deck != null && !deck.isEmpty() && deck.getFirst().getId().equals(card.getId())) {
            deck.removeFirst();
            deck.add(card);
        }
        gameLogService.append(gameData, GameLog.textCardText(playerName + " puts ", card, " on the bottom of their library."));
        log.info("Game {} - {} puts {} on the bottom of their library", gameData.id, playerName, card.getName());
    }

    private void putTopCardIntoHand(GameData gameData, UUID playerId, List<Card> deck,
                                    Card card, String playerName, boolean publiclyRevealed) {
        if (deck != null && !deck.isEmpty() && deck.getFirst().getId().equals(card.getId())) {
            deck.removeFirst();
            gameData.addCardToHand(playerId, card);
        }
        logCardPutIntoHand(gameData, card, playerName, publiclyRevealed);
        log.info("Game {} - {} puts {} into hand", gameData.id, playerName, card.getName());
    }

    private void logCardPutIntoHand(GameData gameData, Card card, String playerName,
                                    boolean publiclyRevealed) {
        if (publiclyRevealed) {
            gameLogService.append(gameData, GameLog.cardThen(card,
                    " is put into " + playerName + "'s hand."));
        } else {
            gameLogService.append(gameData,
                    GameLog.text(playerName + " puts the top card of their library into their hand."));
        }
    }

    /**
     * The top card an offer let {@code player} play isn't played: it goes where {@code notPlayedDestination} puts it,
     * or stays on top, which {@code logDecline} logs as declined.
     */
    private void declinePlayFromLibrary(GameData gameData, Player player, PendingMayAbility ability,
                                        LookDestination notPlayedDestination, boolean publiclyRevealed,
                                        boolean logDecline) {
        Card cardToPlay = ability.sourceCard();
        String playerName = player.getUsername();
        UUID libraryOwnerId = player.getId();
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
        FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToPlay.getId());
        switch (notPlayedDestination) {
            case HAND -> putTopCardIntoHand(gameData, libraryOwnerId, deck, cardToPlay, playerName,
                    publiclyRevealed);
            case EXILE -> exileTopCardFromLibrary(gameData, libraryOwnerId, deck, cardToPlay, playerName);
            case BOTTOM_OF_LIBRARY -> bottomTopCardOfLibrary(gameData, deck, cardToPlay, playerName);
            default -> {
                // Declined — the card stays on top of the library
                if (logDecline) {
                    gameLogService.append(gameData,
                            GameLog.textCardText(playerName + " declines to play ", cardToPlay, "."));
                }
                log.info("Game {} - {} declines to play {}, stays on top", gameData.id, playerName,
                        cardToPlay.getName());
            }
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    private void exileTopCardFromLibrary(GameData gameData, UUID playerId, List<Card> deck, Card card, String playerName) {
        if (!deck.isEmpty() && deck.getFirst().getId().equals(card.getId())) {
            deck.removeFirst();
        }
        exileService.exileCard(gameData, playerId, card);
        
        gameLogService.append(gameData, GameLog.textCardText(playerName + " exiles " , card, "."));
        log.info("Game {} - {} exiles {} from library", gameData.id, playerName, card.getName());
    }

    /**
     * Answers the offer {@code ability} makes to cast a card from a graveyard as {@code castEffect} says (CR 608.2g):
     * accepted, the card, still a legal card to cast from that graveyard, is cast through the cast session; declined or
     * no longer castable, it stays where it is and the offer is done.
     */
    public void handleCastCardFromGraveyardChoice(
            GameData gameData, Player player, boolean accepted, PendingMayAbility ability,
            CastCardEffect castEffect) {
        // The round's other offers stay, and its next round waits, until the spell is cast (CR 601.2, 608.2g).
        if (accepted) {
            CastOfferRounds.propose(gameData, ability.sourceCard().getId(), castEffect);
        }
        Card cardToCast = ability.sourceCard();
        String playerName = player.getUsername();
        // "By paying {N} rather than paying its mana cost" is cast as a free cast is, for {N} (CR 118.9, 118.9d).
        int baseGenericCost = castEffect.alternativeGenericCost() == null ? 0 : castEffect.alternativeGenericCost();
        boolean manaCostNotPaid = castEffect.withoutPayingManaCost() || castEffect.alternativeGenericCost() != null;

        if (!accepted) {
            FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToCast.getId());
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + " declines to cast ", cardToCast, " from the graveyard."));
            finishGraveyardCast(gameData);
            return;
        }

        Card adventureFace = castEffect.allowAdventure() ? castableAdventureFace(cardToCast) : null;
        Card zoneCheckCard = adventureFace != null ? adventureFace : cardToCast;
        if (!gameQueryService.canCastSpellFromZone(gameData, zoneCheckCard, Zone.GRAVEYARD, player.getId())) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " can't be cast from the graveyard."));
            finishGraveyardCast(gameData);
            return;
        }

        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, cardToCast.getId());
        UUID graveyardOwnerId = graveyardCard == null
                ? null : gameQueryService.findGraveyardOwnerById(gameData, cardToCast.getId());
        boolean validScope = graveyardOwnerId != null
                && castEffect.scope().graveyardOwners(gameData.orderedPlayerIds, player.getId())
                .contains(graveyardOwnerId);
        // Offered as its modal double-faced back face, the card is cast as a copy of it with that face up, judged by
        // that face alone (CR 712.8c); the card itself moves to the stack.
        Card modalDoubleFacedCard = graveyardCard != null && graveyardCard != cardToCast
                && graveyardCard.isModalDoubleFaced() ? graveyardCard : null;
        UUID abilitySourceCardId = abilitySourceCardId(gameData, ability, cardToCast);
        // "A spell with mana value N or less" judges the spell as it is cast: the face cast, a split card's half
        // (CR 709.3a), which the split cast below checks.
        Integer manaValueLimit = castEffect.maxSpellManaValue();
        boolean matchesFilter = graveyardCard != null
                && (manaValueLimit == null || SplitCards.isSplitCard(cardToCast)
                || gameData.manaValueOf(cardToCast) <= manaValueLimit)
                && predicateEvaluationService.matchesCardPredicate(
                modalDoubleFacedCard != null ? cardToCast : graveyardCard, castEffect.filter(), abilitySourceCardId,
                gameData, graveyardOwnerId, ability.sourcePermanentId(), ability.sourcePowerAtTrigger(),
                ability.xValue(), ability.sourcePermanentSnapshot());
        boolean matchesAdventureFilter = graveyardCard != null && adventureFace != null
                && (manaValueLimit == null || gameData.manaValueOf(adventureFace) <= manaValueLimit)
                && predicateEvaluationService.matchesCardPredicate(
                adventureFace, castEffect.filter(), abilitySourceCardId, gameData, graveyardOwnerId,
                ability.sourcePermanentId(), ability.sourcePowerAtTrigger(), ability.xValue());
        boolean castAsAdventure = !matchesFilter && matchesAdventureFilter;
        if (!validScope || (!matchesFilter && !castAsAdventure)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " is no longer a legal card to cast from the graveyard."));
            finishGraveyardCast(gameData);
            return;
        }

        Card spellCard = castAsAdventure ? adventureFace : cardToCast;
        if (!additionalSpellCostService.satisfiableForGraveyardCast(gameData, player.getId(), spellCard)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast because its additional costs can't be paid."));
            finishGraveyardCast(gameData);
            return;
        }
        if (resolutionCastProhibited(gameData, player.getId(), spellCard)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and remains in the graveyard."));
            finishGraveyardCast(gameData);
            return;
        }
        castGraveyardCardThroughSession(gameData, player, ability, castEffect, cardToCast, graveyardCard,
                graveyardOwnerId, modalDoubleFacedCard != null, matchesFilter, matchesAdventureFilter,
                manaCostNotPaid, baseGenericCost);
    }

    /**
     * Casts {@code graveyardCard}, in {@code graveyardOwnerId}'s graveyard, that a graveyard cast offer was accepted
     * for through the cast session (CR 608.2g): as the faces the offer's filter admits ({@code asCard}, its Adventure
     * {@code asAdventure}, or the modal double-faced back face it was offered as, CR 716.3a, 712.8c) whose additional
     * costs can be paid; for its mana cost, or without paying it or by paying {@code baseGenericCost} rather than it
     * when {@code manaCostNotPaid} (CR 118.9); exiled instead of put into a graveyard when the offer says so. Not cast,
     * it stays in the graveyard; cast, the offer's "if you do" follows, and its spell is copied as many times as the
     * offer says. Mana may be spent on it as though it were mana of any type when the offer says so (CR 609.4b).
     * A card with no face to cast isn't cast and stays in the graveyard (CR 601.2h).
     */
    private void castGraveyardCardThroughSession(GameData gameData, Player player, PendingMayAbility ability,
                                                    CastCardEffect castEffect, Card cardToCast, Card graveyardCard,
                                                    UUID graveyardOwnerId, boolean asModalBackFace, boolean asCard,
                                                    boolean asAdventure, boolean manaCostNotPaid,
                                                    int baseGenericCost) {
        java.util.Set<SpellFace> faces = java.util.EnumSet.noneOf(SpellFace.class);
        if (asModalBackFace) {
            faces.add(SpellFace.BACK_FACE);
        } else if (asCard && SplitCards.isSplitCard(graveyardCard)) {
            // "A spell with mana value N or less" judges the half cast (CR 709.3a); none is fused from a graveyard.
            Integer manaValueLimit = castEffect.maxSpellManaValue();
            for (SpellFace half : List.of(SpellFace.FIRST_HALF, SpellFace.SECOND_HALF)) {
                if (manaValueLimit == null || gameData.manaValueOf(
                        com.github.laxika.magicalvibes.service.spell.CastAnnouncer.characteristics(graveyardCard, half))
                        <= manaValueLimit) {
                    faces.add(half);
                }
            }
        } else {
            if (asCard) {
                faces.add(SpellFace.CARD);
            }
            if (asAdventure) {
                faces.add(SpellFace.ADVENTURE);
            }
        }
        faces.removeIf(face -> {
            Card characteristics = com.github.laxika.magicalvibes.service.spell.CastAnnouncer.characteristics(
                    graveyardCard, face);
            return characteristics == null
                    || !additionalSpellCostService.satisfiableForGraveyardCast(gameData, player.getId(), characteristics);
        });
        if (faces.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, SplitCards.isSplitCard(graveyardCard)
                    ? " has no half that can be cast and remains in the graveyard."
                    : " can't be cast because its additional costs can't be paid."));
            finishGraveyardCast(gameData);
            return;
        }
        boolean exiledInstead = predicateEvaluationService.matchesCardPredicate(
                cardToCast, castEffect.exileInsteadOfGraveyardFilter(), cardToCast.getId(), gameData,
                graveyardOwnerId, ability.sourcePermanentId(), ability.sourcePowerAtTrigger(), ability.xValue());
        CastSource.ResolutionCast resolution = new CastSource.ResolutionCast(false, false,
                GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_IN_GRAVEYARD,
                        graveyardOwnerId, null).withAfterSuccessfulCast(castEffect.afterSuccessfulCastEffect(),
                        ability.sourcePermanentId()).withCopies(castEffect.copies()), faces)
                .exilingInsteadOfGraveyard(exiledInstead);
        if (manaCostNotPaid) {
            resolution = resolution.forGeneric(baseGenericCost);
        } else if (castEffect.anyManaType()) {
            resolution = resolution.spendingManaAsAnyType();
        }
        castSessionService.castFromGraveyard(gameData, player, graveyardOwnerId, graveyardCard.getId(), resolution,
                false);
    }

    /**
     * Casts {@code graveyardCard}, in {@code graveyardOwnerId}'s graveyard, that a "play target card from a graveyard
     * without paying its mana cost" offer was accepted for, through the cast session (CR 608.2g, 118.9): as the card,
     * exiled instead of put into a graveyard when {@code exileInsteadOfGraveyard}; not cast, it stays in the graveyard.
     * A split card is cast as a half, each judged alone (CR 709.3a), a modal double-faced card as either face
     * (CR 712.8b); a card with no face whose additional costs can be paid isn't cast and stays in the graveyard
     * (CR 601.2h).
     */
    private void castGraveyardPlayThroughSession(GameData gameData, Player player, Card graveyardCard,
                                                    UUID graveyardOwnerId, boolean exileInsteadOfGraveyard) {
        java.util.Set<SpellFace> faces = facesWhoseAdditionalCostsArePaid(graveyardCard, characteristics ->
                additionalSpellCostService.satisfiableForGraveyardCast(gameData, player.getId(), characteristics));
        if (faces.isEmpty()) {
            CastOfferRounds.forget(gameData, graveyardCard.getId());
            gameLogService.append(gameData, GameLog.cardThen(graveyardCard, SplitCards.isSplitCard(graveyardCard)
                    ? " has no half that can be cast and remains in the graveyard."
                    : " can't be cast without paying its additional cost."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        CastSource.ResolutionCast resolution = new CastSource.ResolutionCast(false, false,
                GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_IN_GRAVEYARD,
                        graveyardOwnerId, null), faces)
                .exilingInsteadOfGraveyard(exileInsteadOfGraveyard);
        castSessionService.castFromGraveyard(gameData, player, graveyardOwnerId, graveyardCard.getId(),
                resolution.forGeneric(0), false);
    }

    /**
     * Ends a graveyard cast offer that didn't stop for a choice: the copies held back for the casts of one resolution
     * ("copy each of those spells twice") are put on the stack once no other such cast is offered, then the next
     * offer or the resolution goes on.
     */
    private void finishGraveyardCast(GameData gameData) {
        copySupport.flushDeferredGraveyardCastCopies(gameData);
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Returns the card that the cast-permission ability came from (e.g. Jarsyl for its own
     * graveyard cast), so source-relative filters read that card rather than the card being cast.
     * Falls back to the cast card when the source permanent has already left the battlefield.
     */
    private UUID abilitySourceCardId(GameData gameData, PendingMayAbility ability, Card cardToCast) {
        Permanent source = ability.sourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, ability.sourcePermanentId());
        return source == null ? cardToCast.getId() : source.getCard().getId();
    }

    private Card castableAdventureFace(Card card) {
        if (card == null || card.hasType(CardType.LAND)
                || card.getCastingOption(AdventureCast.class).isEmpty()) {
            return null;
        }
        Card adventureFace = card.getBackFaceCard();
        return adventureFace != null
                && (adventureFace.hasType(CardType.INSTANT) || adventureFace.hasType(CardType.SORCERY))
                ? adventureFace : null;
    }

    /**
     * Handles the "you may play target [type] card from your graveyard without paying its mana cost"
     * choice (e.g. Horde of Notions). If accepted: a land is put onto the battlefield, any other card
     * is cast without paying its mana cost. Restricted to the controller's own graveyard.
     */
    public void handlePlayFromGraveyardChoice(GameData gameData, Player player, boolean accepted,
                                              PendingMayAbility ability,
                                              PlayTargetCardFromGraveyardWithoutPayingManaCostEffect effect) {
        handlePlayFromGraveyardChoice(gameData, player, accepted, ability, effect, null);
    }

    /**
     * As {@link #handlePlayFromGraveyardChoice(GameData, Player, boolean, PendingMayAbility,
     * PlayTargetCardFromGraveyardWithoutPayingManaCostEffect)}, for an offer of a single spell from among several
     * zones that withdraws the pending offers {@code withdrawnOffers} matches once its spell is cast (Kaya's emblem);
     * {@code null} for none.
     */
    public void handlePlayFromGraveyardChoice(GameData gameData, Player player, boolean accepted,
                                              PendingMayAbility ability,
                                              PlayTargetCardFromGraveyardWithoutPayingManaCostEffect effect,
                                              Predicate<PendingMayAbility> withdrawnOffers) {
        handlePlayFromGraveyardChoice(gameData, player, accepted, ability, effect.filter(),
                player.getId(), effect.exileInsteadOfGraveyard(), true, withdrawnOffers);
    }

    public void handleCastFromSpecificGraveyardChoice(GameData gameData, Player player, boolean accepted,
                                                      PendingMayAbility ability, UUID graveyardOwnerId) {
        handlePlayFromGraveyardChoice(gameData, player, accepted, ability, null,
                graveyardOwnerId, true, false, null);
    }

    /**
     * Plays the graveyard card of an accepted offer. Once nothing short of its cast stops it, the cast is proposed,
     * withdrawing the pending offers {@code withdrawnOffers} matches ({@code null} for none) only once its spell is
     * cast (CR 601.2).
     */
    private void handlePlayFromGraveyardChoice(GameData gameData, Player player, boolean accepted,
                                               PendingMayAbility ability, CardPredicate filter,
                                               UUID expectedGraveyardOwnerId,
                                               boolean exileInsteadOfGraveyard,
                                               boolean allowLand,
                                               Predicate<PendingMayAbility> withdrawnOffers) {
        Card cardToPlay = ability.sourceCard();
        String playerName = player.getUsername();

        if (!accepted) {
            FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToPlay.getId());
            gameLogService.append(gameData, GameLog.textCardText(playerName + " declines to play " , cardToPlay, "."));
            log.info("Game {} - {} declines to play {} from graveyard", gameData.id, playerName, cardToPlay.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        CastOfferRounds.forget(gameData, cardToPlay.getId());

        // Non-land cards can't be cast from graveyards if a permanent forbids it (e.g. Ashes of the Abhorrent).
        if (!cardToPlay.hasType(CardType.LAND)
                && !gameQueryService.canCastSpellFromZone(gameData, cardToPlay, Zone.GRAVEYARD, player.getId())) {
            
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " can't be cast from the graveyard."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (resolutionCastProhibited(gameData, player.getId(), cardToPlay)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay,
                    " can't be cast right now and remains in the graveyard."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // A mandatory additional cast cost is part of the total cost even when the mana cost is not paid (CR 601.2f),
        // and it must be paid (CR 601.2h): it is asked for after the targets, and a card whose cost can't be paid
        // that way stays where it is rather than being cast with the cost skipped.
        if (!cardToPlay.hasType(CardType.LAND)
                && !exileFreeCastQueueSupport.preparedCastCostsPayable(gameData, player.getId(), cardToPlay)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay,
                    " can't be cast without paying its additional cost."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Verify the card is still in the controller's own graveyard and matches the filter.
        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, cardToPlay.getId());
        UUID graveyardOwnerId = graveyardCard == null
                ? null : gameQueryService.findGraveyardOwnerById(gameData, cardToPlay.getId());
        if (graveyardCard == null || graveyardOwnerId == null
                || !graveyardOwnerId.equals(expectedGraveyardOwnerId)
                || filter != null && !predicateEvaluationService.matchesCardPredicate(graveyardCard, filter, null, gameData)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " is no longer a legal target in your graveyard."));
            log.info("Game {} - {} no longer a legal graveyard target for play-from-graveyard", gameData.id, cardToPlay.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Playing a land needs the player's own turn and a land play left (CR 305.2b, 305.3).
        if (allowLand && cardToPlay.hasType(CardType.LAND)
                && !spellCastingService.canPlayLandForMadness(gameData, player.getId(), cardToPlay)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay,
                    " can't be played right now and remains in the graveyard."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        CastOfferRounds.propose(gameData, cardToPlay.getId(), null, null, withdrawnOffers);
        if (!cardToPlay.hasType(CardType.LAND)) {
            castGraveyardPlayThroughSession(gameData, player, graveyardCard, graveyardOwnerId,
                    exileInsteadOfGraveyard);
            return;
        }
        if (!allowLand) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " can't be cast from the graveyard."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        permanentRemovalService.removeCardFromGraveyardById(gameData, cardToPlay.getId());
        Permanent permanent = new Permanent(cardToPlay);
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, player.getId(), permanent);
        boolean landEntered = !gameData.interaction.isAwaitingInput()
            || gameData.playerBattlefields.getOrDefault(player.getId(), List.of())
                .contains(permanent);

        gameLogService.append(gameData, GameLog.playerPlays(playerName, cardToPlay,
                " from their graveyard without paying its mana cost."));
        log.info("Game {} - {} plays {} (land) from graveyard", gameData.id, playerName, cardToPlay.getName());

        battlefieldEntryService.processLandETBEffects(gameData, player.getId(), cardToPlay);
        if (landEntered) {
            ActionEvents.landPlayed(gameData, player.getId(), cardToPlay, Zone.GRAVEYARD);
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Handles the "you may play the exiled card without paying its mana cost" choice for the
     * Hideaway lands (e.g. Howltooth Hollow). The imprinted card leaves exile as it's played, so
     * the imprint pointer is cleared. A land is put onto the battlefield and counts as the land
     * play for the turn (per the hideaway ruling); any other card is cast from exile.
     */
    public void handlePlayImprintedCardChoice(GameData gameData, Player player, boolean accepted,
                                              PendingMayAbility ability) {
        Card cardToPlay = ability.sourceCard();
        String playerName = player.getUsername();

        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(playerName + " declines to play ", cardToPlay, "."));
            log.info("Game {} - {} declines to play imprinted {}", gameData.id, playerName, cardToPlay.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Verify the card is still in exile (nothing else has moved it out).
        if (gameData.findExiledCard(cardToPlay.getId()) == null) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " is no longer in exile."));
            log.info("Game {} - imprinted {} no longer in exile", gameData.id, cardToPlay.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToPlay.isCastOnlyFromGraveyard()) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay,
                    " cannot be cast from exile."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToPlay.hasType(CardType.LAND)
                && !spellCastingService.canPlayLandForMadness(gameData, player.getId(), cardToPlay)) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        gameLogService.append(gameData, GameLog.textCardText(playerName + " turns the exiled card face up: ", cardToPlay, "."));

        if (cardToPlay.hasType(CardType.LAND)) {
            clearImprintPointer(gameData, ability);
            gameData.removeFromExile(cardToPlay.getId());
            Permanent permanent = new Permanent(cardToPlay);
            permanent.setEnteredFromExile(true);
            battlefieldEntryService.putPermanentOntoBattlefield(gameData, player.getId(), permanent);
            boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(player.getId(), List.of())
                    .contains(permanent);
            gameLogService.append(gameData,
                    GameLog.playerPlays(playerName, cardToPlay, " without paying its mana cost."));
            battlefieldEntryService.processLandETBEffects(gameData, player.getId(), cardToPlay);
            if (landEntered) {
                ActionEvents.landPlayed(gameData, player.getId(), cardToPlay, true);
            }
            log.info("Game {} - {} plays imprinted land {} from exile", gameData.id, playerName, cardToPlay.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Non-land: cast from exile without paying (handles targeting, the stack, and cast triggers).
        exileFreeCastSupport.castFromExileWithoutPaying(gameData, player, cardToPlay.getId());
        // The card stays linked to the source while it is still exiled (e.g. it could not be cast).
        if (gameData.findExiledCard(cardToPlay.getId()) == null) {
            clearImprintPointer(gameData, ability);
        }
    }

    private void clearImprintPointer(GameData gameData, PendingMayAbility ability) {
        if (ability.sourcePermanentId() != null) {
            Permanent source = gameQueryService.findPermanentById(gameData, ability.sourcePermanentId());
            if (source != null) {
                gameData.setImprintedCard(source.getCard(), null);
            }
        }
    }

    /**
     * Handles the miracle "you may cast this for its miracle cost" choice (CR 702.94a).
     * Pays {@link PendingMayAbility#manaCost()} then casts from hand, ignoring type timing.
     */
    public void handleMayCastForMiracleCost(GameData gameData, Player player, boolean accepted,
                                            PendingMayAbility ability) {
        Card cardToCast = ability.sourceCard();
        String playerName = player.getUsername();

        if (!accepted) {
            gameLogService.append(gameData,
                    GameLog.textCardText(playerName + " declines to cast ", cardToCast, " for its miracle cost."));
            log.info("Game {} - {} declines miracle cast of {}", gameData.id, playerName, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        List<Card> hand = gameData.playerHands.get(player.getId());
        int cardIndex = -1;
        if (hand != null) {
            for (int i = 0; i < hand.size(); i++) {
                if (hand.get(i).getId().equals(cardToCast.getId())) {
                    cardIndex = i;
                    break;
                }
            }
        }

        if (cardIndex == -1) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " is no longer in hand."));
            log.info("Game {} - {} no longer in hand for miracle cast", gameData.id, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToCast.isCastOnlyFromGraveyard()) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " cannot be cast from hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (resolutionCastProhibited(gameData, player.getId(), cardToCast)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and remains in hand."));
            log.info("Game {} - miracle cast of {} is prohibited", gameData.id, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        String costStr = ability.manaCost();
        if (costStr == null) {
            log.warn("Game {} - miracle cast of {} has no cost on pending ability", gameData.id, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        int xReduction = ability.effects().stream().filter(MayCastForMiracleCostEffect.class::isInstance)
                .map(MayCastForMiracleCostEffect.class::cast).mapToInt(MayCastForMiracleCostEffect::xReduction)
                .findFirst().orElse(0);
        castMiracleThroughSession(gameData, player, cardToCast, costStr, xReduction);
    }

    /**
     * Casts {@code card}, in {@code player}'s hand, for its miracle cost {@code costStr} through the cast session: its
     * own alternative cost, paid rather than its mana cost (CR 702.94a, 118.9), as the miracle trigger resolves
     * (CR 608.2g); not cast, it stays in the hand. A miracle cost with {X} has its X announced with it (CR 107.3b,
     * 601.2b); a split card is cast as a half, each judged alone (CR 709.3a). A card with no face whose additional costs
     * can be paid isn't cast and stays in the hand (CR 601.2h). A granted miracle cost "equal to its mana cost reduced
     * by {N}" whose generic mana is less than N reduces its {X} by the rest, {@code xReduction}, once X is announced
     * (CR 601.2f).
     */
    private void castMiracleThroughSession(GameData gameData, Player player, Card card, String costStr,
                                           int xReduction) {
        java.util.Set<SpellFace> faces = facesWhoseAdditionalCostsArePaid(asTheFaceWithItsOwnCost(card), card,
                characteristics -> additionalSpellCostService.satisfiable(gameData, player.getId(), characteristics));
        if (faces.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(card, SplitCards.isSplitCard(card)
                    ? " has no half that can be cast for its miracle cost."
                    : " can't be cast because its additional costs can't be paid."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        castSessionService.castFromHand(gameData, player, player.getId(), card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.HAND,
                                player.getId(), null), faces)
                        .forOwnAlternativeCost(costStr).withPriceXReduction(xReduction), false);
    }

    private boolean hasOnlyOptionalDeclaredTargets(Card card, int xValue) {
        return !card.isAura() && !card.getTargetGroups().isEmpty()
                && !card.hasDynamicTargetCount() && card.getEffectiveMinTargets(xValue) == 0;
    }

    /**
     * Handles the madness "you may cast this for its madness cost" choice (CR 702.35a).
     * Pays {@link PendingMayAbility#manaCost()} with the spell's cost increases and reductions applied
     * (CR 702.35b, 118.9d) from the mana pool, which mana abilities activated while the choice is asked
     * may fill (CR 601.2g), then casts from exile, ignoring type timing. Declining, or a total cost that
     * can't be paid, puts the card into its owner's graveyard.
     */
    public void handleMayCastForMadnessCost(GameData gameData, Player player, boolean accepted,
                                            PendingMayAbility ability) {
        Card cardToCast = ability.sourceCard();
        String playerName = player.getUsername();

        if (!accepted) {
            if (gameData.findExiledCard(cardToCast.getId()) != null) {
                gameData.removeFromExile(cardToCast.getId());
                graveyardService.addCardToGraveyard(gameData, player.getId(), cardToCast);
            }
            gameLogService.append(gameData,
                    GameLog.textCardText(playerName + " declines to cast ", cardToCast, " for its madness cost."));
            log.info("Game {} - {} declines madness cast of {}", gameData.id, playerName, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (gameData.findExiledCard(cardToCast.getId()) == null) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " is no longer in exile."));
            log.info("Game {} - {} no longer in exile for madness cast", gameData.id, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToCast.isCastOnlyFromGraveyard()) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " cannot be cast from exile."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // CR 702.35a: "If that player doesn't [cast it], they put this card into their graveyard."
        if (resolutionCastProhibited(gameData, player.getId(), cardToCast)) {
            gameData.removeFromExile(cardToCast.getId());
            graveyardService.addCardToGraveyard(gameData, player.getId(), cardToCast);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and is put into its owner's graveyard."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        String costStr = ability.manaCost();
        if (costStr == null) {
            log.warn("Game {} - madness cast of {} has no cost on pending ability", gameData.id, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToCast.hasType(CardType.LAND)
                && !spellCastingService.canPlayLandForMadness(gameData, player.getId(), cardToCast)) {
            gameData.removeFromExile(cardToCast.getId());
            graveyardService.addCardToGraveyard(gameData, player.getId(), cardToCast);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " cannot be played for its madness cost."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (!cardToCast.hasType(CardType.LAND)) {
            castMadnessThroughSession(gameData, player, cardToCast, costStr, ability.additionalLifeCost());
            return;
        }
        // A land is played for its madness cost as a special action (CR 116.2a), paid from the mana pool.
        ManaCost cost = new ManaCost(costStr);
        ManaPool pool = gameData.playerManaPools.get(player.getId());
        int madnessLifeCost = ability.additionalLifeCost();
        boolean madnessLifePayable = madnessLifeCost <= 0
                || (gameQueryService.canPayLifeForCosts(gameData)
                && gameQueryService.canPlayerLoseLife(gameData, player.getId())
                && gameData.getLife(player.getId()) >= madnessLifeCost);
        ManaSpendContext landContext = ManaSpendRules.contextFor(manaSpendRules, gameData, player.getId(), pool,
                new ManaPaidFor.SpecialAction());
        if (!madnessLifePayable || !cost.canPay(pool, landContext, 0, 0)) {
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + " cannot pay " + costStr + " to play ", cardToCast, " for its madness cost."));
            gameData.removeFromExile(cardToCast.getId());
            graveyardService.addCardToGraveyard(gameData, player.getId(), cardToCast);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (askCastLifeCostFirst(gameData, player, madnessLifeCost, new GameData.MayPaymentReplay(player, ability))) {
            return;
        }
        cost.pay(pool, landContext, 0);
        if (madnessLifeCost > 0) {
            lifeSupport.applyLifePayment(gameData, player.getId(), madnessLifeCost,
                    cardToCast.getName() + "'s madness cost");
        }
        spellCastingService.playLandFromMadness(gameData, player, cardToCast.getId());
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Casts {@code card}, exiled by its madness, for its madness cost through the cast session: {@code costStr} and the
     * {@code life} it pays besides (Shadowgrange Archfiend's "{2}{B}, Pay 8 life", which its caster must be able to
     * pay, CR 119.4), its own alternative cost, paid rather than its mana cost (CR 702.35a, 702.35b, 118.9), the spell
     * cast for its madness cost; not cast, or with additional costs that can't be paid (CR 601.2h), it is put into its
     * owner's graveyard. A spell with convoke may tap creatures for it (CR 702.51a). A spell that divides an amount
     * among its targets has it read as cast for its madness cost (Avacyn's Judgment).
     */
    private void castMadnessThroughSession(GameData gameData, Player player, Card card, String costStr, int life) {
        if (!additionalSpellCostService.satisfiable(gameData, player.getId(), card)) {
            gameData.removeFromExile(card.getId());
            graveyardService.addCardToGraveyard(gameData, player.getId(), card);
            gameLogService.append(gameData, GameLog.cardThen(card,
                    " can't be cast because its additional costs can't be paid and is put into its owner's graveyard."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        castSessionService.castDuringResolution(gameData, player, card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.GRAVEYARD,
                                player.getId(), null), asTheFaceWithItsOwnCost(card))
                        .forMadnessCost(costStr, Math.max(0, life)), false);
    }

    /** Handles casting one Eldrazi spell from the controller's outside-the-game card pool. */
    public void handleCastFromOutsideGameChoice(GameData gameData, Player player, boolean accepted,
                                                PendingMayAbility ability) {
        handleCastFromOutsideGameChoice(gameData, player, accepted, ability, player.getId(), null);
    }

    /** Handles casting one card from a targeted player's sideboard for free. */
    public void handleCastFromSideboardWithoutPayingManaCost(GameData gameData, Player player,
                                                              boolean accepted,
                                                              PendingMayAbility ability,
                                                              UUID sideboardOwnerId) {
        handleCastFromOutsideGameChoice(gameData, player, accepted, ability, sideboardOwnerId,
                MayCastFromSideboardWithoutPayingManaCostEffect.class);
    }

    private void handleCastFromOutsideGameChoice(GameData gameData, Player player, boolean accepted,
                                                 PendingMayAbility ability, UUID sideboardOwnerId,
                                                 Class<? extends CardEffect> pendingEffectType) {
        Card cardToCast = ability.sourceCard();
        String playerName = player.getUsername();
        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + " declines to cast ", cardToCast, "."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        List<Card> sideboard = com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, sideboardOwnerId);
        if (everyFaceProhibited(gameData, player.getId(), cardToCast)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and stays outside the game."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (spellFaces(cardToCast).stream().noneMatch(face ->
                gameQueryService.canCastSpellFromZone(gameData, face, Zone.OUTSIDE_GAME, player.getId()))) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " cannot be cast from outside the game."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        int cardIndex = -1;
        if (sideboard != null) {
            for (int i = 0; i < sideboard.size(); i++) {
                if (sideboard.get(i).getId().equals(cardToCast.getId())) {
                    cardIndex = i;
                    break;
                }
            }
        }
        if (cardIndex == -1) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " is no longer outside the game."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // A free cast still pays the spell's additional costs and cost increases (CR 601.2f).
        if (spellFaces(cardToCast).stream().noneMatch(face ->
                additionalSpellCostService.satisfiableWithoutManaCost(gameData, player.getId(), face))
                || !paySideboardRevealOrManaCosts(gameData, player.getId(), cardToCast, false)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " cannot be cast because its additional cost cannot be paid."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        castOutsideGameCardThroughSession(gameData, player, cardToCast, sideboardOwnerId, pendingEffectType);
    }

    /**
     * Casts {@code card}, outside the game in {@code sideboardOwnerId}'s sideboard, without paying its mana cost
     * through the cast session's outside-game source (CR 608.2g, 118.9); not cast, it stays outside the game, and a
     * card of another player's cast is its caster's from then on (CR 108.3). An offer of one card among several
     * ({@code pendingEffectType} not null) withdraws the others once its spell is cast.
     */
    private void castOutsideGameCardThroughSession(GameData gameData, Player player, Card card,
                                                   UUID sideboardOwnerId,
                                                   Class<? extends CardEffect> pendingEffectType) {
        CastOfferRounds.propose(gameData, card.getId(), null, null, pendingEffectType == null ? null
                : pending -> pending.effects().stream().anyMatch(pendingEffectType::isInstance));
        castSessionService.castFromSideboard(gameData, player, sideboardOwnerId, card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(
                                PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_OUTSIDE_GAME, sideboardOwnerId, null),
                        asTheCard(card)).forGeneric(0), false);
    }

    /**
     * Handles the "may cast from hand without paying mana cost" choice (e.g. Counterlash).
     * Each eligible card gets its own PendingMayAbility; accepting one removes the rest.
     */
    public void handleMayCastFromHandWithoutPaying(GameData gameData, Player player, boolean accepted,
                                                    PendingMayAbility ability) {
        handleMayCastFromHandWithoutPaying(gameData, player, accepted, ability, true);
    }

    public void handleMayCastFromHandWithoutPaying(GameData gameData, Player player, boolean accepted,
                                                    PendingMayAbility ability, boolean clearOtherOffers) {
        boolean revealCardOnDecline = ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .findFirst()
                .map(MayCastFromHandWithoutPayingManaCostEffect::revealCardOnDecline)
                .orElse(true);
        handleMayCastFromHandWithoutPaying(gameData, player, accepted, ability,
                clearOtherOffers ? MayCastFromHandWithoutPayingManaCostEffect.class : null,
                revealCardOnDecline);
    }

    public void handleMayCastFromHandWithoutPaying(GameData gameData, Player player, boolean accepted,
                                                    PendingMayAbility ability,
                                                    Class<? extends CardEffect> pendingEffectType,
                                                    boolean revealCardOnDecline) {
        handleMayCastFromHandWithoutPaying(gameData, player, accepted, ability, pendingEffectType,
                revealCardOnDecline, Integer.MAX_VALUE);
    }

    /**
     * Casts a card from hand without paying its mana cost. A split card may only cast a half whose
     * mana value is at most {@code maxSpellManaValue}.
     */
    public void handleMayCastFromHandWithoutPaying(GameData gameData, Player player, boolean accepted,
                                                    PendingMayAbility ability,
                                                    Class<? extends CardEffect> pendingEffectType,
                                                    boolean revealCardOnDecline, int maxSpellManaValue) {
        boolean exileInsteadOfGraveyard = ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .map(MayCastFromHandWithoutPayingManaCostEffect::exileInsteadOfGraveyard)
                .findFirst()
                .orElse(false);
        CardEffect afterSuccessfulCastEffect = ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .map(MayCastFromHandWithoutPayingManaCostEffect::afterSuccessfulCastEffect)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        List<Integer> castableSplitModes = ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .map(MayCastFromHandWithoutPayingManaCostEffect::castableSplitModes)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        boolean castAsAdventure = ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .anyMatch(MayCastFromHandWithoutPayingManaCostEffect::castAsAdventure);
        handleMayCastFromHandWithoutPaying(gameData, player, accepted, ability, pendingEffectType,
                revealCardOnDecline, exileInsteadOfGraveyard,
                afterSuccessfulCastEffect, maxSpellManaValue, castableSplitModes, castAsAdventure);
    }

    /** Handles The Face of Boe's offer to cast a suspended spell while paying its suspend cost. */
    public void handleMayCastSpellWithSuspendCost(GameData gameData, Player player, boolean accepted,
                                                   PendingMayAbility ability) {
        Card cardToCast = ability.sourceCard();
        List<Card> hand = gameData.playerHands.get(player.getId());
        int cardIndex = hand == null ? -1 : indexOfCard(hand, cardToCast.getId());
        ActivatedAbility suspendAbility = cardToCast.getActivatedAbilities(Zone.HAND).stream()
                .filter(ActivatedAbility::isSuspendsSourceFromHand)
                .filter(suspend -> suspend.getManaCost() != null)
                .findFirst()
                .orElse(null);

        if (!accepted) {
            gameLogService.append(gameData,
                    GameLog.textCardText(player.getUsername() + " declines to cast ", cardToCast, "."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardIndex < 0 || suspendAbility == null || cardToCast.isCastOnlyFromGraveyard()) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " is no longer available to cast with its suspend cost."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (resolutionCastProhibited(gameData, player.getId(), cardToCast)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (hasNoLegalHandCastTarget(gameData, player.getId(), cardToCast, 0, false)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " has no legal targets and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        castForSuspendCostThroughSession(gameData, player, cardToCast, suspendAbility);
    }

    /**
     * Casts {@code card}, in {@code player}'s hand, for its suspend cost {@code suspendCost} through the cast session
     * (The Face of Boe, CR 118.9); not cast, it stays in the hand. A suspend cost with {X} (Detritivore's
     * {X}{3}{R}) has X announced against it and paid with it (CR 107.3a), at least 1 for a suspend X cost's "X can't
     * be 0". The other cards offered are withdrawn once its spell is cast; a card whose additional costs can't be paid
     * isn't cast and stays in the hand (CR 601.2h).
     */
    private void castForSuspendCostThroughSession(GameData gameData, Player player, Card card,
                                                  ActivatedAbility suspendAbility) {
        if (facesWhoseAdditionalCostsArePaid(asTheFaceWithItsOwnCost(card), card, face ->
                additionalSpellCostService.satisfiable(gameData, player.getId(), face)).isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(card,
                    " can't be cast because its additional costs can't be paid."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        CastOfferRounds.propose(gameData, card.getId(), null, null, pending -> pending.effects().stream()
                .anyMatch(effect -> effect.getClass() == MayCastSpellWithSuspendCostFromHandEffect.class));
        castSessionService.castFromHand(gameData, player, player.getId(), card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.HAND,
                                player.getId(), null), asTheFaceWithItsOwnCost(card))
                        .forManaCost(suspendAbility.getManaCost(), suspendMinimumX(suspendAbility)), false);
    }

    /**
     * The least X a suspend cost may be paid with: 1 for suspend X, whose cards all say "X can't be 0" (Detritivore,
     * Benalish Commander), as the suspend special action requires; 0 otherwise. The Face of Boe's cast pays that same
     * cost, so the same limit binds its X.
     */
    private static int suspendMinimumX(ActivatedAbility suspendAbility) {
        return suspendAbility.isSuspendTimeCountersFromX() ? 1 : 0;
    }

    /**
     * The faces a cast of {@code card} as itself may be: a split card's halves, each judged alone (CR 709.3a), or both
     * halves fused, which only a cast from its caster's own hand may be (CR 702.102a); a modal double-faced card's
     * front face or its back face, which its caster chooses as they cast it, each judged alone (CR 712.8b, 712.8c);
     * any other card as itself. The cast session offers only those that are nonland spells that may be cast now.
     */
    private static java.util.Set<SpellFace> asTheCard(Card card) {
        if (SplitCards.isSplitCard(card)) {
            return java.util.EnumSet.of(SpellFace.CARD, SpellFace.FIRST_HALF, SpellFace.SECOND_HALF);
        }
        return com.github.laxika.magicalvibes.service.cast.CastingPermissionService
                .modalBackFaceSpellCharacteristics(card) != null
                ? java.util.EnumSet.of(SpellFace.CARD, SpellFace.BACK_FACE)
                : java.util.EnumSet.of(SpellFace.CARD);
    }

    /**
     * The faces a cast of {@code card} for an alternative cost a keyword of its own gives it (miracle, madness, suspend)
     * may be: as {@link #asTheCard}, but a modal double-faced card only as the face that has that keyword, its front
     * face, as the other face has no such cost to be cast for (CR 712.8c: only the face cast is evaluated).
     */
    private static java.util.Set<SpellFace> asTheFaceWithItsOwnCost(Card card) {
        java.util.Set<SpellFace> faces = asTheCard(card);
        faces.remove(SpellFace.BACK_FACE);
        return faces;
    }

    /**
     * The spells {@code card} may be cast as by an effect that casts it as itself ({@link #asTheCard}), each with its
     * own characteristics: the card, and a modal double-faced card's spell back face (CR 712.8c).
     */
    private static List<Card> spellFaces(Card card) {
        Card back = SplitCards.isSplitCard(card) ? null
                : com.github.laxika.magicalvibes.service.cast.CastingPermissionService
                .modalBackFaceSpellCharacteristics(card);
        return back == null ? List.of(card) : List.of(card, back);
    }

    /**
     * The faces of a cast of {@code card} as itself ({@link #asTheCard}) whose additional costs {@code payable} finds
     * can be paid, each judged by its own characteristics (CR 709.3a, 712.8c).
     */
    private static java.util.Set<SpellFace> facesWhoseAdditionalCostsArePaid(Card card,
                                                                           java.util.function.Predicate<Card> payable) {
        return facesWhoseAdditionalCostsArePaid(asTheCard(card), card, payable);
    }

    /** As above, of {@code faces}. */
    private static java.util.Set<SpellFace> facesWhoseAdditionalCostsArePaid(java.util.Set<SpellFace> faces, Card card,
                                                                           java.util.function.Predicate<Card> payable) {
        faces.removeIf(face -> {
            Card characteristics = com.github.laxika.magicalvibes.service.spell.CastAnnouncer.characteristics(card,
                    face);
            return characteristics == null || !payable.test(characteristics);
        });
        return faces;
    }

    /**
     * Casts {@code card}, {@code player}'s commander in their command zone, without paying its mana cost through the
     * cast session's command-zone source (CR 608.2g, 118.9); the commander tax is still paid (CR 903.8), and not cast,
     * it stays in the command zone. Once its spell is cast, the other offers {@code pendingEffectType} makes (one for
     * each commander) are withdrawn.
     */
    public void castCommanderThroughSession(GameData gameData, Player player, Card card,
                                            Class<? extends CardEffect> pendingEffectType) {
        CastOfferRounds.propose(gameData, card.getId(), null, null,
                pending -> pending.effects().stream().anyMatch(pendingEffectType::isInstance));
        castSessionService.castFromCommandZone(gameData, player, card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(
                                PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_IN_COMMAND_ZONE, player.getId(), null),
                        asTheCard(card)).forGeneric(0), false);
    }

    /**
     * Casts {@code card}, in {@code player}'s hand ({@code fromHand}) or graveyard, through the cast session by paying
     * life equal to its mana value rather than its mana cost (CR 118.9, 107.3b: its X is 0), as the effect that allows
     * it resolves (CR 608.2g), as each of its faces that is an artifact spell (a modal double-faced card's either face,
     * CR 712.8c); not cast, it stays where it is. A card with no such face whose additional costs can be paid isn't
     * cast and stays where it is (CR 601.2h).
     */
    private void castForLifeThroughSession(GameData gameData, Player player, Card card, boolean fromHand) {
        java.util.Set<SpellFace> faces = facesWhoseAdditionalCostsArePaid(card, face ->
                (face == card || face.hasType(CardType.ARTIFACT))
                        && additionalSpellCostService.satisfiable(gameData, player.getId(), face));
        if (faces.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(card,
                    " can't be cast because its additional costs can't be paid."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        CastSource.ResolutionCast resolution = new CastSource.ResolutionCast(false, false,
                GameData.ResolutionCastFollowUp.notCastTo(fromHand ? PayFreeCastCostIncreaseEffect.IfNotCast.HAND
                        : PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_IN_GRAVEYARD, player.getId(), null),
                faces).forLifeEqualToManaValue();
        if (fromHand) {
            castSessionService.castFromHand(gameData, player, player.getId(), card.getId(), resolution, false);
        } else {
            castSessionService.castFromGraveyard(gameData, player, player.getId(), card.getId(), resolution, false);
        }
    }

    public void handleMayCastArtifactFromHandOrGraveyardByPayingLifeEqualToManaValue(
            GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        Card cardToCast = ability.sourceCard();
        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " declines to cast ", cardToCast, "."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (resolutionCastProhibited(gameData, player.getId(), cardToCast)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " can't be cast right now."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        List<Card> hand = gameData.playerHands.get(player.getId());
        int handIndex = hand == null ? -1 : indexOfCard(hand, cardToCast.getId());
        if (handIndex >= 0) {
            if (!isEligibleArtifact(gameData, player.getId(), cardToCast) || !canPayManaValueLife(gameData, player, cardToCast)) {
                gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                        " can't be cast by paying life equal to its mana value."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            castForLifeThroughSession(gameData, player, cardToCast, true);
            return;
        }

        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, cardToCast.getId());
        UUID graveyardOwnerId = graveyardCard == null
                ? null : gameQueryService.findGraveyardOwnerById(gameData, cardToCast.getId());
        if (graveyardCard == null || !player.getId().equals(graveyardOwnerId)
                || !isEligibleArtifact(gameData, player.getId(), graveyardCard)
                || !canPayManaValueLife(gameData, player, graveyardCard)
                || !gameQueryService.canCastSpellFromZone(gameData, graveyardCard, Zone.GRAVEYARD, player.getId())) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast by paying life equal to its mana value."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        castForLifeThroughSession(gameData, player, graveyardCard, false);
    }

    private boolean isEligibleArtifact(GameData gameData, UUID playerId, Card card) {
        return gameQueryService.cardHasType(card, CardType.ARTIFACT, gameData, playerId)
                && !gameQueryService.cardHasType(card, CardType.LAND, gameData, playerId);
    }

    private boolean canPayManaValueLife(GameData gameData, Player player, Card card) {
        return gameData.getLife(player.getId()) >= gameData.manaValueOf(card)
                && gameQueryService.canPlayerLoseLife(gameData, player.getId())
                && gameQueryService.canPayLifeForCosts(gameData);
    }

    private void handleMayCastFromHandWithoutPaying(GameData gameData, Player player, boolean accepted,
                                                     PendingMayAbility ability,
                                                     Class<? extends CardEffect> pendingEffectType,
                                                     boolean revealCardOnDecline,
                                                     boolean exileInsteadOfGraveyard,
                                                     CardEffect afterSuccessfulCastEffect,
                                                     int maxSpellManaValue,
                                                     List<Integer> castableSplitModes,
                                                     boolean castAsAdventure) {
        Card physicalCard = ability.sourceCard();
        // CR 716.3b: cast as an Adventure, the spell has only its Adventure's characteristics.
        Card cardToCast = castAsAdventure && physicalCard.getBackFaceCard() != null
                ? physicalCard.createRuntimeCopyWithFace(physicalCard.getBackFaceCard())
                : physicalCard;
        String playerName = player.getUsername();

        if (!accepted) {
            queueDeclineEffect(gameData, ability);
            if (revealCardOnDecline) {
                gameLogService.append(gameData,
                        GameLog.textCardText(playerName + " declines to cast ", cardToCast, "."));
                log.info("Game {} - {} declines to cast {} from hand", gameData.id,
                        playerName, cardToCast.getName());
            } else {
                gameLogService.append(gameData,
                        GameLog.text(playerName + " declines to cast the chosen card."));
                log.info("Game {} - {} declines to cast the chosen card from hand", gameData.id,
                        playerName);
            }
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Verify the card is still in hand. Mindclaw Shaman casts from the targeted player's hand,
        // so the card is not necessarily in the choosing player's own hand.
        List<Card> hand = null;
        int cardIndex = -1;
        for (List<Card> candidate : gameData.playerHands.values()) {
            for (int i = 0; i < candidate.size(); i++) {
                if (candidate.get(i).getId().equals(cardToCast.getId())) {
                    hand = candidate;
                    cardIndex = i;
                    break;
                }
            }
            if (cardIndex != -1) break;
        }

        if (cardIndex == -1) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " is no longer in hand."));
            log.info("Game {} - {} no longer in hand for cast-from-hand", gameData.id, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToCast.getOwnerId() == null) {
            for (Map.Entry<UUID, List<Card>> handEntry : gameData.playerHands.entrySet()) {
                if (handEntry.getValue() == hand) {
                    cardToCast.setOwnerId(handEntry.getKey());
                    break;
                }
            }
        }
        // Offered as its modal double-faced back face, the card is cast as a copy of it with that face up; the card
        // itself moves to the stack and leaves it with its front face up (CR 712.8c, 712.6a).
        Card handCard = hand.get(cardIndex);
        Card modalDoubleFacedCard = !castAsAdventure && handCard != cardToCast && handCard.isModalDoubleFaced()
                ? handCard : null;

        if (cardToCast.hasType(CardType.LAND)) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.text(playerName + " cannot cast a land card."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToCast.isCastOnlyFromGraveyard()) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " cannot be cast from hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (!additionalSpellCostService.satisfiableWithoutManaCost(gameData, player.getId(), cardToCast)) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.text(playerName
                    + " cannot cast the chosen card because its additional cost cannot be paid."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        boolean splitCard = SplitCards.isSplitCard(cardToCast);
        if (!splitCard && (!choosesUpToZeroGraveyardTargets(cardToCast)
                && (EffectResolution.needsTarget(cardToCast) || EffectResolution.needsSpellTarget(cardToCast))
                && buildValidSpellTargets(gameData, cardToCast, cardToCast.getCastingCostsAndSpellEffects(),
                player.getId(), 0, false).isEmpty()
                || hasNoLegalHandCastTarget(gameData, player.getId(), cardToCast, 0, false))) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " has no legal targets and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (resolutionCastProhibited(gameData, player.getId(), cardToCast)) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (!castingPermissionService.canCastWithCastCondition(gameData, player.getId(), cardToCast)) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        int baseGenericCost = handOfferBaseGenericCost(ability);
        castHandOfferThroughSession(gameData, player, ability, hand, handCard, exileInsteadOfGraveyard,
                afterSuccessfulCastEffect, castAsAdventure, modalDoubleFacedCard != null, pendingEffectType,
                baseGenericCost, maxSpellManaValue, castableSplitModes);
    }

    /**
     * The offers of {@code ability}'s choice group (its round's graveyard and exiled cards included) stay, and an
     * "up to N" / "any number" round's next round waits, until the spell is cast (CR 601.2, 608.2g). An offer made alone
     * withdraws every other may-cast-from-hand offer ({@code pendingEffectType}: only one spell is cast), also once it
     * is cast.
     */
    private static void proposeHandOfferRound(GameData gameData, PendingMayAbility ability, Card physicalCard,
                                              Class<? extends CardEffect> pendingEffectType) {
        UUID choiceGroupId = handOfferChoiceGroupId(ability);
        CastOfferRounds.propose(gameData, physicalCard.getId(), choiceGroupId, ability.effects().stream()
                        .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                        .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                        .map(MayCastFromHandWithoutPayingManaCostEffect::nextOffers)
                        .filter(Objects::nonNull)
                        .findFirst()
                        .orElse(null),
                choiceGroupId == null && pendingEffectType != null
                        ? pma -> pma.effects().stream().anyMatch(pendingEffectType::isInstance) : null);
    }

    /**
     * Casts the card {@code handCard} of {@code hand} that a may-cast-from-hand offer was accepted for through the cast
     * session (CR 608.2g), as the face the offer names (its Adventure, its modal double-faced back face, else the card,
     * CR 716.3a, 712.8c), without paying its mana cost or by paying {@code baseGenericCost} rather than it (CR 118.9).
     * Not cast, it stays in the hand (named in the log: it was announced, CR 601.2a) or the offer's "if you don't"
     * follows unless another offer of its choice group is still pending; cast, its "if you do" follows. A split card is
     * cast as one of {@code castableSplitModes} (any when null), a half within {@code maxSpellManaValue} judged alone
     * (CR 709.3a) or both halves fused (CR 702.102a); exiled instead of put into a graveyard when
     * {@code exileInsteadOfGraveyard}. A split card with no half the offer lets it be cast as isn't cast and stays in
     * the hand, the offer's "if you don't" following.
     */
    private void castHandOfferThroughSession(GameData gameData, Player player, PendingMayAbility ability,
                                                List<Card> hand, Card handCard,
                                                boolean exileInsteadOfGraveyard, CardEffect afterSuccessfulCastEffect,
                                                boolean castAsAdventure, boolean castAsModalBackFace,
                                                Class<? extends CardEffect> pendingEffectType, int baseGenericCost,
                                                int maxSpellManaValue, List<Integer> castableSplitModes) {
        UUID handOwnerId = gameData.playerHands.entrySet().stream()
                .filter(entry -> entry.getValue() == hand)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(player.getId());
        SpellFace face = castAsAdventure ? SpellFace.ADVENTURE
                : castAsModalBackFace ? SpellFace.BACK_FACE : SpellFace.CARD;
        java.util.Set<SpellFace> faces = java.util.EnumSet.of(face);
        if (face == SpellFace.CARD && SplitCards.isSplitCard(handCard)) {
            faces.clear();
            for (int mode = 0; mode <= handCard.getSplitHalves().size(); mode++) {
                SpellFace splitFace = com.github.laxika.magicalvibes.service.spell.CastAnnouncer.splitFace(handCard,
                        mode);
                if ((castableSplitModes == null || castableSplitModes.contains(mode)) && gameData.manaValueOf(
                        com.github.laxika.magicalvibes.service.spell.CastAnnouncer.characteristics(handCard,
                                splitFace)) <= maxSpellManaValue) {
                    faces.add(splitFace);
                }
            }
            if (faces.isEmpty()) {
                queueDeclineEffect(gameData, ability);
                gameLogService.append(gameData, GameLog.cardThen(handCard,
                        " has no half that can be cast and remains in hand."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
        }
        proposeHandOfferRound(gameData, ability, handCard, pendingEffectType);
        CardEffect ifNotCast = hasSiblingChoiceGroupOffers(gameData, ability) ? null : declineEffect(ability);
        GameData.ResolutionCastFollowUp followUp = ifNotCast != null
                ? GameData.ResolutionCastFollowUp.ifNotCast(ifNotCast)
                : GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.HAND,
                        handOwnerId, null);
        castSessionService.castFromHand(gameData, player, handOwnerId, handCard.getId(),
                new CastSource.ResolutionCast(false, false,
                        followUp.withAfterSuccessfulCast(afterSuccessfulCastEffect, ability.sourcePermanentId()),
                        faces).forGeneric(baseGenericCost).exilingInsteadOfGraveyard(exileInsteadOfGraveyard), false);
    }

    /**
     * The generic mana a may-cast-from-hand offer casts its card for rather than its mana cost ("by paying {2}",
     * CR 118.9); 0 for a cast without paying its mana cost.
     */
    private static int handOfferBaseGenericCost(PendingMayAbility ability) {
        return ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .mapToInt(MayCastFromHandWithoutPayingManaCostEffect::baseGenericCost)
                .max().orElse(0);
    }

    private void queueDeclineEffect(GameData gameData, PendingMayAbility ability) {
        if (hasSiblingChoiceGroupOffers(gameData, ability)) {
            return;
        }
        CardEffect declineEffect = declineEffect(ability);
        if (declineEffect != null) {
            queueEffectAfterMayChoice(gameData, declineEffect);
        }
    }

    /**
     * True when another offer from the same cast-from-hand choice group is still pending. The
     * decline effect ("if you don't, ...") applies only once every offer in the group is declined.
     */
    private boolean hasSiblingChoiceGroupOffers(GameData gameData, PendingMayAbility ability) {
        UUID choiceGroupId = handOfferChoiceGroupId(ability);
        return choiceGroupId != null && gameData.pendingMayAbilities.stream()
                .anyMatch(pending -> pending.offersCastInChoiceGroup(choiceGroupId));
    }

    /** The choice group of a may-cast-from-hand offer, or {@code null} for an offer made alone. */
    private static UUID handOfferChoiceGroupId(PendingMayAbility ability) {
        return ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .map(MayCastFromHandWithoutPayingManaCostEffect::choiceGroupId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private CardEffect declineEffect(PendingMayAbility ability) {
        return ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .map(MayCastFromHandWithoutPayingManaCostEffect::declineEffect)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private void queueEffectAfterMayChoice(GameData gameData, CardEffect effect) {
        if (effect != null) {
            StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
            if (pendingEntry != null) {
                pendingEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(effect));
            }
        }
    }

    /**
     * Undoes a cast from a hand that turned out illegal (no legal target, a target gone as it is chosen): the game
     * returns to before the cast was proposed, so {@code physicalCard} is back in {@code ownerId}'s hand as the same
     * object (CR 601.2, 734.1), and the offer it was accepted from is no longer proposed.
     */
    static void returnFailedHandCastCard(GameData gameData, UUID ownerId, Card physicalCard) {
        gameData.playerHands.computeIfAbsent(ownerId, ignored -> new ArrayList<>()).add(physicalCard);
        CastOfferRounds.forget(gameData, physicalCard.getId());
    }

    /**
     * A spell cast from another player's hand (Extract Brain, Mindclaw Shaman) records its owner, so a permanent it
     * becomes stays with the player it entered under (CR 110.2) and its card goes to its owner's zones (CR 400.3).
     */
    static void keepOwnerOfForeignHandCard(GameData gameData, StackEntry entry) {
        UUID ownerId = gameData.ownerOf(entry.getPhysicalCard());
        if (ownerId != null && !ownerId.equals(entry.getControllerId()) && gameData.playerIds.contains(ownerId)) {
            entry.setOwnerIdOverride(ownerId);
        }
    }

    /** Whether a hand cast of {@code card} is a permanent spell, whose effects wait for it to enter the battlefield. */
    private static boolean isHandCastPermanentSpell(Card card) {
        return card.hasType(CardType.CREATURE)
                || card.hasType(CardType.ARTIFACT)
                || card.hasType(CardType.ENCHANTMENT)
                || card.hasType(CardType.PLANESWALKER);
    }

    /** The effects a hand cast of {@code card} puts on the stack: none for a permanent spell. */
    private static List<CardEffect> handCastSpellEffects(Card card) {
        return isHandCastPermanentSpell(card) ? List.of() : new ArrayList<>(card.getCastingCostsAndSpellEffects());
    }

    private static com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect
            xScaledGraveyardReturn(List<CardEffect> spellEffects) {
        return spellEffects.stream()
                .filter(com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::isInstance)
                .map(com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::cast)
                .filter(com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect::xScaled)
                .findFirst().orElse(null);
    }

    /**
     * The candidates for the first target a hand cast of {@code card} with {@code xValue} chooses (CR 601.2c), empty
     * when it has no legal target, or {@code null} when it chooses none: a permanent spell other than an Aura, a spell
     * without targets, one whose only targets are optional and absent, one that returns X graveyard cards, and a
     * madness divided-damage spell with no damage to divide.
     */
    private List<UUID> handCastTargets(GameData gameData, Card card, List<CardEffect> spellEffects, UUID playerId,
                                       int xValue, boolean castForMadnessCost) {
        boolean zeroOptionalTargets = xScaledGraveyardReturn(spellEffects) != null
                || (hasOnlyOptionalDeclaredTargets(card, xValue) || choosesUpToZeroGraveyardTargets(card))
                && buildValidSpellTargets(gameData, card, spellEffects, playerId, xValue,
                castForMadnessCost).isEmpty();
        boolean zeroDividedDamage = castForMadnessCost
                && EffectResolution.needsDamageDistribution(spellEffects)
                && dealDividedDamageSupport.damageAssignedToSingleTarget(gameData, spellEffects, playerId, xValue, true) == 0;
        if (zeroDividedDamage || zeroOptionalTargets || isHandCastPermanentSpell(card) && !card.isAura()
                || !EffectResolution.needsTarget(card) && !EffectResolution.needsSpellTarget(card)) {
            return null;
        }
        return freeCastTargetSupport.castableTargets(gameData, card, spellEffects, playerId, xValue, false,
                buildValidSpellTargets(gameData, card, spellEffects, playerId, xValue, castForMadnessCost));
    }

    /**
     * Whether a hand cast of {@code card} with {@code xValue} has no legal target, so it can't be completed
     * (CR 601.2c). Its targets are chosen before its cost is paid (CR 601.2h), so an alternative-cost cast asks this
     * before it pays anything, leaving no payment, and no trigger of one, to reverse (CR 734.1).
     */
    private boolean hasNoLegalHandCastTarget(GameData gameData, UUID playerId, Card card, int xValue,
                                             boolean castForMadnessCost) {
        List<UUID> targets = handCastTargets(gameData, card, handCastSpellEffects(card), playerId, xValue,
                castForMadnessCost);
        return targets != null && targets.isEmpty();
    }

    private boolean cannotPlayFromLibrary(GameData gameData, UUID playerId, Card card) {
        return !card.hasType(CardType.LAND) && spellFaces(card).stream().noneMatch(face ->
                !face.isCastOnlyFromGraveyard()
                && gameQueryService.canCastSpellFromZone(gameData, face, Zone.LIBRARY, playerId)
                && !resolutionCastProhibited(gameData, playerId, face)
                && additionalSpellCostService.satisfiableWithoutManaCost(gameData, playerId, face))
                || card.hasType(CardType.LAND) && card.isCastOnlyFromGraveyard();
    }

    /**
     * Checks or pays the cost increases of a free cast from outside the game (CR 601.2f). A reveal-or-pay cost costs
     * nothing more while its caster holds a card to reveal, which is revealed as the spell becomes cast
     * ({@link SpellCastFinalizer}).
     */
    private boolean paySideboardRevealOrManaCosts(GameData gameData, UUID playerId, Card card, boolean pay) {
        int genericCost = Math.max(0, castingCostService.getCastCostModifier(
                gameData, playerId, card, 0, Zone.OUTSIDE_GAME));
        ManaCost cost = new ManaCost("{" + genericCost + "}");
        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaSpendContext context = ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool,
                FreeCastCostIncreaseSupport.freeCast(gameData, playerId, card, false, 0, Zone.OUTSIDE_GAME));
        if (genericCost > 0 && !cost.canPay(pool, context, 0)) return false;
        if (pay && genericCost > 0) {
            cost.pay(pool, context, 0);
        }
        return true;
    }
}
