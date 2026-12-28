package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.GraveyardTargets;
import com.github.laxika.magicalvibes.service.target.GraveyardTargetGroups;
import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.*;
import com.github.laxika.magicalvibes.model.effect.*;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.HandCastCardCharacteristicsService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.service.spell.FreeCastChecks;
import com.github.laxika.magicalvibes.service.spell.SplitCards;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Whether a player may cast a spell (CR 601.3) or play a land, asked the same way by what availability offers and by
 * the cast itself.
 *
 * <p>{@link #check} is what every cast asks before it announces anything: the zone the spell is cast from must let it
 * be cast from there, no rule or effect may prohibit it ({@link #checkMayBeginCast},
 * {@link CastingPermissionService#checkSpellProhibitions}) and now must be a time it may be cast ({@link
 * #checkTiming}). Its targets and its costs are judged by the cast with what it announces.
 *
 * <p>Availability asks more, as it has no announced choices: that some legal set of targets exists
 * ({@link #targetsAvailable}, CR 601.2c) and that some way of paying for the spell is affordable from a given pool
 * ({@link #affordable}, CR 601.2f-h); a land face is judged by
 * {@link LandPlayLegality}. {@link #legalCasts} lists every way a player could cast a card or play a land from a hand
 * (their own, or another player's under Sen Triplets), from the command zone, from their graveyard, where each
 * permission a card may be cast through is its own route with its own cost, or from exile and outside the game,
 * through the permissions that let a card be cast or played from there ({@link #exileCasts}), or from the top of a
 * library a permission opens ({@link #libraryTopCasts}), and
 * {@link #cardAvailable} answers the same question for a single card in a hand or the command zone, so the two always
 * agree.
 *
 * <p>Nothing here changes the game. The zone a card would be cast from, which the commander tax, zone-bound cost changes
 * and restricted mana ask about, is passed to every cost question.
 */
@Service
@RequiredArgsConstructor
public class CastLegality {

    private static final GameText CAST_ONLY_FROM_GRAVEYARD = GameText.plain("Card cannot be cast from hand");
    private static final GameText HAND_CASTS_RESTRICTED = GameText.plain("Card is not playable");
    private static final GameText CANT_CAST_DURING_RESOLUTION =
            GameText.plain("Card is not playable: you can't cast spells now");
    private static final GameText GRAVEYARD_TIMING =
            GameText.plain("Cannot cast sorcery-speed spell from a graveyard now");
    private static final GameText EXILE_TIMING = GameText.plain("Cannot cast sorcery-speed spell from exile now");

    private final CastingPermissionService castingPermissionService;
    private final GameQueryService gameQueryService;
    private final ValidTargetService validTargetService;
    private final CastingCostService castingCostService;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ManaSpendRules manaSpendRules;
    private final LandPlayLegality landPlayLegality;
    private final CastCosts castCosts;
    private final FreeCastChecks freeCastChecks;
    private final GraveyardTargetGroups graveyardTargetGroups;

    /**
     * Why {@code candidate} can't begin to be cast now, or empty when it may: a card cast only from a graveyard
     * cast from elsewhere, a restriction on casting spells from the hand cast from
     * ({@link CastingPermissionService#isSpellCastingFromHandRestricted(GameData, UUID, boolean)}), a prohibition on
     * the spell ({@link CastingPermissionService#checkSpellProhibitions}), or, for a cast an effect makes while it
     * resolves, a lock on its caster casting spells then ({@link
     * CastingPermissionService#canCastDuringResolution(GameData, UUID)}).
     */
    private Optional<GameText> checkMayBeginCast(GameData gameData, CastCandidate candidate) {
        if (candidate.face().isCastOnlyFromGraveyard() && candidate.zone() != Zone.GRAVEYARD) {
            return Optional.of(CAST_ONLY_FROM_GRAVEYARD);
        }
        if (candidate.zone() == Zone.HAND && castingPermissionService.isSpellCastingFromHandRestricted(
                gameData, candidate.playerId(), !candidate.fromAnotherPlayersHand())) {
            return Optional.of(HAND_CASTS_RESTRICTED);
        }
        Optional<GameText> prohibition = castingPermissionService.checkSpellProhibitions(gameData,
                candidate.playerId(), candidate.face());
        if (prohibition.isPresent()) {
            return prohibition;
        }
        return candidate.duringResolution()
                && !castingPermissionService.canCastDuringResolution(gameData, candidate.playerId())
                ? Optional.of(CANT_CAST_DURING_RESOLUTION) : Optional.empty();
    }

    /**
     * Why now isn't a time {@code candidate}, with {@code xValue} chosen, may be cast, or empty when it is: its
     * own "cast this spell only ..." restriction, which holds whatever lets it be cast (CR 601.3), the timing its card
     * type sets (CR 117.1a, 307.1) or a permission to cast it as though it had flash, and its own cast condition. A cast
     * an effect makes while it resolves, the card Word of Command has its player cast, and a cast through a graveyard
     * permission's sneak meet no timing of their card type (CR 608.2g, 702.190a); a cast from the top of a library
     * may be cast as though it had flash when the permission that lets it says so.
     */
    private Optional<GameText> checkTiming(GameData gameData, CastCandidate candidate, int xValue) {
        UUID playerId = candidate.playerId();
        Card face = candidate.face();
        if (!castingPermissionService.canCastWithSpellTimingRestriction(gameData, playerId, face)) {
            return Optional.of(HAND_CASTS_RESTRICTED);
        }
        if (!typeTimingAllows(gameData, candidate, xValue)) {
            return Optional.of(switch (candidate.zone()) {
                case GRAVEYARD -> GRAVEYARD_TIMING;
                case EXILE -> EXILE_TIMING;
                default -> HAND_CASTS_RESTRICTED;
            });
        }
        if (!castingPermissionService.canCastWithCastCondition(gameData, playerId, face)) {
            return Optional.of(HAND_CASTS_RESTRICTED);
        }
        return Optional.empty();
    }

    /**
     * Whether the timing {@code candidate}'s card type sets, or a permission to cast it as though it had flash, lets it
     * be cast now with {@code xValue} chosen, unless what casts it ignores that timing ({@link #checkTiming}).
     */
    private boolean typeTimingAllows(GameData gameData, CastCandidate candidate, int xValue) {
        UUID playerId = candidate.playerId();
        Card face = candidate.face();
        if (candidate.duringResolution() || castByWordOfCommand(gameData, playerId, face)
                || candidate.source() instanceof CastSource.Graveyard graveyard
                && graveyard.permissionKind() == GraveyardCastPermission.Kind.FILTERED_PERMISSION
                && graveyard.grant() instanceof CastSpellsFromGraveyardPermission permission && permission.sneak()) {
            return true;
        }
        boolean activePlayer = playerId.equals(gameData.activePlayerId);
        boolean mainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        return candidate.source() instanceof CastSource.LibraryTop
                ? castingPermissionService.canCastWithTimingFromLibraryTop(gameData, playerId, face, activePlayer,
                mainPhase, gameData.stack.isEmpty(), xValue)
                : castingPermissionService.canCastWithTiming(gameData, playerId, face, activePlayer, mainPhase,
                gameData.stack.isEmpty(), xValue);
    }

    /**
     * Whether {@code card} is the card Word of Command has {@code playerId} cast while it resolves, ignoring its timing
     * (CR 608.2g).
     */
    private static boolean castByWordOfCommand(GameData gameData, UUID playerId, Card card) {
        return gameData.wordOfCommandCastingCard && playerId.equals(gameData.wordOfCommandControlledPlayerId)
                && card.getId().equals(gameData.wordOfCommandCardId);
    }

    /**
     * Why {@code candidate} can't begin to be cast now, or empty when it may: what {@link #checkMayBeginCast} refuses,
     * then what {@link #checkTiming} refuses with {@code xValue} chosen. The cast asks it before it announces anything;
     * its targets and costs are judged by the cast with what it announces.
     */
    public Optional<GameText> check(GameData gameData, CastCandidate candidate, int xValue) {
        return gameQueryService.withQueryScope(gameData, () -> checkMayBeginCast(gameData, candidate)
                .or(() -> checkTiming(gameData, candidate, xValue)));
    }

    /**
     * Every way {@code playerId}, holding priority while no choice is pending, could cast a card or play a land right
     * now with {@code pool} paying for it: from their own hand, from their command zone, from their graveyard, from
     * exile and outside the game ({@link #exileCasts}), from the top of each library open to them
     * ({@link #libraryTopCasts}) and from the hand of the player Sen Triplets lets them play from. Empty for a player
     * who can't act now.
     */
    public List<CastOption> legalCasts(GameData gameData, UUID playerId, ManaPool pool) {
        return gameQueryService.withQueryScope(gameData, () -> {
            List<CastOption> options = new ArrayList<>(legalCasts(gameData, playerId, Zone.HAND, playerId, pool, 0));
            options.addAll(legalCasts(gameData, playerId, Zone.COMMAND, playerId, pool, 0));
            options.addAll(legalCasts(gameData, playerId, Zone.GRAVEYARD, playerId, pool, 0));
            options.addAll(exileCasts(gameData, playerId, pool));
            options.addAll(libraryTopCasts(gameData, playerId, pool));
            UUID handOwnerId = gameData.handPlayableBy(playerId);
            if (gameData.canPlayFromHandOf(playerId, handOwnerId)) {
                options.addAll(legalCasts(gameData, playerId, Zone.HAND, handOwnerId, pool, 0));
            }
            return options;
        });
    }

    /**
     * Every way {@code playerId} could cast a card or play a land right now with {@code pool} paying for it from
     * their graveyard, from exile and outside the game ({@link #exileCasts}), and from the top of each library open to
     * them ({@link #libraryTopCasts}) whose top card they can see
     * ({@link CastingPermissionService#libraryTopsVisibleTo}): a player who may cast a card they can't see doesn't
     * know what they would cast, so it isn't listed for one who plans ahead.
     */
    public List<CastOption> visibleZoneCasts(GameData gameData, UUID playerId, ManaPool pool) {
        return gameQueryService.withQueryScope(gameData, () -> {
            List<CastOption> options = new ArrayList<>(legalCasts(gameData, playerId, Zone.GRAVEYARD, playerId, pool, 0));
            options.addAll(exileCasts(gameData, playerId, pool));
            List<CastOption> libraryTops = libraryTopCasts(gameData, playerId, pool);
            if (!libraryTops.isEmpty()) {
                Set<UUID> visible = castingPermissionService.libraryTopsVisibleTo(gameData, playerId);
                libraryTops.stream().filter(option -> visible.contains(option.zoneOwnerId())).forEach(options::add);
            }
            return options;
        });
    }

    /**
     * Every way {@code playerId}, holding priority while no choice is pending, could cast a card or play a land from
     * {@code zoneOwnerId}'s {@code zone} (a hand, the command zone, where only commanders that may be cast from it
     * are listed, or their own graveyard, {@link #graveyardCasts}) right now with {@code pool} paying for it,
     * counting {@code extraConvokeMana} creatures or artifacts the cast taps for convoke or improvise when positive (a
     * hand or the command zone; a graveyard counts none). A card in a hand is judged by the characteristics a static
     * effect has it cast with or, failing that, as printed, and by the second Adventure one grants it. A card whose
     * "discard a card" additional cost has no other card to discard isn't listed, unless the cost's alternative is
     * payable (CR 601.2b).
     */
    public List<CastOption> legalCasts(GameData gameData, UUID playerId, Zone zone, UUID zoneOwnerId, ManaPool pool,
                                       int extraConvokeMana) {
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) {
            return List.of();
        }
        if (zone == Zone.GRAVEYARD) {
            return playerId.equals(zoneOwnerId)
                    ? gameQueryService.withQueryScope(gameData, () -> graveyardCasts(gameData, playerId, pool))
                    : List.of();
        }
        List<Card> cards = zone == Zone.HAND ? gameData.playerHands.get(zoneOwnerId)
                : zone == Zone.COMMAND && playerId.equals(zoneOwnerId) ? gameData.playerCommandZones.get(playerId)
                : null;
        if (cards == null) {
            return List.of();
        }
        return gameQueryService.withQueryScope(gameData, () -> {
            SpellPlayabilityContext ctx = buildSpellPlayabilityContext(gameData, playerId);
            List<CastOption> options = new ArrayList<>();
            for (int i = 0; i < cards.size(); i++) {
                Card card = cards.get(i);
                if (zone == Zone.COMMAND && (!gameData.isCommander(card.getId()) || card.hasType(CardType.LAND)
                        || !gameQueryService.canCastSpellFromZone(gameData, card, Zone.COMMAND, playerId))) {
                    continue;
                }
                int index = i;
                CastCandidate candidate = new CastCandidate(playerId, card, zone, zoneOwnerId);
                waysFromItsZone(gameData, candidate, true, pool, extraConvokeMana, 0, ctx).forEach((face, way) -> options.add(new CastOption(zone,
                        zoneOwnerId, card.getId(), index, face, CastOption.Route.ZONE_CAST,
                        way == Way.PLAY_LAND)));
            }
            return options;
        });
    }

    /**
     * Whether {@code candidate}'s card could be cast or played some way now from its zone with {@code pool} paying
     * for it and {@code additionalGenericCost} more generic mana, exactly as {@link #legalCasts} would list it: any of
     * its faces, the characteristics a static effect has a card in that hand cast with or its printed ones, the second
     * Adventure one grants a card in its caster's own hand, and the "discard a card" additional cost. Whose turn it is
     * and who holds priority aren't asked, so a caller may judge a hypothetical pool.
     */
    public boolean cardAvailable(GameData gameData, CastCandidate candidate, ManaPool pool,
                                 int additionalGenericCost) {
        return gameQueryService.withQueryScope(gameData, () -> !waysFromItsZone(gameData, candidate,
                isInItsHand(gameData, candidate), pool, 0, additionalGenericCost,
                buildSpellPlayabilityContext(gameData, candidate.playerId())).isEmpty());
    }

    /**
     * Whether {@code candidate}'s card exactly as given could be cast or played some way now: any of its faces, but
     * not the characteristics a static effect would have it cast with, nor the "discard a card" additional cost. The
     * cast asks it to choose between a card's printed characteristics and those it is cast "as though" it had.
     */
    public boolean availableAsPrinted(GameData gameData, CastCandidate candidate, ManaPool pool,
                                      int additionalGenericCost) {
        return gameQueryService.withQueryScope(gameData, () -> !waysOfCard(gameData, candidate, pool, 0,
                additionalGenericCost, buildSpellPlayabilityContext(gameData, candidate.playerId())).isEmpty());
    }

    /**
     * Whether {@code candidate}, one face exactly as given, could be cast as a spell now with {@code pool} paying for
     * it, for its mana cost or an alternative one: nothing prohibits it, a legal set of targets exists and its costs
     * can be paid (CR 601.3, 712.8c). None of the card's other faces is judged.
     */
    public boolean faceCastable(GameData gameData, CastCandidate candidate, ManaPool pool) {
        return gameQueryService.withQueryScope(gameData, () -> faceWay(gameData, candidate, pool, 0, 0,
                buildSpellPlayabilityContext(gameData, candidate.playerId())) == Way.CAST);
    }

    /** Whether {@code candidate}'s land could be played now, once its mana cost, which hardly any land has, is paid. */
    public boolean landPlayable(GameData gameData, CastCandidate candidate) {
        return gameQueryService.withQueryScope(gameData,
                () -> landPlayLegality.checkBesidesManaCost(gameData, candidate).isEmpty());
    }

    /**
     * Whether {@code candidate}'s card, a land card with morph or disguise in a hand, could be cast face down now with
     * {@code pool} paying for it (CR 702.37c). Its face-up characteristics can't be cast as a spell (CR 305.9).
     */
    public boolean landCastableFaceDown(GameData gameData, CastCandidate candidate, ManaPool pool) {
        return candidate.face().getMorphCost() != null && gameQueryService.withQueryScope(gameData,
                () -> castableAsSpell(gameData, candidate, pool, 0, 0,
                        buildSpellPlayabilityContext(gameData, candidate.playerId())));
    }

    /**
     * Whether a cast of {@code card} that names no face is cast as its {@code face}: the front face, or the back face
     * of a modal double-faced card whose spell chooses it by a mode ({@link CastAnnouncer#selectsFace}). An Adventure,
     * an Omen, a prototype, a face-down cast and any other back face have to be named.
     */
    public static boolean isCastAsItself(Card card, CastOption.Face face) {
        return face == CastOption.Face.FRONT || face == CastOption.Face.BACK && CastAnnouncer.selectsFace(card);
    }

    /**
     * {@link #cardAvailable} for a cast of {@code candidate}'s card that names no face ({@link #isCastAsItself}),
     * whatever cost it pays. A back face chosen by a mode may be a land, which that cast plays.
     */
    public boolean castableAsItself(GameData gameData, CastCandidate candidate, ManaPool pool,
                                    int additionalGenericCost) {
        return castableAsItself(gameData, candidate, pool, additionalGenericCost, true);
    }

    /** {@link #castableAsItself} by a cast that names no alternative cost either (CR 601.2b, 118.9a). */
    public boolean castableNamingNoCost(GameData gameData, CastCandidate candidate, ManaPool pool,
                                        int additionalGenericCost) {
        return castableAsItself(gameData, candidate, pool, additionalGenericCost, false);
    }

    private boolean castableAsItself(GameData gameData, CastCandidate candidate, ManaPool pool,
                                     int additionalGenericCost, boolean namedCosts) {
        return gameQueryService.withQueryScope(gameData, () -> waysFromItsZone(gameData, candidate,
                isInItsHand(gameData, candidate), pool, 0, additionalGenericCost,
                buildSpellPlayabilityContext(gameData, candidate.playerId(), namedCosts)).keySet().stream()
                .anyMatch(face -> isCastAsItself(candidate.face(), face)));
    }

    /** How a face may be used now: not at all, cast as a spell, or played as a land. */
    private enum Way { NONE, CAST, PLAY_LAND }

    /**
     * Per-player values shared by every card's availability check; computed once per scan. {@code namedCosts}: whether
     * the alternative costs a cast has to announce count as ways of paying.
     */
    private record SpellPlayabilityContext(boolean isActivePlayer, boolean isMainPhase, boolean stackEmpty,
                                           Set<String> forbiddenCardNames,
                                           CastingCostService.CostModifierSnapshot costSnapshot,
                                           List<Permanent> battlefield, boolean namedCosts) {
    }

    private SpellPlayabilityContext buildSpellPlayabilityContext(GameData gameData, UUID playerId) {
        return buildSpellPlayabilityContext(gameData, playerId, true);
    }

    private SpellPlayabilityContext buildSpellPlayabilityContext(GameData gameData, UUID playerId,
                                                                 boolean namedCosts) {
        if (gameData.wordOfCommandCastingCard && playerId.equals(gameData.wordOfCommandControlledPlayerId)) {
            // The chosen card is played during Word of Command's resolution, ignoring timing (CR 608.2g).
            return new SpellPlayabilityContext(
                    true, true, true,
                    castingPermissionService.getForbiddenCardNames(gameData, playerId),
                    castingCostService.buildCostModifierSnapshot(gameData, playerId),
                    gameData.playerBattlefields.get(playerId), namedCosts);
        }
        return new SpellPlayabilityContext(
                playerId.equals(gameData.activePlayerId),
                gameData.currentStep == TurnStep.PRECOMBAT_MAIN || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN,
                gameData.stack.isEmpty(),
                castingPermissionService.getForbiddenCardNames(gameData, playerId),
                castingCostService.buildCostModifierSnapshot(gameData, playerId),
                gameData.playerBattlefields.get(playerId), namedCosts);
    }

    /** Whether {@code candidate}'s card is in the hand it is cast from. */
    private static boolean isInItsHand(GameData gameData, CastCandidate candidate) {
        return candidate.zone() == Zone.HAND && gameData.playerHands.getOrDefault(candidate.zoneOwnerId(), List.of())
                .stream().anyMatch(handCard -> handCard.getId().equals(candidate.face().getId()));
    }

    /**
     * The ways {@code candidate}'s card may be used from its zone. A card in the hand it is cast from
     * ({@code inItsHand}) is judged by the characteristics a static effect has it cast with or, failing those, as
     * printed, and a card in its caster's own hand also by the second Adventure a static effect grants it (CR 716.3,
     * 716.3a). None when its "discard a card" additional cost has no other card to discard and the cost's alternative
     * isn't payable (CR 601.2b): the spell can't be its own discard.
     */
    private Map<CastOption.Face, Way> waysFromItsZone(GameData gameData, CastCandidate candidate, boolean inItsHand,
                                                      ManaPool pool, int extraConvokeMana, int additionalGenericCost,
                                                      SpellPlayabilityContext ctx) {
        UUID playerId = candidate.playerId();
        Card card = candidate.face();
        Card effective = inItsHand
                ? HandCastCardCharacteristicsService.effectiveCard(gameData, playerId, card, gameQueryService) : card;
        Map<CastOption.Face, Way> ways = waysOfCard(gameData, candidate.withFace(effective), pool, extraConvokeMana,
                additionalGenericCost, ctx);
        if (effective != card) {
            waysOfCard(gameData, candidate, pool, extraConvokeMana, additionalGenericCost, ctx)
                    .forEach(ways::putIfAbsent);
        }
        if (inItsHand && !candidate.fromAnotherPlayersHand()) {
            Card granted = HandCastCardCharacteristicsService.effectiveCardWithSecondGrantedAdventure(
                    gameData, playerId, card, gameQueryService);
            if (granted != null && granted.getBackFaceCard() != null
                    && !waysOfCard(gameData, candidate.withFace(granted.getBackFaceCard()), pool, extraConvokeMana,
                    additionalGenericCost, ctx).isEmpty()) {
                ways.put(CastOption.Face.SECOND_ADVENTURE, Way.CAST);
            }
        }
        if (!ways.isEmpty() && !discardCostPayable(gameData, playerId, effective, pool, candidate.zone())) {
            return Map.of();
        }
        return ways;
    }

    /**
     * Whether {@code card}'s "discard a card" additional cost, if it has one, has another card to discard or an
     * alternative that is payable (Lightning Axe's mana) (CR 601.2b).
     */
    private boolean discardCostPayable(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                       Zone sourceZone) {
        List<Integer> discardable = castingCostService.validDiscardCostIndices(gameData, playerId, card);
        return discardable == null || !discardable.isEmpty()
                || castingCostService.canPayAdditionalSpellCosts(gameData, playerId, card, pool, sourceZone);
    }

    /**
     * The ways {@code candidate}'s card exactly as given may be used now: its front face, a modal double-faced card's
     * back face judged under the card's identity, so what the card perpetually has applies to it too (CR 712.8c), an
     * Adventure or Omen judged by its own characteristics (CR 716.3a), and the card prototyped, judged by its prototype
     * characteristics (CR 719.3a). An aftermath card, whose second half is cast only from a graveyard (CR 702.127a), is
     * judged as its first half alone (CR 709.3a). A planar card is never cast.
     */
    private Map<CastOption.Face, Way> waysOfCard(GameData gameData, CastCandidate candidate, ManaPool pool,
                                                 int extraConvokeMana, int additionalGenericCost,
                                                 SpellPlayabilityContext ctx) {
        Map<CastOption.Face, Way> ways = new EnumMap<>(CastOption.Face.class);
        Card card = candidate.face();
        if (card.isAftermathSplitCard()) {
            addFaceWays(gameData, candidate.withFace(SplitCards.castableHalves(card).getFirst()),
                    CastOption.Face.FRONT, pool, extraConvokeMana, additionalGenericCost, ctx, ways);
            return ways;
        }
        addFaceWays(gameData, candidate, CastOption.Face.FRONT, pool, extraConvokeMana, additionalGenericCost, ctx,
                ways);
        if (card.isModalDoubleFaced() && card.getBackFaceCard() != null) {
            addFaceWays(gameData, candidate.withFace(card.createRuntimeCopyWithFace(card.getBackFaceCard())),
                    CastOption.Face.BACK, pool, extraConvokeMana, additionalGenericCost, ctx, ways);
        }
        Card prototyped = PrototypeCast.prototypedCharacteristics(card);
        if (prototyped != null) {
            addFaceWays(gameData, candidate.withFace(prototyped), CastOption.Face.PROTOTYPED, pool, extraConvokeMana,
                    additionalGenericCost, ctx, ways);
        }
        return ways;
    }

    private void addFaceWays(GameData gameData, CastCandidate candidate, CastOption.Face face, ManaPool pool,
                             int extraConvokeMana, int additionalGenericCost, SpellPlayabilityContext ctx,
                             Map<CastOption.Face, Way> ways) {
        Card card = candidate.face();
        if (isPlanar(card)) {
            return;
        }
        Card spellFace = adventureOrOmenFace(card);
        if (spellFace != null && !waysOfCard(gameData, candidate.withFace(spellFace), pool, extraConvokeMana,
                additionalGenericCost, ctx).isEmpty()) {
            ways.putIfAbsent(card.getCastingOption(OmenCast.class).isPresent()
                    ? CastOption.Face.OMEN : CastOption.Face.ADVENTURE, Way.CAST);
        }
        Way way = faceWay(gameData, candidate, pool, extraConvokeMana, additionalGenericCost, ctx);
        if (way != Way.NONE) {
            ways.putIfAbsent(face, way);
        }
    }

    private static boolean isPlanar(Card card) {
        return card.getType() != null && card.getType().isPlanar();
    }

    /** The Adventure or Omen {@code card} may be cast as, or {@code null}. */
    private static Card adventureOrOmenFace(Card card) {
        return card.hasInsetSpell() ? card.getBackFaceCard() : null;
    }

    /**
     * How {@code candidate}, one face exactly as given, may be used now: a land face played as a land
     * ({@link LandPlayLegality}) or cast face down for its morph cost, a spell face cast when it may be cast now, some
     * legal set of targets exists, and its additional costs that need graveyard cards, or
     * that mana may pay instead, can be paid.
     */
    private Way faceWay(GameData gameData, CastCandidate candidate, ManaPool pool, int extraConvokeMana,
                        int additionalGenericCost, SpellPlayabilityContext ctx) {
        Card card = candidate.face();
        if (isPlanar(card)) {
            return Way.NONE;
        }
        if (card.hasType(CardType.LAND)) {
            if (landPlayLegality.check(gameData, candidate, pool).isEmpty()) {
                return Way.PLAY_LAND;
            }
            // A land can't be cast as a spell (CR 305.9) but face down, when it isn't a land (CR 702.37c). The
            // 601.2c/601.2b filters below never apply to that.
            return card.getMorphCost() != null
                    && castableAsSpell(gameData, candidate, pool, extraConvokeMana, additionalGenericCost, ctx)
                    ? Way.CAST : Way.NONE;
        }
        return castableAsSpell(gameData, candidate, pool, extraConvokeMana, additionalGenericCost, ctx)
                && targetsAvailable(gameData, candidate, pool, additionalGenericCost, ctx.namedCosts())
                && additionalCostsPayable(gameData, candidate, pool, extraConvokeMana == 0, ctx.namedCosts())
                ? Way.CAST : Way.NONE;
    }

    private boolean targetsAvailable(GameData gameData, CastCandidate candidate, ManaPool pool,
                                     int additionalGenericCost, boolean namedCosts) {
        UUID playerId = candidate.playerId();
        Card card = candidate.face();
        if (CastAnnouncer.selectsFace(card)) {
            return freeCastChecks.frontFaceHasLegalTargets(gameData, playerId, card, candidate.zone());
        }
        ManaSpendContext spendContext = spellContext(gameData, playerId, pool, card, candidate.zone());
        // MTG rule 601.2c: a spell can't be cast unless a legal set of targets can be chosen for it.
        // Spells whose declared targets are all optional ("up to one/N target …") can always be
        // cast by choosing zero targets, even if no legal target exists (e.g. Stress Dream).
        List<CardEffect> targetingSpellEffects = EffectResolution.resolveEffects(
                card.getCastingCostsAndSpellEffects(), false, null);
        boolean needsSpellCastTarget = EffectResolution.needsSpellCastTarget(
                targetingSpellEffects, card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
        Integer maxXValue = maxAnnounceableX(gameData, card, pool, spendContext);
        if (card.getFlashCastTargetPredicate() != null
                && !castingPermissionService.sorceryTimingAvailable(gameData, playerId)
                && !hasValidFlashCastTarget(gameData, card, playerId, maxXValue)) {
            return false;
        }
        ChooseOneEffect modal = castersModal(card);
        if (modal != null) {
            String printedMana = gameData.baseManaCostOf(card);
            String paidMana = printedMana == null ? "" : printedMana;
            return freeCastChecks.hasLegalModes(gameData, playerId, card, modal, false, candidate.zone(), paidMana)
                    || canAffordKickerCost(gameData, candidate, pool, additionalGenericCost)
                    && freeCastChecks.hasLegalModes(gameData, playerId, card, modal, true, candidate.zone(), paidMana);
        }
        boolean externalXCanBeZero = maxXValue == null
                && card.hasXScaledTargets()
                && card.getEffectiveMinTargets(0) == 0;
        boolean allTargetsOptional = EffectResolution.declaresOnlyOptionalTargets(targetingSpellEffects)
                || !card.getTargetGroups().isEmpty()
                && (card.getMinTargets() == 0
                || maxXValue != null && card.getEffectiveMinTargets(maxXValue) == 0
                || externalXCanBeZero);
        if (!allTargetsOptional && needsSpellCastTarget) {
            boolean hasValidTarget = validTargetService.hasValidTargetsForSpell(
                    gameData, card, playerId, maxXValue);
            if (!hasValidTarget && canAffordKickerCost(gameData, candidate, pool, additionalGenericCost)) {
                int kickerXValue = maxXValue != null ? maxXValue : 0;
                hasValidTarget = card.getEffectiveMinTargets(kickerXValue, true) == 0
                        || validTargetService.hasValidTargetsForSpell(
                        gameData, card, playerId, maxXValue, true);
            }
            if (!hasValidTarget
                    && !(namedCosts && alternativeCostHasTarget(gameData, candidate, pool, maxXValue))) {
                return false;
            }
        }

        // MTG rule 601.2c: "two target creature cards in your graveyard" can't be cast without two there to target.
        return graveyardTargetGroups.refusal(gameData,
                GraveyardTargets.of(card, playerId, targetingSpellEffects, 0, null)).isEmpty();
    }

    /**
     * Whether the spell could pay its printed alternative cost from {@code pool} and has a legal target when it does: a
     * cleave cost removes text that restricts the target (CR 702.148a), and it is chosen before the targets are
     * (CR 601.2b, 601.2c). A card in a graveyard is cast from there for the cost its permission names.
     */
    private boolean alternativeCostHasTarget(GameData gameData, CastCandidate candidate, ManaPool pool,
                                             Integer maxXValue) {
        Card card = candidate.face();
        AlternateHandCast alternative = card.getCastingOption(AlternateHandCast.class).orElse(null);
        return alternative != null && alternative.alternateTargetFilter() != null
                && candidate.zone() != Zone.GRAVEYARD
                && castingCostService.canPayAlternateHandCast(gameData, candidate.playerId(), card, pool,
                candidate.zone())
                && validTargetService.hasValidTargetsForSpell(gameData, alternative.withAlternateTargets(card),
                candidate.playerId(), maxXValue);
    }

    /**
     * Whether {@code candidate}'s additional costs that need cards in its caster's graveyard, and those its caster may
     * pay mana for instead ("[A] or pay {N}"), can be paid (CR 601.2b).
     */
    private boolean additionalCostsPayable(GameData gameData, CastCandidate candidate, ManaPool pool,
                                           boolean manaCostFromPool, boolean namedCosts) {
        UUID playerId = candidate.playerId();
        Card card = candidate.face();
        // MTG rule 601.2b: can't cast if additional cost requiring N graveyard cards can't be paid
        ExileCardsFromGraveyardCost exileCost = card.getCastingCosts().stream()
                .filter(ExileCardsFromGraveyardCost.class::isInstance)
                .map(ExileCardsFromGraveyardCost.class::cast)
                .filter(ExileCardsFromGraveyardCost::exactFromYourGraveyard)
                .findFirst().orElse(null);
        if (exileCost != null && !exileCost.onlyFromGraveyard()) {
            List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
            long matchingCount = graveyard.stream()
                    .filter(c -> (exileCost.requiredType() == null
                            || gameQueryService.cardHasType(c, exileCost.requiredType(), gameData))
                            && (exileCost.predicate() == null
                            || predicateEvaluationService.matchesCardPredicate(c, exileCost.predicate(), null, gameData)))
                    .count();
            if (matchingCount < exileCost.count()) {
                return false;
            }
        }

        return card.getCastingCosts().stream().allMatch(cost ->
                payableWithMana(gameData, candidate, cost, pool, manaCostFromPool, namedCosts));
    }

    /**
     * Whether {@code cost}, when mana may pay it instead of what else it asks ("[A] or pay {N}", "behold a [subtype] or
     * pay {N}"), can be paid either way, the mana together with the spell's mana cost from {@code pool} (CR 118.3,
     * 601.2f); any other cost counts as payable. A spell whose mana cost isn't all paid from the pool ({@code
     * manaCostFromPool}), or, when {@code namedCosts}, that an alternative cost may be paid for, is judged as it is cast.
     */
    private boolean payableWithMana(GameData gameData, CastCandidate candidate, CostEffect cost, ManaPool pool,
                                    boolean manaCostFromPool, boolean namedCosts) {
        UUID playerId = candidate.playerId();
        Card card = candidate.face();
        PayManaCost mana = switch (cost) {
            case AnyOfCost anyOf when !anyOf.isLifeOrMana() -> anyOf.alternatives().stream()
                    .filter(PayManaCost.class::isInstance).map(PayManaCost.class::cast).findFirst().orElse(null);
            case BeholdCost behold when behold.alternativeManaCost() != null ->
                    new PayManaCost(behold.alternativeManaCost());
            default -> null;
        };
        if (mana == null || !manaCostFromPool
                || castingCostService.canPayManaAlternative(gameData, playerId, card, mana, pool, candidate.zone())) {
            return true;
        }
        boolean payableOtherwise = cost instanceof AnyOfCost anyOf
                ? anyOf.alternatives().stream().filter(side -> !(side instanceof PayManaCost))
                .anyMatch(side -> castingCostService.canPayAdditionalSpellCost(gameData, playerId, card, side))
                : castingCostService.canPayAdditionalSpellCost(gameData, playerId, card, cost);
        return payableOtherwise
                || castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, card, candidate.zone())
                || namedCosts && !gameQueryService.handAlternativeCosts(gameData, playerId, card, null,
                candidate.zone()).isEmpty();
    }

    /** {@code playerId}'s payment from {@code pool} for casting {@code card} from {@code sourceZone}: the restricted mana units it meets. */
    private ManaSpendContext spellContext(GameData gameData, UUID playerId, ManaPool pool, Card card, Zone sourceZone) {
        return spellContext(gameData, playerId, pool,
                new ManaPaidFor.Spell(card).withCast(ManaPaidFor.CastFacts.from(sourceZone)));
    }

    private ManaSpendContext spellContext(GameData gameData, UUID playerId, ManaPool pool, ManaPaidFor.Spell spell) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool, spell);
    }

    /**
     * The largest X this player could announce for an {@code {X}} spell paid from {@code pool}. X is
     * announced in CR 601.2b, before targets are chosen in CR 601.2c, so a target filter that reads X
     * (Killing Glare's "creature with power X or less") has to be evaluated at that maximum —
     * evaluating it at X = 0 would report a castable spell as unplayable. Returns {@code null} for
     * spells with no {@code {X}} in their cost, which leaves the filter at its X = 0 default.
     *
     * <p>Cast-cost modifiers are ignored here, which can only make the pre-check more permissive;
     * cast-time validation still enforces the real X.</p>
     */
    private Integer maxAnnounceableX(GameData gameData, Card card, ManaPool pool, ManaSpendContext context) {
        ManaCost cost = gameData.manaCostOf(card);
        return cost != null && cost.hasX() ? cost.calculateMaxX(pool, context, 0) : null;
    }

    private boolean hasValidFlashCastTarget(GameData gameData, Card card, UUID playerId, Integer maxXValue) {
        ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForSpell(
                gameData, card, playerId, List.of(), maxXValue);
        if (validTargets == null) {
            return false;
        }
        return validTargets.validPermanentIds().stream()
                .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                .filter(Objects::nonNull)
                .anyMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, card.getFlashCastTargetPredicate()));
    }

    /**
     * Whether {@code candidate}'s kicker could be paid with its mana cost: its other costs with what the caster has, and
     * the mana of both together with {@code additionalGenericCost} more generic mana, every cost increase and less the
     * reductions, from {@code pool} (CR 601.2f, 702.33a).
     */
    private boolean canAffordKickerCost(GameData gameData, CastCandidate candidate, ManaPool pool,
                                        int additionalGenericCost) {
        UUID playerId = candidate.playerId();
        Card card = candidate.face();
        KickerEffect kicker = gameData.kickerOf(card);
        if (kicker == null) {
            return false;
        }
        if (kicker.hasLifeCost()
                && (!gameQueryService.canPayLifeForCosts(gameData, playerId)
                || gameData.getLife(playerId) < kicker.lifeCost().fixedAmount())) {
            return false;
        }
        if (kicker.hasSacrificeCost()
                && gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                .noneMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, kicker.sacrificePredicate()))) {
            return false;
        }
        if (kicker.hasReturnCost()
                && gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .noneMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, kicker.returnPredicate()))) {
            return false;
        }
        if (kicker.hasForageCost()
                && !additionalSpellCostService.canPayForageCost(
                gameData, playerId, card, kicker.forageCost())) {
            return false;
        }
        if (!kicker.hasManaCost()) {
            return true;
        }
        String ownManaCost = gameData.baseManaCostOf(card);
        if (ownManaCost == null) {
            return false;
        }

        ManaSpendContext kickedContext = spellContext(gameData, playerId, pool,
                ManaPaidFor.Spell.kicked(card, true).withCast(ManaPaidFor.CastFacts.from(candidate.zone())));

        String combinedManaCost = ownManaCost + kicker.cost();
        ManaCost totalCost = castingCostService.applyColoredManaCostReductions(gameData, playerId, card,
                new ManaCost(combinedManaCost));
        int change = castingCostService.getTotalCostChange(gameData, playerId, card, 0, candidate.zone(), true, false,
                combinedManaCost, additionalGenericCost);
        if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
            totalCost = totalCost.withBlackManaAsPhyrexian();
        }
        return castingCostService.withinPayableLife(gameData, playerId, totalCost).stream()
                .anyMatch(cost -> canPayKicked(cost, kicker, pool, kickedContext, change));
    }

    /**
     * Whether {@code pool} pays {@code totalCost}, a spell's mana cost with its {@code kicker}'s mana, and
     * {@code change} more generic mana, at the greatest X it could.
     */
    private static boolean canPayKicked(ManaCost totalCost, KickerEffect kicker, ManaPool pool,
                                        ManaSpendContext kickedContext, int change) {
        int kickerXValue = totalCost.hasX() ? totalCost.calculateMaxX(pool, kickedContext, change) : 0;
        if (kicker.xUsesEachColorAtMostOnce() && kicker.hasXColorRestriction() && totalCost.hasX()) {
            int maxByColor = totalCost.calculateMaxX(pool, kickedContext, kicker.xColorRestrictions(), change);
            int maxDistinct = 0;
            for (ManaColor color : kicker.xColorRestrictions()) {
                if (pool.get(color) > 0) {
                    maxDistinct++;
                }
            }
            kickerXValue = Math.min(maxByColor, maxDistinct);
        }
        return totalCost.canPay(pool, kickedContext, kickerXValue, change);
    }

    /** The modal of {@code card}'s spell whose modes its caster announces (CR 601.2b), or {@code null}. */
    private static ChooseOneEffect castersModal(Card card) {
        return card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst().orElse(null);
    }

    /**
     * The mana costs this card could actually be cast for. Normally just its printed cost; a modal
     * spell whose modes declare their own totals (a split card with fuse — CR 709.3, CR 702.102c)
     * adds one candidate per mode that isn't a forbidden name's half, and keeps the printed cost only when
     * some such mode declares none.
     */
    private static List<ManaCost> castableCosts(GameData gameData, Card card, Set<String> forbiddenCardNames) {
        String baseManaCost = gameData.baseManaCostOf(card);
        ManaCost printed = baseManaCost == null ? null : new ManaCost(baseManaCost);
        ChooseOneEffect modal = castersModal(card);
        if (modal == null || modal.options().stream().allMatch(o -> o.manaCost() == null)) {
            return List.of(printed);
        }
        List<ManaCost> costs = new ArrayList<>();
        boolean anyUsesPrintedCost = false;
        for (int mode = 0; mode < modal.options().size(); mode++) {
            if (CastingPermissionService.isSplitModeForbiddenByName(card, forbiddenCardNames, mode)) {
                continue;
            }
            ChooseOneEffect.ChooseOneOption option = modal.options().get(mode);
            if (option.manaCost() == null) {
                anyUsesPrintedCost = true;
            } else {
                costs.add(new ManaCost(option.manaCost()));
            }
        }
        if (anyUsesPrintedCost) {
            costs.add(printed);
        }
        return costs;
    }

    /**
     * Whether {@code candidate} can be cast as a spell now with what {@code pool} pays: nothing refuses it
     * ({@link #checkMayBeginCast}), now is a time it may be cast ({@link #timingAllows}) and some way of paying for it
     * is affordable ({@link #affordable}).
     */
    private boolean castableAsSpell(GameData gameData, CastCandidate candidate, ManaPool pool, int extraConvokeMana,
                                    int additionalGenericCost, SpellPlayabilityContext ctx) {
        return checkMayBeginCast(gameData, candidate).isEmpty()
                && timingAllows(gameData, candidate.playerId(), candidate.face(), ctx)
                && affordable(gameData, candidate, pool, extraConvokeMana, additionalGenericCost, ctx);
    }

    /**
     * Whether now is a time {@code card} may be cast: its card type's timing (or a flash permission), and, for a card
     * with a mana cost, its own "cast this spell only ..." restriction and cast condition.
     */
    private boolean timingAllows(GameData gameData, UUID playerId, Card card, SpellPlayabilityContext ctx) {
        return timingAllows(gameData, playerId, card, ctx, false);
    }

    /**
     * {@link #timingAllows(GameData, UUID, Card, SpellPlayabilityContext)}, for a card cast from the top of a library
     * when {@code fromLibraryTop}: a permission to cast it from there may let it be cast as though it had flash.
     */
    private boolean timingAllows(GameData gameData, UUID playerId, Card card, SpellPlayabilityContext ctx,
                                 boolean fromLibraryTop) {
        if (!(fromLibraryTop
                ? castingPermissionService.canCastWithTimingFromLibraryTop(gameData, playerId, card,
                ctx.isActivePlayer(), ctx.isMainPhase(), ctx.stackEmpty())
                : castingPermissionService.canCastWithTiming(gameData, playerId, card,
                ctx.isActivePlayer(), ctx.isMainPhase(), ctx.stackEmpty()))) {
            return false;
        }
        if (gameData.baseManaCostOf(card) == null) {
            return true;
        }
        return castingPermissionService.canCastWithSpellTimingRestriction(gameData, playerId, card)
                && castingPermissionService.canCastWithCastCondition(gameData, playerId, card);
    }

    /**
     * Whether some way of paying for {@code candidate} is affordable from {@code pool} (CR 601.2f-h): its mana cost or
     * a fused split card's mode with every cost change, an alternative cost, convoke, improvise, delve, a cost
     * reduction a sacrifice, a counter removal, hand cards exiled or a legal target choice gives; without the
     * alternative costs when {@code ctx} counts none.
     */
    private boolean affordable(GameData gameData, CastCandidate candidate, ManaPool pool, int extraConvokeMana,
                               int additionalGenericCost, SpellPlayabilityContext ctx) {
        UUID playerId = candidate.playerId();
        Card card = candidate.face();
        // The chosen targets' changes count toward a minimum total cost, as the cast prices them (CR 601.2f), and so
        // does the card's own "as though it had flash if you pay {N} more" when it is what lets it be cast now; a cast
        // in progress through it already prices it ({@code GameData#flashSurchargeCardId()}).
        int changeOutsideModifiers = additionalGenericCost
                + (card.getId().equals(gameData.flashSurchargeCardId()) ? 0
                : castingPermissionService.flashSurcharge(gameData, playerId, card));
        if (castingCostService.hasTargetBasedCostIncrease(card)) {
            ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForSpell(
                    gameData, card, playerId, List.of());
            if (validTargets != null) {
                changeOutsideModifiers += castingCostService.getMinimumTargetBasedCostIncrease(
                        gameData, playerId, card, targetCandidates(validTargets));
            }
        }
        if (castingCostService.hasPerTargetCastCostIncrease(gameData, playerId)) {
            ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForSpell(
                    gameData, card, playerId, List.of());
            if (validTargets != null) {
                changeOutsideModifiers += castingCostService.getMinimumPerTargetCastCostIncrease(
                        gameData, playerId, validTargets.minTargets());
            }
        }

        // A free cast (Rooftop Storm for Zombie creature spells) or a collect evidence cost pays the cost increases.
        // Of a split card each half is judged for the free cast by itself (CR 709.3a).
        if ((SplitCards.castableHalvesOrWhole(card).stream().anyMatch(half ->
                castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, half, candidate.zone()))
                || ctx.namedCosts()
                && castingCostService.canPayCollectEvidenceAlternativeCost(gameData, playerId, card))
                && affordableWithoutOwnMana(gameData, playerId, card, candidate.zone(), pool, changeOutsideModifiers)) {
            return true;
        }
        if (ctx.namedCosts() && castingCostService.canPayHandDiscardAlternativeCost(gameData, playerId, card, pool,
                candidate.zone())) {
            return true;
        }
        if (gameData.baseManaCostOf(card) == null) {
            // Card with no mana cost but has alternate cost (e.g. some future cards)
            return ctx.namedCosts()
                    && (castingCostService.canPayAlternateHandCast(gameData, playerId, card, pool, candidate.zone())
                    || castingCostService.canPayGrantedWebSlingingCost(
                            gameData, playerId, card, pool, additionalGenericCost, candidate.zone()));
        }

        // A split card with fuse offers several mutually exclusive costs (each half, plus the fused
        // total) — it is castable if any one of them is payable, so every candidate is tried below.
        List<ManaCost> candidateCosts = castableCosts(gameData, card, ctx.forbiddenCardNames());
        boolean collectEvidenceCostPaid = castingCostService.canPayCollectEvidenceCost(gameData, playerId, card);
        int additionalCost = castingCostService.getTotalCostChange(gameData, playerId, card, ctx.costSnapshot(), 0,
                candidate.zone(), collectEvidenceCostPaid, null, changeOutsideModifiers)
                - additionalSpellCostService.maximumHandExileReduction(gameData, playerId, card, card.getId());
        int permanentCostChangeOutsideModifiers = changeOutsideModifiers;
        int delveReduction = castingCostService.maximumDelveReduction(
                gameData, playerId, card, 0, additionalCost);
        int effectiveAdditionalCost = additionalCost - delveReduction;
        ManaPool paymentPool = pool;
        ManaSpendContext spendContext = spellContext(gameData, playerId, pool, card, candidate.zone());
        List<UUID> coloredReductionTargets = List.of();
        if (ctx.costSnapshot().containsEffect(
                ReduceColoredCastCostForFirstSpellTargetingCreatureEachTurnEffect.class)) {
            ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForSpell(
                    gameData, card, playerId, List.of());
            if (validTargets != null) {
                coloredReductionTargets = validTargets.validPermanentIds();
            }
        }
        final List<UUID> possibleColoredReductionTargets = coloredReductionTargets;
        // Vizier of the Menagerie: eligible spells can be paid with mana of any type.
        if (!card.isRequiresNoMana()
                && castingPermissionService.canSpendAnyManaTypeToCast(gameData, playerId, card)
                && candidateCosts.stream()
                .map(c -> castingCostService.applyColoredManaCostReductions(
                        gameData, playerId, card, c, ctx.costSnapshot(), false, possibleColoredReductionTargets))
                .flatMap(c -> castingCostService.withinPayableLife(gameData, playerId, c).stream())
                .anyMatch(c -> c.canPayAsGeneric(paymentPool, 0, effectiveAdditionalCost)
                        && canPayWaterbendCost(gameData, playerId, card, paymentPool, spendContext, c,
                        effectiveAdditionalCost))) {
            return true;
        }
        for (ManaCost candidateCost : candidateCosts) {
            ManaCost reducedCost = castingCostService.applyColoredManaCostReductions(
                    gameData, playerId, card, candidateCost, ctx.costSnapshot(), false,
                    possibleColoredReductionTargets);
            if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
                reducedCost = reducedCost.withBlackManaAsPhyrexian();
            }
            for (ManaCost cost : castingCostService.withinPayableLife(gameData, playerId, reducedCost)) {
                boolean canAfford = !card.isRequiresNoMana()
                        && cost.canPay(paymentPool, spendContext, 0, effectiveAdditionalCost);
                if (canAfford && card.isRequiresCreatureMana()) {
                    canAfford = cost.canPayCreatureOnly(paymentPool, spendContext, effectiveAdditionalCost);
                }
                if (canAfford && card.isRequiresBasicLandMana()) {
                    canAfford = cost.canPayBasicLandOnly(paymentPool, spendContext, 0, effectiveAdditionalCost);
                }
                if (canAfford && canPayWaterbendCost(
                        gameData, playerId, card, paymentPool, spendContext, cost, effectiveAdditionalCost)) {
                    return true;
                }
            }
        }
        ManaCost cost = gameData.manaCostOf(card);
        List<ManaCost> payableCosts = castingCostService.withinPayableLife(gameData, playerId, cost);

        if (card.isRequiresNoMana()) {
            boolean hasConvoke = card.hasKeyword(Keyword.CONVOKE)
                    || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.CONVOKE, candidate.zone());
            if (!hasConvoke) {
                return false;
            }
            List<ManaColor> contributions = availableConvokeContributions(
                    gameData, ctx.battlefield(), extraConvokeMana);
            return !contributions.isEmpty() && payableCosts.stream().anyMatch(payable ->
                    payable.canPayWithConvoke(new ManaPool(), effectiveAdditionalCost, contributions));
        }

        if (card.getKeywords().contains(Keyword.CONVOKE)
                || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.CONVOKE, candidate.zone())) {
            List<Set<ManaColor>> convokeColors = castingCostService.convokeColors(gameData, ctx.battlefield());
            if (payableCosts.stream().anyMatch(payable -> ConvokePaymentSupport.chooseOfAny(payable, paymentPool,
                    spendContext, effectiveAdditionalCost, convokeColors) != null)) {
                return true;
            }
        }

        if (card.getKeywords().contains(Keyword.IMPROVISE)
                || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.IMPROVISE, candidate.zone())) {
            int untappedArtifactCount = 0;
            if (ctx.battlefield() != null) {
                for (Permanent perm : ctx.battlefield()) {
                    if (gameQueryService.isArtifact(gameData, perm) && !perm.isTapped()
                            && !gameQueryService.cantBeChosen(gameData, perm)) {
                        untappedArtifactCount++;
                    }
                }
            }
            int improviseArtifacts = extraConvokeMana > 0 ? extraConvokeMana : untappedArtifactCount;
            List<ManaColor> contributions = Collections.nCopies(improviseArtifacts, null);
            if (payableCosts.stream().anyMatch(payable -> payable.canPayWithConvokeOfAny(paymentPool, spendContext,
                    effectiveAdditionalCost, contributions))) {
                return true;
            }
        }

        // Check if castable with sacrifice-for-cost-reduction (e.g. Torgaar)
        SacrificeCreaturesForCostReductionEffect sacReduce = null;
        for (CardEffect e : card.getStaticEffects()) {
            if (e instanceof SacrificeCreaturesForCostReductionEffect s) { sacReduce = s; break; }
        }
        if (sacReduce != null) {
            int eligiblePermanentCount = 0;
            if (ctx.battlefield() != null) {
                for (Permanent perm : ctx.battlefield()) {
                    if (predicateEvaluationService.matchesPermanentPredicate(
                            gameData, perm, sacReduce.filter())) {
                        eligiblePermanentCount++;
                    }
                }
            }
            int maxReduction = eligiblePermanentCount * sacReduce.reductionPerCreature();
            if (payableCosts.stream().anyMatch(payable ->
                    payable.canPay(paymentPool, spendContext, additionalCost - maxReduction))) {
                return true;
            }
        }

        int counterCostReduction = additionalSpellCostService.maximumRemoveCountersForCostReduction(
                gameData, playerId, card);
        if (counterCostReduction > 0
                && payableCosts.stream().anyMatch(payable ->
                payable.canPay(paymentPool, spendContext, additionalCost - counterCostReduction))) {
            return true;
        }

        // "This spell costs {N} less to cast if it targets [X]" (Ajani's Response, No One Left Behind, Brush Off) and
        // "spells that target [X] cost {N} less" (Spellwild Ouphe, Strong Back, Infectious Curse, Hinata): some legal
        // target set may make the spell affordable, so the player may start casting it (CR 601.2f).
        if ((castingCostService.hasTargetBasedCastCostReduction(card)
                || castingCostService.hasTargetingSpellCostReduction(gameData, playerId))
                && canAffordWithTargetingReduction(gameData, playerId, card, cost, paymentPool, spendContext,
                additionalCost)) {
            return true;
        }

        if (!ctx.namedCosts()) {
            return false;
        }
        // Check non-zero alternative cost from battlefield (e.g. Jodah)
        if (castingCostService.findAffordableAlternativeCostSelection(gameData, playerId, card, paymentPool,
                paid -> castingCostService.getTotalCostChange(gameData, playerId, card, ctx.costSnapshot(), 0,
                        candidate.zone(), collectEvidenceCostPaid, paid, permanentCostChangeOutsideModifiers), candidate.zone()) != null) {
            return true;
        }
        if (castingCostService.canPayGrantedWebSlingingCost(
                gameData, playerId, card, paymentPool, additionalGenericCost, candidate.zone())) {
            return true;
        }
        if (card.getCastingOption(AdventureCast.class).isPresent()) {
            return false;
        }
        return castingCostService.canPayAlternateHandCast(gameData, playerId, card, pool, candidate.zone())
                || canPayHandAlternativeCostWithTargetingReduction(gameData, playerId, card, pool,
                candidate.zone());
    }

    /**
     * Whether {@code pool} pays for {@code card} cast from {@code sourceZone} for a cost without mana of its own (a cast
     * without paying its mana cost, life, evidence): every cost increase, less the reductions, those a legal target
     * choice gives included (CR 118.9d, 601.2f). {@code changeOutsideModifiers} is as in
     * {@link CastingCostService#getTotalCostChange}.
     */
    private boolean affordableWithoutOwnMana(GameData gameData, UUID playerId, Card card, Zone sourceZone,
                                             ManaPool pool, int changeOutsideModifiers) {
        if (castingCostService.canPayWithoutOwnMana(gameData, playerId, card, pool, sourceZone,
                changeOutsideModifiers)) {
            return true;
        }
        return (castingCostService.hasTargetBasedCastCostReduction(card)
                || castingCostService.hasTargetingSpellCostReduction(gameData, playerId))
                && canAffordWithTargetingReduction(gameData, playerId, card,
                castingCostService.costWithoutOwnMana(gameData, playerId, card, ""), pool,
                spellContext(gameData, playerId, pool,
                        new ManaPaidFor.Spell(card).withCast(ManaPaidFor.CastFacts.from(sourceZone))),
                castingCostService.getTotalCostChange(gameData, playerId, card, 0, sourceZone, "",
                        changeOutsideModifiers));
    }

    /**
     * Whether a legal target choice makes one of {@code card}'s alternative costs, cast from {@code sourceZone}, its bestow cost included,
     * affordable through its own {@code ModifyOwnCastCostForTargetingEffect} reductions and the battlefield's
     * {@code ModifyCostForTargetingEffect} ones, which apply to an alternative cost too (CR 118.9d): Killian, Ink Duelist taking {2} off Baleful Mastery's {1}{B} or off a bestow
     * cost. A bestow cast's targets are those of the Aura spell it becomes (CR 702.103b). Casting checks the chosen
     * targets again. The mana is paid from {@code pool}.
     */
    private boolean canPayHandAlternativeCostWithTargetingReduction(GameData gameData, UUID playerId, Card card,
                                                                    ManaPool pool, Zone sourceZone) {
        if (!castingCostService.hasTargetBasedCastCostReduction(card)
                && !castingCostService.hasTargetingSpellCostReduction(gameData, playerId)) {
            return false;
        }
        List<HandAlternativeCost> alternativeCosts = gameQueryService.handAlternativeCosts(gameData, playerId, card,
                null, sourceZone).stream().filter(cost -> cost.source() != HandAlternativeCost.Source.BESTOW).toList();
        if (!alternativeCosts.isEmpty() && anyTargetChoice(card, validTargetService.computeValidTargetsForSpell(
                gameData, card, playerId, List.of()), targets -> {
            int reduction = castingCostService.getTargetingSpellCostReduction(gameData, playerId, card, targets)
                    + castingCostService.computeTargetBasedCostReduction(gameData, playerId, card, targets);
            return reduction > 0 && alternativeCosts.stream().anyMatch(cost ->
                    castingCostService.canPayHandAlternativeCost(gameData, playerId, card, cost, -reduction, pool,
                            sourceZone));
        })) {
            return true;
        }
        if (card.getCastingOption(BestowCast.class).isEmpty()) {
            return false;
        }
        Card auraSpell = BestowCast.auraSpellCopy(card);
        return anyTargetChoice(auraSpell, validTargetService.computeValidTargetsForSpell(
                gameData, auraSpell, playerId, List.of()), targets -> {
            int reduction = castingCostService.getTargetingSpellCostReduction(gameData, playerId, auraSpell, targets);
            return reduction > 0 && castingCostService.canPayBestowCost(gameData, playerId, card, -reduction, pool,
                    sourceZone);
        });
    }

    /**
     * Whether a legal target choice makes {@code card} affordable through its own
     * {@code ModifyOwnCastCostForTargetingEffect} reductions and the battlefield's {@code ModifyCostForTargetingEffect}
     * reductions: each single legal target, and as many distinct legal targets as the spell may choose (repeating them
     * when it may target one object more than once). The valid-target listing names only the first target group's
     * candidates, so a spell with several targets whose own reduction may come from a later target (Hunter's Mark's
     * "a blue permanent you don't control") also tries each permanent for that reduction; casting checks the chosen
     * targets again.
     */
    private boolean canAffordWithTargetingReduction(GameData gameData, UUID playerId, Card card, ManaCost cost,
                                                    ManaPool paymentPool, ManaSpendContext context,
                                                    int additionalCost) {
        ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForSpell(
                gameData, card, playerId, List.of());
        if (anyTargetChoice(card, validTargets, targets ->
                affordableWithTargets(gameData, playerId, card, cost, paymentPool, context, additionalCost, targets,
                        true))) {
            return true;
        }
        if (card.getMaxTargets() > 1 && castingCostService.hasTargetBasedCastCostReduction(card)) {
            List<UUID> permanentIds = new ArrayList<>();
            gameData.forEachPermanent((controllerId, permanent) -> permanentIds.add(permanent.getId()));
            for (UUID permanentId : permanentIds) {
                if (affordableWithTargets(gameData, playerId, card, cost, paymentPool, context, additionalCost,
                        List.of(permanentId), false)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether {@code test} holds for some target choice of {@code card}: each single listed legal target, or as many
     * distinct ones as the spell may choose (repeating them when it may target one object more than once).
     */
    private static boolean anyTargetChoice(Card card, ValidTargetsResponse validTargets,
                                           Predicate<List<UUID>> test) {
        List<UUID> candidates = validTargets == null ? List.of() : targetCandidates(validTargets);
        for (UUID candidate : candidates) {
            if (test.test(List.of(candidate))) {
                return true;
            }
        }
        if (candidates.isEmpty()) {
            return false;
        }
        int maximumTargetCount = card.isAllowSharedTargets()
                ? validTargets.maxTargets() : Math.min(validTargets.maxTargets(), candidates.size());
        if (maximumTargetCount <= 1) {
            return false;
        }
        List<UUID> targetSet = new ArrayList<>(maximumTargetCount);
        for (int i = 0; i < maximumTargetCount; i++) {
            targetSet.add(candidates.get(i % candidates.size()));
        }
        return test.test(targetSet);
    }

    /**
     * Whether {@code card} is affordable once its own targeting reductions for {@code targets} apply, and the
     * battlefield's too when {@code withBattlefieldReductions}.
     */
    private boolean affordableWithTargets(GameData gameData, UUID playerId, Card card, ManaCost cost,
                                          ManaPool paymentPool, ManaSpendContext context, int additionalCost,
                                          List<UUID> targets, boolean withBattlefieldReductions) {
        int reduction = castingCostService.computeTargetBasedCostReduction(gameData, playerId, card, targets)
                + (withBattlefieldReductions
                ? castingCostService.getTargetingSpellCostReduction(gameData, playerId, card, targets) : 0);
        ManaCost colored = castingCostService.getOwnTargetingColoredReduction(gameData, playerId, card, targets);
        if (reduction <= 0 && colored == null) {
            return false;
        }
        ManaCost reducedCost = colored == null ? cost : cost.reducedBy(colored);
        return castingCostService.withinPayableLife(gameData, playerId, reducedCost).stream()
                .anyMatch(payable -> payable.canPay(paymentPool, context, 0, additionalCost - reduction));
    }

    /** Every listed legal target of a spell: permanents, players, graveyard cards and exiled cards. */
    private static List<UUID> targetCandidates(ValidTargetsResponse validTargets) {
        List<UUID> candidates = new ArrayList<>(validTargets.validPermanentIds());
        candidates.addAll(validTargets.validPlayerIds());
        candidates.addAll(validTargets.validGraveyardCardIds());
        candidates.addAll(validTargets.validExiledCardIds());
        return candidates;
    }

    /**
     * Every way {@code playerId} could cast a card or play a land from their own graveyard now with {@code pool}
     * paying for it. A land face is listed when {@link LandPlayLegality} lets it be played from there. A spell face is
     * listed once for each permission it may be cast through ({@link CastingPermissionService#graveyardCastPermissions},
     * each named by its id as a cast announces it, CR 601.2b, 118.9a) when that way of casting it is available
     * ({@link #graveyardCastAvailable}). Its faces are the card itself, each half of a split card cast as a half
     * (CR 709.3a), its Adventure (CR 716.3a), a modal double-faced card's back face (CR 712.8c), the card prototyped
     * (CR 719.3a) and a morph or disguise card face down ({@link #graveyardFaceDownCastAvailable}, CR 702.37c).
     */
    private List<CastOption> graveyardCasts(GameData gameData, UUID playerId, ManaPool pool) {
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyard == null) {
            return List.of();
        }
        Set<UUID> castableCards = castingPermissionService.cardsWithPossibleGraveyardCasts(gameData, playerId);
        boolean spellsCastable = !castableCards.isEmpty()
                && gameQueryService.canPlayerCastSpellsFromZone(gameData, playerId, Zone.GRAVEYARD);
        Set<CastOption> options = new LinkedHashSet<>();
        for (int i = 0; i < graveyard.size(); i++) {
            Card graveyardCard = graveyard.get(i);
            for (Map.Entry<CastOption.Face, Card> land : graveyardLandFaces(graveyardCard).entrySet()) {
                if (landPlayLegality.check(gameData,
                        new CastCandidate(playerId, land.getValue(), Zone.GRAVEYARD)).isEmpty()) {
                    options.add(new CastOption(Zone.GRAVEYARD, playerId, graveyardCard.getId(), i, land.getKey(),
                            CastOption.Route.ZONE_CAST, true));
                }
            }
            if (!spellsCastable || !castableCards.contains(graveyardCard.getId())) {
                continue;
            }
            for (Map.Entry<CastOption.Face, Card> face : graveyardSpellFaces(graveyardCard)) {
                for (GraveyardCastPermission permission : castingPermissionService.graveyardCastPermissions(
                        gameData, playerId, face.getValue())) {
                    // Only the Adventure is cast through an effect's permission to cast the card as one (CR 716.3a).
                    if (permission.kind() == GraveyardCastPermission.Kind.ADVENTURE
                            && face.getKey() != CastOption.Face.ADVENTURE) {
                        continue;
                    }
                    if (graveyardCastAvailable(gameData, playerId, graveyard, graveyardCard, face.getValue(),
                            permission, pool)) {
                        options.add(new CastOption(Zone.GRAVEYARD, playerId, graveyardCard.getId(), i, face.getKey(),
                                new CastOption.Route.GraveyardPermission(permission.id()), false));
                    }
                }
            }
            if (graveyardCard.getMorphCost() == null) {
                continue;
            }
            Card faceDown = CastingPermissionService.faceDownSpellCharacteristics(graveyardCard);
            for (GraveyardCastPermission permission : castingPermissionService.graveyardCastPermissions(
                    gameData, playerId, faceDown)) {
                if (graveyardFaceDownCastAvailable(gameData, playerId, graveyard, graveyardCard, faceDown, permission,
                        pool)) {
                    options.add(new CastOption(Zone.GRAVEYARD, playerId, graveyardCard.getId(), i,
                            CastOption.Face.FACE_DOWN,
                            new CastOption.Route.GraveyardPermission(permission.id()), false));
                }
            }
        }
        return List.copyOf(options);
    }

    /**
     * Whether {@code playerId} could cast {@code graveyardCard} face down from their {@code graveyard} through
     * {@code permission} now with {@code pool} paying for it, judged by {@code faceDown}, its face-down characteristics
     * alone (CR 702.37c): the permission has the mana cost paid, so that the {3} may be paid rather than it
     * (CR 118.9a), with its other costs; the spell may be cast from there, nothing prohibits it and now is a time it
     * may be cast.
     */
    private boolean graveyardFaceDownCastAvailable(GameData gameData, UUID playerId, List<Card> graveyard,
                                                   Card graveyardCard, Card faceDown,
                                                   GraveyardCastPermission permission, ManaPool pool) {
        if (permission.kind() == GraveyardCastPermission.Kind.ADVENTURE
                || !castingPermissionService.graveyardPermissionPaysManaCost(gameData, playerId, faceDown, permission)
                || !gameQueryService.canCastSpellFromZone(gameData, faceDown, Zone.GRAVEYARD, playerId)
                || checkMayBeginCast(gameData, new CastCandidate(playerId, faceDown, Zone.GRAVEYARD)).isPresent()
                || !graveyardTimingAllows(gameData, playerId, faceDown, false)) {
            return false;
        }
        CastingPermissionService.FilteredGraveyardPermission filtered = castingPermissionService
                .filteredGraveyardPermission(gameData, playerId, faceDown, permission).orElse(null);
        ManaPool paymentPool = filtered != null && filtered.permission().requiresLifeLossAbilityMana()
                ? pool.lifeLossAbilityManaPool() : pool;
        return graveyardPermissionCostsPayable(gameData, playerId, graveyard, graveyardCard, permission, filtered)
                && faceDownCastAffordable(gameData, playerId, graveyardCard, faceDown, Zone.GRAVEYARD, paymentPool);
    }

    /**
     * Whether what {@code permission} (its filtered form {@code filtered}, or {@code null}) has a cast of
     * {@code graveyardCard} from {@code graveyard} pay beside its mana can be: the discard jump-start and retrace add
     * (CR 702.133a, 702.81a), the other graveyard cards it exiles and a filtered permission's additional costs.
     */
    private boolean graveyardPermissionCostsPayable(GameData gameData, UUID playerId, List<Card> graveyard,
                                                    Card graveyardCard, GraveyardCastPermission permission,
                                                    CastingPermissionService.FilteredGraveyardPermission filtered) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        if (permission.kind() == GraveyardCastPermission.Kind.JUMP_START && hand.isEmpty()
                || permission.kind() == GraveyardCastPermission.Kind.RETRACE
                && hand.stream().noneMatch(handCard -> handCard.hasType(CardType.LAND))) {
            return false;
        }
        long otherGraveyardCards = graveyard.stream().filter(other -> other != graveyardCard).count();
        int exiled = filtered != null ? filtered.permission().additionalGraveyardExileCount()
                : permission.kind() == GraveyardCastPermission.Kind.CARD_PERMISSION
                ? gameData.graveyardCardCastPermission(graveyardCard.getId(), playerId)
                .map(GameData.GraveyardCardCastPermission::additionalGraveyardExileCount).orElse(0) : 0;
        return otherGraveyardCards >= exiled && (filtered == null
                || canPayFilteredGraveyardPermissionCosts(gameData, playerId, filtered.permission().additionalCosts()));
    }

    /** The land faces of {@code card}, in a graveyard, that could be played: its front face, or a modal back face. */
    private static Map<CastOption.Face, Card> graveyardLandFaces(Card card) {
        Map<CastOption.Face, Card> faces = new EnumMap<>(CastOption.Face.class);
        if (card.hasType(CardType.LAND)) {
            faces.put(CastOption.Face.FRONT, card);
        }
        if (card.isModalDoubleFaced() && card.getBackFaceCard() != null
                && card.getBackFaceCard().hasType(CardType.LAND)) {
            Card backFace = card.createRuntimeCopyWithFace(card.getBackFaceCard());
            backFace.setOwnerId(card.getOwnerId());
            faces.put(CastOption.Face.BACK, backFace);
        }
        return faces;
    }

    /**
     * The characteristics {@code card}, in a graveyard, may be cast with, each under the face a cast names: each half
     * of a split card cast for its mana cost ({@link SplitCards#castableHalves}, CR 709.3a); for any other card (an
     * aftermath card, whose graveyard half is cast through its flashback, among them) the card itself, its Adventure
     * (CR 716.3a), a modal double-faced card's back face (CR 712.8c) and the card prototyped (CR 719.3a).
     */
    private static List<Map.Entry<CastOption.Face, Card>> graveyardSpellFaces(Card card) {
        List<Map.Entry<CastOption.Face, Card>> faces = new ArrayList<>();
        if (SplitCards.isSplitCard(card) && !card.isAftermathSplitCard()) {
            SplitCards.castableHalves(card).forEach(half -> faces.add(Map.entry(CastOption.Face.FRONT, half)));
            return faces;
        }
        faces.add(Map.entry(CastOption.Face.FRONT, card));
        Card adventure = CastingPermissionService.adventureSpellCharacteristics(card);
        if (adventure != null) {
            faces.add(Map.entry(CastOption.Face.ADVENTURE, adventure));
        }
        Card backFace = CastingPermissionService.modalBackFaceSpellCharacteristics(card);
        if (backFace != null) {
            faces.add(Map.entry(CastOption.Face.BACK, backFace));
        }
        addPrototyped(faces, card);
        return faces;
    }

    /**
     * Whether {@code playerId} could cast {@code card}, characteristics of {@code graveyardCard} in their
     * {@code graveyard}, through {@code permission} now with {@code pool} paying for it, as the cast would accept it:
     * this card may be cast from a graveyard, nothing prohibits the spell ({@link #checkMayBeginCast}), now is a time
     * it may be cast ({@link #graveyardTimingAllows}), the permission's cost is affordable ({@link
     * #graveyardRouteAffordable}) and a legal set of targets exists (CR 601.2c). The spell is the card's graveyard half
     * for its own flashback (CR 702.127a) and its back face when cast with disturb (CR 702.146a, 712.8c).
     */
    private boolean graveyardCastAvailable(GameData gameData, UUID playerId, List<Card> graveyard, Card graveyardCard,
                                           Card card, GraveyardCastPermission permission, ManaPool pool) {
        GraveyardCastPermission.Kind kind = permission.kind();
        if (!gameQueryService.canCastSpellFromZone(gameData, card, Zone.GRAVEYARD, playerId)) {
            return false;
        }
        Card castHalf = kind == GraveyardCastPermission.Kind.FLASHBACK ? card.graveyardCastHalf() : card;
        Card spell = graveyardSpell(card, kind);
        CastCandidate candidate = new CastCandidate(playerId, spell, Zone.GRAVEYARD);
        if (checkMayBeginCast(gameData, candidate).isPresent()) {
            return false;
        }
        CastingPermissionService.FilteredGraveyardPermission filtered =
                kind == GraveyardCastPermission.Kind.FILTERED_PERMISSION
                        ? castingPermissionService.filteredGraveyardPermission(gameData, playerId, card,
                        permission).orElse(null)
                        : null;
        if (kind == GraveyardCastPermission.Kind.FILTERED_PERMISSION && filtered == null) {
            return false;
        }
        return graveyardTimingAllows(gameData, playerId, spell, filtered != null && filtered.permission().sneak())
                && graveyardRouteAffordable(gameData, playerId, graveyard, graveyardCard, card, castHalf, permission,
                filtered, pool)
                && targetsAvailable(gameData, candidate, pool, 0, true);
    }

    /**
     * The characteristics of the spell {@code card} becomes when cast from a graveyard through a permission of
     * {@code kind}: an aftermath card's graveyard half for its own flashback (CR 702.127a), the back face for disturb
     * (CR 702.146a) and the card's own otherwise.
     */
    private static Card graveyardSpell(Card card, GraveyardCastPermission.Kind kind) {
        if (kind == GraveyardCastPermission.Kind.DISTURB && card.getBackFaceCard() != null) {
            return card.getBackFaceCard();
        }
        return kind == GraveyardCastPermission.Kind.FLASHBACK ? card.graveyardCastHalf() : card;
    }

    /**
     * Whether now is a time {@code spell} may be cast from a graveyard: its card type's timing (or a flash permission),
     * which a sneak ignores as it is cast during the declare blockers step (CR 702.190a), and its own "cast this spell
     * only ..." restriction and cast condition, which the cast checks for every spell.
     */
    private boolean graveyardTimingAllows(GameData gameData, UUID playerId, Card spell, boolean sneak) {
        if (!sneak && !castingPermissionService.canCastWithTiming(gameData, playerId, spell,
                playerId.equals(gameData.activePlayerId),
                gameData.currentStep == TurnStep.PRECOMBAT_MAIN || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN,
                gameData.stack.isEmpty())) {
            return false;
        }
        return castingPermissionService.canCastWithSpellTimingRestriction(gameData, playerId, spell)
                && castingPermissionService.canCastWithCastCondition(gameData, playerId, spell);
    }

    /**
     * Whether the cost of casting {@code card} from {@code graveyard} through {@code permission} is affordable from
     * {@code pool} (CR 601.2f-h): the mana that permission pays (a flashback, disturb or harmonize cost, the card's own
     * graveyard cast's or a filtered permission's alternative cost, else the card's mana cost) with every cost change,
     * life equal to its mana value, or, in place of the mana cost,
     * a free cast or another alternative cost of the card; a flashback's life, sacrifice and other permanent costs; the discard jump-start
     * and retrace add (CR 702.133a, 702.81a); harmonize's tapped creature, whose power reduces the cost
     * (CR 702.180a); the graveyard cards an escape exiles and the additional costs of the spell and of a filtered
     * permission. {@code castHalf} is the half cast, whose additional costs are paid.
     */
    private boolean graveyardRouteAffordable(GameData gameData, UUID playerId, List<Card> graveyard,
                                             Card graveyardCard, Card card, Card castHalf,
                                             GraveyardCastPermission permission,
                                             CastingPermissionService.FilteredGraveyardPermission filtered,
                                             ManaPool pool) {
        GraveyardCastPermission.Kind kind = permission.kind();
        if (!graveyardPermissionCostsPayable(gameData, playerId, graveyard, graveyardCard, permission, filtered)) {
            return false;
        }
        Optional<FlashbackCast> flashback = kind == GraveyardCastPermission.Kind.FLASHBACK
                ? card.effectiveFlashbackCast() : Optional.empty();
        boolean isDisturb = kind == GraveyardCastPermission.Kind.DISTURB;
        boolean isHarmonize = kind == GraveyardCastPermission.Kind.HARMONIZE
                || kind == GraveyardCastPermission.Kind.GRANTED_HARMONIZE;
        boolean cardHasFlashback = kind == GraveyardCastPermission.Kind.FLASHBACK
                || kind == GraveyardCastPermission.Kind.GRANTED_FLASHBACK
                || kind == GraveyardCastPermission.Kind.STATIC_FLASHBACK;
        Optional<GraveyardCast> graveyardCast = kind == GraveyardCastPermission.Kind.GRAVEYARD_CAST
                ? card.getCastingOption(GraveyardCast.class)
                .or(() -> castingPermissionService.findMayhemCastOption(gameData, playerId, card))
                : Optional.empty();
        if (graveyardCast.filter(GraveyardCast::mutate).isPresent()) {
            // A mutating creature spell needs its target (CR 601.2c, 702.140a).
            UUID ownerId = gameData.ownerOf(card) == null ? playerId : gameData.ownerOf(card);
            if (gameData.playerBattlefields.values().stream().flatMap(List::stream)
                    .noneMatch(permanent -> gameQueryService.isMutateTarget(gameData, permanent, ownerId))) {
                return false;
            }
        }
        // A GraveyardCast or a filtered permission may override the normal mana cost with an alternate one paid
        // instead (e.g. Worldheart Phoenix or Ninja Teen).
        String graveyardAlternateManaCost = graveyardCast.isPresent()
                ? graveyardCast.get().alternateManaCost()
                : filtered != null ? filtered.permission().alternateManaCost() : null;
        String manaCostStr = graveyardAlternateManaCost != null ? graveyardAlternateManaCost
                : permission.manaCost() == null && isHarmonize ? gameData.baseManaCostOf(card)
                : permission.manaCost();
        // Through a permission that has the mana cost paid, a free cast or another alternative cost of the card may be
        // paid instead (CR 118.9), as a card without a mana cost needs (CR 118.6a).
        int alternativeSurcharge = castingPermissionService.flashSurcharge(gameData, playerId, card);
        boolean alternativePayable = castingPermissionService.graveyardPermissionPaysManaCost(
                gameData, playerId, card, permission)
                && (castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, castHalf, Zone.GRAVEYARD)
                && affordableWithoutOwnMana(gameData, playerId, castHalf, Zone.GRAVEYARD, pool, alternativeSurcharge)
                || gameQueryService.graveyardAlternativeCosts(gameData, playerId, castHalf, null).stream()
                .anyMatch(cost -> castingCostService.canPayHandAlternativeCost(
                        gameData, playerId, castHalf, cost, alternativeSurcharge, pool, Zone.GRAVEYARD)));
        if (manaCostStr == null && !alternativePayable) {
            // A flashback with no mana cost: Group Project's tap cost or Dread Return's sacrifice cost.
            return flashback.isPresent()
                    && castingCostService.canPayFlashbackLifeCost(gameData, playerId, flashback.get())
                    && castingCostService.canPayFlashbackPermanentCosts(gameData, playerId, flashback.get());
        }
        if (flashback.isPresent()
                && !castingCostService.canPayFlashbackLifeCost(gameData, playerId, flashback.get())) {
            return false;
        }
        if (flashback.isPresent()
                && (!flashback.get().getCosts(SacrificePermanentsCost.class).isEmpty()
                || !flashback.get().getCosts(SacrificeXPermanentsCastingCost.class).isEmpty())
                && !castingCostService.canPayFlashbackSacrificeCost(gameData, playerId, flashback.get())) {
            return false;
        }
        ManaCost reducedCost = castingCostService.applyColoredManaCostReductions(
                gameData, playerId, card, new ManaCost(manaCostStr == null ? "" : manaCostStr), cardHasFlashback);
        ManaCost cost = gameQueryService.canPayBlackManaWithLife(gameData, playerId)
                ? reducedCost.withBlackManaAsPhyrexian() : reducedCost;
        List<ManaCost> payableCosts = castingCostService.withinPayableLife(gameData, playerId, cost);
        int baseAdditionalCost = castingCostService.getCastCostModifier(
                gameData, playerId, card, cardHasFlashback, 0, Zone.GRAVEYARD);
        if (!alternativePayable
                && castingPermissionService.flashTimingRequiresAlternateCast(gameData, playerId, card)) {
            return false;
        }
        int additionalCost = baseAdditionalCost + castingPermissionService.flashSurcharge(gameData, playerId, card);
        boolean paysLifeEqualToManaValue = filtered != null
                && filtered.permission().alternateCost() instanceof PayLifeEqualToSpellManaValueCost;
        // Restricted mana judges the cast from a graveyard, with flashback or disturb when that cost is paid.
        ManaPaidFor.CastMethod castMethod = isDisturb ? ManaPaidFor.CastMethod.DISTURB
                : cardHasFlashback ? ManaPaidFor.CastMethod.FLASHBACK : ManaPaidFor.CastMethod.NORMAL;
        ManaPool paymentPool = filtered != null && filtered.permission().requiresLifeLossAbilityMana()
                ? pool.lifeLossAbilityManaPool() : pool;
        ManaSpendContext graveyardContext = spellContext(gameData, playerId, paymentPool,
                new ManaPaidFor.Spell(castHalf).withCast(new ManaPaidFor.CastFacts(Zone.GRAVEYARD, castMethod)));
        boolean canPayMana = alternativePayable || (paysLifeEqualToManaValue
                ? gameQueryService.canPayLifeForCosts(gameData, playerId, gameData.manaValueOf(card))
                && affordableWithoutOwnMana(gameData, playerId, card, Zone.GRAVEYARD, paymentPool,
                castingPermissionService.flashSurcharge(gameData, playerId, card))
                : card.isRequiresNoMana()
                ? (card.hasKeyword(Keyword.CONVOKE)
                || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.CONVOKE, Zone.GRAVEYARD))
                && payableCosts.stream().anyMatch(payable -> payable.canPayWithConvoke(new ManaPool(), additionalCost
                - castingCostService.maximumDelveReduction(gameData, playerId, card, cost, additionalCost),
                availableConvokeContributions(gameData,
                        gameData.playerBattlefields.getOrDefault(playerId, List.of()), 0)))
                : payableCosts.stream().anyMatch(payable ->
                payable.canPay(paymentPool, graveyardContext, 0, additionalCost)));
        if (!card.isRequiresNoMana()
                && !cardHasFlashback && !isDisturb && !isHarmonize && graveyardAlternateManaCost == null) {
            canPayMana |= castingCostService.canPayDiscardAlternativeCostFromBattlefield(gameData, playerId, castHalf)
                    && affordableWithoutOwnMana(gameData, playerId, castHalf, Zone.GRAVEYARD, paymentPool,
                    castingPermissionService.flashSurcharge(gameData, playerId, card));
        }
        if (isHarmonize && !canPayMana) {
            canPayMana = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                    .filter(permanent -> !permanent.isTapped() && gameQueryService.isCreature(gameData, permanent)
                            && !gameQueryService.cantBeChosen(gameData, permanent))
                    .mapToInt(permanent -> Math.max(0, gameQueryService.getEffectivePower(gameData, permanent)))
                    .anyMatch(power -> payableCosts.stream().anyMatch(payable ->
                            payable.canPay(paymentPool, graveyardContext, 0, additionalCost - power)));
        }
        if (!canPayMana) {
            return false;
        }

        if (flashback.isPresent()
                && !castingCostService.canPayFlashbackPermanentCosts(gameData, playerId, flashback.get())) {
            return false;
        }
        // An exact number of qualifying cards in the graveyard, the card being cast not among them, for an own
        // graveyard cast that exiles them.
        if (graveyardCast.isPresent()) {
            ExileCardsFromGraveyardCost exileNCost = card.getCastingCosts().stream()
                    .filter(ExileCardsFromGraveyardCost.class::isInstance)
                    .map(ExileCardsFromGraveyardCost.class::cast)
                    .filter(ExileCardsFromGraveyardCost::exactFromYourGraveyard)
                    .findFirst().orElse(null);
            if (exileNCost != null && graveyard.stream()
                    .filter(other -> other != graveyardCard)
                    .filter(other -> (exileNCost.requiredType() == null
                            || gameQueryService.cardHasType(other, exileNCost.requiredType(), gameData))
                            && (exileNCost.predicate() == null || predicateEvaluationService.matchesCardPredicate(
                            other, exileNCost.predicate(), null, gameData)))
                    .count() < exileNCost.count()) {
                return false;
            }
        }
        // Aftermath / flashback halves may carry additional cast costs (e.g. Finish's sacrifice a creature) on the
        // cast half, not the parent split card.
        return castingCostService.canPayAdditionalSpellCostsFromGraveyard(gameData, playerId, castHalf);
    }

    /**
     * Whether {@code playerId} can pay the additional costs a filtered graveyard permission adds (Underworld Breach's
     * exile, a sneak's returned attacker): life, a discard, returning or sacrificing enough matching permanents.
     */
    private boolean canPayFilteredGraveyardPermissionCosts(GameData gameData, UUID playerId,
                                                           List<CastingCost> costs) {
        for (CastingCost cost : costs) {
            if (cost instanceof LifeCastingCost lifeCost) {
                if (!gameQueryService.canPayLifeForCosts(gameData, playerId)
                        || gameData.getLife(playerId) < lifeCost.amount()) {
                    return false;
                }
            } else if (cost instanceof DiscardCardCastingCost) {
                if (gameData.playerHands.getOrDefault(playerId, List.of()).isEmpty()) {
                    return false;
                }
            } else if (cost instanceof ReturnPermanentsCost returnCost) {
                List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
                long matchingCount = battlefield.stream()
                        .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                gameData, permanent, returnCost.filter()))
                        .count();
                if (matchingCount < returnCost.count()) {
                    return false;
                }
            } else if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                long matchingPermanents = gameData.playerBattlefields
                        .getOrDefault(playerId, List.of())
                        .stream()
                        .filter(permanent -> gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                        .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                permanent, sacrificeCost.filter(),
                                FilterContext.of(gameData).withSourceControllerId(playerId)))
                        .count();
                if (matchingPermanents < sacrificeCost.count()) {
                    return false;
                }
            } else {
                return false;
            }
        }
        return true;
    }

    /**
     * The cards in exile and outside the game {@code playerId} may have some way to cast or play from there, in the
     * order a client lists them: their own exiled cards, the cards outside the game they may play (CR 400.11a), then
     * other players' exiled cards that a permission lets them cast or play. Whether any of them may be cast now is
     * {@link #exileCasts}'s question.
     */
    public List<Card> exileCandidates(GameData gameData, UUID playerId) {
        return exileScan(gameData, playerId).cards();
    }

    /**
     * Every way {@code playerId}, holding priority while no choice is pending, could cast a card or play a land from
     * exile or from outside the game right now with {@code pool} paying for it, each through the permissions that let
     * it be ({@link CastOption.Route#SOURCE_PERMISSION}), as the cast from exile judges it. A card's faces are itself,
     * each half of a split card (CR 709.3a), a modal double-faced card's back face (CR 712.8c, 712.9) and, for a card in
     * exile, its Adventure (CR 716.3a) and, when it has morph or disguise, itself face down (CR 702.37c); a foretold
     * card is cast only as itself, for its foretell cost (CR 702.143a). A
     * land face is listed when {@link LandPlayLegality} lets it be played from there, a spell face when
     * {@link #exileSpellAvailable} says it may be cast. A suspended card with an ability it can activate in exile isn't
     * cast from there. Empty for a player who can't act now.
     */
    public List<CastOption> exileCasts(GameData gameData, UUID playerId, ManaPool pool) {
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) {
            return List.of();
        }
        return gameQueryService.withQueryScope(gameData, () -> {
            ExileScan scan = exileScan(gameData, playerId);
            SpellPlayabilityContext ctx = buildSpellPlayabilityContext(gameData, playerId);
            Set<CastOption> options = new LinkedHashSet<>();
            for (Card card : scan.cards()) {
                UUID cardId = card.getId();
                ExiledCardEntry entry = gameData.findExiledCard(cardId);
                if (!card.getActivatedAbilities(Zone.EXILE).isEmpty() && gameData.isSuspended(cardId)) {
                    continue;
                }
                Zone zone = entry == null ? Zone.OUTSIDE_GAME : Zone.EXILE;
                UUID zoneOwnerId = entry == null ? playerId : entry.ownerId();
                if (card.getMorphCost() != null
                        && exileFaceDownSpellAvailable(gameData, playerId, card, entry, pool, ctx)) {
                    options.add(new CastOption(zone, zoneOwnerId, cardId, -1, CastOption.Face.FACE_DOWN,
                            CastOption.Route.SOURCE_PERMISSION, false));
                }
                for (Map.Entry<CastOption.Face, Card> face : exileFaces(gameData, card)) {
                    Card characteristics = face.getValue();
                    boolean land = characteristics.hasType(CardType.LAND);
                    boolean available = land
                            ? landPlayLegality.check(gameData,
                            new CastCandidate(playerId, characteristics, zone), pool).isEmpty()
                            : exileSpellAvailable(gameData, playerId, cardId, characteristics, entry, false, scan,
                            pool, ctx);
                    if (available) {
                        options.add(new CastOption(zone, zoneOwnerId, cardId, -1, face.getKey(),
                                CastOption.Route.SOURCE_PERMISSION, land));
                    }
                }
                Card adventure = entry == null ? null : CastingPermissionService.adventureSpellCharacteristics(card);
                if (adventure != null && exileSpellAvailable(gameData, playerId, cardId, adventure, entry, true, scan,
                        pool, ctx)) {
                    options.add(new CastOption(zone, zoneOwnerId, cardId, -1, CastOption.Face.ADVENTURE,
                            CastOption.Route.SOURCE_PERMISSION, false));
                }
            }
            return List.copyOf(options);
        });
    }

    /**
     * The characteristics {@code option} casts or plays its card with, for a card in a graveyard, in exile, outside the
     * game or on top of a library: those of the face it names, and for a card cast from a graveyard the ones its
     * permission gives the spell ({@link #graveyardSpell}). A split card whose halves are cast alone is given whole, as
     * the cast asks for the half (CR 709.3a). Empty when the card isn't where the option found it any more.
     *
     * @throws IllegalArgumentException for a card in a hand or the command zone, whose characteristics a static effect
     *                                  may replace ({@link HandCastCardCharacteristicsService})
     */
    public Optional<Card> characteristicsOf(GameData gameData, CastOption option) {
        return cardOf(gameData, option).map(card -> switch (option.face()) {
            case FRONT -> option.route() instanceof CastOption.Route.GraveyardPermission permission
                    ? graveyardSpell(card, GraveyardCastPermission.Kind.fromId(permission.permissionId()).orElseThrow())
                    : card;
            case BACK -> option.landPlay() ? CastingPermissionService.modalBackLandCharacteristics(card)
                    : CastingPermissionService.modalBackFaceSpellCharacteristics(card);
            case ADVENTURE -> CastingPermissionService.adventureSpellCharacteristics(card);
            case PROTOTYPED -> PrototypeCast.prototypedCharacteristics(card);
            case FACE_DOWN -> CastingPermissionService.faceDownSpellCharacteristics(card);
            case OMEN, SECOND_ADVENTURE ->
                    throw new IllegalArgumentException(option.face() + " is cast only from a hand");
        });
    }

    /**
     * The graveyard permission the cast {@code option} names, as the characteristics it casts have it; empty for a cast
     * from another zone or once the card has no such permission any more.
     */
    public Optional<GraveyardCastPermission> graveyardPermissionOf(GameData gameData, UUID playerId,
                                                                   CastOption option) {
        return graveyardCastOf(gameData, playerId, option).map(Map.Entry::getValue);
    }

    /**
     * The records of the costs {@code playerId}'s cast {@code option}, of a card outside a hand and the command zone,
     * owes for the permission it is made through beside a price for the card itself
     * ({@link CastCosts#permissionCostRecords}).
     */
    public List<?> permissionCosts(GameData gameData, UUID playerId, CastOption option) {
        CastSource source = switch (option.zone()) {
            case GRAVEYARD -> graveyardCastOf(gameData, playerId, option)
                    .map(cast -> castingPermissionService.graveyardCastSource(gameData, playerId,
                            option.zoneOwnerId(), cast.getKey(), cast.getValue())).orElse(null);
            case LIBRARY -> new CastSource.LibraryTop(option.zoneOwnerId(), null);
            case EXILE -> new CastSource.Exile(option.cardId(), gameData.exileCastZone(option.cardId()));
            default -> null;
        };
        return source == null ? List.of() : characteristicsOf(gameData, option).<List<?>>map(face ->
                castCosts.permissionCostRecords(gameData, playerId, face, source)).orElse(List.of());
    }

    /** The characteristics and the permission {@code option} casts a graveyard card with ({@link #graveyardCasts}). */
    private Optional<Map.Entry<Card, GraveyardCastPermission>> graveyardCastOf(GameData gameData, UUID playerId,
                                                                               CastOption option) {
        if (option.zone() != Zone.GRAVEYARD
                || !(option.route() instanceof CastOption.Route.GraveyardPermission named)) {
            return Optional.empty();
        }
        return cardOf(gameData, option).flatMap(card -> graveyardSpellFaces(card).stream()
                .filter(face -> face.getKey() == option.face())
                .flatMap(face -> castingPermissionService.graveyardCastPermissions(gameData, playerId,
                        face.getValue()).stream().filter(permission -> permission.id().equals(named.permissionId()))
                        .map(permission -> Map.entry(face.getValue(), permission)))
                .findFirst());
    }

    /** The card {@code option} names, when it still is where the option found it. */
    private static Optional<Card> cardOf(GameData gameData, CastOption option) {
        List<Card> library = gameData.playerDecks.getOrDefault(option.zoneOwnerId(), List.of());
        List<Card> cards = switch (option.zone()) {
            case GRAVEYARD -> gameData.playerGraveyards.getOrDefault(option.zoneOwnerId(), List.of());
            case LIBRARY -> library.isEmpty() ? List.<Card>of() : List.of(library.getFirst());
            case OUTSIDE_GAME -> OutsideGameCards.view(gameData, option.zoneOwnerId());
            case EXILE -> {
                ExiledCardEntry entry = gameData.findExiledCard(option.cardId());
                yield entry == null ? List.<Card>of() : List.of(entry.card());
            }
            default -> throw new IllegalArgumentException("No characteristics for a cast from " + option.zone());
        };
        return cards.stream().filter(card -> card.getId().equals(option.cardId())).findFirst();
    }

    /**
     * What a scan of exile for {@code playerId}'s casts reads once: the candidate cards ({@link #exileCandidates}) and
     * those they may spend snow mana on as though it were mana of any color.
     */
    private record ExileScan(List<Card> cards, Set<UUID> snowManaAsAnyColor) {
    }

    private ExileScan exileScan(GameData gameData, UUID playerId) {
        Set<UUID> castableWithSource = castingPermissionService.getCastableExiledCardIds(gameData, playerId);
        List<Card> cards = new ArrayList<>(gameData.getPlayerExiledCards(playerId));
        Set<UUID> included = new java.util.HashSet<>();
        cards.forEach(card -> included.add(card.getId()));
        for (Card card : OutsideGameCards.view(gameData, playerId)) {
            if (gameData.mayPlayFromOutsideGame(card.getId()) && included.add(card.getId())) {
                cards.add(card);
            }
        }
        for (UUID cardId : castableWithSource) {
            ExiledCardEntry entry = gameData.findExiledCard(cardId);
            if (entry != null && included.add(cardId)) {
                cards.add(entry.card());
            }
        }
        for (ExiledCardEntry entry : gameData.exiledCards) {
            UUID cardId = entry.card().getId();
            if (!included.contains(cardId)
                    && castingPermissionService.hasExilePlayPermission(gameData, playerId, cardId)) {
                included.add(cardId);
                cards.add(entry.card());
            }
        }
        Set<UUID> snowManaAsAnyColor = new java.util.HashSet<>();
        for (ExiledCardEntry entry : gameData.exiledCards) {
            if (castingPermissionService.hasSnowManaAsAnyColorPermission(gameData, playerId, entry.card().getId())) {
                snowManaAsAnyColor.add(entry.card().getId());
            }
        }
        return new ExileScan(cards, snowManaAsAnyColor);
    }

    /**
     * The characteristics {@code card}, in exile or outside the game, may be cast or played with, each under the face a
     * cast names: its {@link #playableFaces}; for a foretold card, which can only be cast (CR 702.143a), its faces that
     * aren't lands, each half of a Room among them, whose foretell cost can be that half's mana cost reduced
     * ({@link ForetellCost#forFace}, CR 709.3a).
     */
    private static List<Map.Entry<CastOption.Face, Card>> exileFaces(GameData gameData, Card card) {
        if (!gameData.foretoldCardIds.contains(card.getId())) {
            return playableFaces(card);
        }
        if (card.isWholeSplitCard()) {
            return SplitCards.castableHalves(card).stream().map(half -> Map.entry(CastOption.Face.FRONT, half)).toList();
        }
        return playableFaces(card).stream().filter(face -> !face.getValue().hasType(CardType.LAND)).toList();
    }

    /** Adds the characteristics {@code card} is cast with prototyped, if it has prototype (CR 719.3a), to {@code faces}. */
    private static void addPrototyped(List<Map.Entry<CastOption.Face, Card>> faces, Card card) {
        Card prototyped = PrototypeCast.prototypedCharacteristics(card);
        if (prototyped != null) {
            faces.add(Map.entry(CastOption.Face.PROTOTYPED, prototyped));
        }
    }

    /**
     * The characteristics {@code card} may be cast or played with from exile or the top of a library, each under the
     * face a cast names: each half of a split card ({@link SplitCards#castableHalves}, CR 709.3a); else the card itself
     * a modal double-faced card's back face, a land played with that face up (CR 712.8c, 712.9), and the card
     * prototyped (CR 719.3a).
     */
    private static List<Map.Entry<CastOption.Face, Card>> playableFaces(Card card) {
        List<Map.Entry<CastOption.Face, Card>> faces = new ArrayList<>();
        SplitCards.castableHalvesOrWhole(card).forEach(half -> faces.add(Map.entry(CastOption.Face.FRONT, half)));
        if (faces.getFirst().getValue() != card) {
            return faces;
        }
        Card backLand = CastingPermissionService.modalBackLandCharacteristics(card);
        Card backFace = card.getBackFaceCard();
        if (backLand != null) {
            faces.add(Map.entry(CastOption.Face.BACK, backLand));
        } else if (card.isModalDoubleFaced() && backFace != null && !backFace.hasType(CardType.LAND)) {
            faces.add(Map.entry(CastOption.Face.BACK, card.createRuntimeCopyWithFace(backFace)));
        }
        addPrototyped(faces, card);
        return faces;
    }

    /**
     * Whether {@code playerId} could cast {@code face}, characteristics of the card {@code cardId} in exile
     * ({@code entry}) or outside the game ({@code entry} null), from there now with {@code pool} paying for it, as the
     * cast from exile would accept it: a permission covers it (CR 601.3) — a play or cast permission that admits this
     * face, its own exile cast or flashforward, its foretell by the player who foretold it after the turn it was
     * foretold, a permission to play it from outside the game; for its Adventure ({@code asAdventure}) only a
     * permission that lets the card be cast as one (CR 716.3a, 716.3d). It has a mana cost, may be cast from exile,
     * a card only its plot lets be cast at sorcery speed on a later turn than the one it became plotted in
     * (CR 702.170d), nothing prohibits it ({@link #checkMayBeginCast}), now is a time it may be cast ({@link
     * #timingAllows}), it doesn't need an alternative cost to be cast as though it had flash, some way of paying for it
     * is affordable ({@link #exileRouteAffordable}) and a legal set of targets exists (CR 601.2c).
     */
    private boolean exileSpellAvailable(GameData gameData, UUID playerId, UUID cardId, Card face,
                                        ExiledCardEntry entry, boolean asAdventure, ExileScan scan, ManaPool pool,
                                        SpellPlayabilityContext ctx) {
        boolean fromOutsideGame = entry == null;
        // Each permission judges the face cast alone (CR 601.3e, 716.3a). Plot's free cast has a timing of its own
        // (CR 702.170d); the card's other permissions keep theirs.
        boolean castableWithSource = !fromOutsideGame
                && (castingPermissionService.sourceLetsPlay(gameData, playerId, cardId, face)
                || castingPermissionService.plotCastAvailable(gameData, playerId, cardId, face));
        ManaCost foretoldCost = null;
        boolean foretold = false;
        FlashforwardCast flashforward = null;
        if (asAdventure) {
            if (!castableWithSource && !castingPermissionService.exilePlayPermissionAdmits(
                    gameData, playerId, cardId, face, true)) {
                return false;
            }
        } else {
            ForetellCost cardForetellCost = gameData.foretoldCardCosts.get(cardId);
            foretoldCost = cardForetellCost == null ? null : cardForetellCost.forFace(gameData, face);
            ForetellCast foretellCast = face.getCastingOption(ForetellCast.class).orElse(null);
            if (foretoldCost == null && foretellCast != null && foretellCast.manaCostString() != null) {
                foretoldCost = new ManaCost(foretellCast.manaCostString());
            }
            foretold = foretoldCost != null && gameData.foretoldCardIds.contains(cardId) && entry != null
                    && playerId.equals(entry.exilerId()) && entry.exiledTurnNumber() < gameData.turnNumber;
            flashforward = fromOutsideGame ? null : face.getCastingOption(FlashforwardCast.class).orElse(null);
            boolean ownExileCast = face.getCastingOption(ExileCast.class).isPresent() || flashforward != null;
            boolean permission = fromOutsideGame || castableWithSource || foretold
                    || castingPermissionService.hasExilePlayPermission(gameData, playerId, cardId);
            if (!permission && !ownExileCast) {
                return false;
            }
            // A permission that casts only some spells must admit this face, or one half of a split card
            // (CR 601.3e, 709.3a): Discord's copy named for an Adventure is offered only as that Adventure.
            if (!fromOutsideGame && !foretold && !ownExileCast && !castableWithSource
                    && !castingPermissionService.exilePlayPermissionAdmitsSomeSpell(gameData, playerId, cardId, face)) {
                return false;
            }
        }
        if (gameData.baseManaCostOf(face) == null
                || !fromOutsideGame && !gameQueryService.canCastSpellFromZone(gameData, face, Zone.EXILE, playerId)) {
            return false;
        }
        CastCandidate candidate = new CastCandidate(playerId, face, fromOutsideGame ? Zone.OUTSIDE_GAME : Zone.EXILE,
                fromOutsideGame ? playerId : entry.ownerId());
        boolean paysItsCosts = fromOutsideGame || foretold || flashforward != null
                || face.getCastingOption(ExileCast.class).isPresent()
                || castingPermissionService.exileCastPaysItsCosts(gameData, playerId, cardId, face, asAdventure);
        return checkMayBeginCast(gameData, candidate).isEmpty()
                && timingAllows(gameData, playerId, face, ctx)
                && !castingPermissionService.flashTimingRequiresAlternateCast(gameData, playerId, face)
                && exileRouteAffordable(gameData, playerId, cardId, face, foretold ? foretoldCost : null,
                flashforward, paysItsCosts, scan, pool, ctx)
                && targetsAvailable(gameData, candidate, pool, 0, true);
    }

    /**
     * Whether {@code playerId} could cast {@code card}, in exile ({@code entry}) or outside the game ({@code entry}
     * null), face down from there now with {@code pool} paying for it, as the cast from exile would accept it: a
     * permission to pay its costs covers the face-down spell
     * ({@link CastingPermissionService#exileFaceDownCastPermitted}), it may be cast from there, nothing prohibits it and
     * now is a time it may be cast, each judged by its face-down characteristics alone (CR 702.37c, 708.4).
     */
    private boolean exileFaceDownSpellAvailable(GameData gameData, UUID playerId, Card card, ExiledCardEntry entry,
                                                ManaPool pool, SpellPlayabilityContext ctx) {
        Card faceDown = CastingPermissionService.faceDownSpellCharacteristics(card);
        Zone zone = entry == null ? Zone.OUTSIDE_GAME : Zone.EXILE;
        if (entry != null && (!castingPermissionService.exileFaceDownCastPermitted(gameData, playerId, card.getId(),
                faceDown) || !gameQueryService.canCastSpellFromZone(gameData, faceDown, Zone.EXILE, playerId))) {
            return false;
        }
        CastCandidate candidate = new CastCandidate(playerId, faceDown, zone,
                entry == null ? playerId : entry.ownerId());
        return checkMayBeginCast(gameData, candidate).isEmpty()
                && timingAllows(gameData, playerId, faceDown, ctx)
                && faceDownCastAffordable(gameData, playerId, card, faceDown, zone, pool);
    }

    /**
     * Whether {3} with every change to a face-down spell's cost (CR 702.37c) is affordable from {@code pool} for
     * {@code card} cast from {@code zone} as {@code faceDown}, its face-down characteristics.
     */
    private boolean faceDownCastAffordable(GameData gameData, UUID playerId, Card card, Card faceDown, Zone zone,
                                           ManaPool pool) {
        ManaCost cost = castingCostService.applyColoredManaCostReductions(gameData, playerId, faceDown,
                new ManaCost("{3}"));
        return cost.canPay(pool, spellContext(gameData, playerId, pool, ManaSpendRules.faceDownSpell(card)
                        .withCast(ManaPaidFor.CastFacts.from(zone))),
                castingCostService.getFaceDownTotalCostChange(gameData, playerId, faceDown, zone, "{3}", 0));
    }

    /**
     * Whether some way of paying for {@code face}, cast from exile or outside the game, is affordable from
     * {@code pool} (CR 601.2f-h), with the card's own "as though it had flash" surcharge when that is what lets it be
     * cast now: life equal to its mana value, a free cast or a battlefield's alternative cost of nothing a permission
     * gives; else the foretell cost {@code foretoldCost} it is cast for, its flashforward cost or its mana cost with
     * every cost change, paid with mana of any type a permission allows, with a battlefield's alternative cost
     * (Jodah) or with convoke, each creature paying one of its own colors or generic mana (CR 702.51a); or waterbend
     * {X}, X its mana value, a permission lets it be cast for. {@code paysItsCosts} says whether a permission lets its
     * mana cost or an alternative cost be paid at all, not only a free cast (CR 118.9a).
     */
    private boolean exileRouteAffordable(GameData gameData, UUID playerId, UUID cardId, Card face,
                                         ManaCost foretoldCost, FlashforwardCast flashforward,
                                         boolean paysItsCosts, ExileScan scan, ManaPool pool,
                                         SpellPlayabilityContext ctx) {
        boolean foretold = foretoldCost != null;
        int surcharge = face.getId().equals(gameData.flashSurchargeCardId()) ? 0
                : castingPermissionService.flashSurcharge(gameData, playerId, face);
        ManaSpendContext context = manaSpendRules.contextFor(gameData, playerId, pool,
                new ManaPaidFor.Spell(face).withCast(ManaPaidFor.CastFacts.from(
                        gameData.findExiledCard(cardId) == null ? Zone.OUTSIDE_GAME : Zone.EXILE)),
                scan.snowManaAsAnyColor().contains(cardId) ? ManaSpendPermissions.snowManaAsAnyColor()
                        : ManaSpendPermissions.NONE);
        int manaValue = gameData.manaValueOf(face);
        boolean lifePayable = gameQueryService.canPayLifeForCosts(gameData, playerId, manaValue);
        boolean manaCostUnpaid = !foretold && (lifePayable && castingPermissionService
                .hasManaValueLifeAlternativeFromExiledWithSource(gameData, playerId, cardId, face)
                || castingPermissionService.exileCastIsFree(gameData, playerId, cardId, face)
                || castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, face))
                || lifePayable && castingPermissionService.hasExilePlayForLifeEqualToManaValuePermission(
                gameData, playerId, cardId);
        if (manaCostUnpaid && affordableWithoutOwnMana(gameData, playerId, face,
                gameData.findExiledCard(cardId) == null ? Zone.OUTSIDE_GAME : Zone.EXILE, pool, surcharge)) {
            return true;
        }
        if (!paysItsCosts) {
            return castingPermissionService.hasWaterbendCastFromExiledWithSourcePermission(
                    gameData, playerId, cardId, face)
                    && canPayWaterbendFromExile(gameData, playerId, face, pool, context, manaValue, surcharge);
        }
        ManaCost baseCost = foretold ? foretoldCost
                : flashforward != null ? new ManaCost(flashforward.getCost(ManaCastingCost.class)
                .map(ManaCastingCost::manaCost).orElseThrow())
                : new ManaCost(gameData.baseManaCostOf(face));
        ManaCost cost = castingCostService.applyColoredManaCostReductions(gameData, playerId, face, baseCost);
        int additionalCost = castingCostService.getCastCostModifier(gameData, playerId, face, 0, Zone.EXILE)
                + surcharge;
        List<ManaCost> payableCosts = castingCostService.withinPayableLife(gameData, playerId, cost);
        AnyManaSpending anyMana = castingPermissionService.anyManaSpending(gameData, playerId, cardId, face);
        if (anyMana.isAny() && payableCosts.stream().anyMatch(payable ->
                payable.canPayWithSpending(pool, context, additionalCost, anyMana))) {
            return true;
        }
        if (payableCosts.stream().anyMatch(payable -> payable.canPay(pool, context, additionalCost))
                || !foretold && castingCostService.canAffordAlternativeCostFromBattlefield(
                gameData, playerId, face, pool, additionalCost, Zone.EXILE)
                || (face.getKeywords().contains(Keyword.CONVOKE)
                || hasSpellCastingAbilityGrant(gameData, playerId, face, Keyword.CONVOKE, Zone.EXILE))
                && payableCosts.stream().anyMatch(payable -> ConvokePaymentSupport.chooseOfAny(payable, pool, context,
                additionalCost, castingCostService.convokeColors(gameData, ctx.battlefield())) != null)) {
            return true;
        }
        return castingPermissionService.hasWaterbendCastFromExiledWithSourcePermission(
                    gameData, playerId, cardId, face)
                && canPayWaterbendFromExile(gameData, playerId, face, pool, context, manaValue, surcharge);
    }

    /**
     * Whether {@code pool} and the untapped artifacts and creatures {@code playerId} could tap pay to cast {@code face}
     * from exile for waterbend {X}, X {@code amount}, with its cost changes and {@code surcharge}.
     */
    private boolean canPayWaterbendFromExile(GameData gameData, UUID playerId, Card face, ManaPool pool,
                                             ManaSpendContext context, int amount, int surcharge) {
        int increases = castingCostService.getTotalCostChange(gameData, playerId, face, 0, Zone.EXILE, false, false,
                "{" + amount + "}", surcharge);
        return canPayWithWaterbendTaps(gameData, playerId, pool, context, new ManaCost("{0}"), increases,
                WaterbendCost.x(), amount);
    }

    /**
     * Every way {@code playerId}, holding priority while no choice is pending, could cast or play the top card of a
     * library open to them ({@link CastingPermissionService#findLibraryTopOwners}) right now with {@code pool} paying
     * for it, through the permissions that let it be ({@link CastOption.Route#SOURCE_PERMISSION}), as the cast from
     * the top of a library judges it: the libraries in that order, each top card face down when it has morph or
     * disguise (CR 702.37c), with each of its {@link #playableFaces} and its Adventure (CR 716.3a). Empty for a player
     * who can't act now.
     */
    public List<CastOption> libraryTopCasts(GameData gameData, UUID playerId, ManaPool pool) {
        return List.copyOf(libraryTopCastFaces(gameData, playerId, pool).keySet());
    }

    /**
     * {@link #libraryTopCasts}, each with the characteristics it was found castable or playable with: the first of a
     * split card's halves that may be cast, a modal double-faced card's back face, the face-down characteristics, the
     * Adventure's. In the same order.
     */
    public Map<CastOption, Card> libraryTopCastFaces(GameData gameData, UUID playerId, ManaPool pool) {
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) {
            return Map.of();
        }
        return gameQueryService.withQueryScope(gameData, () -> {
            SpellPlayabilityContext ctx = buildSpellPlayabilityContext(gameData, playerId);
            Map<CastOption, Card> options = new LinkedHashMap<>();
            for (UUID libraryOwnerId : castingPermissionService.findLibraryTopOwners(gameData, playerId)) {
                List<Card> library = gameData.playerDecks.get(libraryOwnerId);
                if (library == null || library.isEmpty()) {
                    continue;
                }
                Card topCard = library.getFirst();
                if (topCard.getMorphCost() != null) {
                    Card faceDown = CastingPermissionService.faceDownSpellCharacteristics(topCard);
                    if (libraryTopSpellAvailable(gameData, playerId, libraryOwnerId, topCard, faceDown, true, pool,
                            ctx)) {
                        options.putIfAbsent(libraryTopOption(libraryOwnerId, topCard, CastOption.Face.FACE_DOWN,
                                false), faceDown);
                    }
                }
                for (Map.Entry<CastOption.Face, Card> face : playableFaces(topCard)) {
                    Card characteristics = face.getValue();
                    boolean land = characteristics.hasType(CardType.LAND);
                    boolean available = land
                            ? landPlayLegality.check(gameData, new CastCandidate(playerId, characteristics,
                            Zone.LIBRARY, libraryOwnerId), pool).isEmpty()
                            : libraryTopSpellAvailable(gameData, playerId, libraryOwnerId, topCard, characteristics,
                            false, pool, ctx);
                    if (available) {
                        options.putIfAbsent(libraryTopOption(libraryOwnerId, topCard, face.getKey(), land),
                                characteristics);
                    }
                }
                Card adventure = topCard.hasType(CardType.LAND) ? null
                        : CastingPermissionService.adventureSpellCharacteristics(topCard);
                if (adventure != null && libraryTopSpellAvailable(gameData, playerId, libraryOwnerId, topCard,
                        adventure, false, pool, ctx)) {
                    options.putIfAbsent(libraryTopOption(libraryOwnerId, topCard, CastOption.Face.ADVENTURE, false),
                            adventure);
                }
            }
            return Collections.unmodifiableMap(options);
        });
    }

    /**
     * Whether {@code playerId}, holding priority while no choice is pending, could plot the top card of their library
     * now with {@code pool} paying for it (CR 116.2k): a permission lets them, it is a time to plot
     * ({@link #isPlotTiming}) and the plot cost can be paid.
     */
    public boolean canPlotLibraryTop(GameData gameData, UUID playerId, ManaPool pool) {
        List<Card> library = gameData.playerDecks.get(playerId);
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))
                || library == null || library.isEmpty() || pool == null || !isPlotTiming(gameData, playerId)
                || !castingPermissionService.canPlotNonlandCardsFromTopOfLibrary(gameData, playerId,
                library.getFirst())) {
            return false;
        }
        ManaSpendContext context = ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool,
                new ManaPaidFor.SpecialAction());
        return castingCostService.withinPayableLife(gameData, playerId,
                        castingCostService.libraryTopPlotCost(gameData, playerId, library.getFirst(), pool, context))
                .stream().anyMatch(payable -> payable.canPay(pool, context, 0));
    }

    /**
     * Whether {@code playerId}, holding priority while no choice is pending, could plot {@code card} from their hand
     * now with {@code pool} paying for it (CR 116.2k): it is a time to plot ({@link #isPlotTiming}) and the plot cost
     * can be paid.
     */
    public boolean canPlotHandCard(GameData gameData, UUID playerId, Card card, ManaPool pool) {
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData)) || pool == null
                || !isPlotTiming(gameData, playerId)) {
            return false;
        }
        return castingCostService.handPlotCost(gameData, playerId, card)
                .filter(cost -> {
                    ManaSpendContext context = ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool,
                            new ManaPaidFor.SpecialAction());
                    int modifier = castingCostService.getPlotCostModifier(gameData, playerId, card);
                    return castingCostService.withinPayableLife(gameData, playerId, cost).stream()
                            .anyMatch(payable -> payable.canPay(pool, context, modifier));
                }).isPresent();
    }

    /** Whether now is a time {@code playerId} may plot a card: their main phase, the stack empty (CR 702.170a). */
    public static boolean isPlotTiming(GameData gameData, UUID playerId) {
        return playerId.equals(gameData.activePlayerId) && gameData.stack.isEmpty()
                && (gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN);
    }

    private static CastOption libraryTopOption(UUID libraryOwnerId, Card topCard, CastOption.Face face,
                                               boolean landPlay) {
        return new CastOption(Zone.LIBRARY, libraryOwnerId, topCard.getId(), 0, face,
                CastOption.Route.SOURCE_PERMISSION, landPlay);
    }

    /**
     * Whether {@code playerId} could cast {@code face}, characteristics of {@code topCard} on top of
     * {@code libraryOwnerId}'s library (its face-down ones when {@code faceDown}), from there now with {@code pool}
     * paying for it, as the cast from the top of a library would accept it: a permission covers it — one to cast it
     * without paying its mana cost, one to pay life equal to its mana value rather than its mana cost, or one to pay its
     * costs, the only one a face-down cast may use (CR 601.3, 118.9a); a spell cast for its mana cost has one;
     * spells may be cast from libraries; nothing prohibits it ({@link #checkMayBeginCast}); now is a time it may be
     * cast from there, by its card type, a permission's flash, its own timing restriction and its cast condition; it
     * doesn't need an alternative cost to be cast as though it had flash; some way of paying for it is affordable
     * ({@link #libraryTopRouteAffordable}); a legal set of targets exists (CR 601.2c) and its additional costs that
     * need graveyard cards can be paid (CR 601.2b).
     */
    private boolean libraryTopSpellAvailable(GameData gameData, UUID playerId, UUID libraryOwnerId, Card topCard,
                                             Card face, boolean faceDown, ManaPool pool,
                                             SpellPlayabilityContext ctx) {
        boolean freePlay = !faceDown
                && castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId, face);
        boolean lifePermission = !faceDown && castingPermissionService
                .canCastFromTopOfLibraryByPayingLifeEqualToManaValue(gameData, playerId, face);
        boolean costPermission = castingPermissionService.canCastFromTopOfLibraryNormally(gameData, playerId, face);
        if (!freePlay && !lifePermission && !costPermission
                || !faceDown && !freePlay && !lifePermission && gameData.baseManaCostOf(face) == null) {
            return false;
        }
        if (!gameQueryService.canPlayerCastSpellsFromZone(gameData, playerId, Zone.LIBRARY)
                || !gameQueryService.canCastSpellFromZone(gameData, face, Zone.LIBRARY, playerId)) {
            return false;
        }
        CastCandidate candidate = new CastCandidate(playerId, face, Zone.LIBRARY, libraryOwnerId);
        boolean flashGrant = castingPermissionService.hasTopLibraryFlashGrant(gameData, playerId, face);
        return checkMayBeginCast(gameData, candidate).isEmpty()
                && timingAllows(gameData, playerId, face, ctx, true)
                && (faceDown || flashGrant
                || !castingPermissionService.flashTimingRequiresAlternateCast(gameData, playerId, face))
                && libraryTopRouteAffordable(gameData, playerId, topCard, face, faceDown, freePlay, lifePermission,
                costPermission, flashGrant, pool, ctx)
                && targetsAvailable(gameData, candidate, pool, 0, true)
                && (faceDown || additionalCostsPayable(gameData, candidate, pool,
                !freePlay && !lifePermission, true));
    }

    /**
     * Whether some way of paying for {@code face}, cast from the top of a library, is affordable from {@code pool}
     * (CR 601.2f-h): face down, {3} with every change to a face-down spell's cost (CR 702.37c); else a free play, life
     * equal to its mana value its caster can pay, or, through a permission to pay its costs, a battlefield's
     * alternative cost of nothing, its mana cost with every cost change and the card's own "as though it had flash"
     * surcharge unless the permission gives it flash, paid with mana of any type a permission allows, with a
     * battlefield's alternative cost (Jodah), with convoke, each creature paying one of its own colors or generic mana
     * (CR 702.51a), with the reduction a legal target choice gives, or one of its alternative costs that reach the
     * library other than a morph or disguise card's own {3}, which casts it face down.
     */
    private boolean libraryTopRouteAffordable(GameData gameData, UUID playerId, Card topCard, Card face,
                                              boolean faceDown, boolean freePlay, boolean lifePermission,
                                              boolean costPermission, boolean flashGrant, ManaPool pool,
                                              SpellPlayabilityContext ctx) {
        if (faceDown) {
            return faceDownCastAffordable(gameData, playerId, topCard, face, Zone.LIBRARY, pool);
        }
        int surcharge = flashGrant || face.getId().equals(gameData.flashSurchargeCardId()) ? 0
                : castingPermissionService.flashSurcharge(gameData, playerId, face);
        boolean manaCostUnpaid = freePlay || lifePermission
                && gameQueryService.canPayLifeForCosts(gameData, playerId, gameData.manaValueOf(face))
                || costPermission && castingCostService.hasAlternativeZeroCostFromBattlefield(
                gameData, playerId, face, Zone.LIBRARY);
        if (manaCostUnpaid
                && affordableWithoutOwnMana(gameData, playerId, face, Zone.LIBRARY, pool, surcharge)) {
            return true;
        }
        if (!costPermission) {
            return false;
        }
        ManaSpendContext context = spellContext(gameData, playerId, pool,
                new ManaPaidFor.Spell(face).withCast(ManaPaidFor.CastFacts.from(Zone.LIBRARY)));
        ManaCost cost = castingCostService.applyColoredManaCostReductions(gameData, playerId, face,
                new ManaCost(gameData.baseManaCostOf(face)));
        int additionalCost = castingCostService.getCastCostModifier(gameData, playerId, face, 0, Zone.LIBRARY)
                + surcharge;
        List<ManaCost> payableCosts = castingCostService.withinPayableLife(gameData, playerId, cost);
        return payableCosts.stream().anyMatch(payable -> payable.canPay(pool, context, additionalCost))
                || castingPermissionService.canSpendAnyManaTypeToCast(gameData, playerId, face)
                && payableCosts.stream().anyMatch(payable -> payable.canPayAsGeneric(pool, 0, additionalCost))
                || castingCostService.canAffordAlternativeCostFromBattlefield(
                gameData, playerId, face, pool, additionalCost, Zone.LIBRARY)
                || (face.getKeywords().contains(Keyword.CONVOKE)
                || hasSpellCastingAbilityGrant(gameData, playerId, face, Keyword.CONVOKE, Zone.LIBRARY))
                && payableCosts.stream().anyMatch(payable -> ConvokePaymentSupport.chooseOfAny(payable, pool, context,
                additionalCost, castingCostService.convokeColors(gameData, ctx.battlefield())) != null)
                || (castingCostService.hasTargetBasedCastCostReduction(face)
                || castingCostService.hasTargetingSpellCostReduction(gameData, playerId))
                && canAffordWithTargetingReduction(gameData, playerId, face, cost, pool, context, additionalCost)
                || gameQueryService.handAlternativeCosts(gameData, playerId, face, null, Zone.LIBRARY).stream()
                .filter(alternative -> !alternative.isPrinted() || face.getMorphCost() == null)
                .anyMatch(alternative -> castingCostService.canPayHandAlternativeCost(
                        gameData, playerId, face, alternative, 0, pool, Zone.LIBRARY));
    }

    /**
     * The mana each untapped creature on {@code battlefield} could contribute to a convoke payment (CR 702.51a), one of
     * its colors or generic, at most {@code maxSources} of them when positive.
     */
    private List<ManaColor> availableConvokeContributions(GameData gameData, List<Permanent> battlefield,
                                                         int maxSources) {
        List<ManaColor> contributions = new ArrayList<>();
        if (battlefield == null) {
            return contributions;
        }
        for (Permanent permanent : battlefield) {
            if (!gameQueryService.isCreature(gameData, permanent) || permanent.isTapped()
                    || gameQueryService.cantBeChosen(gameData, permanent)) {
                continue;
            }
            Set<CardColor> colors = gameQueryService.getEffectiveColors(gameData, permanent);
            ManaColor contribution = colors == null || colors.isEmpty()
                    ? null
                    : colors.stream()
                    .map(color -> ManaColor.fromCode(color.getCode()))
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(null);
            contributions.add(contribution);
            if (maxSources > 0 && contributions.size() >= maxSources) {
                break;
            }
        }
        return contributions;
    }

    /** Checks the mana plus artifact/creature contributions for a spell's Waterbend cost. */
    private boolean canPayWaterbendCost(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                         ManaSpendContext context, ManaCost spellCost, int additionalGenericCost) {
        WaterbendCost waterbend = card.getCastingCosts().stream()
                .filter(WaterbendCost.class::isInstance)
                .map(WaterbendCost.class::cast)
                .findFirst()
                .orElse(null);
        if (waterbend == null) {
            return true;
        }
        if (waterbend.optional()) {
            return true;
        }
        return canPayWithWaterbendTaps(gameData, playerId, pool, context, spellCost, additionalGenericCost,
                waterbend, 0);
    }

    /**
     * Whether {@code pool} and the untapped artifacts and creatures {@code playerId} could tap for {@code waterbend},
     * each paying one generic mana of it and no other (CR 701.67b), pay {@code cost}, {@code additionalGenericCost}
     * more generic mana and that waterbend.
     */
    private boolean canPayWithWaterbendTaps(GameData gameData, UUID playerId, ManaPool pool, ManaSpendContext context,
                                            ManaCost cost, int additionalGenericCost, WaterbendCost waterbend,
                                            int xValue) {
        int amount = waterbend.effectiveAmount(xValue);
        int taps = Math.min(amount, additionalSpellCostService.costPermanentCandidates(gameData, playerId, waterbend)
                .size());
        return cost.canPayWithConvoke(pool, context, additionalGenericCost + amount, Collections.nCopies(taps, null));
    }

    private boolean hasSpellCastingAbilityGrant(GameData gameData, UUID playerId, Card card,
                                                Keyword ability, Zone sourceZone) {
        return gameQueryService.hasSpellCastingAbilityGrant(gameData, playerId, card, ability, sourceZone);
    }
}
