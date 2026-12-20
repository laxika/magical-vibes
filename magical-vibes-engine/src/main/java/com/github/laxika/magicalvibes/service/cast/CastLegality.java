package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.*;
import com.github.laxika.magicalvibes.model.effect.*;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.HandCastCardCharacteristicsService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.spell.SplitCards;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Whether a player may cast a spell (CR 601.3) or play a land, asked the same way by what availability offers and by
 * the cast itself.
 *
 * <p>{@link #refusal} and {@link #check} are what the cast asks before it announces anything: the zone the spell is
 * cast from must let it be cast from there, and no rule or effect may prohibit it
 * ({@link CastingPermissionService#spellProhibition}). A spell's timing, its targets and its costs are judged by the
 * cast with what it announces.
 *
 * <p>Availability asks more, as it has no announced choices: whether {@link #available} a face is now, which adds that
 * now is a time it may be cast, that some legal set of targets exists ({@link #targetsAvailable}, CR 601.2c) and that
 * some way of paying for it is affordable from a given pool ({@link #affordable}, CR 601.2f-h); a land face is judged by
 * {@link LandPlayLegality}. {@link #legalCasts} lists every way a player could cast a card or play a land from a hand
 * (their own, or another player's under Sen Triplets), from the command zone or from their graveyard, where each
 * permission a card may be cast through is its own route with its own cost, and {@link #cardAvailable} answers the
 * same question for a single card in a hand or the command zone, so the two always agree.
 *
 * <p>Nothing here changes the game, with one exception: a card in the command zone is judged with
 * {@link GameData#commandCastPlayerId} and {@link GameData#commandCastCardId} naming it while it is judged, because the
 * commander tax and the cast zone that {@link CastingCostService}'s alternative-cost and kicker helpers and
 * {@link ManaSpendRules#castFacts} price a cast by are read from them. They are set under the game's lock and restored
 * before it is released ({@link #judgedFromItsZone}).
 */
@Service
@RequiredArgsConstructor
public class CastLegality {

    private static final GameText CAST_ONLY_FROM_GRAVEYARD = GameText.plain("Card cannot be cast from hand");
    private static final GameText HAND_CASTS_RESTRICTED = GameText.plain("Card is not playable");

    private final CastingPermissionService castingPermissionService;
    private final GameQueryService gameQueryService;
    private final ValidTargetService validTargetService;
    private final CastingCostService castingCostService;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ManaSpendRules manaSpendRules;
    private final LandPlayLegality landPlayLegality;

    /**
     * Why {@code candidate} can't begin to be cast now, or {@code null} when it may: a card cast only from a graveyard
     * cast from elsewhere, a restriction on casting spells from the hand cast from
     * ({@link CastingPermissionService#isSpellCastingFromHandRestricted(GameData, UUID, boolean)}), or a prohibition on
     * the spell ({@link CastingPermissionService#spellProhibition}).
     */
    public GameText refusal(GameData gameData, CastCandidate candidate) {
        if (candidate.face().isCastOnlyFromGraveyard() && candidate.zone() != Zone.GRAVEYARD) {
            return CAST_ONLY_FROM_GRAVEYARD;
        }
        if (candidate.zone() == Zone.HAND && castingPermissionService.isSpellCastingFromHandRestricted(
                gameData, candidate.playerId(), !candidate.fromAnotherPlayersHand())) {
            return HAND_CASTS_RESTRICTED;
        }
        return castingPermissionService.spellProhibition(gameData, candidate.playerId(), candidate.face());
    }

    /** Throws {@link #refusal} as a {@link GameActionException} when {@code candidate} can't begin to be cast now. */
    public void check(GameData gameData, CastCandidate candidate) {
        GameText refusal = refusal(gameData, candidate);
        if (refusal != null) {
            throw new GameActionException(refusal);
        }
    }

    /**
     * Every way {@code playerId}, holding priority while no choice is pending, could cast a card or play a land right
     * now with {@code pool} paying for it: from their own hand, from their command zone, from their graveyard and from
     * the hand of the player Sen Triplets lets them play from. Empty for a player who can't act now.
     */
    public List<CastOption> legalCasts(GameData gameData, UUID playerId, ManaPool pool) {
        return gameQueryService.withQueryScope(gameData, () -> {
            List<CastOption> options = new ArrayList<>(legalCasts(gameData, playerId, Zone.HAND, playerId, pool, 0));
            options.addAll(legalCasts(gameData, playerId, Zone.COMMAND, playerId, pool, 0));
            options.addAll(legalCasts(gameData, playerId, Zone.GRAVEYARD, playerId, pool, 0));
            UUID handOwnerId = gameData.handPlayableBy(playerId);
            if (gameData.canPlayFromHandOf(playerId, handOwnerId)) {
                options.addAll(legalCasts(gameData, playerId, Zone.HAND, handOwnerId, pool, 0));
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
                judgedFromItsZone(gameData, candidate, () -> waysFromItsZone(gameData, candidate, true, pool,
                        extraConvokeMana, 0, ctx)).forEach((face, way) -> options.add(new CastOption(zone,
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
        return judgedFromItsZone(gameData, candidate, () -> !waysFromItsZone(gameData, candidate,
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
        return judgedFromItsZone(gameData, candidate, () -> !waysOfCard(gameData, candidate, pool, 0,
                additionalGenericCost, buildSpellPlayabilityContext(gameData, candidate.playerId())).isEmpty());
    }

    /**
     * {@link #available}, without asking whether a legal set of targets exists: the cast has declared them, and judges
     * them itself. Its Adventure or Omen is still judged with its targets.
     */
    public boolean availableWithDeclaredTargets(GameData gameData, CastCandidate candidate, ManaPool pool,
                                                int additionalGenericCost) {
        return judgedFromItsZone(gameData, candidate, () -> {
            SpellPlayabilityContext ctx = buildSpellPlayabilityContext(gameData, candidate.playerId());
            Card card = candidate.face();
            if (isPlanar(card)) {
                return false;
            }
            Card spellFace = adventureOrOmenFace(card);
            if (spellFace != null && !waysOfCard(gameData, candidate.withFace(spellFace), pool, 0,
                    additionalGenericCost, ctx).isEmpty()) {
                return true;
            }
            return faceWay(gameData, candidate, pool, 0, additionalGenericCost, ctx, true) != Way.NONE;
        });
    }

    /**
     * Whether {@code candidate}, one face exactly as given, could be cast now with {@code pool} paying for it (or, for a
     * land face, played): nothing refuses it ({@link #refusal}), now is a time it may be cast, some legal set of
     * targets exists ({@link #targetsAvailable}), the additional costs that need cards in a graveyard can be paid
     * (CR 601.2b) and some way of paying for it is affordable ({@link #affordable}).
     */
    public boolean available(GameData gameData, CastCandidate candidate, ManaPool pool) {
        return judgedFromItsZone(gameData, candidate, () -> faceWay(gameData, candidate, pool, 0, 0,
                buildSpellPlayabilityContext(gameData, candidate.playerId()), false) != Way.NONE);
    }

    /**
     * Whether a legal set of targets could be chosen for {@code candidate}, a spell face, with {@code pool} paying for
     * it (CR 601.2c): one whose declared targets are all optional needs none; X is judged at the largest X the pool
     * pays, as X is announced before targets are chosen (CR 601.2b); a kicked spell's targets count when the kicker
     * is affordable; a spell cast with flash only when it targets a certain permanent needs such a target; and a spell
     * that targets cards in a graveyard needs as many there as it must target.
     */
    public boolean targetsAvailable(GameData gameData, CastCandidate candidate, ManaPool pool) {
        return judgedFromItsZone(gameData, candidate, () -> targetsAvailable(gameData, candidate, pool, 0, false));
    }

    /**
     * Whether some way of paying for {@code candidate}, a spell face cast from its zone, is affordable from
     * {@code pool}.
     */
    public boolean affordable(GameData gameData, CastCandidate candidate, ManaPool pool) {
        return judgedFromItsZone(gameData, candidate, () -> affordable(gameData, candidate, pool, 0, 0,
                buildSpellPlayabilityContext(gameData, candidate.playerId())));
    }

    /** How a face may be used now: not at all, cast as a spell, or played as a land. */
    private enum Way { NONE, CAST, PLAY_LAND }

    /** Per-player values shared by every card's availability check; computed once per scan. */
    private record SpellPlayabilityContext(boolean isActivePlayer, boolean isMainPhase, boolean stackEmpty,
                                           Set<String> forbiddenCardNames,
                                           CastingCostService.CostModifierSnapshot costSnapshot,
                                           List<Permanent> battlefield) {
    }

    private SpellPlayabilityContext buildSpellPlayabilityContext(GameData gameData, UUID playerId) {
        if (gameData.wordOfCommandCastingCard && playerId.equals(gameData.wordOfCommandControlledPlayerId)) {
            // The chosen card is played during Word of Command's resolution, ignoring timing (CR 608.2g).
            return new SpellPlayabilityContext(
                    true, true, true,
                    castingPermissionService.getForbiddenCardNames(gameData, playerId),
                    castingCostService.buildCostModifierSnapshot(gameData, playerId),
                    gameData.playerBattlefields.get(playerId));
        }
        return new SpellPlayabilityContext(
                playerId.equals(gameData.activePlayerId),
                gameData.currentStep == TurnStep.PRECOMBAT_MAIN || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN,
                gameData.stack.isEmpty(),
                castingPermissionService.getForbiddenCardNames(gameData, playerId),
                castingCostService.buildCostModifierSnapshot(gameData, playerId),
                gameData.playerBattlefields.get(playerId));
    }

    /**
     * Runs {@code judge} for {@code candidate}. A card in the command zone is judged with {@link GameData}'s
     * commander-cast fields naming it, as a cast from there sets them, unless they already name its caster: the commander
     * tax and the cast zone {@link CastingCostService}'s alternative-cost and kicker helpers and
     * {@link ManaSpendRules#castFacts} price a cast with are read from them. They are set under the game's lock and
     * restored before it is released, so no other reader sees them.
     */
    private <T> T judgedFromItsZone(GameData gameData, CastCandidate candidate, Supplier<T> judge) {
        if (candidate.zone() != Zone.COMMAND || candidate.playerId().equals(gameData.commandCastPlayerId)) {
            return judge.get();
        }
        synchronized (gameData) {
            UUID previousPlayerId = gameData.commandCastPlayerId;
            UUID previousCardId = gameData.commandCastCardId;
            gameData.commandCastPlayerId = candidate.playerId();
            gameData.commandCastCardId = candidate.face().getId();
            try {
                return judge.get();
            } finally {
                gameData.commandCastPlayerId = previousPlayerId;
                gameData.commandCastCardId = previousCardId;
            }
        }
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
        if (!ways.isEmpty() && !discardCostPayable(gameData, playerId, effective)) {
            return Map.of();
        }
        return ways;
    }

    /**
     * Whether {@code card}'s "discard a card" additional cost, if it has one, has another card to discard or an
     * alternative that is payable (Lightning Axe's mana) (CR 601.2b).
     */
    private boolean discardCostPayable(GameData gameData, UUID playerId, Card card) {
        List<Integer> discardable = castingCostService.validDiscardCostIndices(gameData, playerId, card);
        return discardable == null || !discardable.isEmpty()
                || castingCostService.canPayAdditionalSpellCosts(gameData, playerId, card);
    }

    /**
     * The ways {@code candidate}'s card exactly as given may be used now: its front face, a modal double-faced card's
     * back face judged under the card's identity, so what the card perpetually has applies to it too (CR 712.8c), and
     * an Adventure or Omen judged by its own characteristics (CR 716.3a). A planar card is never cast.
     */
    private Map<CastOption.Face, Way> waysOfCard(GameData gameData, CastCandidate candidate, ManaPool pool,
                                                 int extraConvokeMana, int additionalGenericCost,
                                                 SpellPlayabilityContext ctx) {
        Map<CastOption.Face, Way> ways = new EnumMap<>(CastOption.Face.class);
        Card card = candidate.face();
        addFaceWays(gameData, candidate, CastOption.Face.FRONT, pool, extraConvokeMana, additionalGenericCost, ctx,
                ways);
        if (card.isModalDoubleFaced() && card.getBackFaceCard() != null) {
            addFaceWays(gameData, candidate.withFace(card.createRuntimeCopyWithFace(card.getBackFaceCard())),
                    CastOption.Face.BACK, pool, extraConvokeMana, additionalGenericCost, ctx, ways);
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
        Way way = faceWay(gameData, candidate, pool, extraConvokeMana, additionalGenericCost, ctx, false);
        if (way != Way.NONE) {
            ways.putIfAbsent(face, way);
        }
    }

    private static boolean isPlanar(Card card) {
        return card.getType() != null && card.getType().isPlanar();
    }

    /** The Adventure or Omen {@code card} may be cast as, or {@code null}. */
    private static Card adventureOrOmenFace(Card card) {
        return (card.getCastingOption(OmenCast.class).isPresent()
                || card.getCastingOption(AdventureCast.class).isPresent()) ? card.getBackFaceCard() : null;
    }

    /**
     * How {@code candidate}, one face exactly as given, may be used now: a land face played as a land
     * ({@link LandPlayLegality}) or cast as a spell, a spell face cast when it may be cast now, some legal set of
     * targets exists unless {@code targetsAlreadyDeclared}, and its additional costs that need graveyard cards can be
     * paid.
     */
    private Way faceWay(GameData gameData, CastCandidate candidate, ManaPool pool, int extraConvokeMana,
                        int additionalGenericCost, SpellPlayabilityContext ctx, boolean targetsAlreadyDeclared) {
        Card card = candidate.face();
        if (isPlanar(card)) {
            return Way.NONE;
        }
        if (card.hasType(CardType.LAND)) {
            if (landPlayLegality.refusal(gameData, candidate, pool) == null) {
                return Way.PLAY_LAND;
            }
            // The 601.2c/601.2b filters below never apply to a land.
            return castableAsSpell(gameData, candidate, pool, extraConvokeMana, additionalGenericCost, ctx)
                    ? Way.CAST : Way.NONE;
        }
        return castableAsSpell(gameData, candidate, pool, extraConvokeMana, additionalGenericCost, ctx)
                && targetsAvailable(gameData, candidate, pool, additionalGenericCost, targetsAlreadyDeclared)
                && additionalCostsPayable(gameData, candidate, pool)
                ? Way.CAST : Way.NONE;
    }

    private boolean targetsAvailable(GameData gameData, CastCandidate candidate, ManaPool pool,
                                     int additionalGenericCost, boolean targetsAlreadyDeclared) {
        UUID playerId = candidate.playerId();
        Card card = candidate.face();
        ManaSpendContext spendContext = spellContext(gameData, playerId, pool, card);
        // MTG rule 601.2c: a spell can't be cast unless a legal set of targets can be chosen for it.
        // Spells whose declared targets are all optional ("up to one/N target …") can always be
        // cast by choosing zero targets, even if no legal target exists (e.g. Stress Dream).
        List<CardEffect> targetingSpellEffects = EffectResolution.resolveEffects(
                card.getCastingCostsAndSpellEffects(), false, null);
        boolean needsSpellCastTarget = EffectResolution.needsSpellCastTarget(
                targetingSpellEffects, card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
        Integer maxXValue = maxAnnounceableX(gameData, card, pool, spendContext);
        if (!targetsAlreadyDeclared
                && card.getFlashCastTargetPredicate() != null
                && !castingPermissionService.sorceryTimingAvailable(gameData, playerId)
                && !hasValidFlashCastTarget(gameData, card, playerId, maxXValue)) {
            return false;
        }
        boolean externalXCanBeZero = maxXValue == null
                && card.hasXScaledTargets()
                && card.getEffectiveMinTargets(0) == 0;
        List<CardEffect> expandedTargetingEffects = EffectResolution.expandConditionalTargetingEffects(
                targetingSpellEffects);
        List<CardEffect> declaredTargetEffects = expandedTargetingEffects.stream()
                .filter(effect -> effect.targetSpec().declaredTarget() != null)
                .toList();
        boolean allEffectTargetsOptional = !declaredTargetEffects.isEmpty()
                && declaredTargetEffects.stream()
                        .allMatch(effect -> effect instanceof TargetedGraveyardCardsEffect targetCards
                        && !targetCards.targetPlayer()
                        || effect instanceof IndependentlyTargetedGraveyardCardsEffect
                        && effect.hasOptionalTarget()
                        || effect instanceof ReturnCardFromGraveyardEffect returnEffect
                        && returnEffect.upTo()
                        || effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnEffect
                        && (returnEffect.xScaled() || returnEffect.minTargets() == 0)
                        || effect instanceof DealDividedDamageEffect dividedDamage
                        && dividedDamage.maxTargets() == 0);
        boolean allTargetsOptional = allEffectTargetsOptional || !card.getTargetGroups().isEmpty()
                && (card.getMinTargets() == 0
                || maxXValue != null && card.getEffectiveMinTargets(maxXValue) == 0
                || externalXCanBeZero);
        if (!targetsAlreadyDeclared && !allTargetsOptional && needsSpellCastTarget) {
            boolean hasValidTarget = validTargetService.hasValidTargetsForSpell(
                    gameData, card, playerId, maxXValue);
            if (!hasValidTarget && canAffordKickerCost(gameData, playerId, card, pool, additionalGenericCost)) {
                int kickerXValue = maxXValue != null ? maxXValue : 0;
                hasValidTarget = card.getEffectiveMinTargets(kickerXValue, true) == 0
                        || validTargetService.hasValidTargetsForSpell(
                        gameData, card, playerId, maxXValue, true);
            }
            if (!hasValidTarget) {
                return false;
            }
        }

        // MTG rule 601.2c: "two target creature cards in your graveyard" can't be cast without two there to target.
        CardSubject.TargetGraveyardCards graveyardTargets = EffectResolution.targetGraveyardCards(targetingSpellEffects);
        if (graveyardTargets != null && graveyardTargets.minTargets() > 0
                && !validTargetService.hasRequiredGraveyardCardTargets(gameData, card, targetingSpellEffects, playerId)) {
            return false;
        }

        return true;
    }

    /**
     * Whether {@code candidate}'s additional costs that need cards in its caster's graveyard can be paid (CR 601.2b):
     * an exact number of cards to exile from there, or exiling them or paying mana instead.
     */
    private boolean additionalCostsPayable(GameData gameData, CastCandidate candidate, ManaPool pool) {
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
                    .filter(c -> (exileCost.requiredType() == null || c.hasType(exileCost.requiredType()))
                            && (exileCost.predicate() == null
                            || predicateEvaluationService.matchesCardPredicate(c, exileCost.predicate(), null, gameData)))
                    .count();
            if (matchingCount < exileCost.count()) {
                return false;
            }
        }

        // "Exile N cards from your graveyard or pay {m}": the mana alternative is checked against this pool.
        AnyOfCost exileOrPayCost = card.getCastingCosts().stream()
                .filter(AnyOfCost.class::isInstance).map(AnyOfCost.class::cast)
                .filter(cost -> cost.alternatives().stream().anyMatch(alternative ->
                        alternative instanceof ExileCardsFromGraveyardCost exile && exile.exactFromYourGraveyard())
                        && cost.alternatives().stream().anyMatch(PayManaCost.class::isInstance))
                .findFirst().orElse(null);
        if (exileOrPayCost != null) {
            ExileCardsFromGraveyardCost exileAlternative = exileOrPayCost.alternatives().stream()
                    .filter(ExileCardsFromGraveyardCost.class::isInstance)
                    .map(ExileCardsFromGraveyardCost.class::cast)
                    .filter(ExileCardsFromGraveyardCost::exactFromYourGraveyard).findFirst().orElseThrow();
            PayManaCost manaAlternative = exileOrPayCost.alternatives().stream()
                    .filter(PayManaCost.class::isInstance).map(PayManaCost.class::cast).findFirst().orElseThrow();
            List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
            long matchingCount = graveyard.stream()
                    .filter(c -> (exileAlternative.requiredType() == null || c.hasType(exileAlternative.requiredType()))
                            && (exileAlternative.predicate() == null
                            || predicateEvaluationService.matchesCardPredicate(c, exileAlternative.predicate(), null, gameData)))
                    .count();
            if (matchingCount < exileAlternative.count()
                    && !castingCostService.canPayManaAlternative(gameData, playerId, card, manaAlternative, pool)) {
                return false;
            }
        }

        return true;
    }

    /** {@code playerId}'s payment from {@code pool} for casting {@code card}: the restricted mana units it meets. */
    private ManaSpendContext spellContext(GameData gameData, UUID playerId, ManaPool pool, Card card) {
        return spellContext(gameData, playerId, pool, new ManaPaidFor.Spell(card));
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

    private boolean canAffordKickerCost(GameData gameData, UUID playerId, Card card,
                                        ManaPool pool, int additionalGenericCost) {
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

        ManaSpendContext kickedContext = spellContext(gameData, playerId, pool, ManaPaidFor.Spell.kicked(card, true));

        String combinedManaCost = ownManaCost + kicker.cost();
        if (additionalGenericCost > 0) {
            combinedManaCost += "{" + additionalGenericCost + "}";
        }
        ManaCost totalCost = new ManaCost(combinedManaCost)
                .increasedBy(gameData.perpetualManaCostIncreases.get(card.getId()));
        if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
            totalCost = totalCost.withBlackManaAsPhyrexian();
        }
        int kickerXValue = totalCost.hasX() ? totalCost.calculateMaxX(pool, kickedContext, 0) : 0;
        if (kicker.xUsesEachColorAtMostOnce() && kicker.hasXColorRestriction() && totalCost.hasX()) {
            int maxByColor = totalCost.calculateMaxX(pool, kickedContext, kicker.xColorRestrictions(), 0);
            int maxDistinct = 0;
            for (ManaColor color : kicker.xColorRestrictions()) {
                if (pool.get(color) > 0) {
                    maxDistinct++;
                }
            }
            kickerXValue = Math.min(maxByColor, maxDistinct);
        }
        return totalCost.canPay(pool, kickedContext, kickerXValue);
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
        ChooseOneEffect modal = card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst().orElse(null);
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
     * ({@link #refusal}), now is a time it may be cast ({@link #timingAllows}) and some way of paying for it is
     * affordable ({@link #affordable}).
     */
    private boolean castableAsSpell(GameData gameData, CastCandidate candidate, ManaPool pool, int extraConvokeMana,
                                    int additionalGenericCost, SpellPlayabilityContext ctx) {
        return refusal(gameData, candidate) == null
                && timingAllows(gameData, candidate.playerId(), candidate.face(), ctx)
                && affordable(gameData, candidate, pool, extraConvokeMana, additionalGenericCost, ctx);
    }

    /**
     * Whether now is a time {@code card} may be cast: its card type's timing (or a flash permission), and, for a card
     * with a mana cost, its own "cast this spell only ..." restriction and cast condition.
     */
    private boolean timingAllows(GameData gameData, UUID playerId, Card card, SpellPlayabilityContext ctx) {
        if (!castingPermissionService.canCastWithTiming(gameData, playerId, card,
                ctx.isActivePlayer(), ctx.isMainPhase(), ctx.stackEmpty())) {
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
     * reduction a sacrifice, a counter removal or a legal target choice gives.
     */
    private boolean affordable(GameData gameData, CastCandidate candidate, ManaPool pool, int extraConvokeMana,
                               int additionalGenericCost, SpellPlayabilityContext ctx) {
        UUID playerId = candidate.playerId();
        Card card = candidate.face();
        if (gameData.baseManaCostOf(card) == null) {
            // Card with no mana cost but has alternate cost (e.g. some future cards)
            return castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, card)
                    || castingCostService.canPayAlternateHandCast(gameData, playerId, card, pool)
                    || castingCostService.canPayHandDiscardAlternativeCost(gameData, playerId, card, pool)
                    || castingCostService.canPayCollectEvidenceAlternativeCost(gameData, playerId, card)
                    || castingCostService.canPayGrantedWebSlingingCost(
                            gameData, playerId, card, pool, additionalGenericCost);
        }

        // Alternative zero cost (e.g. Rooftop Storm for Zombie creature spells)
        if (castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, card)) {
            return true;
        }

        if (castingCostService.canPayCollectEvidenceAlternativeCost(gameData, playerId, card)) {
            return true;
        }

        if (castingCostService.canPayHandDiscardAlternativeCost(gameData, playerId, card, pool)) {
            return true;
        }

        // A split card with fuse offers several mutually exclusive costs (each half, plus the fused
        // total) — it is castable if any one of them is payable, so every candidate is tried below.
        List<ManaCost> candidateCosts = castableCosts(gameData, card, ctx.forbiddenCardNames());
        boolean collectEvidenceCostPaid = castingCostService.canPayCollectEvidenceCost(gameData, playerId, card);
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
        int additionalCost = castingCostService.getTotalCostChange(gameData, playerId, card, ctx.costSnapshot(), 0,
                collectEvidenceCostPaid, null, changeOutsideModifiers);
        int permanentCostChangeOutsideModifiers = changeOutsideModifiers;
        int delveReduction = castingCostService.maximumDelveReduction(
                gameData, playerId, card, 0, additionalCost);
        int effectiveAdditionalCost = additionalCost - delveReduction;
        ManaPool paymentPool = pool;
        ManaSpendContext spendContext = spellContext(gameData, playerId, pool, card);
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
                .anyMatch(c -> c.canPayAsGeneric(paymentPool, 0, effectiveAdditionalCost)
                        && canPayWaterbendCost(gameData, playerId, card, paymentPool, spendContext, c,
                        effectiveAdditionalCost))) {
            return true;
        }
        for (ManaCost cost : candidateCosts) {
            cost = castingCostService.applyColoredManaCostReductions(
                    gameData, playerId, card, cost, ctx.costSnapshot(), false, possibleColoredReductionTargets);
            if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
                cost = cost.withBlackManaAsPhyrexian();
            }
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
        ManaCost cost = gameData.manaCostOf(card);

        if (card.isRequiresNoMana()) {
            boolean hasConvoke = card.hasKeyword(Keyword.CONVOKE)
                    || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.CONVOKE, Zone.HAND);
            if (!hasConvoke) {
                return false;
            }
            List<ManaColor> contributions = availableConvokeContributions(
                    gameData, ctx.battlefield(), extraConvokeMana);
            return cost != null
                    && !contributions.isEmpty()
                    && cost.canPayWithConvoke(new ManaPool(), effectiveAdditionalCost, contributions);
        }

        if (card.getKeywords().contains(Keyword.CONVOKE)
                || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.CONVOKE, Zone.HAND)) {
            List<Set<ManaColor>> convokeColors = new ArrayList<>();
            if (ctx.battlefield() != null) {
                for (Permanent perm : ctx.battlefield()) {
                    if (gameQueryService.isCreature(gameData, perm) && !perm.isTapped()
                            && !perm.isTapRestrictedUnlessAttacking()
                            && !gameQueryService.cantBeChosen(gameData, perm)) {
                        convokeColors.add(gameQueryService.getEffectiveColors(gameData, perm).stream()
                                .map(color -> ManaColor.fromCode(color.getCode()))
                                .filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet()));
                    }
                }
            }
            if (ConvokePaymentSupport.choose(
                    cost, paymentPool, spendContext, effectiveAdditionalCost, convokeColors) != null) {
                return true;
            }
        }

        if (card.getKeywords().contains(Keyword.IMPROVISE)
                || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.IMPROVISE, Zone.HAND)) {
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
            if (cost.canPayWithConvoke(paymentPool, spendContext, effectiveAdditionalCost, contributions)) {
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
            if (cost.canPay(paymentPool, spendContext, additionalCost - maxReduction)) {
                return true;
            }
        }

        int counterCostReduction = additionalSpellCostService.maximumRemoveCountersForCostReduction(
                gameData, playerId, card);
        if (counterCostReduction > 0
                && cost.canPay(paymentPool, spendContext, additionalCost - counterCostReduction)) {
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

        // Check non-zero alternative cost from battlefield (e.g. Jodah)
        if (castingCostService.findAffordableAlternativeCostSelection(gameData, playerId, card, paymentPool,
                paid -> castingCostService.getTotalCostChange(gameData, playerId, card, ctx.costSnapshot(), 0,
                        collectEvidenceCostPaid, paid, permanentCostChangeOutsideModifiers), Zone.HAND) != null) {
            return true;
        }
        if (castingCostService.canPayGrantedWebSlingingCost(
                gameData, playerId, card, paymentPool, additionalGenericCost)) {
            return true;
        }
        if (card.getCastingOption(AdventureCast.class).isPresent()) {
            return false;
        }
        return castingCostService.canPayAlternateHandCast(gameData, playerId, card, pool)
                || canPayHandAlternativeCostWithTargetingReduction(gameData, playerId, card, pool);
    }

    /**
     * Whether a legal target choice makes one of {@code card}'s alternative costs from hand, its bestow cost included,
     * affordable through the battlefield's {@code ModifyCostForTargetingEffect} reductions, which apply to
     * an alternative cost too (CR 118.9d): Killian, Ink Duelist taking {2} off Baleful Mastery's {1}{B} or off a bestow
     * cost. A bestow cast's targets are those of the Aura spell it becomes (CR 702.103b). Casting checks the chosen
     * targets again. The mana is paid from {@code pool}.
     */
    private boolean canPayHandAlternativeCostWithTargetingReduction(GameData gameData, UUID playerId, Card card,
                                                                    ManaPool pool) {
        if (!castingCostService.hasTargetingSpellCostReduction(gameData, playerId)) {
            return false;
        }
        List<HandAlternativeCost> alternativeCosts = gameQueryService.handAlternativeCosts(gameData, playerId, card,
                null).stream().filter(cost -> cost.source() != HandAlternativeCost.Source.BESTOW).toList();
        if (!alternativeCosts.isEmpty() && anyTargetChoice(card, validTargetService.computeValidTargetsForSpell(
                gameData, card, playerId, List.of()), targets -> {
            int reduction = castingCostService.getTargetingSpellCostReduction(gameData, playerId, card, targets);
            return reduction > 0 && alternativeCosts.stream().anyMatch(cost ->
                    castingCostService.canPayHandAlternativeCost(gameData, playerId, card, cost, -reduction, pool));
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
            return reduction > 0 && castingCostService.canPayBestowCost(gameData, playerId, card, -reduction, pool);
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
        return reducedCost.canPay(paymentPool, context, 0, additionalCost - reduction);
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
     * (CR 709.3a), its Adventure (CR 716.3a) and a modal double-faced card's back face (CR 712.8c).
     */
    private List<CastOption> graveyardCasts(GameData gameData, UUID playerId, ManaPool pool) {
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyard == null) {
            return List.of();
        }
        boolean spellsCastable = gameQueryService.canPlayerCastSpellsFromZone(gameData, playerId, Zone.GRAVEYARD);
        Set<CastOption> options = new LinkedHashSet<>();
        for (int i = 0; i < graveyard.size(); i++) {
            Card graveyardCard = graveyard.get(i);
            for (Map.Entry<CastOption.Face, Card> land : graveyardLandFaces(graveyardCard).entrySet()) {
                if (landPlayLegality.refusal(gameData,
                        new CastCandidate(playerId, land.getValue(), Zone.GRAVEYARD)) == null) {
                    options.add(new CastOption(Zone.GRAVEYARD, playerId, graveyardCard.getId(), i, land.getKey(),
                            CastOption.Route.ZONE_CAST, true));
                }
            }
            if (!spellsCastable) {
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
        }
        return List.copyOf(options);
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
     * (CR 716.3a) and a modal double-faced card's back face (CR 712.8c).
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
        return faces;
    }

    /**
     * Whether {@code playerId} could cast {@code card}, characteristics of {@code graveyardCard} in their
     * {@code graveyard}, through {@code permission} now with {@code pool} paying for it, as the cast would accept it:
     * this card may be cast from a graveyard, nothing prohibits the spell ({@link #refusal}), now is a time it may be
     * cast ({@link #graveyardTimingAllows}), the permission's cost is affordable ({@link #graveyardRouteAffordable}) and
     * a legal set of targets exists (CR 601.2c). The spell is the card's graveyard half for its own flashback
     * (CR 702.127a) and its back face when cast with disturb (CR 702.146a, 712.8c).
     */
    private boolean graveyardCastAvailable(GameData gameData, UUID playerId, List<Card> graveyard, Card graveyardCard,
                                           Card card, GraveyardCastPermission permission, ManaPool pool) {
        GraveyardCastPermission.Kind kind = permission.kind();
        if (!gameQueryService.canCastSpellFromZone(gameData, card, Zone.GRAVEYARD, playerId)) {
            return false;
        }
        Card castHalf = kind == GraveyardCastPermission.Kind.FLASHBACK ? card.graveyardCastHalf() : card;
        Card spell = kind == GraveyardCastPermission.Kind.DISTURB && card.getBackFaceCard() != null
                ? card.getBackFaceCard() : castHalf;
        CastCandidate candidate = new CastCandidate(playerId, spell, Zone.GRAVEYARD);
        if (refusal(gameData, candidate) != null) {
            return false;
        }
        CastingPermissionService.FilteredGraveyardPermission filtered =
                kind == GraveyardCastPermission.Kind.FILTERED_PERMISSION
                        ? castingPermissionService.findFilteredGraveyardPermission(gameData, playerId, card)
                        .orElse(null)
                        : null;
        if (kind == GraveyardCastPermission.Kind.FILTERED_PERMISSION && filtered == null) {
            return false;
        }
        return graveyardTimingAllows(gameData, playerId, spell, filtered != null && filtered.permission().sneak())
                && graveyardRouteAffordable(gameData, playerId, graveyard, graveyardCard, card, castHalf, permission,
                filtered, pool)
                && targetsAvailable(gameData, candidate, pool, 0, false);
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
     * or life equal to its mana value; a flashback's life, sacrifice and other permanent costs; the discard jump-start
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
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        if (kind == GraveyardCastPermission.Kind.JUMP_START && hand.isEmpty()
                || kind == GraveyardCastPermission.Kind.RETRACE
                && hand.stream().noneMatch(handCard -> handCard.hasType(CardType.LAND))) {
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
        // A GraveyardCast or a filtered permission may override the normal mana cost with an alternate one paid
        // instead (e.g. Worldheart Phoenix or Ninja Teen).
        String graveyardAlternateManaCost = graveyardCast.isPresent()
                ? graveyardCast.get().alternateManaCost()
                : filtered != null ? filtered.permission().alternateManaCost() : null;
        String manaCostStr = graveyardAlternateManaCost != null ? graveyardAlternateManaCost
                : permission.manaCost() == null && isHarmonize ? gameData.baseManaCostOf(card)
                : permission.manaCost();
        if (manaCostStr == null) {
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
                gameData, playerId, card, new ManaCost(manaCostStr), cardHasFlashback);
        ManaCost cost = gameQueryService.canPayBlackManaWithLife(gameData, playerId)
                ? reducedCost.withBlackManaAsPhyrexian() : reducedCost;
        int baseAdditionalCost = castingCostService.getCastCostModifier(
                gameData, playerId, card, cardHasFlashback, 0, Zone.GRAVEYARD);
        if (castingPermissionService.flashTimingRequiresAlternateCast(gameData, playerId, card)) {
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
        boolean canPayMana = paysLifeEqualToManaValue
                ? gameData.getLife(playerId) >= gameData.manaValueOf(card)
                && gameQueryService.canPlayerLoseLife(gameData, playerId)
                && gameQueryService.canPayLifeForCosts(gameData)
                && new ManaCost("{0}").canPay(paymentPool, graveyardContext, 0, additionalCost)
                : card.isRequiresNoMana()
                ? (card.hasKeyword(Keyword.CONVOKE)
                || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.CONVOKE, Zone.GRAVEYARD))
                && cost.canPayWithConvoke(new ManaPool(), additionalCost
                - maximumDelveReductionForGraveyardCast(gameData, playerId, card, cost, additionalCost),
                availableConvokeContributions(gameData,
                        gameData.playerBattlefields.getOrDefault(playerId, List.of()), 0))
                : cost.canPay(paymentPool, graveyardContext, 0, additionalCost);
        if (!card.isRequiresNoMana()
                && !cardHasFlashback && !isDisturb && !isHarmonize && graveyardAlternateManaCost == null) {
            canPayMana |= castingCostService.canPayDiscardAlternativeCostFromBattlefield(gameData, playerId, castHalf);
        }
        if (isHarmonize && !canPayMana) {
            canPayMana = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                    .filter(permanent -> !permanent.isTapped() && gameQueryService.isCreature(gameData, permanent)
                            && !gameQueryService.cantBeChosen(gameData, permanent))
                    .mapToInt(permanent -> Math.max(0, gameQueryService.getEffectivePower(gameData, permanent)))
                    .anyMatch(power -> cost.canPay(paymentPool, graveyardContext, 0, additionalCost - power));
        }
        if (!canPayMana) {
            return false;
        }

        long otherGraveyardCards = graveyard.stream().filter(other -> other != graveyardCard).count();
        if (filtered != null && otherGraveyardCards < filtered.permission().additionalGraveyardExileCount()) {
            return false;
        }
        if (kind == GraveyardCastPermission.Kind.CARD_PERMISSION) {
            int escapeExileCount = gameData.graveyardCardCastPermission(card.getId(), playerId)
                    .map(GameData.GraveyardCardCastPermission::additionalGraveyardExileCount).orElse(0);
            if (otherGraveyardCards < escapeExileCount) {
                return false;
            }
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
                    .filter(other -> (exileNCost.requiredType() == null || other.hasType(exileNCost.requiredType()))
                            && (exileNCost.predicate() == null || predicateEvaluationService.matchesCardPredicate(
                            other, exileNCost.predicate(), null, gameData)))
                    .count() < exileNCost.count()) {
                return false;
            }
        }
        // Aftermath / flashback halves may carry additional cast costs (e.g. Finish's sacrifice a creature) on the
        // cast half, not the parent split card.
        if (!castingCostService.canPayAdditionalSpellCostsFromGraveyard(gameData, playerId, castHalf)) {
            return false;
        }
        return filtered == null
                || canPayFilteredGraveyardPermissionCosts(gameData, playerId, filtered.permission().additionalCosts());
    }

    /**
     * The most generic mana delve could pay for {@code card}, cast from its caster's graveyard for {@code cost} with
     * {@code additionalCost} more (CR 702.66a): one for each other card in that graveyard, up to the generic demand.
     */
    private int maximumDelveReductionForGraveyardCast(GameData gameData, UUID playerId, Card card,
                                                      ManaCost cost, int additionalCost) {
        if (castingCostService.maximumDelveReduction(gameData, playerId, card, 0, additionalCost) == 0) {
            return 0;
        }
        int genericDemand = cost.getGenericCost() + additionalCost;
        long availableCards = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(graveyardCard -> !graveyardCard.getId().equals(card.getId()))
                .count();
        return Math.min((int) availableCards, Math.max(0, genericDemand));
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
        int amount = waterbend.effectiveAmount(0);
        int eligibleCount = (int) gameData.playerBattlefields
                .getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> !permanent.isTapped())
                .filter(permanent -> gameQueryService.isArtifact(gameData, permanent)
                        || gameQueryService.isCreature(gameData, permanent))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .count();
        List<ManaColor> contributions = Collections.nCopies(
                Math.min(amount, eligibleCount), null);
        return spellCost.canPayWithConvoke(pool, context,
                additionalGenericCost + amount, contributions);
    }

    private boolean hasSpellCastingAbilityGrant(GameData gameData, UUID playerId, Card card,
                                                Keyword ability, Zone sourceZone) {
        return gameQueryService.hasSpellCastingAbilityGrant(gameData, playerId, card, ability, sourceZone);
    }
}
