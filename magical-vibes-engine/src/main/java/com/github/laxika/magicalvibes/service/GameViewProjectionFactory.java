package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;

import com.github.laxika.magicalvibes.model.effect.RevealTopCardGrantFreePlayUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerRestriction;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardPowerToughnessModifier;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExileCast;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.FlashforwardCast;
import com.github.laxika.magicalvibes.model.ForetellCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.AllowCastSourceCardFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.CantSearchLibrariesEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PlayWithTopCardRevealedEffect;
import com.github.laxika.magicalvibes.model.effect.PlayWithHandsRevealedEffect;
import com.github.laxika.magicalvibes.model.layer.ModifierLine;
import com.github.laxika.magicalvibes.networking.message.GameStateMessage;
import com.github.laxika.magicalvibes.networking.message.JoinGame;
import com.github.laxika.magicalvibes.networking.model.AdditionalCostAlternativeView;
import com.github.laxika.magicalvibes.networking.model.AlternativeCostView;
import com.github.laxika.magicalvibes.service.effect.cost.CastCostAlternative;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.model.CastPermissionView;
import com.github.laxika.magicalvibes.networking.model.CostPartView;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.networking.model.DelayedTriggerPaymentView;
import com.github.laxika.magicalvibes.networking.model.MessageType;
import com.github.laxika.magicalvibes.networking.model.ModifierLineView;
import com.github.laxika.magicalvibes.networking.model.PermanentView;
import com.github.laxika.magicalvibes.networking.model.StackEntryView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.networking.service.GameLogViewFactory;
import com.github.laxika.magicalvibes.networking.service.PermanentViewFactory;
import com.github.laxika.magicalvibes.networking.service.StackEntryViewFactory;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.HandCastCardCharacteristicsService;
import com.github.laxika.magicalvibes.service.effect.GrantedAbilityViewFactory;
import com.github.laxika.magicalvibes.service.effect.GrantedAbilityViewFactory.GrantedAbilityText;
import com.github.laxika.magicalvibes.service.effect.GrantedEffectAttribution;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.SplitCardCastSupport;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Pure player-specific projection of authoritative game state into immutable networking views.
 *
 * <p>This factory performs no delivery, serialization, or domain mutation. The same methods serve
 * event-driven human output and explicit join/reconnect projection.
 */
@Component
@RequiredArgsConstructor
public class GameViewProjectionFactory {
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.planar.PlanechaseViewService planarViews;

    private final CardViewFactory cardViewFactory;
    private final GameLogViewFactory gameLogViewFactory;
    private final PermanentViewFactory permanentViewFactory;
    private final StackEntryViewFactory stackEntryViewFactory;
    private final GameQueryService gameQueryService;
    private final ValidTargetService validTargetService;
    private final CastingCostService castingCostService;
    private final CastingPermissionService castingPermissionService;
    private final GrantedAbilityViewFactory grantedAbilityViewFactory;
    private final GameActionAvailabilityService actionAvailabilityService;
    private final SecretMissionService secretMissionService;
    private final CastCosts castCosts;

    /**
     * The game state message of each of {@code recipientIds}, each with {@code newLogEntries} rendered for that
     * recipient ({@link GameLogViewFactory#createAll}), so a log line names a face-down card only to a player who
     * could look at it when it was written.
     */
    public Map<UUID, GameStateMessage> createGameStateMessages(
            GameData gameData,
            List<GameLogEntry> newLogEntries,
            Collection<UUID> recipientIds) {
        return gameQueryService.withQueryScope(gameData,
                () -> createGameStateMessagesWithinQueryScope(
                        gameData, newLogEntries, recipientIds));
    }

    private Map<UUID, GameStateMessage> createGameStateMessagesWithinQueryScope(
            GameData gameData,
            List<GameLogEntry> newLogEntries,
            Collection<UUID> recipientIds) {
        Board board = getBoard(gameData);
        Map<UUID, FaceDownReveal> faceDownReveals = collectFaceDownReveals(gameData);
        List<StackEntryView> stack = getStackViews(gameData);
        List<Integer> deckSizes = getDeckSizes(gameData);
        List<Integer> handSizes = getHandSizes(gameData);
        List<Integer> lifeTotals = getLifeTotals(gameData);
        List<Integer> poisonCounters = getPoisonCounters(gameData);
        List<Integer> energyCounters = getEnergyCounters(gameData);
        List<Integer> radCounters = getRadCounters(gameData);
        List<Integer> speeds = getSpeeds(gameData);
        UUID priorityPlayerId = gameData.interaction.isAwaitingInput() ? null : gameQueryService.getPriorityPlayerId(gameData);

        Map<UUID, GameStateMessage> messages = new LinkedHashMap<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!recipientIds.contains(playerId)) {
                continue;
            }
            List<List<CardView>> graveyards = getGraveyardViews(gameData, playerId);
            List<CardSubtype> playerGranted = gameQueryService.computeGrantedSubtypesForOwnedCreatureCard(gameData, playerId);
            List<CardView> hand = gameData.playerHands.getOrDefault(playerId, List.of())
                    .stream().map(c -> createHandCardView(gameData, playerId, c, playerGranted)).toList();
            List<CardView> opponentHand = getRevealedOpponentHand(gameData, playerId);
            int mulliganCount = gameData.mulliganCounts.getOrDefault(playerId, 0);
            Map<String, Integer> manaPool = getManaPool(gameData, playerId);
            List<TurnStep> autoStopSteps = gameData.playerAutoStopSteps.containsKey(playerId)
                    ? new ArrayList<>(gameData.playerAutoStopSteps.get(playerId))
                    : List.of(TurnStep.PRECOMBAT_MAIN, TurnStep.POSTCOMBAT_MAIN);
            List<Integer> playableCardIndices = actionAvailabilityService.getPlayableCardIndices(gameData, playerId);
            List<Integer> playableForetellIndices =
                    actionAvailabilityService.getPlayableForetellIndices(gameData, playerId);
            List<Integer> potentialPlayableCardIndices =
                    actionAvailabilityService.getPotentialPlayableCardIndices(
                            gameData, playerId, playableCardIndices);
            int potentialManaTotal = actionAvailabilityService.getPotentialManaTotal(gameData, playerId);
            Map<UUID, List<Integer>> potentialPayableAbilityIndices =
                    actionAvailabilityService.getPotentialPayableAbilityIndices(gameData, playerId);
            Map<UUID, List<Integer>> barredAbilityIndices =
                    actionAvailabilityService.getBarredAbilityIndices(gameData, playerId);
            List<Integer> playableGraveyardLandIndices =
                    actionAvailabilityService.getPlayableGraveyardLandIndices(gameData, playerId);
            List<CardView> playableExileCards = getPlayableExileCards(gameData, playerId);
            List<Integer> playableFlashbackIndices =
                    actionAvailabilityService.getPlayableFlashbackIndices(gameData, playerId);
            List<List<CardView>> revealedLibraryTopCards = getRevealedLibraryTopCards(gameData, playerId);
            List<CardView> playableLibraryTopCards = getPlayableLibraryTopCards(gameData, playerId);
            int searchTaxCost = getSearchTaxCost(gameData, playerId);

            // Mindslaver: controller sees the controlled player's hand and playable indices
            if (gameData.mindControllerPlayerId() != null && playerId.equals(gameData.mindControllerPlayerId())) {
                    UUID controlledId = gameData.mindControlledPlayerId();
                if (controlledId != null) {
                    List<CardSubtype> controlledGranted = gameQueryService.computeGrantedSubtypesForOwnedCreatureCard(gameData, controlledId);
                    opponentHand = gameData.playerHands.getOrDefault(controlledId, List.of())
                            .stream().map(c -> createHandCardView(gameData, controlledId, c, controlledGranted)).toList();
                    playableCardIndices =
                            actionAvailabilityService.getPlayableCardIndices(gameData, controlledId);
                    playableForetellIndices =
                            actionAvailabilityService.getPlayableForetellIndices(gameData, controlledId);
                    potentialPlayableCardIndices =
                            actionAvailabilityService.getPotentialPlayableCardIndices(
                                    gameData, controlledId, playableCardIndices);
                    potentialManaTotal =
                            actionAvailabilityService.getPotentialManaTotal(gameData, controlledId);
                    potentialPayableAbilityIndices =
                            actionAvailabilityService.getPotentialPayableAbilityIndices(
                                    gameData, controlledId);
                    barredAbilityIndices =
                            actionAvailabilityService.getBarredAbilityIndices(gameData, controlledId);
                    playableGraveyardLandIndices =
                            actionAvailabilityService.getPlayableGraveyardLandIndices(
                                    gameData, controlledId);
                    playableExileCards = getPlayableExileCards(gameData, controlledId);
                    playableFlashbackIndices =
                            actionAvailabilityService.getPlayableFlashbackIndices(
                                    gameData, controlledId);
                    playableLibraryTopCards = getPlayableLibraryTopCards(gameData, controlledId);
                }
            }

            List<Integer> playableOpponentHandIndices = getPlayableOpponentHandIndices(gameData, playerId);

            Map<UUID, CardView> permanentReveals = collectFaceDownPermanentReveals(gameData, playerId);
            messages.put(playerId, new GameStateMessage(
                    MessageType.GAME_STATE, gameData.status, gameData.activePlayerId, gameData.turnNumber,
                    gameData.currentStep, priorityPlayerId,
                    applyPrivateBoardText(applyFaceDownPermanentReveals(
                            applyFaceDownReveals(board.battlefields(), faceDownReveals, playerId),
                            permanentReveals), board.privateText(), playerId),
                    getStackViewsFor(gameData, stack, playerId, permanentReveals.keySet()), graveyards, deckSizes, handSizes, lifeTotals, poisonCounters, energyCounters,
                    radCounters,
                    hand, opponentHand, mulliganCount, manaPool, autoStopSteps, playableCardIndices,
                    playableForetellIndices,
                    playableGraveyardLandIndices, playableExileCards,
                    gameLogViewFactory.createAll(newLogEntries, playerId), searchTaxCost,
                    gameData.mindControlledPlayerId(), revealedLibraryTopCards, playableFlashbackIndices,
                    playableLibraryTopCards, potentialPlayableCardIndices, potentialManaTotal,
                    potentialPayableAbilityIndices, speeds, gameData.dayNight,
                    gameData.planechase == null ? null : planarViews.create(gameData, playerId),
                    gameData.monarchPlayerId, commanderView(gameData, playerId),
                    gameData.exiledCards.stream()
                            .filter(entry -> FaceDownVisibility.mayLookAtExiledCard(gameData, entry.card().getId(), playerId))
                            .map(entry -> inGameCardView(gameData, entry.card()))
                            .toList(),
                    List.of(),
                    getDelayedTriggerPayments(gameData, playerId),
                    playableOpponentHandIndices,
                    barredAbilityIndices
            ));
        }
        return Collections.unmodifiableMap(messages);
    }

    /**
     * Indices of the revealed opponent hand the viewer may play from right now (Sen Triplets). The revealed hand
     * is the first opponent's, so the indices are only offered when that opponent is the one whose hand the viewer
     * may play from, and not while the viewer acts for a Mindslaver-controlled player.
     */
    private List<Integer> getPlayableOpponentHandIndices(GameData gameData, UUID playerId) {
        UUID handOwnerId = gameData.handPlayableBy(playerId);
        if (handOwnerId == null
                || playerId.equals(gameData.mindControllerPlayerId())
                || !handOwnerId.equals(gameData.orderedPlayerIds.stream()
                        .filter(id -> !id.equals(playerId)).findFirst().orElse(null))) {
            return List.of();
        }
        return actionAvailabilityService.getPlayableIndicesFromHandOf(gameData, playerId, handOwnerId);
    }

    /** The stack as everybody may see it, with no face-down card's identity (CR 708.2, 708.4). */
    List<StackEntryView> getStackViews(GameData gameData) {
        return gameData.stack.stream().map(entry -> {
            List<CardSubtype> granted = gameQueryService.computeGrantedSubtypesForOwnedCreatureCard(
                    gameData, entry.getControllerId());
            if (FaceDownVisibility.maySeeOnStack(gameData, entry, null)) {
                return stackEntryViewFactory.create(entry, granted, abilitySource(gameData, entry));
            }
            return entry.isCastFaceDown()
                    ? stackEntryViewFactory.createFaceDownSpell(entry, granted)
                    : stackEntryViewFactory.createFaceDownAbility(entry,
                            FaceDownVisibility.faceDownSource(gameData, entry),
                            FaceDownVisibility.descriptionRef(gameData, entry).renderPublic());
        }).toList();
    }

    /**
     * {@code publicViews} with the face-down cards {@code viewerId} may look at shown to them (CR 708.5).
     *
     * @param revealedPermanentIds the face-down permanents an effect lets the viewer look at
     */
    List<StackEntryView> getStackViewsFor(GameData gameData, List<StackEntryView> publicViews, UUID viewerId,
                                          Set<UUID> revealedPermanentIds) {
        List<StackEntryView> views = new ArrayList<>(publicViews);
        for (int i = 0; i < views.size(); i++) {
            StackEntry entry = gameData.stack.get(i);
            if (FaceDownVisibility.maySeeOnStack(gameData, entry, null)) {
                continue;
            }
            Permanent source = FaceDownVisibility.faceDownSource(gameData, entry);
            if (FaceDownVisibility.maySeeOnStack(gameData, entry, viewerId)
                    || source != null && revealedPermanentIds.contains(source.getId())) {
                views.set(i, stackEntryViewFactory.create(entry,
                        gameQueryService.computeGrantedSubtypesForOwnedCreatureCard(
                                gameData, entry.getControllerId()), abilitySource(gameData, entry)));
            }
        }
        return List.copyOf(views);
    }

    /**
     * The permanent the ability {@code entry} comes from: the one on the battlefield, else its last-known information;
     * null for a spell.
     */
    private Permanent abilitySource(GameData gameData, StackEntry entry) {
        if (entry.getSourcePermanentId() == null) {
            return entry.getSourcePermanentSnapshot();
        }
        Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        return source != null ? source : entry.getSourcePermanentSnapshot();
    }

    /**
     * The board text of one permanent that reads differently to different players, because it names a face-down
     * source (CR 708.5): rendered for each viewer by {@link #applyPrivateBoardText}.
     *
     * @param modifierLines    the permanent's per-source attribution lines
     * @param grantedAbilities the abilities added to it, with the sources that granted them
     */
    record PrivateBoardText(List<ModifierLine> modifierLines, List<GrantedAbilityText> grantedAbilities) {
    }

    /**
     * The battlefields as every player reads them, built once for every viewer, and the board text of each permanent
     * that reads differently to different players, by permanent id.
     */
    record Board(List<List<PermanentView>> battlefields, Map<UUID, PrivateBoardText> privateText) {
    }

    /** The battlefields as every player reads them: a face-down source of a permanent's board text is unnamed. */
    List<List<PermanentView>> getBattlefields(GameData data) {
        return getBoard(data).battlefields();
    }

    /**
     * {@code battlefields} with the board text of each permanent in {@code privateText} rendered for
     * {@code viewerId}: its modifier lines and granted abilities name a face-down source to a player who may look at
     * it (CR 708.5, 724.4), so they can tell their face-down permanents' effects apart (CR 708.6).
     */
    List<List<PermanentView>> applyPrivateBoardText(List<List<PermanentView>> battlefields,
                                                    Map<UUID, PrivateBoardText> privateText, UUID viewerId) {
        if (privateText.isEmpty()) {
            return battlefields;
        }
        List<List<PermanentView>> result = new ArrayList<>(battlefields.size());
        for (List<PermanentView> side : battlefields) {
            List<PermanentView> viewerSide = new ArrayList<>(side.size());
            for (PermanentView view : side) {
                PrivateBoardText text = privateText.get(view.id());
                viewerSide.add(text == null ? view : view
                        .withModifierLines(text.modifierLines().stream()
                                .map(line -> ModifierLineView.of(line, viewerId)).toList())
                        .withGrantedAbilities(GrantedAbilityViewFactory.render(text.grantedAbilities(), viewerId)));
            }
            result.add(viewerSide);
        }
        return result;
    }

    Board getBoard(GameData data) {
        List<List<PermanentView>> battlefields = new ArrayList<>();
        Map<UUID, PrivateBoardText> privateText = new HashMap<>();
        for (UUID pid : data.orderedPlayerIds) {
            List<Permanent> bf = data.playerBattlefields.get(pid);
            if (bf == null) {
                battlefields.add(new ArrayList<>());
            } else {
                List<PermanentView> views = new ArrayList<>();
                for (Permanent p : bf) {
                    GameQueryService.ExplainedBonus explained = gameQueryService.explainStaticBonus(data, p);
                    GameQueryService.StaticBonus bonus = explained.bonus();
                    // Compute adjusted bonus P/T to account for static base P/T overrides (e.g. Deep Freeze)
                    int adjustedBonusPower = gameQueryService.getEffectivePower(p, bonus) - p.getEffectivePower();
                    int adjustedBonusToughness = gameQueryService.getEffectiveToughness(p, bonus) - p.getEffectiveToughness();
                    List<ActivatedAbility> allGrantedAbilities = new ArrayList<>(bonus.grantedActivatedAbilities());
                    // A basic land type's mana ability (CR 305.6) comes last, as in the engine's ability list.
                    List<ActivatedAbility> present = new ArrayList<>(p.getCard().getActivatedAbilities(Zone.BATTLEFIELD));
                    present.addAll(allGrantedAbilities);
                    allGrantedAbilities.addAll(gameQueryService.missingIntrinsicManaAbilities(data, p, present));
                    List<Card> faceUpExiledWith = new ArrayList<>();
                    int faceDownExiledCount = 0;
                    for (ExiledCardEntry exiledWith : data.getExiledWithPermanentEntries(p.getId(), p.getCard().getId())) {
                        if (exiledWith.faceDown()) {
                            faceDownExiledCount++;
                        } else {
                            faceUpExiledWith.add(exiledWith.card());
                        }
                    }
                    Set<CardSubtype> removedSubtypes = new HashSet<>(p.getCard().getSubtypes());
                    removedSubtypes.removeAll(gameQueryService.getEffectiveSubtypes(data, p));
                    PermanentView view = permanentViewFactory.create(p, adjustedBonusPower, adjustedBonusToughness, bonus.keywords(), bonus.animatedCreature(), allGrantedAbilities, bonus.grantedColors(), bonus.grantedSubtypes(), bonus.grantedCardTypes(), bonus.colorOverriding(), bonus.subtypeOverriding(), bonus.landSubtypeOverriding(), bonus.cardTypeOverriding(), bonus.removedKeywords(), bonus.losesAllAbilities(), bonus.losesAllNonManaAbilities(), bonus.grantedSupertypes(), explained.lines(), faceUpExiledWith, faceDownExiledCount, bonus.name(), removedSubtypes, data.regenerationShieldCount(p.getId()), data.lostActivatedAbilities(p.getId()), data.textReplacements(p.getId()));
                    List<GrantedEffectAttribution> attributions =
                            new ArrayList<>(explained.grantedEffectAttributions());
                    attributions.addAll(gameQueryService.attachedRestrictionAttributions(data, p));
                    List<GrantedAbilityText> grantedAbilities = grantedAbilityViewFactory.create(
                            data, p, bonus, attributions,
                            data.hasFloatingEffectOnPermanent(p.getId(), CantBeBlockedEffect.class));
                    if (explained.lines().stream().anyMatch(line -> !line.source().isSameForEveryone())
                            || grantedAbilities.stream().anyMatch(ability -> !ability.isSameForEveryone())) {
                        privateText.put(p.getId(), new PrivateBoardText(explained.lines(), grantedAbilities));
                    }
                    views.add(withPerpetualManaCostAndSupertypes(data, p,
                            view.withGrantedAbilities(GrantedAbilityViewFactory.render(grantedAbilities, null))));
                }
                battlefields.add(views);
            }
        }
        return new Board(battlefields, Map.copyOf(privateText));
    }

    /**
     * {@code view} of the face-up permanent {@code permanent} with the mana cost and supertypes its card perpetually
     * has; its colours already come from the layered permanent. A supertype an effect removes stays removed.
     */
    private PermanentView withPerpetualManaCostAndSupertypes(GameData data, Permanent permanent, PermanentView view) {
        if (permanent.isFaceDown() || permanent.getOriginalCard() == null) {
            return view;
        }
        UUID cardId = permanent.getOriginalCard().getId();
        boolean manaCostChanged = data.perpetualManaCostIncreases.containsKey(cardId)
                || data.perpetualCardManaCosts.containsKey(cardId);
        Set<CardSupertype> perpetualSupertypes = data.perpetualCardSupertypes.getOrDefault(cardId, Set.of());
        if (!manaCostChanged && perpetualSupertypes.isEmpty()) {
            return view;
        }
        CardView.CardViewBuilder card = view.card().toBuilder();
        if (manaCostChanged) {
            ManaCost cost = data.manaCostOf(permanent.getCard(), cardId);
            card.manaCost(cost == null ? null : cost.toManaCostString())
                    .hasPhyrexianMana(cost != null && cost.hasPhyrexianMana())
                    .phyrexianManaCount(cost == null ? 0 : cost.getPhyrexianManaCount());
        }
        if (!perpetualSupertypes.isEmpty()) {
            Set<CardSupertype> supertypes = EnumSet.noneOf(CardSupertype.class);
            supertypes.addAll(view.card().supertypes());
            for (CardSupertype supertype : perpetualSupertypes) {
                if (gameQueryService.hasEffectiveSupertype(data, permanent, supertype)) {
                    supertypes.add(supertype);
                }
            }
            card.supertypes(Set.copyOf(supertypes));
        }
        return view.withCard(card.build());
    }

    /** Face-down exiled cards of one permanent, revealed only to the viewer controlling it. */
    record FaceDownReveal(UUID viewerId, List<CardView> cards,
                          Map<UUID, List<CardView>> cardsByViewer) {
        FaceDownReveal(UUID viewerId, List<CardView> cards) {
            this(viewerId, cards, Map.of(viewerId, cards));
        }

        List<CardView> cardsFor(UUID viewerId) {
            return cardsByViewer.getOrDefault(viewerId, List.of());
        }
    }

    /**
     * Face-down exiled cards (hideaway lands, Grimoire Thief, ...) keyed by their permanent's id, shown to the
     * players {@link FaceDownVisibility#exileViewers} names. The shared battlefield views carry only a card-back
     * count for these; the actual cards are swapped into each viewer's copy by {@link #applyFaceDownReveals}.
     */
    Map<UUID, FaceDownReveal> collectFaceDownReveals(GameData data) {
        Map<UUID, FaceDownReveal> reveals = new HashMap<>();
        for (UUID pid : data.orderedPlayerIds) {
            List<Permanent> bf = data.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent p : bf) {
                Map<UUID, List<CardView>> cardsByViewer = new LinkedHashMap<>();
                for (ExiledCardEntry entry : data.getExiledWithPermanentEntries(p.getId(), p.getCard().getId())) {
                    if (!entry.faceDown()) continue;
                    for (UUID viewer : FaceDownVisibility.exileViewers(data, p, pid, entry)) {
                        cardsByViewer.computeIfAbsent(viewer, ignored -> new ArrayList<>())
                                .add(inGameCardView(data, entry.card()));
                    }
                }
                if (!cardsByViewer.isEmpty()) {
                    UUID legacyViewerId = cardsByViewer.size() == 1
                            ? cardsByViewer.keySet().iterator().next() : null;
                    List<CardView> legacyCards = legacyViewerId == null
                            ? List.of() : cardsByViewer.get(legacyViewerId);
                    reveals.put(p.getId(), new FaceDownReveal(legacyViewerId, legacyCards,
                            cardsByViewer.entrySet().stream()
                                    .collect(java.util.stream.Collectors.toUnmodifiableMap(
                                            Map.Entry::getKey, e -> List.copyOf(e.getValue())))));
                }
            }
        }
        return reveals;
    }

    /** The battlefields as seen by {@code viewerId}: permanents they control get their face-down
     *  exiled cards revealed; everything else is shared untouched. */
    List<List<PermanentView>> applyFaceDownReveals(List<List<PermanentView>> battlefields,
                                                   Map<UUID, FaceDownReveal> reveals, UUID viewerId) {
        if (reveals.isEmpty()) {
            return battlefields;
        }
        List<List<PermanentView>> result = new ArrayList<>(battlefields.size());
        for (List<PermanentView> side : battlefields) {
            List<PermanentView> viewerSide = new ArrayList<>(side.size());
            for (PermanentView view : side) {
                FaceDownReveal reveal = reveals.get(view.id());
                List<CardView> revealedCards = reveal == null ? List.of() : reveal.cardsFor(viewerId);
                viewerSide.add(revealedCards.isEmpty()
                        ? view
                        : view.withFaceDownRevealed(revealedCards,
                        Math.max(0, view.faceDownExiledCount() - revealedCards.size())));
            }
            result.add(viewerSide);
        }
        return result;
    }

    /**
     * The face-down permanents {@code viewerId} may look at, keyed by permanent id: those they control and those of a
     * player they control (CR 708.5, 724.4), and opposing face-down creatures an effect lets them look at. Each card
     * is shown under its permanent's id, never its own, so it can't be linked to an earlier sighting of the card.
     */
    Map<UUID, CardView> collectFaceDownPermanentReveals(GameData data, UUID viewerId) {
        boolean mayLookAtOpposingCreatures = gameQueryService.mayLookAtOpposingFaceDownCreatures(data, viewerId);
        Map<UUID, CardView> reveals = new HashMap<>();
        for (UUID pid : data.orderedPlayerIds) {
            List<Permanent> battlefield = data.playerBattlefields.get(pid);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (!permanent.isFaceDown()) {
                    continue;
                }
                if (FaceDownVisibility.maySee(data, permanent, viewerId)
                        || mayLookAtOpposingCreatures && gameQueryService.isCreature(data, permanent)) {
                    reveals.put(permanent.getId(), inGameCardView(data, permanent.getCard()).toBuilder()
                            .id(permanent.getId())
                            .build());
                }
            }
        }
        return reveals;
    }

    /** {@code battlefields} with each face-down permanent in {@code reveals} carrying its card beside its face-down view. */
    List<List<PermanentView>> applyFaceDownPermanentReveals(
            List<List<PermanentView>> battlefields, Map<UUID, CardView> reveals) {
        if (reveals.isEmpty()) {
            return battlefields;
        }
        return battlefields.stream()
                .map(side -> side.stream()
                        .map(view -> reveals.containsKey(view.id())
                                ? view.withHiddenCard(reveals.get(view.id()))
                                : view)
                        .toList())
                .toList();
    }

    /**
     * {@code view} of {@code card} in its viewer's graveyard with the ways the viewer may cast it, for them to name the
     * one they use (CR 601.2b, 118.9a), when there is more than one to choose among, each with the costs of it the
     * cast names objects for ({@link CastPermissionView#parts}); when only one applies, a cast that names none uses it,
     * and its costs are the view's {@link CardView#costParts}, followed by those of the card's own additional and
     * optional costs ({@link #withOptionalCostParts}).
     */
    private CardView withGraveyardCastPermissions(GameData data, UUID viewerId, Card card, CardView view) {
        List<GraveyardCastPermission> permissions =
                castingPermissionService.graveyardCastPermissions(data, viewerId, card);
        // An aftermath card is cast from a graveyard as its aftermath half, with that half's costs (CR 702.127a)
        Card face = card.graveyardCastHalf();
        if (permissions.size() == 1) {
            return withOptionalCostParts(data, viewerId, face, Zone.GRAVEYARD, view.toBuilder()
                    .costParts(permissionParts(data, viewerId, card, permissions.getFirst()))
                    .build());
        }
        if (permissions.size() < 2) {
            return withOptionalCostParts(data, viewerId, face, Zone.GRAVEYARD, view);
        }
        return withOptionalCostParts(data, viewerId, face, Zone.GRAVEYARD, view).toBuilder()
                .castPermissions(permissions.stream()
                        .map(permission -> new CastPermissionView(permission.id(), permission.label(),
                                permission.manaCost(), permissionParts(data, viewerId, card, permission)))
                        .toList())
                .build();
    }

    /**
     * The costs of {@code permission} a cast of {@code card} from its viewer's own graveyard names objects for, each
     * under its {@code PERMISSION} key.
     */
    private List<CostPartView> permissionParts(GameData data, UUID viewerId, Card card,
                                               GraveyardCastPermission permission) {
        return costParts(data, viewerId, card, CastCosts.CastChoices.offering(null,
                castingPermissionService.graveyardCastSource(data, viewerId, viewerId, card, permission)),
                CostKey.Group.PERMISSION);
    }

    List<List<CardView>> getGraveyardViews(GameData data) {
        return getGraveyardViews(data, null);
    }

    List<List<CardView>> getGraveyardViews(GameData data, UUID viewerId) {
        List<List<CardView>> graveyards = new ArrayList<>();
        boolean graveyardAbilitiesLost = gameQueryService.graveyardCardsHaveLostAllAbilities(data);
        for (UUID pid : data.orderedPlayerIds) {
            List<Card> gy = data.playerGraveyards.get(pid);
            List<CardSubtype> granted = gameQueryService.computeGrantedSubtypesForOwnedCreatureCard(data, pid);
            graveyards.add(gy != null
                    ? gy.stream().map(c -> {
                        List<CardSubtype> cardGranted = new ArrayList<>(granted);
                        cardGranted.addAll(gameQueryService.computeGrantedGraveyardSubtypesForOwnedCreatureCard(
                                data, pid, c));
                        var filteredPermission = viewerId != null && viewerId.equals(pid)
                                ? castingPermissionService.findFilteredGraveyardPermission(data, pid, c)
                                : Optional.<CastingPermissionService.FilteredGraveyardPermission>empty();
                        var targetedPermission = viewerId != null && viewerId.equals(pid)
                                ? data.graveyardCardCastPermission(c.getId(), pid).orElse(null)
                                : null;
                        int graveyardCastExileCount = targetedPermission != null
                                ? targetedPermission.additionalGraveyardExileCount()
                                : filteredPermission.map(permission -> permission.permission().additionalGraveyardExileCount())
                                        .orElse(0);
                        String graveyardCastExileLabel = targetedPermission != null
                                ? targetedPermission.additionalGraveyardExileCount() > 0 ? "other cards" : null
                                : filteredPermission.map(permission -> permission.permission().additionalGraveyardExileLabel())
                                        .orElse(null);
                        CardView view = withPerpetualCharacteristics(data, c, cardViewFactory.createForGraveyard(c,
                                cardGranted, gameQueryService.computeGrantedGraveyardAbilitiesForOwnedCard(data, pid, c),
                                graveyardAbilitiesLost,
                                graveyardCastExileCount, graveyardCastExileLabel));
                        return viewerId != null && viewerId.equals(pid)
                                ? withGraveyardCastPermissions(data, pid, c, view) : view;
                    }).toList()
                    : new ArrayList<>());
        }
        return graveyards;
    }

    List<Integer> getHandSizes(GameData data) {
        List<Integer> sizes = new ArrayList<>();
        for (UUID pid : data.orderedPlayerIds) {
            List<Card> hand = data.playerHands.get(pid);
            sizes.add(hand != null ? hand.size() : 0);
        }
        return sizes;
    }

    List<CardView> getRevealedOpponentHand(GameData gameData, UUID playerId) {
        // Mindslaver: controller always sees the controlled player's hand
        // (handled separately while building each player-specific state projection)

        // Sen Triplets: the targeted player plays with their hand revealed this turn.
        boolean fullHandRevealed = gameData.handRevealedToSenTripletsController(playerId);
        for (UUID opponentId : gameData.orderedPlayerIds) {
            if (!opponentId.equals(playerId)) {
                List<CardSubtype> granted = gameQueryService.computeGrantedSubtypesForOwnedCreatureCard(gameData, opponentId);
                List<Card> opponentHand = gameData.playerHands.getOrDefault(opponentId, List.of());
                boolean revealEntireOpponentHand = fullHandRevealed || playsWithHandRevealed(gameData, opponentId);
                return opponentHand.stream()
                        .filter(card -> revealEntireOpponentHand
                                || gameData.isCardRevealedInHand(card.getId(), opponentId))
                        .map(c -> withAdventure(gameData, playerId, c, null, withPerpetualCharacteristics(gameData, c,
                                cardViewFactory.create(c, granted, List.of(),
                                        gameQueryService.computeGrantedHandAbilitiesForOwnedCard(
                                                gameData, opponentId, c)))))
                        .toList();
            }
        }
        return List.of();
    }

    /**
     * Whether {@code playerId} plays with their hand revealed, to every player (CR 701.20a): an active static
     * {@link PlayWithHandsRevealedEffect} names them ("your opponents play with their hands revealed", Telepathy) (none of a face-down or ability-less permanent's, CR 708.2a, 613.1f), or one is floated on them
     * (Truth or Dare, Stromgald Spy).
     */
    private boolean playsWithHandRevealed(GameData gameData, UUID playerId) {
        if (gameData.hasFloatingEffectOnPlayer(playerId, PlayWithHandsRevealedEffect.class)) {
            return true;
        }
        for (var active : gameQueryService.activeStaticEffects(gameData, PlayWithHandsRevealedEffect.class)) {
            if (SubjectResolutionService.namesPlayer(gameData, active.source(), active.controllerId(), playerId,
                    active.effect().players())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether the player is deciding on a pending "you may exile it face down" for the top card of
     * their own library that they are allowed to look at (Urianger Augurelt's Draw Arcanum), so the
     * card must be shown to them before they choose.
     */
    private boolean isChoosingWhetherToExileLookedAtTopCard(GameData data, UUID playerId) {
        if (data.pendingMayAbilities.isEmpty()) {
            return false;
        }
        PendingMayAbility pending = data.pendingMayAbilities.getFirst();
        UUID choosingPlayerId = pending.choicePlayerId() != null
                ? pending.choicePlayerId() : pending.controllerId();
        return playerId.equals(choosingPlayerId) && pending.effects().stream().anyMatch(effect ->
                effect instanceof com.github.laxika.magicalvibes.model.effect.ExileTopCardsToSourceEffect exile
                        && exile.faceDown() && exile.exilerMayLookWhileExiled()
                        && exile.player() instanceof com.github.laxika.magicalvibes.model.effect.PlayerSubject.You);
    }

    List<List<CardView>> getRevealedLibraryTopCards(GameData data, UUID viewerId) {
        // Determine which players have their top card visible to the viewer.
        // PlayWithTopCardRevealedEffect = publicly revealed to all players.
        // LookAtTopCardOfOwnLibraryEffect / AllowCastFromTopOfLibraryEffect and temporary
        // top-library permissions = private, only visible to the controller.
        Set<UUID> revealedPlayerIds = new HashSet<>();
        if (data.planechase != null) {
            for (var planar : data.planechase.faceUp) {
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    if (effect instanceof PlayWithTopCardRevealedEffect topCardRevealed
                            && topCardRevealed.allPlayers()) {
                        revealedPlayerIds.addAll(data.orderedPlayerIds);
                    }
                }
            }
        }
        for (UUID pid : data.orderedPlayerIds) {
            List<Card> deck = data.playerDecks.get(pid);
            if (pid.equals(viewerId) && castingPermissionService.mayLookAtOwnLibraryTop(data, pid)) {
                revealedPlayerIds.add(pid);
            }
            // A card whose own static ability lets it be cast from the top of its owner's library also lets its
            // owner look at it there (Chittering Illuminator, Pearl Lake Warden; one ability, CR 113.6b).
            if (pid.equals(viewerId) && deck != null && !deck.isEmpty()
                    && deck.getFirst().getStaticEffects().stream()
                    .anyMatch(AllowCastSourceCardFromTopOfLibraryEffect.class::isInstance)) {
                revealedPlayerIds.add(pid);
            }
            if (pid.equals(viewerId) && isChoosingWhetherToExileLookedAtTopCard(data, pid)) {
                revealedPlayerIds.add(pid);
            }
            if (deck != null && !deck.isEmpty() && data.floatingEffectsOnPlayer(pid,
                    RevealTopCardGrantFreePlayUntilEndOfTurnEffect.class).stream().anyMatch(fe ->
                    deck.getFirst().getId().equals(
                            ((RevealTopCardGrantFreePlayUntilEndOfTurnEffect) fe.effect()).cardId()))) {
                revealedPlayerIds.add(pid);
            }
            if (!pid.equals(viewerId) && castingPermissionService.mayPlayFromLibraryOf(data, viewerId, pid)
                    && deck != null && !deck.isEmpty()) {
                revealedPlayerIds.add(pid);
            }
            if (pid.equals(viewerId) && castingPermissionService.canPlayLandsFromTopOfLibrary(data, pid)) {
                revealedPlayerIds.add(pid);
            }

            for (GameQueryService.ActiveStaticEffect<CardEffect> active
                    : gameQueryService.activeStaticEffects(data, pid, CardEffect.class)) {
                Permanent perm = active.source();
                if (perm.isFaceDown() || gameQueryService.hasLostPrintedAbilities(data, perm)) continue;
                CardEffect effect = active.effect();
                if (effect instanceof PlayWithTopCardRevealedEffect topCardRevealed) {
                    // Public: visible to all
                    if (topCardRevealed.allPlayers()) {
                        revealedPlayerIds.addAll(data.orderedPlayerIds);
                    } else {
                        revealedPlayerIds.add(pid);
                    }
                } else if (pid.equals(viewerId) && effect instanceof AllowCastFromTopOfLibraryEffect allow
                        && allow.filter() != null && deck != null && !deck.isEmpty()
                        && !castingPermissionService.canCastFromTopOfLibrary(data, pid, deck.getFirst())
                        && !castingPermissionService.canCastFromTopOfLibraryAsOtherFace(data, pid, deck.getFirst())) {
                    // A filtered permission only exposes a top card it lets the player cast.
                    continue;
                } else if (pid.equals(viewerId) &&
                        (effect instanceof LookAtTopCardOfOwnLibraryEffect
                                || effect instanceof AllowCastFromTopOfLibraryEffect own
                                && SubjectResolutionService.namesPlayer(data, perm, pid, pid, own.libraryOwners()))) {
                    // Private: only visible to the controller; a permission over other libraries shows those above
                    revealedPlayerIds.add(pid);
                }
            }
        }

        List<List<CardView>> result = new ArrayList<>();
        for (UUID pid : data.orderedPlayerIds) {
            if (revealedPlayerIds.contains(pid)) {
                List<Card> deck = data.playerDecks.get(pid);
                if (deck != null && !deck.isEmpty()) {
                    result.add(List.of(inGameCardView(data, deck.getFirst())));
                } else {
                    result.add(List.of());
                }
            } else {
                result.add(List.of());
            }
        }
        return result;
    }

    List<Integer> getDeckSizes(GameData data) {
        List<Integer> sizes = new ArrayList<>();
        for (UUID pid : data.orderedPlayerIds) {
            List<Card> deck = data.playerDecks.get(pid);
            sizes.add(deck != null ? deck.size() : 0);
        }
        return sizes;
    }

    Map<String, Integer> getManaPool(GameData data, UUID playerId) {
        if (playerId == null) {
            return new ManaPool().toMap();
        }
        ManaPool pool = data.playerManaPools.get(playerId);
        return pool != null ? pool.toMap() : new ManaPool().toMap();
    }

    List<Integer> getLifeTotals(GameData gameData) {
        List<Integer> totals = new ArrayList<>();
        for (UUID pid : gameData.orderedPlayerIds) {
            totals.add(gameData.getLife(pid));
        }
        return totals;
    }

    List<Integer> getPoisonCounters(GameData gameData) {
        List<Integer> counters = new ArrayList<>();
        for (UUID pid : gameData.orderedPlayerIds) {
            counters.add(gameData.playerPoisonCounters.getOrDefault(pid, 0));
        }
        return counters;
    }

    List<Integer> getEnergyCounters(GameData gameData) {
        List<Integer> counters = new ArrayList<>();
        for (UUID pid : gameData.orderedPlayerIds) {
            counters.add(gameData.playerEnergyCounters.getOrDefault(pid, 0));
        }
        return counters;
    }

    List<Integer> getRadCounters(GameData gameData) {
        List<Integer> counters = new ArrayList<>();
        for (UUID pid : gameData.orderedPlayerIds) {
            counters.add(gameData.playerRadCounters.getOrDefault(pid, 0));
        }
        return counters;
    }

    List<Integer> getSpeeds(GameData gameData) {
        List<Integer> speeds = new ArrayList<>();
        for (UUID pid : gameData.orderedPlayerIds) {
            speeds.add(gameData.playerSpeeds.getOrDefault(pid, 0));
        }
        return speeds;
    }

    List<CardView> getPlayableExileCards(GameData gameData, UUID playerId) {
        List<CardView> playable = new ArrayList<>();
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()) {
            return playable;
        }

        UUID priorityHolder = gameQueryService.getPriorityPlayerId(gameData);
        if (!playerId.equals(priorityHolder)) {
            return playable;
        }

        boolean isActivePlayer = playerId.equals(gameData.activePlayerId);
        boolean isMainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        boolean stackEmpty = gameData.stack.isEmpty();
        int landsPlayed = gameData.landsPlayedThisTurn.getOrDefault(playerId, 0);
        boolean cantCastDueToAttackExile = castingPermissionService.isPlayerPreventedFromCasting(gameData, playerId);
        Set<CardType> restrictedSpellTypes = castingPermissionService.getRestrictedSpellTypes(gameData, playerId);
        Set<String> forbiddenCardNames = castingPermissionService.getForbiddenCardNames(gameData, playerId);

        // Collect card IDs playable via static exile permissions
        Set<UUID> castableFromExileWithSource = castingPermissionService.getCastableExiledCardIds(gameData, playerId);
        Set<UUID> anyManaTypeIds = castingPermissionService.getAnyManaTypeExiledCardIds(gameData, playerId);
        Set<UUID> snowManaAsAnyColorIds = gameData.exiledCards.stream()
                .filter(entry -> castingPermissionService.hasSnowManaAsAnyColorPermission(
                        gameData, playerId, entry.card().getId()))
                .map(entry -> entry.card().getId())
                .collect(Collectors.toSet());

        // Include player's own exiled cards plus cards from any exile zone castable via source effect
        List<Card> exiledCards = new ArrayList<>(gameData.getPlayerExiledCards(playerId));
        Set<UUID> alreadyIncluded = new HashSet<>();
        for (Card c : exiledCards) alreadyIncluded.add(c.getId());
        for (Card card : com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, playerId)) {
            if (gameData.mayPlayFromOutsideGame(card.getId())
                    && alreadyIncluded.add(card.getId())) {
                exiledCards.add(card);
            }
        }
        for (UUID cardId : castableFromExileWithSource) {
            if (!alreadyIncluded.contains(cardId)) {
                ExiledCardEntry entry = gameData.findExiledCard(cardId);
                if (entry != null) {
                    exiledCards.add(entry.card());
                    alreadyIncluded.add(cardId);
                }
            }
        }
        for (ExiledCardEntry entry : gameData.exiledCards) {
            if (!alreadyIncluded.contains(entry.card().getId())
                    && castingPermissionService.hasExilePlayPermission(gameData, playerId, entry.card().getId())) {
                exiledCards.add(entry.card());
                alreadyIncluded.add(entry.card().getId());
            }
        }
        if (exiledCards.isEmpty()) {
            return playable;
        }

        ManaPool pool = gameData.playerManaPools.get(playerId);
        // The Adventures that may be cast, listed after the cards (CR 716.3).
        List<CardView> adventures = new ArrayList<>();

        for (Card exiledCard : exiledCards) {
            // A modal double-faced card is playable when either face may be cast or played, and a split card when
            // either half may be cast, each judged by its own characteristics (CR 709.3a, 712.8c, 712.9); a foretold
            // card is cast for its foretell cost as its front face.
            int playableBefore = playable.size();
            List<Card> faces = gameData.foretoldCardIds.contains(exiledCard.getId())
                    ? List.of(exiledCard) : playableFacesOrHalves(exiledCard);
            for (Card card : faces) {
                if (playable.size() > playableBefore) {
                    break;
                }
                ManaPool cardPool = pool;
                if (pool.getExiledSpellOnlyManaTotal() > 0) {
                    cardPool = new ManaPool(cardPool);
                    cardPool.promoteExiledSpellOnlyMana();
                }
                if (snowManaAsAnyColorIds.contains(card.getId())) {
                    cardPool = new ManaPool(cardPool);
                    cardPool.setSnowManaSpendableAsAnyColor(true);
                }
                if (!card.hasType(CardType.CREATURE) && cardPool.getNoncreatureSpellOnlyManaTotal() > 0) {
                    cardPool = new ManaPool(cardPool);
                    cardPool.promoteNoncreatureSpellOnlyMana();
                }
                if (card.hasType(CardType.CREATURE) && card.getCardText() == null && card.getKeywords().isEmpty()
                        && cardPool.getCreatureSpellWithoutAbilitiesOnlyManaTotal() > 0) {
                    cardPool = new ManaPool(cardPool);
                    cardPool.promoteCreatureSpellWithoutAbilitiesOnlyMana();
                }
                if (card.hasType(CardType.CREATURE)
                        && gameQueryService.getEffectiveCardColors(gameData, card).contains(CardColor.BLUE)
                        && cardPool.getBlueCreatureSpellOnlyManaTotal() > 0) {
                    cardPool = new ManaPool(cardPool);
                    cardPool.promoteBlueCreatureSpellOnlyMana();
                }
                if (gameQueryService.getEffectiveCardColors(gameData, card).size() == 3
                        && cardPool.getExactlyThreeColorSpellOnlyManaTotal() > 0) {
                    cardPool = new ManaPool(cardPool);
                    cardPool.promoteExactlyThreeColorSpellOnlyMana();
                }
                if ((card.hasType(CardType.CREATURE) || card.hasType(CardType.ENCHANTMENT))
                        && cardPool.getCreatureOrEnchantmentSpellOnlyManaTotal() > 0) {
                    cardPool = new ManaPool(cardPool);
                    cardPool.promoteCreatureOrEnchantmentSpellOnlyMana();
                }
                if (card.hasType(CardType.ENCHANTMENT)
                        && cardPool.getEnchantmentOrRoomUnlockOrTurnFaceUpManaTotal() > 0) {
                    cardPool = new ManaPool(cardPool);
                    cardPool.promoteEnchantmentOrRoomUnlockOrTurnFaceUpMana();
                }
                if (card.hasType(CardType.ENCHANTMENT)
                        && card.getSubtypes().contains(CardSubtype.ROOM)
                        && cardPool.getRoomSpellsOrUnlocksManaTotal() > 0) {
                    cardPool = new ManaPool(cardPool);
                    cardPool.promoteRoomSpellsOrUnlocksMana();
                }
                ExiledCardEntry exiledEntry = gameData.findExiledCard(card.getId());
                boolean fromOutsideGame = exiledEntry == null
                        && gameData.mayPlayFromOutsideGame(card.getId());
                ForetellCast foretellCast = card.getCastingOption(ForetellCast.class).orElse(null);
                ManaCost foretoldCost = gameData.foretoldCardCosts.get(card.getId());
                if (foretoldCost == null && foretellCast != null && foretellCast.manaCostString() != null) {
                    foretoldCost = new ManaCost(foretellCast.manaCostString());
                }
                boolean foretellPermission = foretoldCost != null
                        && gameData.foretoldCardIds.contains(card.getId())
                        && exiledEntry != null
                        && playerId.equals(exiledEntry.exilerId())
                        && exiledEntry.exiledTurnNumber() < gameData.turnNumber;
                boolean hasSuspendedExileAbility = gameData.isSuspended(card.getId())
                        && !card.getActivatedAbilities(Zone.EXILE).isEmpty();
                if (hasSuspendedExileAbility) {
                    playable.add(inGameCardView(gameData, card));
                    continue;
                }

                boolean hasPermission = fromOutsideGame || castingPermissionService.hasExilePlayPermission(gameData, playerId, card.getId())
                        || castableFromExileWithSource.contains(card.getId())
                        || foretellPermission;
                FlashforwardCast flashforwardCast = !fromOutsideGame
                        ? card.getCastingOption(FlashforwardCast.class).orElse(null) : null;
                boolean hasFlashforward = flashforwardCast != null;
                boolean hasExileCast = card.getCastingOption(ExileCast.class).isPresent() || hasFlashforward;
                boolean hasExileAbility = !card.getActivatedAbilities(Zone.EXILE).isEmpty();
                if (hasExileAbility && !hasPermission && !hasExileCast) {
                    if (canActivateExileAbilityNow(gameData, playerId, card, pool, isActivePlayer, isMainPhase, stackEmpty)) {
                        playable.add(exileCardView(gameData, playerId, card));
                    }
                    continue;
                }
                if (!hasPermission && !hasExileCast) {
                    continue;
                }

                CardView adventureView = playableExileAdventureView(gameData, playerId, card, exiledEntry, pool,
                        castableFromExileWithSource, anyManaTypeIds, cantCastDueToAttackExile, restrictedSpellTypes,
                        forbiddenCardNames, isActivePlayer, isMainPhase, stackEmpty);
                if (adventureView != null) {
                    adventures.add(adventureView);
                }

                if (card.hasType(CardType.LAND)) {
                    // A "you may cast that card" permission casts a land card's Adventure, never plays the land.
                    boolean landPlayPermitted = fromOutsideGame || foretellPermission
                            || castableFromExileWithSource.contains(card.getId())
                            || castingPermissionService.exilePlayPermissionAdmits(
                            gameData, playerId, card.getId(), card, false);
                    if (landPlayPermitted
                            && isActivePlayer && isMainPhase && landsPlayed < gameQueryService.getMaxLandsThisTurn(gameData, playerId) && stackEmpty
                            && !gameData.isRestricted(playerId, PlayerRestriction.Kind.PLAY_LANDS)
                            && !castingPermissionService.isLandPlayRestricted(gameData, playerId)
                            && !castingPermissionService.isLandPlayForbiddenByChosenName(gameData, card)) {
                        playable.add(exileCardView(gameData, playerId, exiledCard));
                    }
                    continue;
                }

                // A permission that casts only some spells must admit this face, or one half of a split card
                // (CR 601.3e, 709.3a): Discord's copy named for an Adventure is offered only as that Adventure.
                boolean permittedOnlyByExilePlayPermission = !fromOutsideGame && !foretellPermission && !hasExileCast
                        && !castableFromExileWithSource.contains(card.getId());
                if (permittedOnlyByExilePlayPermission && !castingPermissionService
                        .exilePlayPermissionAdmitsSomeSpell(gameData, playerId, card.getId(), card)) continue;
                if (gameData.baseManaCostOf(card) == null
                        || castingPermissionService.isSpellLimitReached(gameData, playerId, card)
                        || cantCastDueToAttackExile) continue;
                if (!fromOutsideGame && !gameQueryService.canCastSpellFromZone(gameData, card, Zone.EXILE, playerId)) continue;
                if (fromOutsideGame && !castingPermissionService.isSpellCastingAllowed(gameData, playerId, card)) continue;
                if (castingPermissionService.isSpellRestricted(gameData, playerId, card, restrictedSpellTypes, forbiddenCardNames)) continue;
                if (castingPermissionService.isNoncreatureSpellCastRestricted(gameData, playerId, card)) continue;
                if (castingPermissionService.isSpellRestrictedByResolvedFilter(gameData, playerId, card)) continue;
                if (castingPermissionService.isAdditionalNonartifactSpellRestricted(gameData, playerId, card)) continue;

                boolean canAffordManaValueLifeAlternative =
                        castingPermissionService.hasExilePlayForLifeEqualToManaValuePermission(
                                gameData, playerId, card.getId())
                                && gameData.getLife(playerId) >= gameData.manaValueOf(card)
                                && gameQueryService.canPlayerLoseLife(gameData, playerId)
                                && gameQueryService.canPayLifeForCosts(gameData);

                if (castingPermissionService.canCastWithTiming(gameData, playerId, card, isActivePlayer, isMainPhase, stackEmpty)) {
                    boolean canPayManaValueLifeAlternative = !foretellPermission
                            && castingPermissionService.hasManaValueLifeAlternativeFromExiledWithSource(
                            gameData, playerId, card.getId())
                            && gameData.getLife(playerId) >= gameData.manaValueOf(card)
                            && gameQueryService.canPlayerLoseLife(gameData, playerId)
                            && gameQueryService.canPayLifeForCosts(gameData);
                    if (canPayManaValueLifeAlternative) {
                        playable.add(exileCardView(gameData, playerId, exiledCard));
                        continue;
                    }
                    if (!foretellPermission
                            && (castingPermissionService.hasFreeCastFromExiledWithSource(gameData, playerId, card.getId())
                            || castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, card))) {
                        playable.add(exileCardView(gameData, playerId, exiledCard));
                    } else {
                        boolean playWithoutPaying = !foretellPermission
                                && gameData.exilePlayWithoutPayingManaCost(card.getId());
                        ManaCost baseCost = foretellPermission
                                ? foretoldCost
                                : hasFlashforward
                                ? new ManaCost(flashforwardCast.getCost(ManaCastingCost.class)
                                .map(ManaCastingCost::manaCost)
                                .orElseThrow())
                                : new ManaCost(gameData.baseManaCostOf(card));
                        ManaCost cost = castingCostService.applyColoredManaCostReductions(
                                gameData, playerId, card, baseCost);
                        boolean canAfford;
                        if (anyManaTypeIds.contains(card.getId())) {
                            int additionalCost = castingCostService.getCastCostModifier(
                                    gameData, playerId, card, 0, Zone.EXILE);
                            canAfford = cost.canPayWithSpending(cardPool, additionalCost,
                                    castingPermissionService.anyManaSpending(gameData, playerId, card.getId()));
                        } else {
                            int additionalCost = castingCostService.getCastCostModifier(
                                    gameData, playerId, card, 0, Zone.EXILE);
                            boolean isArtifact = card.hasType(CardType.ARTIFACT);
                            boolean powerstoneContext = isArtifact && cardPool.getPowerstoneOnlyColorless() > 0;
                            boolean isMyr = gameQueryService.cardHasSubtype(card, CardSubtype.MYR, gameData, playerId);
                            boolean hasRestrictedRedContext = isArtifact
                                    || card.hasType(CardType.CREATURE);
                            canAfford = (isArtifact || isMyr || hasRestrictedRedContext || powerstoneContext)
                                    ? cost.canPay(cardPool, additionalCost, isArtifact, isMyr, hasRestrictedRedContext,
                                    false, false, null, null, false, false, false, false, Set.of(), powerstoneContext)
                                    : cost.canPay(cardPool, additionalCost);
                            // Check non-zero alternative cost from battlefield (e.g. Jodah)
                            if (!foretellPermission && !canAfford) {
                                canAfford = castingCostService.canAffordAlternativeCostFromBattlefield(
                                        gameData, playerId, card, pool, additionalCost, Zone.EXILE);
                            }
                            if (!canAfford
                                    && (card.getKeywords().contains(Keyword.CONVOKE)
                                    || gameQueryService.hasSpellCastingAbilityGrant(
                                    gameData, playerId, card, Keyword.CONVOKE, Zone.EXILE))) {
                                int untappedCreatureCount = gameData.playerBattlefields
                                        .getOrDefault(playerId, List.of())
                                        .stream()
                                        .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                                        .filter(permanent -> !permanent.isTapped())
                                        .mapToInt(ignored -> 1)
                                        .sum();
                                canAfford = pool.getTotal() + untappedCreatureCount
                                        >= cost.getManaValue() + additionalCost;
                            }
                        }
                        if (playWithoutPaying || canAfford || canAffordManaValueLifeAlternative) {
                            playable.add(withAdditionalCostAlternatives(gameData, playerId, exiledCard,
                                    inGameCardView(gameData, exiledCard)));
                        } else if (castingPermissionService.hasWaterbendCastFromExiledWithSourcePermission(
                                gameData, playerId, card.getId())
                                && canPayWaterbendFromExile(gameData, playerId, gameData.manaValueOf(card))) {
                            playable.add(withAdditionalCostAlternatives(gameData, playerId, exiledCard,
                                    inGameCardView(gameData, exiledCard)));
                        }
                    }
                }
            }
        }

        playable.addAll(adventures);
        return playable;
    }

    /**
     * The Adventure of the exiled adventurer card {@code card} as a playable entry ({@code castAsAdventure}) when a
     * permission to play or cast that card lets the player cast it as its Adventure now, else {@code null}. Only the
     * Adventure's characteristics decide (CR 716.3a, 601.3e); the permission the Adventure gave as it exiled itself
     * doesn't count (CR 716.3d), and a foretell or flashforward cost is the card's, not the Adventure's.
     */
    private CardView playableExileAdventureView(GameData gameData, UUID playerId, Card card, ExiledCardEntry exiledEntry,
                                                ManaPool pool, Set<UUID> castableFromExileWithSource,
                                                Set<UUID> anyManaTypeIds, boolean cantCastDueToAttackExile,
                                                Set<CardType> restrictedSpellTypes, Set<String> forbiddenCardNames,
                                                boolean isActivePlayer, boolean isMainPhase, boolean stackEmpty) {
        Card adventure = exiledEntry == null ? null : CastingPermissionService.adventureSpellCharacteristics(card);
        if (adventure == null || cantCastDueToAttackExile || gameData.baseManaCostOf(adventure) == null) {
            return null;
        }
        UUID cardId = card.getId();
        if (!castableFromExileWithSource.contains(cardId)
                && !castingPermissionService.exilePlayPermissionAdmits(gameData, playerId, cardId, adventure, true)) {
            return null;
        }
        if (castingPermissionService.isSpellLimitReached(gameData, playerId, adventure)
                || !gameQueryService.canCastSpellFromZone(gameData, adventure, Zone.EXILE, playerId)
                || castingPermissionService.isSpellRestricted(gameData, playerId, adventure, restrictedSpellTypes,
                forbiddenCardNames)
                || castingPermissionService.isNoncreatureSpellCastRestricted(gameData, playerId, adventure)
                || castingPermissionService.isSpellRestrictedByResolvedFilter(gameData, playerId, adventure)
                || castingPermissionService.isAdditionalNonartifactSpellRestricted(gameData, playerId, adventure)
                || !castingPermissionService.canCastWithTiming(gameData, playerId, adventure, isActivePlayer,
                isMainPhase, stackEmpty)) {
            return null;
        }
        boolean free = gameData.exilePlayWithoutPayingManaCost(cardId)
                || castingPermissionService.hasFreeCastFromExiledWithSource(gameData, playerId, cardId);
        boolean forLife = (castingPermissionService.hasExilePlayForLifeEqualToManaValuePermission(
                gameData, playerId, cardId)
                || castingPermissionService.hasManaValueLifeAlternativeFromExiledWithSource(gameData, playerId, cardId))
                && gameData.getLife(playerId) >= gameData.manaValueOf(adventure)
                && gameQueryService.canPlayerLoseLife(gameData, playerId)
                && gameQueryService.canPayLifeForCosts(gameData);
        if (!free && !forLife) {
            ManaPool spellPool = new ManaPool(pool);
            spellPool.promoteExiledSpellOnlyMana();
            spellPool.promoteNoncreatureSpellOnlyMana();
            ManaCost cost = castingCostService.applyColoredManaCostReductions(
                    gameData, playerId, adventure, new ManaCost(gameData.baseManaCostOf(adventure)));
            int additionalCost = castingCostService.getCastCostModifier(gameData, playerId, adventure, 0, Zone.EXILE);
            boolean canAfford = anyManaTypeIds.contains(cardId)
                    ? cost.canPayWithSpending(spellPool, additionalCost,
                    castingPermissionService.anyManaSpending(gameData, playerId, cardId))
                    : cost.canPay(spellPool, additionalCost);
            if (!canAfford) {
                return null;
            }
        }
        CardView view = withAdditionalCostAlternatives(gameData, playerId, adventure,
                cardViewFactory.create(adventure).toBuilder().castAsAdventure(true).build());
        int counterCost = castingPermissionService.findAdditionalCounterCostFromSource(
                gameData, playerId, cardId).orElse(0);
        return counterCost == 0 ? view : view.toBuilder().exileCastCounterCost(counterCost).build();
    }

    private boolean canActivateExileAbilityNow(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                                boolean isActivePlayer, boolean isMainPhase, boolean stackEmpty) {
        for (ActivatedAbility ability : card.getActivatedAbilities(Zone.EXILE)) {
            if (ability.getTimingRestriction() == ActivationTimingRestriction.SORCERY_SPEED
                    && (!isActivePlayer || !isMainPhase || !stackEmpty)) {
                continue;
            }
            if (ability.getManaCost() == null) {
                return true;
            }
            ManaCost abilityCost = new ManaCost(ability.getManaCost());
            if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
                abilityCost = abilityCost.withBlackManaAsPhyrexian();
            }
            if (pool != null && abilityCost.canPay(pool, 0)) {
                return true;
            }
        }
        return false;
    }

    private boolean canPayWaterbendFromExile(GameData gameData, UUID playerId, int amount) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        int availableMana = pool == null ? 0 : pool.getTotal();
        if (availableMana >= amount) {
            return true;
        }
        int untappedEligible = (int) gameData.playerBattlefields
                .getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> !permanent.isTapped())
                .filter(permanent -> gameQueryService.isArtifact(gameData, permanent)
                        || gameQueryService.isCreature(gameData, permanent))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .count();
        return untappedEligible >= amount - availableMana;
    }

    private CardView exileCardView(GameData gameData, UUID playerId, Card card) {
        CardView view = withFreeCastOffer(gameData, playerId, card, Zone.EXILE,
                withAdditionalCostAlternatives(gameData, playerId, card, inGameCardView(gameData, card)));
        int counterCost = castingPermissionService.findAdditionalCounterCostFromSource(
                gameData, playerId, card.getId()).orElse(0);
        if (castingPermissionService.hasWaterbendCastFromExiledWithSourcePermission(gameData, playerId,
                card.getId())) {
            view = withAlternativeCostParts(view, HandAlternativeCost.exileMana(
                    HandAlternativeCost.Source.EXILE_WATERBEND, "{" + gameData.manaValueOf(card) + "}"));
        }
        return withOptionalCostParts(gameData, playerId, card, Zone.EXILE, counterCost == 0 ? view
                : withSourcePermissionParts(gameData, playerId, card, new CastSource.Exile(card.getId(), Zone.EXILE),
                        view.toBuilder().exileCastCounterCost(counterCost).build()));
    }

    /**
     * {@code view} with the costs of {@code alternative} a cast names objects for among its
     * {@link CardView#costParts}, each under its {@code ALTERNATIVE} key: an alternative cost a cast from exile is
     * forced onto by the request's answer rather than naming it from the view's alternative costs (waterbend {X}).
     */
    private static CardView withAlternativeCostParts(CardView view, HandAlternativeCost alternative) {
        List<CostPartView> parts = CastCosts.alternativeCostParts(alternative).stream()
                .map(GameViewProjectionFactory::costPartView)
                .toList();
        if (parts.isEmpty()) {
            return view;
        }
        List<CostPartView> costParts = new ArrayList<>(view.costParts());
        costParts.addAll(parts);
        return view.toBuilder().costParts(costParts).build();
    }

    /**
     * {@code view} of {@code face}, castable by {@code playerId} from {@code zone} (a graveyard, exile or the top of a
     * library), with the costs of its own additional costs, its kicker, its buyback and its repeatable costs' payment
     * options a cast names objects for after its {@link CardView#costParts}, each under its {@code ADDITIONAL},
     * {@code KICKER}, {@code BUYBACK} or {@code REPEATED} key, offered as a view offers them: every optional cost
     * announced; then those a permanent imposes on it and those of its casualty, conspire and splice, under their
     * {@code IMPOSED}, {@code CASUALTY}, {@code CONSPIRE} and {@code SPLICE} keys. A view of a hand card lists them
     * with its other costs.
     */
    private CardView withOptionalCostParts(GameData gameData, UUID playerId, Card face, Zone zone, CardView view) {
        List<CostPartView> parts = Stream.of(
                        castCosts.additionalCosts(gameData, playerId, face),
                        castCosts.optionalCosts(gameData, face, true, true, null),
                        castCosts.imposedAndKeywordCosts(gameData, playerId, face, zone))
                .flatMap(List::stream)
                .map(GameViewProjectionFactory::costPartView)
                .toList();
        if (parts.isEmpty()) {
            return view;
        }
        List<CostPartView> costParts = new ArrayList<>(view.costParts());
        costParts.addAll(parts);
        return view.toBuilder().costParts(costParts).build();
    }

    /**
     * {@code view} of {@code face}, castable from {@code source} (exile, the top of a library), with the costs of the
     * permission that lets it be cast there among its {@link CardView#costParts}, each under its {@code PERMISSION}
     * key; the permission is the one the cast finds itself, which the request doesn't name.
     */
    private CardView withSourcePermissionParts(GameData gameData, UUID playerId, Card face, CastSource source,
                                               CardView view) {
        List<CostPartView> parts = costParts(gameData, playerId, face, CastCosts.CastChoices.offering(null, source),
                CostKey.Group.PERMISSION);
        if (parts.isEmpty()) {
            return view;
        }
        List<CostPartView> costParts = new ArrayList<>(view.costParts());
        costParts.addAll(parts);
        return view.toBuilder().costParts(costParts).build();
    }

    /**
     * Returns the top card of each library open to the player (see
     * {@link CastingPermissionService#findLibraryTopOwners}) as a playable CardView, tagged with that library's
     * owner, if:
     * - the player has a permanent or temporary permission to cast from the top of that library
     * - the top card matches one of the castable types
     * - the player can afford and is allowed to cast it
     */
    List<CardView> getPlayableLibraryTopCards(GameData gameData, UUID playerId) {
        List<CardView> playable = new ArrayList<>();
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()) {
            return playable;
        }

        UUID priorityHolder = gameQueryService.getPriorityPlayerId(gameData);
        if (!playerId.equals(priorityHolder)) {
            return playable;
        }

        for (UUID libraryOwnerId : castingPermissionService.findLibraryTopOwners(gameData, playerId)) {
            for (CardView view : getPlayableLibraryTopCards(gameData, playerId, libraryOwnerId)) {
                playable.add(view.toBuilder().libraryOwnerId(libraryOwnerId).build());
            }
        }
        return playable;
    }

    private List<CardView> getPlayableLibraryTopCards(GameData gameData, UUID playerId, UUID libraryOwnerId) {
        List<CardView> playable = new ArrayList<>();
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
        if (deck == null || deck.isEmpty()) {
            return playable;
        }

        Card topCard = deck.getFirst();
        Card physicalTopCard = topCard;
        boolean castFaceDown = false;
        if (topCard.getMorphCost() != null) {
            Card faceDown = CastingPermissionService.faceDownSpellCharacteristics(topCard);
            int faceDownCost = castingCostService.getCastCostModifierForFaceDownSpell(
                    gameData, playerId, faceDown, Zone.LIBRARY);
            ManaPool faceDownPool = new ManaPool(gameData.playerManaPools.get(playerId));
            faceDownPool.promoteFaceDownSpellsOrTurnFaceUpMana();
            if (castingPermissionService.canCastFromTopOfLibraryNormally(gameData, playerId, faceDown)
                    && new ManaCost("{3}").canPay(faceDownPool, faceDownCost)) {
                topCard = faceDown;
                castFaceDown = true;
            }
        }

        // A modal double-faced card is playable when either face may be cast or played, and a split card when either
        // half may be cast, each judged by its own characteristics (CR 709.3a, 712.8c, 712.9); a face-down spell has
        // only the characteristics it is cast with.
        CardView physicalView = inGameCardView(gameData, physicalTopCard);
        for (Card face : castFaceDown ? List.of(topCard) : playableFacesOrHalves(topCard)) {
            CardView faceView = face.hasType(CardType.LAND)
                    ? playableLibraryTopLandView(gameData, playerId, face, physicalView)
                    : playableLibraryTopSpellView(gameData, playerId, libraryOwnerId, face, topCard, physicalView,
                    castFaceDown);
            if (faceView != null) {
                playable.add(faceView);
                break;
            }
        }
        if (topCard.hasType(CardType.LAND)) {
            return playable;
        }
        // CR 716.3a: cast as an Adventure, only the Adventure's characteristics decide castability.
        Card adventure = CastingPermissionService.adventureSpellCharacteristics(physicalTopCard);
        if (adventure != null) {
            CardView adventureView = playableLibraryTopSpellView(gameData, playerId, libraryOwnerId, adventure,
                    adventure,
                    cardViewFactory.create(adventure).toBuilder().castAsAdventure(true).build(), false);
            if (adventureView != null) {
                playable.add(adventureView);
            }
        }

        return playable;
    }

    /**
     * Returns {@code view} when the {@code land} characteristics can be played from the top of the library right now,
     * or {@code null} when they can't.
     */
    private CardView playableLibraryTopLandView(GameData gameData, UUID playerId, Card land, CardView view) {
        boolean isActivePlayer = playerId.equals(gameData.activePlayerId);
        boolean isMainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        return (castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId, land)
                || castingPermissionService.canPlayLandFromTopOfLibrary(gameData, playerId, land))
                && isActivePlayer
                && isMainPhase
                && castingPermissionService.canPlayLandNow(gameData, playerId, land) ? view : null;
    }

    /**
     * Returns {@code view}, with the cost choices of {@code viewCard} it offers, when the nonland {@code topCard}
     * characteristics can be cast from the top of the library right now, or {@code null} when they can't.
     * {@code viewCard} is the card the view shows: {@code topCard} itself, or the modal double-faced card whose back
     * face {@code topCard} is, whose view offers each face's cost choices.
     */
    private CardView playableLibraryTopSpellView(GameData gameData, UUID playerId, UUID libraryOwnerId, Card topCard,
                                                 Card viewCard, CardView view, boolean castFaceDown) {
        boolean freeTopPlay = castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId, topCard);
        boolean lifeTopPlay = castingPermissionService
                .canCastFromTopOfLibraryByPayingLifeEqualToManaValue(gameData, playerId, topCard);
        if (!castingPermissionService.canCastFromTopOfLibrary(gameData, playerId, topCard)
                || (!castFaceDown && !freeTopPlay && !lifeTopPlay && gameData.baseManaCostOf(topCard) == null)) {
            return null;
        }

        if (!gameQueryService.canPlayerCastSpellsFromZone(gameData, playerId, Zone.LIBRARY)) {
            return null;
        }
        if (!gameQueryService.canCastSpellFromZone(gameData, topCard, Zone.LIBRARY, playerId)) {
            return null;
        }

        boolean isActivePlayer = playerId.equals(gameData.activePlayerId);
        boolean isMainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        boolean stackEmpty = gameData.stack.isEmpty();
        boolean cantCastDueToAttack = castingPermissionService.isPlayerPreventedFromCasting(gameData, playerId);
        Set<CardType> restrictedSpellTypes = castingPermissionService.getRestrictedSpellTypes(gameData, playerId);
        Set<String> forbiddenCardNames = castingPermissionService.getForbiddenCardNames(gameData, playerId);

        if (castingPermissionService.isSpellLimitReached(gameData, playerId, topCard)
                || cantCastDueToAttack) return null;
        if (castingPermissionService.isSpellRestricted(gameData, playerId, topCard, restrictedSpellTypes, forbiddenCardNames)) return null;
        if (castingPermissionService.isNoncreatureSpellCastRestricted(gameData, playerId, topCard)) return null;
        if (castingPermissionService.isSpellRestrictedByResolvedFilter(gameData, playerId, topCard)) return null;
        if (castingPermissionService.isAdditionalNonartifactSpellRestricted(gameData, playerId, topCard)) return null;

        if (!castingPermissionService.canCastWithTimingFromLibraryTop(
                gameData, playerId, topCard, isActivePlayer, isMainPhase, stackEmpty)) return null;

        // Check if spell requires a legal target (MTG rule 601.2c)
        if (EffectResolution.needsSpellCastTarget(topCard) && !validTargetService.hasValidTargetsForSpell(gameData, topCard, playerId)) {
            return null;
        }

        boolean canPayLifeAlternative = !castFaceDown && castingPermissionService
                .canCastFromTopOfLibraryByPayingLifeEqualToManaValue(gameData, playerId, topCard)
                && gameData.getLife(playerId) >= gameData.manaValueOf(topCard)
                && gameQueryService.canPlayerLoseLife(gameData, playerId)
                && gameQueryService.canPayLifeForCosts(gameData);
        boolean alternativeZeroCost = !castFaceDown && castingCostService.hasAlternativeZeroCostFromBattlefield(
                gameData, playerId, topCard, Zone.LIBRARY);
        CardView topCardView = withAdditionalCostAlternatives(gameData, playerId, viewCard, view);
        if (!castFaceDown) {
            topCardView = withFreeCastOffer(gameData, playerId, viewCard, Zone.LIBRARY, topCardView);
        }
        if (!castFaceDown && castingPermissionService.canCastFromTopOfLibraryNormally(gameData, playerId, topCard)) {
            // Only a permission to pay the mana cost leaves the cast another cost to name (CR 118.9a).
            topCardView = withAlternativeCosts(gameData, playerId, castableFaces(viewCard), topCardView,
                    face -> libraryTopAlternativeCosts(gameData, playerId, face));
        }
        if (!freeTopPlay && !canPayLifeAlternative && !alternativeZeroCost) {
            int counterCost = castingPermissionService.findAdditionalCounterCostFromTopOfLibrary(
                    gameData, playerId, topCard).orElse(0);
            if (counterCost > 0) {
                topCardView = topCardView.toBuilder().exileCastCounterCost(counterCost).build();
            }
            topCardView = withSourcePermissionParts(gameData, playerId, topCard,
                    new CastSource.LibraryTop(libraryOwnerId), topCardView);
        }
        if (!castFaceDown) {
            topCardView = withOptionalCostParts(gameData, playerId, topCard, Zone.LIBRARY, topCardView);
        }
        if (freeTopPlay || canPayLifeAlternative || alternativeZeroCost) {
            return topCardView;
        } else {
            ManaCost cost = castingCostService.applyColoredManaCostReductions(
                    gameData, playerId, topCard, castFaceDown ? new ManaCost("{3}") : new ManaCost(gameData.baseManaCostOf(topCard)));
            ManaPool pool = gameData.playerManaPools.get(playerId);
            ManaPool cardPool = pool;
            if (castFaceDown) {
                cardPool = new ManaPool(pool);
                cardPool.promoteFaceDownSpellsOrTurnFaceUpMana();
            }
            if (!topCard.hasType(CardType.CREATURE) && pool.getNoncreatureSpellOnlyManaTotal() > 0) {
                cardPool = new ManaPool(pool);
                cardPool.promoteNoncreatureSpellOnlyMana();
            }
            if (topCard.hasType(CardType.CREATURE) && topCard.getCardText() == null
                    && topCard.getKeywords().isEmpty()
                    && cardPool.getCreatureSpellWithoutAbilitiesOnlyManaTotal() > 0) {
                cardPool = new ManaPool(cardPool);
                cardPool.promoteCreatureSpellWithoutAbilitiesOnlyMana();
            }
            if (topCard.hasType(CardType.CREATURE)
                    && gameQueryService.getEffectiveCardColors(gameData, topCard).contains(CardColor.BLUE)
                    && cardPool.getBlueCreatureSpellOnlyManaTotal() > 0) {
                cardPool = new ManaPool(cardPool);
                cardPool.promoteBlueCreatureSpellOnlyMana();
            }
            if (gameQueryService.getEffectiveCardColors(gameData, topCard).size() == 3
                    && cardPool.getExactlyThreeColorSpellOnlyManaTotal() > 0) {
                cardPool = new ManaPool(cardPool);
                cardPool.promoteExactlyThreeColorSpellOnlyMana();
            }
            int additionalCost = castFaceDown
                    ? castingCostService.getCastCostModifierForFaceDownSpell(gameData, playerId, topCard, Zone.LIBRARY)
                    : castingCostService.getCastCostModifier(gameData, playerId, topCard, 0, Zone.LIBRARY);
            boolean canAfford = cost.canPay(cardPool, additionalCost);
            if (!canAfford && castingPermissionService.canSpendAnyManaTypeToCast(gameData, playerId, topCard)) {
                canAfford = cost.canPayAsGeneric(cardPool, 0, additionalCost);
            }
            if (!canAfford && (castingPermissionService.canSpendManaAsAnyColorToCastFromBattlefield(
                    gameData, playerId, topCard)
                    || castingPermissionService.spendsManaAsThoughAnyColorFromLibraryTop(gameData, playerId, topCard))) {
                ManaPool anyColorPool = new ManaPool(cardPool);
                anyColorPool.setAllManaSpendableAsAnyColor(true);
                canAfford = cost.canPay(anyColorPool, additionalCost);
            }
            if (!canAfford && !castFaceDown) {
                canAfford = castingCostService.canAffordAlternativeCostFromBattlefield(
                        gameData, playerId, topCard, pool, additionalCost, Zone.LIBRARY);
            }
            if (canAfford) {
                return topCardView;
            }
        }
        return null;
    }

    /** The view of {@code card}, a card in a game, with what it perpetually has. */
    private CardView inGameCardView(GameData gameData, Card card) {
        return withPerpetualCharacteristics(gameData, card, cardViewFactory.create(card));
    }

    /**
     * {@code view} of {@code card} with the colours, mana cost, supertypes, power, toughness, keywords and kicker the
     * card perpetually has, which {@link GameData} keeps apart from the card; {@code view} itself for a card with none
     * of them, so an ordinary card's view stays the shared one. A perpetually granted offspring is offered as its
     * kicker, as a printed one is (CR 702.175a), and a further one as a repeatable cost's payment (CR 702.175b).
     */
    static CardView withPerpetualCharacteristics(GameData gameData, Card card, CardView view) {
        UUID cardId = card.getId();
        boolean incorporated = gameData.perpetualManaCostIncreases.containsKey(cardId);
        boolean colorsChanged = incorporated || gameData.perpetualCardColors.containsKey(cardId);
        boolean manaCostChanged = incorporated || gameData.perpetualCardManaCosts.containsKey(cardId);
        boolean supertypesChanged = gameData.perpetualCardSupertypes.containsKey(cardId);
        GameData.PerpetualBasePowerToughness basePowerToughness = gameData.perpetualCardBasePowerToughness.get(cardId);
        CardPowerToughnessModifier powerToughnessModifier = gameData.perpetualCardPowerToughnessModifiers.get(cardId);
        boolean keywordsChanged = gameData.perpetualCardKeywords.containsKey(cardId)
                || gameData.perpetualCardRemovedKeywords.containsKey(cardId);
        KickerEffect perpetualKicker = view.kickerCost() == null ? gameData.kickerOf(card) : null;
        List<RepeatableAdditionalManaCost> perpetualRepeatableCosts = gameData.perpetualStaticEffects(cardId).stream()
                .filter(RepeatableAdditionalManaCost.class::isInstance)
                .map(RepeatableAdditionalManaCost.class::cast)
                .toList();
        if (!colorsChanged && !manaCostChanged && !supertypesChanged && basePowerToughness == null
                && powerToughnessModifier == null && !keywordsChanged && perpetualKicker == null
                && perpetualRepeatableCosts.isEmpty()) {
            return view;
        }
        CardView.CardViewBuilder builder = view.toBuilder();
        if (colorsChanged) {
            List<CardColor> colors = gameData.colorsOf(card).stream().sorted().toList();
            builder.colors(colors)
                    .color(card.getColor() != null && colors.contains(card.getColor()) ? card.getColor()
                            : colors.isEmpty() ? null : colors.getFirst());
        }
        if (manaCostChanged) {
            ManaCost cost = gameData.manaCostOf(card);
            builder.manaCost(cost == null ? null : incorporated ? cost.toManaCostString() : gameData.baseManaCostOf(card))
                    .hasPhyrexianMana(cost != null && cost.hasPhyrexianMana())
                    .phyrexianManaCount(cost == null ? 0 : cost.getPhyrexianManaCount());
        }
        if (supertypesChanged) {
            builder.supertypes(gameData.supertypesOf(card));
        }
        if (basePowerToughness != null || powerToughnessModifier != null) {
            builder.power(perpetualPowerToughness(view.power(),
                            basePowerToughness == null ? null : basePowerToughness.power(),
                            powerToughnessModifier == null ? 0 : powerToughnessModifier.power()))
                    .toughness(perpetualPowerToughness(view.toughness(),
                            basePowerToughness == null ? null : basePowerToughness.toughness(),
                            powerToughnessModifier == null ? 0 : powerToughnessModifier.toughness()));
        }
        if (keywordsChanged) {
            // A perpetual loss takes the keyword from both the printed and the perpetually gained ones.
            Set<Keyword> keywords = EnumSet.noneOf(Keyword.class);
            keywords.addAll(view.keywords());
            keywords.addAll(gameData.perpetualCardKeywords.getOrDefault(cardId, Set.of()));
            keywords.removeAll(gameData.perpetualCardRemovedKeywords.getOrDefault(cardId, Set.of()));
            builder.keywords(Set.copyOf(keywords));
        }
        if (perpetualKicker != null && perpetualKicker.hasManaCost()) {
            builder.kickerCost(perpetualKicker.cost());
        }
        if (perpetualKicker != null && view.kickerObjects() == null) {
            builder.kickerObjects(CardViewFactory.kickerObjects(perpetualKicker));
        }
        if (!perpetualRepeatableCosts.isEmpty()) {
            List<RepeatableAdditionalManaCost> repeatableCosts = new ArrayList<>(card.getCastingCosts().stream()
                    .filter(RepeatableAdditionalManaCost.class::isInstance)
                    .map(RepeatableAdditionalManaCost.class::cast)
                    .toList());
            repeatableCosts.addAll(perpetualRepeatableCosts);
            builder.repeatableCostOptions(CardViewFactory.repeatableCostOptions(card, repeatableCosts));
        }
        return builder.build();
    }

    /** A perpetual base value in place of the printed one, then the perpetual modifier; none with no value at all. */
    private static Integer perpetualPowerToughness(Integer printed, Integer perpetualBase, int modifier) {
        Integer base = perpetualBase != null ? perpetualBase : printed;
        return base == null ? null : base + modifier;
    }

    /**
     * {@code view} with the ways {@code playerId} could pay {@code card}'s "[A] or [B]" additional cost, for them to
     * announce one as they cast it from their hand, the command zone, exile or the top of a library (CR 601.2b), and
     * the key that announces the life side of its own life-or-mana cost. A modal double-faced card's back face view
     * gets those of its own, each face judged alone (CR 712.8c).
     */
    private CardView withAdditionalCostAlternatives(GameData gameData, UUID playerId, Card card, CardView view) {
        List<Card> faces = castableFaces(card);
        if (faces.size() > 1 && view.backFace() != null) {
            CardView backFaceView = withAdditionalCostAlternatives(gameData, playerId, faces.get(1), view.backFace());
            if (backFaceView != view.backFace()) {
                view = view.toBuilder().backFace(backFaceView).build();
            }
        }
        CostKey lifeKey = lifeOrManaLifeKey(gameData, playerId, card);
        if (lifeKey != null) {
            view = view.toBuilder().additionalCostLifeKey(lifeKey).build();
        }
        List<CastCostAlternative> additionalCostAlternatives =
                castingCostService.castCostAlternatives(gameData, playerId, card);
        if (additionalCostAlternatives.isEmpty()) {
            return view;
        }
        return view.toBuilder()
                .additionalCostAlternatives(additionalCostAlternatives.stream()
                        .map(GameViewProjectionFactory::additionalCostAlternativeView)
                        .toList())
                .build();
    }

    /**
     * The key of the life side of {@code card}'s own life-or-mana additional cost ("pay 5 life or pay {2}", the one
     * {@link CardViewFactory} shows as {@code additionalCostLifePayment}), among the costs {@code playerId}'s cast of it
     * pays; {@code null} when it has none.
     */
    private CostKey lifeOrManaLifeKey(GameData gameData, UUID playerId, Card card) {
        CostEffect lifeSide = card.getCastingCosts().stream()
                .filter(cost -> cost instanceof AnyOfCost anyOf && anyOf.isLifeOrMana())
                .map(AnyOfCost.class::cast).findFirst()
                .flatMap(anyOf -> anyOf.alternatives().stream().filter(PayLifeCost.class::isInstance).findFirst())
                .orElse(null);
        return lifeSide == null ? null : CastCosts.keyOf(castCosts.additionalCosts(gameData, playerId, card), lifeSide);
    }

    /**
     * The faces {@code card} can be cast as: a modal double-faced card's front face and its spell back face (under the
     * card's identity), any other card itself. A face's index is the one the cast request names it by.
     */
    private static List<Card> castableFaces(Card card) {
        Card backFace = card.getBackFaceCard();
        return card.isModalDoubleFaced() && backFace != null && !backFace.hasType(CardType.LAND)
                ? List.of(card, card.createRuntimeCopyWithFace(backFace)) : List.of(card);
    }

    /**
     * The faces {@code card} can be cast or played as: those it can be cast as ({@link #castableFaces}) and a modal
     * double-faced card's land back face, played with that face up (CR 712.9). A face's index is the one the request
     * names it by.
     */
    private static List<Card> playableFaces(Card card) {
        Card backLand = CastingPermissionService.modalBackLandCharacteristics(card);
        return backLand == null ? castableFaces(card) : List.of(card, backLand);
    }

    /**
     * The faces {@code card} can be cast or played as from exile or the top of a library ({@link #playableFaces}); a
     * split card's are the halves it may be cast as there ({@link SplitCardCastSupport#castableHalves}).
     */
    private static List<Card> playableFacesOrHalves(Card card) {
        return SplitCardCastSupport.isSplitCard(card) ? SplitCardCastSupport.castableHalves(card) : playableFaces(card);
    }

    /**
     * {@code view} marked as offering {@code playerId} a free cast of {@code card} from {@code zone}: a permanent, an
     * emblem or an effect lets them cast it without paying its mana cost, an alternative cost they may decline to pay
     * that mana cost instead (CR 118.9, 601.2b). Not for a card with no mana cost to pay, nor a {0} one without {X},
     * where declining changes nothing.
     */
    private CardView withFreeCastOffer(GameData gameData, UUID playerId, Card card, Zone zone, CardView view) {
        List<Card> faces = castableFaces(card);
        List<Integer> offeredFaces = IntStream.range(0, faces.size())
                .filter(face -> offersFreeCast(gameData, playerId, faces.get(face), zone))
                .boxed()
                .toList();
        if (offeredFaces.isEmpty()) {
            return view;
        }
        return view.toBuilder()
                .freeCastOffered(offeredFaces.contains(0))
                .freeCastOfferedFaces(offeredFaces)
                .build();
    }

    /** Whether a free cast is offered for {@code face} from {@code zone}: see {@link #withFreeCastOffer}. */
    private boolean offersFreeCast(GameData gameData, UUID playerId, Card face, Zone zone) {
        ManaCost manaCost = gameData.manaCostOf(face);
        return manaCost != null && (manaCost.getManaValue() != 0 || manaCost.hasX())
                && castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, face, zone);
    }

    /**
     * {@code view} with the printed Adventure {@code playerId} may cast {@code card} as from the command zone or a
     * revealed opponent's hand they play from (Sen Triplets) (CR 716.3); a granted one is only a card in its owner's
     * hand's. The Adventure is offered the free cast {@code freeCastZone} gives it ({@link #adventureView}).
     */
    private CardView withAdventure(GameData gameData, UUID playerId, Card card, Zone freeCastZone, CardView view) {
        CardView adventure = adventureView(gameData, playerId, card, freeCastZone);
        return adventure == null ? view : view.toBuilder().adventure(adventure).build();
    }

    /**
     * The view of the Adventure {@code adventurerCard} may be cast as by {@code playerId}, with the ways they could pay
     * its "[A] or [B]" additional cost and the free cast it is offered from {@code freeCastZone}, judged on the
     * Adventure alone (CR 716.3a; {@link #withFreeCastOffer}), none when {@code null}; or {@code null} when it has
     * no Adventure.
     */
    private CardView adventureView(GameData gameData, UUID playerId, Card adventurerCard, Zone freeCastZone) {
        Card adventure = adventurerCard == null ? null
                : CastingPermissionService.adventureSpellCharacteristics(adventurerCard);
        if (adventure == null) {
            return null;
        }
        CardView view = withAdditionalCostAlternatives(gameData, playerId, adventure, cardViewFactory.create(adventure));
        return freeCastZone == null ? view : withFreeCastOffer(gameData, playerId, adventure, freeCastZone, view);
    }

    /**
     * The {@link #adventureView} of a card in {@code playerId}'s hand, with the free cast and the alternative costs
     * the Adventure alone may be cast for ({@link #withHandAlternativeCosts}; CR 716.3a, 118.9).
     */
    private CardView handAdventureView(GameData gameData, UUID playerId, Card adventurerCard) {
        CardView view = adventureView(gameData, playerId, adventurerCard, Zone.HAND);
        return view == null ? null : withHandAlternativeCosts(gameData, playerId,
                List.of(CastingPermissionService.adventureSpellCharacteristics(adventurerCard)), view);
    }

    private CardView createHandCardView(GameData gameData, UUID playerId, Card card, List<CardSubtype> grantedSubtypes) {
        CardView view = withFreeCastOffer(gameData, playerId, card, Zone.HAND,
                withAdditionalCostAlternatives(gameData, playerId, card,
                withPerpetualCharacteristics(gameData, card, cardViewFactory.create(card, grantedSubtypes, List.of(),
                        gameQueryService.computeGrantedHandAbilitiesForOwnedCard(gameData, playerId, card)))));
        view = view.toBuilder().costParts(handCostParts(gameData, playerId, card)).build();
        // An adventurer card may be cast as its Adventure, whose characteristics alone that cast reads (CR 716.3), a
        // granted one included; one with an Adventure of its own may be cast as the granted one instead.
        CardView adventure = handAdventureView(gameData, playerId,
                HandCastCardCharacteristicsService.effectiveCard(gameData, playerId, card, gameQueryService));
        if (adventure != null) {
            view = view.toBuilder()
                    .adventure(adventure)
                    .grantedAdventure(handAdventureView(gameData, playerId,
                            HandCastCardCharacteristicsService.effectiveCardWithSecondGrantedAdventure(
                                    gameData, playerId, card, gameQueryService)))
                    .build();
        }
        return withHandAlternativeCosts(gameData, playerId, castableFaces(card), view);
    }

    /**
     * The costs a cast of {@code card} from {@code playerId}'s hand names objects for besides its alternative costs'
     * ({@link CardView#costParts}), its optional ones offered too.
     */
    private List<CostPartView> handCostParts(GameData gameData, UUID playerId, Card card) {
        return castCosts.payableCosts(gameData, playerId, card, CastCosts.CastChoices.offering(null, null)).stream()
                .filter(cost -> cost.key().group() != CostKey.Group.ALTERNATIVE
                        && cost.key().group() != CostKey.Group.PERMISSION)
                .map(GameViewProjectionFactory::costPartView)
                .toList();
    }

    /**
     * The costs of {@code group} a cast of {@code face} with {@code choices} names objects for: those of the
     * alternative cost or the cast permission it names.
     */
    private List<CostPartView> costParts(GameData gameData, UUID playerId, Card face, CastCosts.CastChoices choices,
                                         CostKey.Group group) {
        return castCosts.payableCosts(gameData, playerId, face, choices).stream()
                .filter(cost -> cost.key().group() == group)
                .map(GameViewProjectionFactory::costPartView)
                .toList();
    }

    private static CostPartView costPartView(CastCosts.PayableCost cost) {
        return new CostPartView(cost.key(), cost.label(), cost.action(), cost.count(), cost.permanents(),
                cost.handCards(), cost.graveyardCards());
    }

    /**
     * {@code view} of a card in {@code playerId}'s hand with every alternative cost it has, for the player to name the
     * one they pay (CR 601.2b, 118.9a); a permanent's discard only while the hand holds a card it accepts, so it
     * doesn't ask about every spell. A card cast as one of several {@code faces} (a modal double-faced card) has those
     * of each face, each face judged alone and each cost tagged with the faces it is offered for (CR 712.8c).
     */
    private CardView withHandAlternativeCosts(GameData gameData, UUID playerId, List<Card> faces, CardView view) {
        return withAlternativeCosts(gameData, playerId, faces, view,
                face -> gameQueryService.handAlternativeCosts(gameData, playerId, face, null));
    }

    /**
     * The alternative costs {@code face} can be cast for from the top of a library through a permission to pay its
     * mana cost: those that reach the library, and the life equal to its mana value another permission lets its
     * caster pay instead (Bolas's Citadel).
     */
    private List<HandAlternativeCost> libraryTopAlternativeCosts(GameData gameData, UUID playerId, Card face) {
        List<HandAlternativeCost> costs = new ArrayList<>(
                gameQueryService.handAlternativeCosts(gameData, playerId, face, null, Zone.LIBRARY));
        if (castingPermissionService.canCastFromTopOfLibraryByPayingLifeEqualToManaValue(gameData, playerId, face)) {
            costs.add(HandAlternativeCost.permissionLife(gameData.manaValueOf(face),
                    new PayLifeEqualToSpellManaValueCost()));
        }
        return costs;
    }

    /** {@link #withHandAlternativeCosts} with each face's alternative costs listed by {@code costsOf}. */
    private CardView withAlternativeCosts(GameData gameData, UUID playerId, List<Card> faces, CardView view,
                                          java.util.function.Function<Card, List<HandAlternativeCost>> costsOf) {
        List<HandAlternativeCost> alternativeCosts = new ArrayList<>();
        Map<String, List<Integer>> facesByCostId = new HashMap<>();
        for (int faceIndex = 0; faceIndex < faces.size(); faceIndex++) {
            Card face = faces.get(faceIndex);
            int index = faceIndex;
            costsOf.apply(face).stream()
                    .filter(cost -> cost.source() != HandAlternativeCost.Source.GRANTED_DISCARD
                            || castingCostService.canPayDiscardAlternativeCostFromBattlefield(
                                    gameData, playerId, face))
                    .forEach(cost -> {
                        if (!facesByCostId.containsKey(cost.id())) {
                            alternativeCosts.add(cost);
                        }
                        facesByCostId.computeIfAbsent(cost.id(), id -> new ArrayList<>()).add(index);
                    });
        }
        if (!alternativeCosts.isEmpty()) {
            view = view.toBuilder()
                    .alternativeCosts(alternativeCosts.stream()
                            .map(cost -> cardViewFactory.createAlternativeCostView(cost)
                                    .withFaces(facesByCostId.get(cost.id()))
                                    .withParts(costParts(gameData, playerId,
                                            faces.get(facesByCostId.get(cost.id()).getFirst()),
                                            CastCosts.CastChoices.offering(cost, null),
                                            CostKey.Group.ALTERNATIVE)))
                            .toList())
                    .build();
        }
        if (view.hasAlternateCastingCost()) {
            return view;
        }
        if (alternativeCosts.isEmpty()) {
            return view;
        }
        AlternativeCostView first = view.alternativeCosts().getFirst();
        return view.toBuilder()
                .hasAlternateCastingCost(true)
                .alternateCostLifePayment(first.lifePayment())
                .alternateCostSacrificeCount(first.sacrificeCount())
                .alternateCostTapCount(first.tapCount())
                .alternateCostReturnCount(first.returnCount())
                .alternateCostManaCost(first.manaCost())
                .alternateCostExileHandCount(first.exileHandCount())
                .alternateCostExileHandLabel(first.exileHandLabel())
                .alternateCostDiscardsHandCard(first.discardsHandCard())
                .alternateCostRevealsHandCard(first.revealsHandCard())
                .build();
    }

    private static AdditionalCostAlternativeView additionalCostAlternativeView(CastCostAlternative alternative) {
        return new AdditionalCostAlternativeView(
                AdditionalCostAlternativeView.Kind.valueOf(alternative.kind().name()), alternative.label(),
                alternative.payable(), alternative.permanentIds(), alternative.handCardIndices(),
                alternative.graveyardCardIndices(), alternative.count(), alternative.manaCost(), alternative.key());
    }

    public JoinGame getJoinGame(GameData data, UUID playerId) {
        return gameQueryService.withQueryScope(data,
                () -> getJoinGameWithinQueryScope(data, playerId));
    }

    private JoinGame getJoinGameWithinQueryScope(GameData data, UUID playerId) {
        List<CardSubtype> playerGranted = playerId != null
                ? gameQueryService.computeGrantedSubtypesForOwnedCreatureCard(data, playerId)
                : List.of();
        List<CardView> hand = playerId != null
                ? data.playerHands.getOrDefault(playerId, List.of()).stream()
                .map(c -> createHandCardView(data, playerId, c, playerGranted)).toList()
                : List.of();
        int mulliganCount = playerId != null ? data.mulliganCounts.getOrDefault(playerId, 0) : 0;
        Map<String, Integer> manaPool = getManaPool(data, playerId);
        List<TurnStep> autoStopSteps = playerId != null && data.playerAutoStopSteps.containsKey(playerId)
                ? new ArrayList<>(data.playerAutoStopSteps.get(playerId))
                : List.of(TurnStep.PRECOMBAT_MAIN, TurnStep.POSTCOMBAT_MAIN);
        Map<UUID, CardView> permanentReveals = playerId == null
                ? Map.of() : collectFaceDownPermanentReveals(data, playerId);
        Board board = getBoard(data);
        List<List<PermanentView>> battlefields = playerId == null
                ? board.battlefields()
                : applyPrivateBoardText(applyFaceDownPermanentReveals(
                        applyFaceDownReveals(board.battlefields(), collectFaceDownReveals(data), playerId),
                        permanentReveals), board.privateText(), playerId);
        return new JoinGame(
                data.id,
                data.gameName,
                data.status,
                new ArrayList<>(data.playerNames),
                new ArrayList<>(data.orderedPlayerIds),
                gameLogViewFactory.createAll(data.gameLog, playerId),
                data.currentStep,
                data.activePlayerId,
                data.turnNumber,
                gameQueryService.getPriorityPlayerId(data),
                hand,
                mulliganCount,
                getDeckSizes(data),
                getHandSizes(data),
                battlefields,
                manaPool,
                autoStopSteps,
                getLifeTotals(data),
                getPoisonCounters(data),
                getEnergyCounters(data),
                getRadCounters(data),
                getStackViewsFor(data, getStackViews(data), playerId, permanentReveals.keySet()),
                getGraveyardViews(data, playerId),
                getSpeeds(data),
                data.dayNight,
                data.planechase == null ? null : planarViews.create(data, playerId),
                data.monarchPlayerId, commanderView(data, playerId)
        );
    }

    /**
     * The command zones and commander state as {@code playerId} sees them. The commanders of the player they act for
     * carry the ways to pay an "[A] or [B]" additional cost, which a cast from the command zone announces like a hand
     * cast does (CR 601.2b).
     */
    private com.github.laxika.magicalvibes.networking.model.CommanderView commanderView(GameData game, UUID playerId) {
        UUID actingPlayerId = playerId != null && playerId.equals(game.mindControllerPlayerId())
                ? game.mindControlledPlayerId() : playerId;
        boolean controlledViewer = playerId != null && playerId.equals(game.mindControlledPlayerId());
        Map<UUID, List<CardView>> zones = new java.util.LinkedHashMap<>();
        Map<UUID, List<UUID>> commanders = new java.util.LinkedHashMap<>();
        game.playerCommandZones.forEach((id, cards) -> zones.put(id, cards.stream()
                .map(card -> id.equals(actingPlayerId) && !controlledViewer && game.isCommander(card.getId())
                        ? withAdventure(game, actingPlayerId, card, Zone.COMMAND, withFreeCastOffer(game,
                                actingPlayerId, card, Zone.COMMAND, withAdditionalCostAlternatives(game,
                                        actingPlayerId, card, cardViewFactory.create(card))))
                        : cardViewFactory.create(card))
                .toList()));
        game.playerCommanders.forEach((id, cards) -> commanders.put(id, cards.stream().map(Card::getId).toList()));
        Map<UUID, Map<UUID, Integer>> damage = new java.util.LinkedHashMap<>();
        game.commanderDamageReceived.forEach((id, amounts) -> damage.put(id, Map.copyOf(amounts)));
        return new com.github.laxika.magicalvibes.networking.model.CommanderView(game.format, zones, commanders,
                Map.copyOf(game.commanderTaxByCardId), damage,
                actingPlayerId == null || controlledViewer ? List.of()
                        : actionAvailabilityService.getPlayableCommanders(game, actingPlayerId).stream().map(Card::getId).toList(),
                actingPlayerId == null || controlledViewer ? List.of()
                        : secretMissionService.revealableMissionCardIds(game, actingPlayerId));
    }

    /**
     * The delayed-trigger payments the viewer can make now. A Mindslaver controller acts for the
     * controlled player, so they see that player's payments and the controlled player sees none.
     * Identical obligations (one Nafs Asp damaging the player twice) collapse into one entry, which
     * stays offered until each has been paid one request at a time. The source and the affected permanent are named as
     * the viewer may see them, so a face-down one is named only to a viewer who may look at it (CR 708.5, 708.6,
     * 724.4).
     */
    List<DelayedTriggerPaymentView> getDelayedTriggerPayments(GameData gameData, UUID playerId) {
        if (playerId.equals(gameData.mindControlledPlayerId())) return List.of();
        UUID actingPlayerId = playerId.equals(gameData.mindControllerPlayerId()) && gameData.mindControlledPlayerId() != null
                ? gameData.mindControlledPlayerId() : playerId;
        return actionAvailabilityService.getAvailableDelayedTriggerPayments(gameData, actingPlayerId).stream()
                .map(payment -> new DelayedTriggerPaymentView(payment.sourceCard().getId(),
                        FaceDownVisibility.ref(gameData, payment.sourceCard()).renderFor(playerId), payment.affectedId(),
                        affectedName(gameData, payment.affectedId(), playerId), payment.manaCost()))
                .distinct()
                .toList();
    }

    /** The player or permanent {@code affectedId} as {@code viewerId} reads it. */
    private String affectedName(GameData gameData, UUID affectedId, UUID viewerId) {
        String playerName = gameData.playerIdToName.get(affectedId);
        if (playerName != null) return playerName;
        Permanent permanent = gameQueryService.findPermanentById(gameData, affectedId);
        return permanent == null ? null : FaceDownVisibility.ref(gameData, permanent).renderFor(viewerId);
    }

    int getSearchTaxCost(GameData gameData, UUID playerId) {
        int unpaidCount = 0;
        Set<UUID> paidSet = gameData.paidSearchTaxPermanentIds.get(playerId);
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                for (CardEffect effect : perm.getCard().getStaticEffects()) {
                    if (effect instanceof CantSearchLibrariesEffect restriction && restriction.payableToIgnore()) {
                        if (paidSet == null || !paidSet.contains(perm.getId())) {
                            unpaidCount++;
                        }
                    }
                }
            }
        }
        return unpaidCount * 2;
    }

}
