package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.PrototypeCast;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;

import com.github.laxika.magicalvibes.model.effect.RevealTopCardGrantFreePlayUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardPowerToughnessModifier;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Keyword;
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
import com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.HandCastCardCharacteristicsService;
import com.github.laxika.magicalvibes.service.effect.GrantedAbilityViewFactory;
import com.github.laxika.magicalvibes.service.effect.GrantedAbilityViewFactory.GrantedAbilityText;
import com.github.laxika.magicalvibes.service.effect.GrantedEffectAttribution;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.spell.SplitCards;
import java.util.*;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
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
    private final CastingCostService castingCostService;
    private final CastingPermissionService castingPermissionService;
    private final GrantedAbilityViewFactory grantedAbilityViewFactory;
    private final GameActionAvailabilityService actionAvailabilityService;
    private final SecretMissionService secretMissionService;
    private final CastCosts castCosts;
    @Autowired
    @Lazy
    private AbilityActivationPipeline abilityActivationPipeline;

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
            List<List<CardView>> revealedLibraryTopCards = getRevealedLibraryTopCards(gameData, playerId);
            int searchTaxCost = getSearchTaxCost(gameData, playerId);
            UUID seatId = ActingSeat.viewSeat(gameData, playerId);
            if (seatId != null && !seatId.equals(playerId)) {
                List<CardSubtype> controlledGranted = gameQueryService.computeGrantedSubtypesForOwnedCreatureCard(gameData, seatId);
                opponentHand = gameData.playerHands.getOrDefault(seatId, List.of())
                        .stream().map(c -> createHandCardView(gameData, seatId, c, controlledGranted)).toList();
            }
            Offers offers = seatId == null ? Offers.NONE : offersFor(gameData, seatId);
            List<Integer> playableOpponentHandIndices = getPlayableOpponentHandIndices(gameData, playerId, seatId);

            Map<UUID, CardView> permanentReveals = collectFaceDownPermanentReveals(gameData, playerId);
            messages.put(playerId, new GameStateMessage(
                    MessageType.GAME_STATE, gameData.status, gameData.activePlayerId, gameData.turnNumber,
                    gameData.currentStep, priorityPlayerId,
                    applyPrivateBoardText(applyFaceDownPermanentReveals(
                            applyFaceDownReveals(board.battlefields(), faceDownReveals, playerId),
                            permanentReveals), board.privateText(), playerId),
                    getStackViewsFor(gameData, stack, playerId, permanentReveals.keySet()), graveyards, deckSizes, handSizes, lifeTotals, poisonCounters, energyCounters,
                    radCounters,
                    hand, opponentHand, mulliganCount, manaPool, autoStopSteps, offers.playableCardIndices(),
                    offers.playableForetellIndices(),
                    offers.playableGraveyardLandIndices(), offers.playableExileCards(),
                    gameLogViewFactory.createAll(newLogEntries, playerId,
                            (card, view) -> withPublicCharacteristics(gameData, card, view)), searchTaxCost,
                    gameData.mindControlledPlayerId(), revealedLibraryTopCards, offers.playableFlashbackIndices(),
                    offers.playableLibraryTopCards(), offers.potentialPlayableCardIndices(), offers.potentialManaTotal(),
                    offers.potentialPayableAbilityIndices(), speeds, gameData.dayNight,
                    gameData.planechase == null ? null : planarViews.create(gameData, playerId),
                    gameData.monarchPlayerId, commanderView(gameData, playerId),
                    gameData.exiledCards.stream()
                            .filter(entry -> FaceDownVisibility.mayLookAtExiledCard(gameData, entry.card().getId(), playerId))
                            .map(entry -> inGameCardView(gameData, entry.card()))
                            .toList(),
                    List.of(),
                    getDelayedTriggerPayments(gameData, playerId),
                    playableOpponentHandIndices,
                    offers.barredAbilityIndices(),
                    offers.abilityXMaximums()
            ));
        }
        return Collections.unmodifiableMap(messages);
    }

    /**
     * What a game state offers its viewer to do, computed for the player they act for ({@link ActingSeat#viewSeat}):
     * the cards they may play from each zone, the plays they could make with mana they can still produce, the
     * activated abilities shown but barred to them and the greatest X they could announce for each.
     */
    private record Offers(
            List<Integer> playableCardIndices,
            List<Integer> playableForetellIndices,
            List<Integer> potentialPlayableCardIndices,
            int potentialManaTotal,
            Map<UUID, List<Integer>> potentialPayableAbilityIndices,
            Map<UUID, List<Integer>> barredAbilityIndices,
            Map<UUID, Map<Integer, Integer>> abilityXMaximums,
            List<Integer> playableGraveyardLandIndices,
            List<CardView> playableExileCards,
            List<Integer> playableFlashbackIndices,
            List<CardView> playableLibraryTopCards) {

        /** Nothing to do: what a player another player controls is offered (CR 724.5). */
        static final Offers NONE = new Offers(List.of(), List.of(), List.of(), 0, Map.of(), Map.of(), Map.of(), List.of(),
                List.of(), List.of(), List.of());
    }

    /** What {@code seatId} may do now, as offered to the viewer acting for them. */
    private Offers offersFor(GameData gameData, UUID seatId) {
        List<Integer> playableCardIndices = actionAvailabilityService.getPlayableCardIndices(gameData, seatId);
        return new Offers(
                playableCardIndices,
                actionAvailabilityService.getPlayableForetellIndices(gameData, seatId),
                actionAvailabilityService.getPotentialPlayableCardIndices(gameData, seatId, playableCardIndices),
                actionAvailabilityService.getPotentialManaTotal(gameData, seatId),
                actionAvailabilityService.getPotentialPayableAbilityIndices(gameData, seatId),
                actionAvailabilityService.getBarredAbilityIndices(gameData, seatId),
                actionAvailabilityService.getAbilityXMaximums(gameData, seatId),
                actionAvailabilityService.getPlayableGraveyardLandIndices(gameData, seatId),
                getPlayableExileCards(gameData, seatId),
                actionAvailabilityService.getPlayableFlashbackIndices(gameData, seatId),
                getPlayableLibraryTopCards(gameData, seatId));
    }

    /**
     * Indices of the revealed opponent hand the viewer may play from right now (Sen Triplets). The revealed hand
     * is the first opponent's, so the indices are only offered when that opponent is the one whose hand the viewer
     * may play from, and only while the viewer acts for themselves ({@code seatId} is the player the viewer acts for,
     * {@link ActingSeat#viewSeat}): not while they control another player or another player controls them.
     */
    private List<Integer> getPlayableOpponentHandIndices(GameData gameData, UUID playerId, UUID seatId) {
        UUID handOwnerId = gameData.handPlayableBy(playerId);
        if (handOwnerId == null
                || !playerId.equals(seatId)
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
                return stackEntryViewFactory.create(entry, granted, abilitySource(gameData, entry),
                        stackCharacteristics(gameData, entry));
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
                                gameData, entry.getControllerId()), abilitySource(gameData, entry),
                        stackCharacteristics(gameData, entry)));
            }
        }
        return List.copyOf(views);
    }

    /**
     * What the game adds to the printed view of the card {@code entry} is shown as: everything a spell perpetually has,
     * and what is public of an ability's source, which may be a hidden card by now.
     */
    private static BiFunction<Card, CardView, CardView> stackCharacteristics(GameData gameData, StackEntry entry) {
        return entry.getEntryType().isAbility()
                ? (card, view) -> withPublicCharacteristics(gameData, card, view)
                : (card, view) -> withPerpetualCharacteristics(gameData, card, view);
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
        for (UUID pid : data.seatingOrder()) {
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
                    List<CardView> faceUpExiledWith = new ArrayList<>();
                    int faceDownExiledCount = 0;
                    for (ExiledCardEntry exiledWith : data.getExiledWithPermanentEntries(p.getId(), p.getCard().getId())) {
                        if (exiledWith.faceDown()) {
                            faceDownExiledCount++;
                        } else {
                            faceUpExiledWith.add(inGameCardView(data, exiledWith.card()));
                        }
                    }
                    Set<CardSubtype> removedSubtypes = new HashSet<>(p.getCard().getSubtypes());
                    removedSubtypes.removeAll(gameQueryService.getEffectiveSubtypes(data, p));
                    PermanentView view = permanentViewFactory.create(p, adjustedBonusPower, adjustedBonusToughness, bonus.keywords(), bonus.animatedCreature(), allGrantedAbilities, bonus.grantedColors(), bonus.grantedSubtypes(), bonus.grantedCardTypes(), bonus.colorOverriding(), bonus.subtypeOverriding(), bonus.landSubtypeOverriding(), bonus.cardTypeOverriding(), bonus.removedKeywords(), bonus.losesAllAbilities(), bonus.losesAllNonManaAbilities(), bonus.grantedSupertypes(), explained.lines(), faceUpExiledWith, faceDownExiledCount, bonus.name(), removedSubtypes, data.regenerationShieldCount(p.getId()), data.lostActivatedAbilities(p.getId()), data.textReplacements(p.getId()));
                    if (p.isBlocking()) {
                        view = view.withBlockingTargets(blockedAttackerPositions(data, p));
                    }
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
                    views.add(withPerpetualColorsManaCostAndSupertypes(data, p,
                            view.withGrantedAbilities(GrantedAbilityViewFactory.render(grantedAbilities, null))));
                }
                battlefields.add(views);
            }
        }
        return new Board(battlefields, Map.copyOf(privateText));
    }

    /**
     * Where the attackers {@code blocker} blocks are on their controller's battlefield right now, as the client finds
     * them. One that has left the battlefield is left out.
     */
    private static List<Integer> blockedAttackerPositions(GameData data, Permanent blocker) {
        List<Integer> positions = new ArrayList<>();
        for (UUID attackerId : blocker.getBlockingTargetIds()) {
            for (List<Permanent> battlefield : data.playerBattlefields.values()) {
                for (int i = 0; i < battlefield.size(); i++) {
                    if (battlefield.get(i).getId().equals(attackerId)) {
                        positions.add(i);
                    }
                }
            }
        }
        return positions;
    }

    /**
     * {@code view} of the face-up permanent {@code permanent} with the colours, mana cost and supertypes its card
     * perpetually has or was given by the choice of a commander's color: the static bonus the view was built from names
     * only the colours effects grant. A supertype an effect removes stays removed.
     */
    private PermanentView withPerpetualColorsManaCostAndSupertypes(GameData data, Permanent permanent, PermanentView view) {
        if (permanent.isFaceDown() || permanent.getOriginalCard() == null) {
            return view;
        }
        UUID cardId = permanent.getOriginalCard().getId();
        boolean manaCostChanged = data.perpetualManaCostIncreases.containsKey(cardId)
                || data.perpetualCardManaCosts.containsKey(cardId);
        Set<CardSupertype> perpetualSupertypes = data.perpetualCardSupertypes.getOrDefault(cardId, Set.of());
        boolean colorsChanged = data.perpetualManaCostIncreases.containsKey(cardId)
                || data.colorsInPlaceOfPrinted(permanent.getCard(), cardId) != null;
        if (!colorsChanged && !manaCostChanged && perpetualSupertypes.isEmpty()) {
            return view;
        }
        CardView.CardViewBuilder card = view.card().toBuilder();
        if (colorsChanged) {
            List<CardColor> colors = gameQueryService.getEffectiveColors(data, permanent).stream().sorted().toList();
            CardColor primary = view.card().color();
            card.colors(colors)
                    .color(primary != null && colors.contains(primary) ? primary : colors.isEmpty() ? null : colors.getFirst());
        }
        if (manaCostChanged) {
            ManaCost cost = data.manaCostOf(permanent);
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
     * {@code view} of {@code card} in its viewer's graveyard with the ways the viewer may cast it now
     * ({@link #withGraveyardCastPermissions}), and, when they may cast it prototyped, the view of it cast that way with
     * its own (CR 719.3a); each way they may cast it face down is listed among its permissions (CR 702.37c).
     * {@code availableRoutes} are the permission ids of the card's graveyard options by face.
     */
    private CardView withGraveyardCasts(GameData data, UUID viewerId, Card card, CardView view,
                                        Map<CastOption.Face, Set<String>> availableRoutes) {
        Set<String> cardRoutes = new HashSet<>();
        availableRoutes.forEach((face, routes) -> {
            if (face != CastOption.Face.PROTOTYPED && face != CastOption.Face.FACE_DOWN) {
                cardRoutes.addAll(routes);
            }
        });
        List<CastPermissionView> faceDownCasts = faceDownGraveyardCasts(data, viewerId, card,
                availableRoutes.getOrDefault(CastOption.Face.FACE_DOWN, Set.of()));
        CardView cardView = withGraveyardCastPermissions(data, viewerId, card, view, cardRoutes,
                !faceDownCasts.isEmpty());
        if (!faceDownCasts.isEmpty()) {
            List<CastPermissionView> casts = new ArrayList<>(
                    cardView.castPermissions() == null ? List.of() : cardView.castPermissions());
            casts.addAll(faceDownCasts);
            cardView = cardView.toBuilder().castPermissions(casts).build();
        }
        Set<String> prototypedRoutes = availableRoutes.getOrDefault(CastOption.Face.PROTOTYPED, Set.of());
        return prototypedRoutes.isEmpty() ? cardView : withPrototyped(card, cardView, prototyped ->
                withGraveyardCastPermissions(data, viewerId, prototyped, inGameCardView(data, prototyped),
                        prototypedRoutes, false));
    }

    /** The ways the viewer may cast {@code card} from their graveyard face down for {3} now, {@code routes} their ids. */
    private List<CastPermissionView> faceDownGraveyardCasts(GameData data, UUID viewerId, Card card,
                                                            Set<String> routes) {
        if (routes.isEmpty()) {
            return List.of();
        }
        Card faceDown = CastingPermissionService.faceDownSpellCharacteristics(card);
        return castingPermissionService.graveyardCastPermissions(data, viewerId, faceDown).stream()
                .filter(permission -> routes.contains(permission.id()))
                .map(permission -> new CastPermissionView(permission.id(), permission.label(), "{3}",
                        permissionParts(data, viewerId, faceDown, permission), false, true))
                .toList();
    }

    /**
     * {@code view} of {@code card} in its viewer's graveyard with the ways the viewer may cast it now, for them to name
     * the one they use (CR 601.2b, 118.9a). A way is listed only when {@link CastLegality#legalCasts} offers its route
     * ({@code availableRoutes}, the permission ids of the card's graveyard options). When more than one permission
     * applies to the card the cast must name one, so the available ones are listed even if only one of them is, each
     * with the costs of it the cast names objects for ({@link CastPermissionView#parts}); when only one applies and it
     * is available, a cast that names none uses it, and its costs are the view's {@link CardView#costParts}, unless
     * {@code listOnlyPermission} has it listed beside other ways to cast the card. Either
     * way, when one of them has the card's mana cost paid, the alternative costs the card may be cast for instead are
     * listed too ({@link CardView#alternativeCosts}), and the costs of the card's own additional and optional costs follow ({@link #withOptionalCostParts}).
     */
    private CardView withGraveyardCastPermissions(GameData data, UUID viewerId, Card card, CardView view,
                                                  Set<String> availableRoutes, boolean listOnlyPermission) {
        List<GraveyardCastPermission> permissions =
                castingPermissionService.graveyardCastPermissions(data, viewerId, card);
        List<GraveyardCastPermission> available = permissions.stream()
                .filter(permission -> availableRoutes.contains(permission.id()))
                .toList();
        // An aftermath card is cast from a graveyard as its aftermath half, with that half's costs (CR 702.127a)
        Card face = card.graveyardCastHalf();
        if (available.isEmpty()) {
            return withOptionalCostParts(data, viewerId, face, Zone.GRAVEYARD, view);
        }
        if (available.stream().anyMatch(permission -> castingPermissionService.graveyardPermissionPaysManaCost(
                data, viewerId, card, permission))) {
            view = withAlternativeCosts(data, viewerId, List.of(card), view,
                    cast -> gameQueryService.graveyardAlternativeCosts(data, viewerId, cast, null));
        }
        if (permissions.size() == 1 && !listOnlyPermission) {
            return withOptionalCostParts(data, viewerId, face, Zone.GRAVEYARD, view.toBuilder()
                    .costParts(permissionParts(data, viewerId, card, permissions.getFirst()))
                    .build());
        }
        return withOptionalCostParts(data, viewerId, face, Zone.GRAVEYARD, view).toBuilder()
                .castPermissions(available.stream()
                        .map(permission -> new CastPermissionView(permission.id(), permission.label(),
                                permission.manaCost(), permissionParts(data, viewerId, card, permission),
                                castingPermissionService.graveyardPermissionPaysManaCost(data, viewerId, card,
                                        permission)))
                        .toList())
                .build();
    }

    /**
     * The ids of the graveyard cast permissions through which {@code viewerId} could cast each card of their own
     * graveyard now, by card id and the face cast: the routes of their graveyard {@link CastOption}s, judged with their mana pool as it
     * is, as {@link GameActionAvailabilityService#getPlayableFlashbackIndices} judges them.
     */
    private Map<UUID, Map<CastOption.Face, Set<String>>> availableGraveyardRoutes(GameData data, UUID viewerId) {
        Map<UUID, Map<CastOption.Face, Set<String>>> routes = new HashMap<>();
        for (CastOption option : actionAvailabilityService.castLegality().legalCasts(data, viewerId, Zone.GRAVEYARD,
                viewerId, data.playerManaPools.get(viewerId), 0)) {
            if (option.route() instanceof CastOption.Route.GraveyardPermission permission) {
                routes.computeIfAbsent(option.cardId(), id -> new EnumMap<>(CastOption.Face.class))
                        .computeIfAbsent(option.face(), face -> new HashSet<>()).add(permission.permissionId());
            }
        }
        return routes;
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
        Map<UUID, Map<CastOption.Face, Set<String>>> availableRoutes = viewerId != null
                ? availableGraveyardRoutes(data, viewerId) : Map.of();
        boolean graveyardAbilitiesLost = gameQueryService.graveyardCardsHaveLostAllAbilities(data);
        for (UUID pid : data.seatingOrder()) {
            List<Card> gy = data.playerGraveyards.get(pid);
            graveyards.add(gy != null
                    ? gy.stream().map(c -> {
                        List<CardSubtype> cardGranted = gameQueryService.computeGrantedSubtypesForOwnedCreatureCard(
                                data, pid, c);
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
                                ? withGraveyardCasts(data, pid, c, view,
                                        availableRoutes.getOrDefault(c.getId(), Map.of())) : view;
                    }).toList()
                    : new ArrayList<>());
        }
        return graveyards;
    }

    List<Integer> getHandSizes(GameData data) {
        List<Integer> sizes = new ArrayList<>();
        for (UUID pid : data.seatingOrder()) {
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
                        .map(c -> withPrototyped(c, withAdventure(gameData, playerId, c, null,
                                withPerpetualCharacteristics(gameData, c, cardViewFactory.create(c, granted, List.of(),
                                        gameQueryService.computeGrantedHandAbilitiesForOwnedCard(
                                                gameData, opponentId, c)))), prototyped -> inGameCardView(gameData, prototyped)))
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
        for (UUID pid : data.seatingOrder()) {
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
        for (UUID pid : data.seatingOrder()) {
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
        for (UUID pid : gameData.seatingOrder()) {
            totals.add(gameData.getLife(pid));
        }
        return totals;
    }

    List<Integer> getPoisonCounters(GameData gameData) {
        List<Integer> counters = new ArrayList<>();
        for (UUID pid : gameData.seatingOrder()) {
            counters.add(gameData.playerPoisonCounters.getOrDefault(pid, 0));
        }
        return counters;
    }

    List<Integer> getEnergyCounters(GameData gameData) {
        List<Integer> counters = new ArrayList<>();
        for (UUID pid : gameData.seatingOrder()) {
            counters.add(gameData.playerEnergyCounters.getOrDefault(pid, 0));
        }
        return counters;
    }

    List<Integer> getRadCounters(GameData gameData) {
        List<Integer> counters = new ArrayList<>();
        for (UUID pid : gameData.seatingOrder()) {
            counters.add(gameData.playerRadCounters.getOrDefault(pid, 0));
        }
        return counters;
    }

    List<Integer> getSpeeds(GameData gameData) {
        List<Integer> speeds = new ArrayList<>();
        for (UUID pid : gameData.seatingOrder()) {
            speeds.add(gameData.playerSpeeds.getOrDefault(pid, 0));
        }
        return speeds;
    }

    /**
     * The cards in exile and outside the game {@code playerId}, holding priority while no choice is pending, may cast,
     * play or activate an ability of now, in {@link CastLegality#exileCandidates}'s order, then the Adventures they may
     * cast from exile (CR 716.3). Which casts and land plays are possible is {@link CastLegality#exileCasts}'s answer;
     * this only dresses each card in what its view shows. A suspended card with an ability it has in exile, and a card
     * no cast is possible for, are listed when one of those abilities could be activated now.
     */
    List<CardView> getPlayableExileCards(GameData gameData, UUID playerId) {
        List<CardView> playable = new ArrayList<>();
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) {
            return playable;
        }
        CastLegality castLegality = actionAvailabilityService.castLegality();
        ManaPool pool = gameData.playerManaPools.get(playerId);
        Map<UUID, List<CastOption.Face>> castFaces = new HashMap<>();
        for (CastOption option : castLegality.exileCasts(gameData, playerId, pool)) {
            castFaces.computeIfAbsent(option.cardId(), id -> new ArrayList<>()).add(option.face());
        }
        List<CardView> adventures = new ArrayList<>();
        for (Card card : castLegality.exileCandidates(gameData, playerId)) {
            List<CastOption.Face> faces = castFaces.getOrDefault(card.getId(), List.of());
            boolean hasExileAbility = !card.getActivatedAbilities(Zone.EXILE).isEmpty();
            if (hasExileAbility && gameData.isSuspended(card.getId())) {
                if (canActivateAnExileAbility(gameData, playerId, card, pool)) {
                    playable.add(inGameCardView(gameData, card));
                }
                continue;
            }
            if (faces.stream().anyMatch(face -> face != CastOption.Face.ADVENTURE)
                    || faces.isEmpty() && hasExileAbility && canActivateAnExileAbility(gameData, playerId, card, pool)) {
                CardView view = exileCardView(gameData, playerId, card);
                playable.add(faces.contains(CastOption.Face.PROTOTYPED) ? withPrototyped(card, view,
                        prototyped -> exileCardView(gameData, playerId, prototyped)) : view);
            }
            if (faces.contains(CastOption.Face.ADVENTURE)) {
                adventures.add(exileAdventureView(gameData, playerId, card));
            }
        }
        playable.addAll(adventures);
        return playable;
    }

    /**
     * The view of the Adventure of the exiled adventurer card {@code card} ({@code castAsAdventure}), with the ways
     * {@code playerId} could pay its "[A] or [B]" additional cost and the counters a permission to cast it removes.
     */
    private CardView exileAdventureView(GameData gameData, UUID playerId, Card card) {
        Card adventure = CastingPermissionService.adventureSpellCharacteristics(card);
        CardView view = withAdditionalCostAlternatives(gameData, playerId, adventure,
                inGameCardView(gameData, adventure).toBuilder().castAsAdventure(true).build());
        int counterCost = castingPermissionService.findAdditionalCounterCostFromSource(
                gameData, playerId, card.getId(), adventure).orElse(0);
        return counterCost == 0 ? view : view.toBuilder().exileCastCounterCost(counterCost).build();
    }

    /**
     * Whether {@code playerId} could activate one of the abilities {@code card} has in exile now, asked with the
     * activation's own checks from the player's mana pool ({@link AbilityActivationPipeline#canActivate}).
     */
    private boolean canActivateAnExileAbility(GameData gameData, UUID playerId, Card card, ManaPool pool) {
        ActivationSource source = new ActivationSource.InExile(card.getId());
        int abilityCount = card.getActivatedAbilities(Zone.EXILE).size();
        for (int i = 0; i < abilityCount; i++) {
            if (abilityActivationPipeline.canActivate(gameData, playerId, source, i, pool)) {
                return true;
            }
        }
        return false;
    }

    private CardView exileCardView(GameData gameData, UUID playerId, Card card) {
        CardView view = withFreeCastOffer(gameData, playerId, card, Zone.EXILE,
                withAdditionalCostAlternatives(gameData, playerId, card, inGameCardView(gameData, card)));
        int counterCost = castingPermissionService.findAdditionalCounterCostFromSource(
                gameData, playerId, card.getId(), card).orElse(0);
        if (castingPermissionService.hasWaterbendCastFromExiledWithSourcePermission(gameData, playerId,
                card.getId(), card)) {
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
     * The top cards of the libraries open to {@code playerId} ({@link CastingPermissionService#findLibraryTopOwners})
     * they, holding priority while no choice is pending, may cast or play now, each tagged with its library's owner:
     * the card itself when it may be cast or played some way, then its Adventure when that may be cast (CR 716.3).
     * Which casts and land plays are possible is {@link CastLegality#libraryTopCastFaces}'s answer; this only dresses
     * each card in what its view shows: a land play the card's own view, a spell the cost choices of the face it may be
     * cast with, its face-down characteristics first.
     */
    List<CardView> getPlayableLibraryTopCards(GameData gameData, UUID playerId) {
        Map<UUID, Map<CastOption.Face, Map.Entry<CastOption, Card>>> castsByLibrary = new LinkedHashMap<>();
        actionAvailabilityService.castLegality().libraryTopCastFaces(gameData, playerId,
                gameData.playerManaPools.get(playerId)).forEach((option, face) -> castsByLibrary
                .computeIfAbsent(option.zoneOwnerId(), id -> new LinkedHashMap<>())
                .putIfAbsent(option.face(), Map.entry(option, face)));
        List<CardView> playable = new ArrayList<>();
        castsByLibrary.forEach((libraryOwnerId, casts) -> {
            Card topCard = gameData.playerDecks.get(libraryOwnerId).getFirst();
            Map.Entry<CastOption, Card> cardCast = casts.containsKey(CastOption.Face.FACE_DOWN)
                    ? casts.get(CastOption.Face.FACE_DOWN)
                    : casts.values().stream().filter(cast -> cast.getKey().face() != CastOption.Face.ADVENTURE)
                    .findFirst().orElse(null);
            if (cardCast != null) {
                CardView view = inGameCardView(gameData, topCard);
                if (!cardCast.getKey().landPlay()) {
                    boolean faceDown = cardCast.getKey().face() == CastOption.Face.FACE_DOWN;
                    boolean onlyPrototyped = cardCast.getKey().face() == CastOption.Face.PROTOTYPED;
                    view = libraryTopSpellView(gameData, playerId, libraryOwnerId,
                            onlyPrototyped ? topCard : cardCast.getValue(),
                            faceDown ? cardCast.getValue() : topCard, view, faceDown);
                }
                if (casts.containsKey(CastOption.Face.PROTOTYPED)) {
                    view = withPrototyped(topCard, view, prototyped -> libraryTopSpellView(gameData, playerId,
                            libraryOwnerId, prototyped, prototyped, inGameCardView(gameData, prototyped), false));
                }
                playable.add(view.toBuilder().libraryOwnerId(libraryOwnerId).build());
            }
            Map.Entry<CastOption, Card> adventureCast = casts.get(CastOption.Face.ADVENTURE);
            if (adventureCast != null) {
                Card adventure = adventureCast.getValue();
                playable.add(libraryTopSpellView(gameData, playerId, libraryOwnerId, adventure, adventure,
                        inGameCardView(gameData, adventure).toBuilder().castAsAdventure(true).build(), false)
                        .toBuilder().libraryOwnerId(libraryOwnerId).build());
            }
        });
        return playable;
    }

    /**
     * {@code view} with the cost choices of {@code viewCard} it offers for a cast of {@code face} from the top of
     * {@code libraryOwnerId}'s library (face down when {@code castFaceDown}): its "[A] or [B]" additional costs, its
     * free cast, the alternative costs a permission to pay its mana cost leaves it (CR 118.9a), the counters and the
     * other costs the permission it is cast through takes when it is cast for mana (or, when its player has several to
     * choose among, each permission with its costs), and its optional costs.
     * {@code viewCard} is the card the view shows: the top card itself, whose view offers each face's cost choices, or
     * its face-down characteristics or Adventure.
     */
    private CardView libraryTopSpellView(GameData gameData, UUID playerId, UUID libraryOwnerId, Card face,
                                         Card viewCard, CardView view, boolean castFaceDown) {
        boolean freeTopPlay = castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId, face);
        boolean canPayLifeAlternative = !castFaceDown && castingPermissionService
                .canCastFromTopOfLibraryByPayingLifeEqualToManaValue(gameData, playerId, face)
                && gameQueryService.canPayLifeForCosts(gameData, playerId, gameData.manaValueOf(face));
        boolean alternativeZeroCost = !castFaceDown && castingCostService.hasAlternativeZeroCostFromBattlefield(
                gameData, playerId, face, Zone.LIBRARY);
        CardView topCardView = withAdditionalCostAlternatives(gameData, playerId, viewCard, view);
        if (!castFaceDown) {
            topCardView = withFreeCastOffer(gameData, playerId, viewCard, Zone.LIBRARY, topCardView);
        }
        if (!castFaceDown && castingPermissionService.canCastFromTopOfLibraryNormally(gameData, playerId, face)) {
            // Only a permission to pay the mana cost leaves the cast another cost to name (CR 118.9a).
            topCardView = withAlternativeCosts(gameData, playerId, castableFaces(viewCard), topCardView,
                    alternativeFace -> libraryTopAlternativeCosts(gameData, playerId, alternativeFace));
        }
        List<CastingPermissionService.TopLibraryCastPermission> permissions = freeTopPlay ? List.of()
                : castingPermissionService.topLibraryCastPermissionChoices(gameData, playerId, face);
        if (permissions.size() > 1) {
            topCardView = topCardView.toBuilder().castPermissions(permissions.stream()
                    .map(permission -> new CastPermissionView(permission.id(), permission.sourceName(), null,
                            costParts(gameData, playerId, face, CastCosts.CastChoices.offering(null,
                                    new CastSource.LibraryTop(libraryOwnerId, permission.id())),
                                    CostKey.Group.PERMISSION), true))
                    .toList()).build();
        } else if (!freeTopPlay && !canPayLifeAlternative && !alternativeZeroCost) {
            int counterCost = castingPermissionService.findAdditionalCounterCostFromTopOfLibrary(
                    gameData, playerId, face).orElse(0);
            if (counterCost > 0) {
                topCardView = topCardView.toBuilder().exileCastCounterCost(counterCost).build();
            }
            topCardView = withSourcePermissionParts(gameData, playerId, face,
                    new CastSource.LibraryTop(libraryOwnerId), topCardView);
        }
        if (!castFaceDown) {
            topCardView = withOptionalCostParts(gameData, playerId, face, Zone.LIBRARY, topCardView);
        }
        return topCardView;
    }

    /** The view of {@code card}, a card in a game, with what it perpetually has. */
    private CardView inGameCardView(GameData gameData, Card card) {
        return withPerpetualCharacteristics(gameData, card, cardViewFactory.create(card));
    }

    /**
     * {@code view} of {@code card} with the colours, mana cost, supertypes, power, toughness, keywords and kicker the
     * card perpetually has, which {@link GameData} keeps apart from the card, and the colour chosen for it as a commander; {@code view} itself for a card with none
     * of them, so an ordinary card's view stays the shared one. A perpetually granted offspring is offered as its
     * kicker, as a printed one is (CR 702.175a), and a further one as a repeatable cost's payment (CR 702.175b).
     */
    public static CardView withPerpetualCharacteristics(GameData gameData, Card card, CardView view) {
        UUID cardId = card.getId();
        boolean incorporated = gameData.perpetualManaCostIncreases.containsKey(cardId);
        boolean colorsChanged = incorporated || gameData.colorsInPlaceOfPrinted(card, cardId) != null;
        boolean manaCostChanged = incorporated || gameData.perpetualCardManaCosts.containsKey(cardId);
        boolean supertypesChanged = gameData.perpetualCardSupertypes.containsKey(cardId);
        // An Adventure or another instant or sorcery face of the card has no power and toughness.
        GameData.PerpetualBasePowerToughness basePowerToughness =
                card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY) ? null
                        : gameData.perpetualCardBasePowerToughness.get(cardId);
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
                            : colors.isEmpty() ? null : colors.getFirst())
                    .colorIdentity(gameData.colorIdentityOf(card).stream().sorted().toList());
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

    /**
     * {@code view} of {@code card} for a place that names a card which may have moved to a hidden zone since (a log line,
     * the source of an ability): {@link #withPerpetualCharacteristics} unless the card is hidden now, whose perpetual
     * changes not every player knows. The color chosen for a commander was revealed (CR 903.4b), so it always shows.
     */
    public static CardView withPublicCharacteristics(GameData gameData, Card card, CardView view) {
        CardView changed = withPerpetualCharacteristics(gameData, card, view);
        UUID cardId = card.getId();
        if (changed == view || !isHiddenNow(gameData, cardId)) {
            return changed;
        }
        CardColor chosen = card.choosesColorAsCommander() ? gameData.commanderColorChoices.get(cardId) : null;
        return chosen == null ? view : view.toBuilder().colors(List.of(chosen)).color(chosen)
                .colorIdentity(gameData.colorIdentityOf(card).stream().sorted().toList()).build();
    }

    /** Whether the card {@code cardId} is in a hand or library, or face down in exile, on the battlefield or on the stack. */
    private static boolean isHiddenNow(GameData gameData, UUID cardId) {
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        return exiled != null && exiled.faceDown()
                || gameData.stack.stream().anyMatch(entry -> entry.isCastFaceDown() && entry.getCard().getId().equals(cardId))
                || gameData.playerBattlefields.values().stream().flatMap(List::stream).anyMatch(permanent ->
                        permanent.isFaceDown() && permanent.getOriginalCard() != null
                                && permanent.getOriginalCard().getId().equals(cardId))
                || Stream.of(gameData.playerHands, gameData.playerDecks).flatMap(zone -> zone.values().stream())
                        .flatMap(List::stream).anyMatch(card -> card.getId().equals(cardId));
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
                .freeCastSources(offeredFaces.stream()
                        .flatMap(face -> SplitCards.castableHalvesOrWhole(faces.get(face)).stream())
                        .flatMap(face -> castingCostService.freeCastSourceChoices(gameData, playerId, face, zone)
                                .stream())
                        .distinct()
                        .map(source -> new CastPermissionView(HandAlternativeCost.freeCastId(source.getId()),
                                source.getCard().getName(), "{0}", List.of()))
                        .toList())
                .build();
    }

    /** Whether a free cast is offered for {@code face} from {@code zone}: see {@link #withFreeCastOffer}. */
    private boolean offersFreeCast(GameData gameData, UUID playerId, Card face, Zone zone) {
        ManaCost manaCost = gameData.manaCostOf(face);
        return manaCost != null && (manaCost.getManaValue() != 0 || manaCost.hasX())
                && SplitCards.castableHalvesOrWhole(face).stream().anyMatch(half -> castingCostService
                .hasAlternativeZeroCostFromBattlefield(gameData, playerId, half, zone))
                && (zone != Zone.EXILE || castingPermissionService.exileCastPaysItsCosts(gameData, playerId,
                face.getId(), face, false));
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
     * {@code view} of {@code card} with, when the card has prototype, the view {@code viewOf} gives the characteristics
     * it is cast with prototyped, whose costs that cast reads (CR 719.3a).
     */
    private static CardView withPrototyped(Card card, CardView view, java.util.function.Function<Card, CardView> viewOf) {
        Card prototyped = PrototypeCast.prototypedCharacteristics(card);
        return prototyped == null ? view : view.toBuilder().prototyped(viewOf.apply(prototyped)).build();
    }

    /**
     * The view of {@code spell}, characteristics of a card {@code playerId} may cast from {@code zone}, with the ways
     * they could pay its "[A] or [B]" additional cost and the free cast it is offered.
     */
    private CardView spellFaceView(GameData gameData, UUID playerId, Card spell, Zone zone) {
        return withFreeCastOffer(gameData, playerId, spell, zone,
                withAdditionalCostAlternatives(gameData, playerId, spell, inGameCardView(gameData, spell)));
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
        CardView view = withAdditionalCostAlternatives(gameData, playerId, adventure, inGameCardView(gameData, adventure));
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
        view = withPrototyped(HandCastCardCharacteristicsService.effectiveCard(gameData, playerId, card,
                gameQueryService), view, prototyped -> withHandAlternativeCosts(gameData, playerId, List.of(prototyped),
                spellFaceView(gameData, playerId, prototyped, Zone.HAND)));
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
                data.seatingOrder(),
                gameLogViewFactory.createAll(data.gameLog, playerId,
                        (card, view) -> withPublicCharacteristics(data, card, view)),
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
     * ({@link ActingSeat#viewSeat}) carry the ways to pay an "[A] or [B]" additional cost, which a cast from the command
     * zone announces like a hand cast does (CR 601.2b); a player another player controls is offered no commander cast
     * and no mission to reveal (CR 724.5).
     */
    private com.github.laxika.magicalvibes.networking.model.CommanderView commanderView(GameData game, UUID playerId) {
        UUID actingPlayerId = ActingSeat.viewSeat(game, playerId);
        Map<UUID, List<CardView>> zones = new java.util.LinkedHashMap<>();
        Map<UUID, List<UUID>> commanders = new java.util.LinkedHashMap<>();
        game.playerCommandZones.forEach((id, cards) -> zones.put(id, cards.stream()
                .map(card -> id.equals(actingPlayerId) && game.isCommander(card.getId())
                        ? withPrototyped(card, withAdventure(game, actingPlayerId, card, Zone.COMMAND,
                                spellFaceView(game, actingPlayerId, card, Zone.COMMAND)),
                                prototyped -> spellFaceView(game, actingPlayerId, prototyped, Zone.COMMAND))
                        : inGameCardView(game, card))
                .toList()));
        game.playerCommanders.forEach((id, cards) -> commanders.put(id, cards.stream().map(Card::getId).toList()));
        // Named only for the commanders put face up into the command zone as the game began (CR 903.6): a card designated
        // later may be face down.
        Map<UUID, String> commanderNames = new java.util.LinkedHashMap<>();
        game.acceptedDecks.values().forEach(deck ->
                deck.commanders().forEach(card -> commanderNames.put(card.getId(), card.getName())));
        Map<UUID, Map<UUID, Integer>> damage = new java.util.LinkedHashMap<>();
        game.commanderDamageReceived.forEach((id, amounts) -> damage.put(id, Map.copyOf(amounts)));
        return new com.github.laxika.magicalvibes.networking.model.CommanderView(game.format, zones, commanders, commanderNames,
                Map.copyOf(game.commanderTaxByCardId), damage,
                actingPlayerId == null ? List.of()
                        : actionAvailabilityService.getPlayableCommanders(game, actingPlayerId).stream().map(Card::getId).toList(),
                actingPlayerId == null ? List.of()
                        : secretMissionService.revealableMissionCardIds(game, actingPlayerId));
    }

    /**
     * The delayed-trigger payments the viewer can make now, for the player they act for ({@link ActingSeat#viewSeat}):
     * a player controlling another player sees that player's payments and the controlled player sees none (CR 724.5).
     * Identical obligations (one Nafs Asp damaging the player twice) collapse into one entry, which
     * stays offered until each has been paid one request at a time. The source and the affected permanent are named as
     * the viewer may see them, so a face-down one is named only to a viewer who may look at it (CR 708.5, 708.6,
     * 724.4).
     */
    List<DelayedTriggerPaymentView> getDelayedTriggerPayments(GameData gameData, UUID playerId) {
        UUID actingPlayerId = ActingSeat.viewSeat(gameData, playerId);
        if (actingPlayerId == null) return List.of();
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
