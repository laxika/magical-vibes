package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.AllowPlayFaceUpCardsFromExileThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.IgnoreSourceAuraEffectsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCreatureToHandAndOwnerCantCastSameNameUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardGrantFreePlayUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastingCost;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.ExileAccessScope;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.FlashSurchargeCast;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.CastingOption;
import com.github.laxika.magicalvibes.model.JumpStartCast;
import com.github.laxika.magicalvibes.model.HarmonizeCast;
import com.github.laxika.magicalvibes.model.DisturbCast;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Retrace;
import com.github.laxika.magicalvibes.model.SpellCastTimingRestriction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.condition.CardDiscardedThisTurn;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.effect.AllowCastSourceCardFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PlayWithTopCardRevealedEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost;
import com.github.laxika.magicalvibes.model.effect.PlayFromAmongExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.CantCastAdditionalNonartifactSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.CantCastSpellTypeEffect;
import com.github.laxika.magicalvibes.model.effect.CantCastSpellsWithSameNameAsExiledCardEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardNameRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.CastPermanentSpellsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardPermission;
import com.github.laxika.magicalvibes.model.effect.SpendAnyManaTypeToCastEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetualAnyManaTypeToCastSelfEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DampingEngineEffect;
import com.github.laxika.magicalvibes.model.effect.DefendingPlayerCantCastSpellsWhileAttackingEffect;
import com.github.laxika.magicalvibes.model.effect.FirstMatchingSpellFlashGrant;
import com.github.laxika.magicalvibes.model.effect.FlashCastWithCleanupSacrificeEffect;
import com.github.laxika.magicalvibes.model.effect.GlobalLandPlayRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.GrantFlashToCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantMayhemToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardPlayPermission;
import com.github.laxika.magicalvibes.model.effect.LimitSpellsPerTurnEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.NoncreatureSpellsCantBeCastEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCantCastSpellsIfAttackedThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCantCastSpellsMatchingPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.PlayLandsFromGraveyardPermission;
import com.github.laxika.magicalvibes.model.effect.PlayLandsFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PlayLandOrCastSpellFromTopOfLibraryOncePerTurnEffect;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.PlayerRestriction;
import com.github.laxika.magicalvibes.model.effect.PlotNonlandCardsFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SpellCastingAbilityGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.SpellCastingRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.TopLibraryCardCastPermissionEffect;
import com.github.laxika.magicalvibes.model.effect.SpellsWithChosenNameCantBeCastEffect;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.UbaMaskDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.WardOfBonesEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.staticfx.StaticEffectConditionResolver;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.github.laxika.magicalvibes.model.effect.MayCastTopInstantOrSorceryFromGraveyardUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.GrantFlashToNextMatchingSpellEffect;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.service.spell.SplitCards;

/**
 * Single source of truth for whether a player may cast a given spell: per-turn spell limits,
 * type/name restrictions, silence-style prevention, timing (flash grants), and permissions to
 * cast/play from non-hand zones (graveyard, exile, top of library).
 *
 * <p>Both the view side ({@code GameActionAvailabilityService} playable-card computation) and the
 * validation side ({@code SpellCastingService}) must go through this service.
 */
@Component
public class CastingPermissionService {

    /** Stand-in X for a cast whose X is not chosen yet; large enough for any mana value threshold. */
    private static final int UNCHOSEN_X_FOR_PERMISSION_CHECK = 1_000;

    public record FilteredGraveyardPermission(UUID sourcePermanentId,
                                               CastSpellsFromGraveyardPermission permission,
                                               String key, String sourceName) {
    }

    public record GraveyardLandPermission(UUID sourcePermanentId,
                                          PlayLandsFromGraveyardPermission permission) {
    }

    private static final Set<CardType> WARD_OF_BONES_SPELL_TYPES =
            Set.of(CardType.CREATURE, CardType.ARTIFACT, CardType.ENCHANTMENT);

    private static final Set<CardType> DAMPING_ENGINE_SPELL_TYPES = WARD_OF_BONES_SPELL_TYPES;

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final StaticEffectConditionResolver staticEffectConditionResolver;

    @Autowired
    public CastingPermissionService(GameQueryService gameQueryService,
                                    PredicateEvaluationService predicateEvaluationService,
                                    ConditionEvaluationService conditionEvaluationService,
                                    AmountEvaluationService amountEvaluationService,
                                    StaticEffectConditionResolver staticEffectConditionResolver) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.conditionEvaluationService = conditionEvaluationService;
        this.amountEvaluationService = amountEvaluationService;
        this.staticEffectConditionResolver = staticEffectConditionResolver;
    }

    public CastingPermissionService(GameQueryService gameQueryService,
                                    PredicateEvaluationService predicateEvaluationService,
                                    ConditionEvaluationService conditionEvaluationService) {
        this(gameQueryService, predicateEvaluationService, conditionEvaluationService,
                new AmountEvaluationService(predicateEvaluationService, gameQueryService),
                new StaticEffectConditionResolver(conditionEvaluationService));
    }

    /**
     * Whether no rule or effect prohibits {@code playerId} from casting {@code face} (CR 601.3):
     * {@link #checkSpellProhibitions} finds nothing.
     */
    public boolean isSpellCastingAllowed(GameData gameData, UUID playerId, Card face) {
        return checkSpellProhibitions(gameData, playerId, face).isEmpty();
    }

    /**
     * The rule or effect that prohibits {@code playerId} from casting {@code face} now (CR 601.3), or empty when none
     * does. {@code face} is what the cast is judged by: the face, half or Adventure cast (CR 709.3a, 712.8c,
     * 716.3a), or a face-down spell's characteristics. This is the one spell-prohibition check, the same whatever zone
     * the spell is cast from: what availability offers and what the cast itself refuses both ask it. It holds an
     * effect barring this card from being played from its owner's hand, a spell with split second on the stack
     * (CR 702.61a), a spell limit (Rule of Law, Ethersworn Canonist's nonartifact limit), a "can't cast spells" lock on
     * the player (Silence, Grand Abolisher, an attack lock), spell types, names, noncreature spells, the spells a resolved
     * restriction or a permanent's restriction matches, the most recent spell's and the top library card's restrictions,
     * and a legendary instant or sorcery cast without a legendary creature or planeswalker (CR 205.4e).
     *
     * <p>Where the spell is cast from, its timing and its costs are not here. A spell whose X isn't chosen yet is
     * stopped by a restriction on its mana value only if every X would be ({@link #isSpellRestrictedByResolvedFilter}).
     */
    public Optional<GameText> checkSpellProhibitions(GameData gameData, UUID playerId, Card face) {
        return gameQueryService.withQueryScope(gameData, () -> checkSpellProhibitionsInScope(gameData, playerId, face));
    }

    private Optional<GameText> checkSpellProhibitionsInScope(GameData gameData, UUID playerId, Card face) {
        if (isCardPlayRestrictedInHand(gameData, playerId, face)) {
            return notPlayable("an effect stops it being played from your hand");
        }
        if (isSplitSecondActive(gameData)) {
            return notPlayable("a spell with split second is on the stack");
        }
        if (isSpellLimitReached(gameData, playerId, face)) {
            return notPlayable("you can't cast more spells this turn");
        }
        if (isPlayerPreventedFromCasting(gameData, playerId)) {
            return notPlayable("you can't cast spells now");
        }
        if (isSpellTypeRestricted(gameData, playerId, face)) {
            return notPlayable("you can't cast spells of its type");
        }
        if (isCastForbiddenByName(face, getForbiddenCardNames(gameData, playerId))) {
            return notPlayable("spells with its name can't be cast");
        }
        if (isNoncreatureSpellCastRestricted(gameData, playerId, face)
                || isNoncreatureSpellRestrictedByResolvedEffect(gameData, playerId, face)) {
            return notPlayable("you can't cast noncreature spells like it");
        }
        if (isAdditionalNonartifactSpellRestricted(gameData, playerId, face)) {
            return notPlayable("you can't cast another nonartifact spell this turn");
        }
        if (isOpponentsSpellMatchingPredicateRestricted(gameData, playerId, face)
                || isSpellRestrictedByResolvedFilter(gameData, playerId, face)
                || isSpellCastingRestrictedByMostRecentSpell(gameData, face)
                || isSpellCastingRestrictedByTopLibraryCard(gameData, face)) {
            return notPlayable("an effect stops you casting it");
        }
        if (gameData.supertypesOf(face).contains(CardSupertype.LEGENDARY)
                && (face.hasType(CardType.INSTANT) || face.hasType(CardType.SORCERY))
                && !controlsLegendaryCreatureOrPlaneswalker(gameData, playerId)) {
            return notPlayable("a legendary instant or sorcery needs a legendary creature or planeswalker");
        }
        return Optional.empty();
    }

    private static Optional<GameText> notPlayable(String reason) {
        return Optional.of(GameText.plain("Card is not playable: " + reason));
    }

    public int getMaxSpellsPerTurn(GameData gameData, UUID playerId) {
        int limit = floatedSpellLimits(gameData, playerId).stream()
                .filter(spellLimit -> spellLimit.spellFilter() == null)
                .mapToInt(LimitSpellsPerTurnEffect::maxSpells).min().orElse(Integer.MAX_VALUE);
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                if (perm.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, perm)) {
                    continue;
                }
                for (CardEffect effect : perm.getCard().getStaticEffects()) {
                    if (!(effect instanceof LimitSpellsPerTurnEffect spellLimit)) continue;
                    if (spellLimit.spellFilter() != null) continue;
                    boolean applies = switch (spellLimit.scope()) {
                        // Rule of Law etc.: applies to every player globally.
                        case EACH_PLAYER -> true;
                        // Colfenor's Plans etc.: only applies to the permanent's controller.
                        case CONTROLLER -> pid.equals(playerId);
                        // Curse of Exhaustion etc.: only applies to the enchanted player.
                        case ENCHANTED_PLAYER -> perm.isAttached() && playerId.equals(perm.getAttachedTo());
                    };
                    if (applies) {
                        limit = Math.min(limit, spellLimit.maxSpells());
                    }
                }
            }
        }
        return limit;
    }

    /**
     * Returns whether a static spell limit already has enough matching spells cast this turn.
     * Unfiltered limits count every spell; filtered limits count only matching spells.
     */
    public boolean isSpellLimitReached(GameData gameData, UUID playerId, Card card) {
        for (LimitSpellsPerTurnEffect spellLimit : floatedSpellLimits(gameData, playerId)) {
            if (spellLimitReached(gameData, playerId, card, spellLimit, null)) return true;
        }
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                if (perm.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, perm)) {
                    continue;
                }
                for (CardEffect effect : perm.getCard().getStaticEffects()) {
                    if (!(effect instanceof LimitSpellsPerTurnEffect spellLimit)) continue;
                    boolean applies = switch (spellLimit.scope()) {
                        case EACH_PLAYER -> true;
                        case CONTROLLER -> pid.equals(playerId);
                        case ENCHANTED_PLAYER -> perm.isAttached() && playerId.equals(perm.getAttachedTo());
                    };
                    if (!applies) continue;

                    if (spellLimitReached(gameData, playerId, card, spellLimit, perm.getCard().getId())) return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether {@code playerId} already cast as many spells {@code spellLimit} counts as it allows, {@code card} one
     * more.
     */
    private boolean spellLimitReached(GameData gameData, UUID playerId, Card card, LimitSpellsPerTurnEffect spellLimit,
                                      UUID sourceCardId) {
        CardPredicate filter = spellLimit.spellFilter();
        if (filter != null && !predicateEvaluationService.matchesCardPredicate(
                card, filter, sourceCardId, gameData, playerId)) {
            return false;
        }
        return gameData.getCastsThisTurn(playerId).stream()
                .filter(cast -> predicateEvaluationService.matchesCast(cast, filter, sourceCardId, gameData))
                .count() >= spellLimit.maxSpells();
    }

    /**
     * The spell limits resolutions floated ("you can cast only one more spell this turn") that apply to
     * {@code playerId}.
     */
    private static List<LimitSpellsPerTurnEffect> floatedSpellLimits(GameData gameData, UUID playerId) {
        return gameData.floatingEffectsOfTypes(LimitSpellsPerTurnEffect.class).stream()
                .filter(fe -> switch (((LimitSpellsPerTurnEffect) fe.effect()).scope()) {
                    case EACH_PLAYER -> true;
                    case CONTROLLER -> playerId.equals(fe.you());
                    case ENCHANTED_PLAYER -> false;
                })
                .map(fe -> (LimitSpellsPerTurnEffect) fe.effect())
                .toList();
    }

    /**
     * Whether something stops {@code playerId} casting any spell now, whatever the spell and the zone it is cast from:
     * a resolved "can't cast spells" restriction (Silence, "you can't cast additional spells this turn"), a static lock
     * now holding (Grand Abolisher, City of Solitude, Dosan the Falling Leaf, Basandra, Teferi), Sen Triplets, or an
     * attack lock (Angelic Arbiter).
     * This is the one player-level check of the casting paths: the hand, command zone, graveyard, exile, library-top and
     * library-search paths ask it through {@link #isSpellCastingAllowed} or their playability context, suspend asks it
     * directly (CR 702.62a: "if you could begin to cast this card"), and a cast during a resolution asks it through
     * {@link #canCastDuringResolution(GameData, UUID, Card)}.
     */
    public boolean isPlayerPreventedFromCasting(GameData gameData, UUID playerId) {
        if (gameData.hasFloatingEffectOnPlayer(playerId, SenTripletsUpkeepEffect.class)) return true;
        // A resolved "can't cast spells" (Silence) or a static lock now holding (Grand Abolisher, City of Solitude, Dosan the
        // Falling Leaf, Basandra during combat, Teferi outside the player's sorcery timing).
        if (gameQueryService.isPlayerRestricted(gameData, playerId, PlayerRestriction::stopsEverySpell)) return true;
        for (UUID controllerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (!permanent.isAttacking()
                        || permanent.isFaceDown()
                        || gameQueryService.hasLostAllAbilities(gameData, permanent)
                        || permanent.getCard().getStaticEffects().stream()
                        .noneMatch(DefendingPlayerCantCastSpellsWhileAttackingEffect.class::isInstance)) {
                    continue;
                }
                UUID attackedTargetId = permanent.getAttackTarget();
                UUID defendingPlayerId = attackedTargetId != null && gameData.playerIds.contains(attackedTargetId)
                        ? attackedTargetId
                        : attackedTargetId == null
                                ? gameData.orderedPlayerIds.stream()
                                .filter(id -> !id.equals(controllerId)).findFirst().orElse(null)
                                : findAttackedPlaneswalkerController(gameData, attackedTargetId);
                if (playerId.equals(defendingPlayerId)) return true;
            }
        }

        boolean playerAttackedThisTurn = AttackHistory.attacked(gameData.turnHistory(), playerId);
        if (!playerAttackedThisTurn) return false;

        if (gameData.planechase != null) {
            for (var planar : gameData.planechase.faceUp) {
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    if (effect instanceof OpponentsCantCastSpellsIfAttackedThisTurnEffect restriction
                            && !restriction.onlyIfAttackedControllerOrPlaneswalker()
                            && SubjectResolutionService.namesPlayer(
                                    null, gameData.planechase.controllerId, playerId, restriction.players())) {
                        return true;
                    }
                }
            }
        }

        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                if (perm.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, perm)) {
                    continue;
                }
                for (CardEffect effect : perm.getCard().getStaticEffects()) {
                    if (effect instanceof OpponentsCantCastSpellsIfAttackedThisTurnEffect restriction
                            && SubjectResolutionService.namesPlayer(perm, pid, playerId, restriction.players())
                            && (!restriction.onlyIfAttackedControllerOrPlaneswalker()
                            || AttackHistory.playersWhoAttackedPlayerOrPlaneswalker(gameData.turnHistory(), pid)
                            .contains(playerId))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * The controller of the planeswalker an attacker is attacking, or {@code null} when that
     * planeswalker has left the battlefield (the attacker then has no defending player).
     */
    private UUID findAttackedPlaneswalkerController(GameData gameData, UUID planeswalkerId) {
        Permanent planeswalker = gameQueryService.findPermanentById(gameData, planeswalkerId);
        return planeswalker == null ? null : gameData.findControllerOf(planeswalker);
    }

    /**
     * The card types of the spells {@code playerId} can't cast now. A restriction on every spell (Silence) is not a type
     * set: {@link #isPlayerPreventedFromCasting} answers it, and every reader of this set asks that too.
     */
    public Set<CardType> getRestrictedSpellTypes(GameData gameData, UUID playerId) {
        // Cease-Fire, Abeyance, Single Combat (resolved); Hand to Hand during combat, Priority Avenger while the stack is
        // empty (static locks): "can't cast [type] spells".
        Set<CardType> restricted = gameQueryService.restrictedSpellTypes(gameData, playerId);
        // Controller-only restrictions (Steel Golem) come from the player's own permanents;
        // symmetric restrictions (Aether Storm) apply no matter whose battlefield they sit on.
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                // A face-down permanent has no characteristics beyond those its face-down rule lists (CR 708.2), so its
                // static restriction is off.
                if (perm.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, perm)) {
                    continue;
                }
                for (CardEffect effect : perm.getCard().getStaticEffects()) {
                    if (effect instanceof CantCastSpellTypeEffect cantCast
                            && (cantCast.appliesToAllPlayers() || pid.equals(playerId))) {
                        restricted.addAll(cantCast.restrictedTypes());
                    }
                }
            }
        }
        addWardOfBonesRestrictedTypes(gameData, playerId, restricted);
        addDampingEngineRestrictedTypes(gameData, playerId, restricted);
        return restricted;
    }

    private void addDampingEngineRestrictedTypes(GameData gameData, UUID playerId, Set<CardType> restricted) {
        if (!controlsMorePermanentsThanEachOtherPlayer(gameData, playerId)) return;
        if (hasActiveDampingEngine(gameData, playerId)) {
            restricted.addAll(DAMPING_ENGINE_SPELL_TYPES);
        }
    }

    /**
     * Ward of Bones (EVE): each opponent who controls more creatures/artifacts/enchantments than the
     * source's controller can't cast spells of that type. Each type is compared independently, and
     * the source's own controller is never restricted ("Each opponent…").
     */
    private void addWardOfBonesRestrictedTypes(GameData gameData, UUID playerId, Set<CardType> restricted) {
        for (UUID controllerId : gameData.orderedPlayerIds) {
            if (controllerId.equals(playerId) || !controlsWardOfBones(gameData, controllerId)) continue;
            for (CardType type : WARD_OF_BONES_SPELL_TYPES) {
                if (countControlledOfType(gameData, playerId, type)
                        > countControlledOfType(gameData, controllerId, type)) {
                    restricted.add(type);
                }
            }
        }
    }

    /**
     * Returns true if a static effect stops this player from playing lands: a static "can't play lands" naming them
     * (Aggressive Mining's {@code PlayersCantCastSpellsFromZonesEffect(you(), playingLands())}), a global
     * permanent-count restriction (Limited Resources), or an opponent's Ward of Bones (EVE) while this player
     * controls more lands than that opponent.
     */
    public boolean isLandPlayRestricted(GameData gameData, UUID playerId) {
        if (gameQueryService.isPlayerRestricted(gameData, playerId, restriction ->
                restriction.kind() == PlayerRestriction.Kind.PLAY_LANDS && !restriction.isZoneBound())) {
            return true;
        }
        if (hasActiveGlobalLandPlayRestriction(gameData)) return true;
        for (UUID controllerId : gameData.orderedPlayerIds) {
            if (controllerId.equals(playerId) || !controlsWardOfBones(gameData, controllerId)) continue;
            if (countControlledOfType(gameData, playerId, CardType.LAND)
                    > countControlledOfType(gameData, controllerId, CardType.LAND)) {
                return true;
            }
        }
        if (controlsMorePermanentsThanEachOtherPlayer(gameData, playerId) && hasActiveDampingEngine(gameData, playerId)) {
            return true;
        }
        return false;
    }

    /**
     * Whether a zone-bound restriction stops {@code playerId} playing a land from a hand: their own when
     * {@code ownHand} (Experimental Frenzy's "your hand"), otherwise another player's they play from (Sen Triplets),
     * which a restriction on their own hand doesn't cover.
     */
    public boolean isLandPlayFromHandRestricted(GameData gameData, UUID playerId, boolean ownHand) {
        return gameQueryService.isPlayerRestricted(gameData, playerId,
                restriction -> restriction.isZoneBound() && restriction.stopsLandsFrom(Zone.HAND, ownHand));
    }

    /**
     * Whether a restriction stops {@code playerId} casting spells from a hand: their own when {@code ownHand}
     * (Experimental Frenzy's "your hand"), otherwise another player's they cast from (Sen Triplets), which "anywhere
     * other than their hands" covers (Avatar's Wrath, Drannith Magistrate) and "your hand" doesn't.
     */
    public boolean isSpellCastingFromHandRestricted(GameData gameData, UUID playerId, boolean ownHand) {
        return gameQueryService.isPlayerRestricted(gameData, playerId,
                restriction -> restriction.stopsSpellsFrom(Zone.HAND, ownHand));
    }

    private boolean hasActiveDampingEngine(GameData gameData, UUID playerId) {
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (gameData.ignoresEffectOf(permanent.getId(), IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class, playerId)) continue;
                if (permanent.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, permanent)) continue;
                if (permanent.getCard().getStaticEffects().stream()
                        .anyMatch(DampingEngineEffect.class::isInstance)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean controlsMorePermanentsThanEachOtherPlayer(GameData gameData, UUID playerId) {
        int count = gameData.playerBattlefields.getOrDefault(playerId, List.of()).size();
        for (UUID otherPlayerId : gameData.orderedPlayerIds) {
            if (!otherPlayerId.equals(playerId)
                    && count <= gameData.playerBattlefields.getOrDefault(otherPlayerId, List.of()).size()) {
                return false;
            }
        }
        return true;
    }

    public boolean isSpellTypeRestricted(GameData gameData, UUID playerId, Card card) {
        Set<CardType> restricted = getRestrictedSpellTypes(gameData, playerId);
        return restricted.stream().anyMatch(type -> gameQueryService.cardHasType(card, type, gameData, playerId));
    }

    private boolean hasActiveGlobalLandPlayRestriction(GameData gameData) {
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (permanent.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, permanent)) continue;
                for (CardEffect effect : permanent.getCard().getStaticEffects()) {
                    if (effect instanceof GlobalLandPlayRestrictionEffect restriction
                            && countMatchingPermanents(gameData, restriction.filter())
                            >= restriction.minimumCount()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private long countMatchingPermanents(GameData gameData, PermanentPredicate filter) {
        return gameData.playerBattlefields.values().stream()
                .filter(java.util.Objects::nonNull)
                .flatMap(List::stream)
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, filter))
                .count();
    }

    private boolean controlsWardOfBones(GameData gameData, UUID playerId) {
        return controlsStatic(gameData, playerId, WardOfBonesEffect.class);
    }

    private boolean controlsStatic(GameData gameData, UUID playerId, Class<? extends CardEffect> effectType) {
        List<Permanent> bf = gameData.playerBattlefields.get(playerId);
        if (bf == null) return false;
        return bf.stream().anyMatch(perm -> gameQueryService.getActiveStaticEffects(gameData, perm, playerId).stream()
                .anyMatch(effectType::isInstance));
    }

    private long countControlledOfType(GameData gameData, UUID playerId, CardType type) {
        List<Permanent> bf = gameData.playerBattlefields.get(playerId);
        if (bf == null) return 0;
        return bf.stream().filter(perm -> switch (type) {
            case CREATURE -> gameQueryService.isCreature(gameData, perm);
            case ARTIFACT -> gameQueryService.isArtifact(gameData, perm);
            case ENCHANTMENT -> gameQueryService.isEnchantment(gameData, perm);
            case LAND -> gameQueryService.isLand(gameData, perm);
            default -> perm.getCard().hasType(type);
        }).count();
    }

    /**
     * Returns true if an active noncreature-spell restriction on the battlefield prevents the given
     * player from casting this card. Controller-only restrictions apply only to their source's
     * controller; the two-argument overload retains the legacy global-only query semantics.
     */
    public boolean isNoncreatureSpellCastRestricted(GameData gameData, UUID playerId, Card card) {
        if (gameQueryService.cardHasType(card, CardType.CREATURE, gameData)) return false;
        int manaValue = gameData.manaValueOf(card);
        ManaCost ownManaCost = gameData.manaCostOf(card);
        boolean hasX = ownManaCost != null && ownManaCost.hasX();
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                if (perm.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, perm)) continue;
                for (CardEffect effect : perm.getCard().getStaticEffects()) {
                    if (!(effect instanceof NoncreatureSpellsCantBeCastEffect restriction)
                            || (!restriction.appliesToAllPlayers() && !pid.equals(playerId))) continue;
                    if (manaValue >= restriction.minManaValue()) return true;
                    if (restriction.restrictXSpells() && hasX) return true;
                }
            }
        }
        return false;
    }

    public boolean isNoncreatureSpellCastRestricted(GameData gameData, Card card) {
        return isNoncreatureSpellCastRestricted(gameData, null, card);
    }

    /**
     * Whether a resolved restriction with a spell filter stops {@code card} for {@code playerId} (Living
     * Breakthrough's "your opponents can't cast spells with the same mana value as that spell until your next turn").
     * Playability overload (no chosen X): an {X} spell is stopped only if every X would be. The cast-time overload
     * counts the chosen X (CR 202.3e).
     */
    public boolean isSpellRestrictedByResolvedFilter(GameData gameData, UUID castingPlayerId, Card card) {
        return isSpellRestrictedByResolvedFilter(gameData, castingPlayerId, card, null);
    }

    public boolean isSpellRestrictedByResolvedFilter(GameData gameData, UUID castingPlayerId, Card card,
                                                     Integer chosenX) {
        for (PlayerRestriction restriction : gameData.restrictionsOnPlayer(castingPlayerId)) {
            if (restriction.spellFilter() != null && restrictionMatchesSpell(gameData, restriction.spellFilter(),
                    null, null, castingPlayerId, card, chosenX)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Static restrictions such as Llawan's apply to spells matching a card predicate, for the players the restriction
     * names: the opponents of the permanent's controller, every player, or the enchanted permanent's controller.
     */
    public boolean isOpponentsSpellMatchingPredicateRestricted(GameData gameData, UUID castingPlayerId,
                                                                 Card card) {
        return isOpponentsSpellMatchingPredicateRestricted(gameData, castingPlayerId, card, null);
    }

    /**
     * Static card-predicate restrictions with an optional chosen X value. The chosen value is
     * needed for predicates based on a spell's mana value, such as odd/even restrictions.
     */
    public boolean isOpponentsSpellMatchingPredicateRestricted(GameData gameData, UUID castingPlayerId,
                                                                 Card card, Integer chosenX) {
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                // A face-down permanent has no text (CR 708.2a).
                if (perm.isFaceDown()) continue;
                for (CardEffect effect : gameQueryService.asTextChanged(
                        gameData, perm, perm.getCard().getStaticEffects())) {
                    if (effect instanceof OpponentsCantCastSpellsMatchingPredicateEffect restriction
                            && !gameQueryService.hasLostAllAbilities(gameData, perm)
                            && SubjectResolutionService.namesPlayer(
                                    gameData, perm, pid, castingPlayerId, restriction.players())
                            && restrictionMatchesSpell(gameData, restriction.predicate(), perm,
                            perm.getCard().getId(), castingPlayerId, card, chosenX)) {
                        return true;
                    }
                }
            }
        }
        for (Emblem emblem : gameData.emblems) {
            for (CardEffect effect : emblem.staticEffects()) {
                if (effect instanceof OpponentsCantCastSpellsMatchingPredicateEffect restriction
                        && SubjectResolutionService.namesPlayer(
                                gameData, null, emblem.controllerId(), castingPlayerId, restriction.players())
                        && restrictionMatchesSpell(gameData, restriction.predicate(), null,
                        emblem.sourceCard().getId(), castingPlayerId, card, chosenX)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether a spell restriction's {@code predicate} stops {@code card}, its amounts evaluated for the casting player.
     * With X chosen the spell is judged with it (CR 202.3e); before X is chosen a spell with {X} is stopped only if
     * every X would stop it. The X values judged, 0, 1 and a large one, decide each mana-value bound and parity a
     * restriction names.
     */
    private boolean restrictionMatchesSpell(GameData gameData, CardPredicate predicate, Permanent source,
                                            UUID sourceCardId, UUID castingPlayerId, Card card, Integer chosenX) {
        CardPredicate bound = amountEvaluationService.bindAmounts(gameData, predicate,
                new AmountContext(castingPlayerId, source, castingPlayerId, 0, 0), true);
        ManaCost cost = gameData.manaCostOf(card);
        if (chosenX != null || cost == null || !cost.hasX()) {
            return predicateEvaluationService.matchesCardPredicate(
                    card, bound, sourceCardId, gameData, castingPlayerId, null, null, chosenX);
        }
        for (int x : new int[]{0, 1, UNCHOSEN_X_FOR_PERMISSION_CHECK}) {
            if (!predicateEvaluationService.matchesCardPredicate(
                    card, bound, sourceCardId, gameData, castingPlayerId, null, null, x)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Ethersworn Canonist: "Each player who has cast a nonartifact spell this turn can't cast
     * additional nonartifact spells." Returns true if {@code card} is a nonartifact spell, some
     * permanent carries the effect, and {@code playerId} has already cast a nonartifact spell this
     * turn. Artifact spells and each player's first nonartifact spell are never restricted; symmetric.
     */
    public boolean isAdditionalNonartifactSpellRestricted(GameData gameData, UUID playerId, Card card) {
        if (gameQueryService.cardHasType(card, CardType.ARTIFACT, gameData, playerId)) return false;
        if (!anyPlayerControlsEtherswornCanonist(gameData)) return false;
        return gameData.getCastsThisTurn(playerId).stream().anyMatch(cast -> !cast.wasOfType(CardType.ARTIFACT));
    }

    public boolean isSpellCastingRestrictedByMostRecentSpell(GameData gameData, Card card) {
        return isSpellCastingRestrictedByMostRecentSpell(gameData, card, null);
    }

    public boolean isSpellCastingRestrictedByMostRecentSpell(GameData gameData, Card card,
                                                              Integer chosenX) {
        return gameQueryService.withQueryScope(gameData,
                () -> isSpellCastingRestrictedByMostRecentSpellInScope(gameData, card, chosenX));
    }

    private boolean isSpellCastingRestrictedByMostRecentSpellInScope(GameData gameData, Card card, Integer chosenX) {
        Card mostRecentSpell = gameData.getMostRecentSpellCastThisTurn();
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                if (perm.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, perm)) {
                    continue;
                }
                for (CardEffect effect : perm.getCard().getStaticEffects()) {
                    if (effect instanceof com.github.laxika.magicalvibes.model.effect.CantCastSpellsSharingColorWithMostRecentSpellEffect) {
                        if (mostRecentSpell != null && card != null
                                && colorsWhenCast(gameData, mostRecentSpell).stream()
                                .anyMatch(gameQueryService.getEffectiveCardColors(gameData, card)::contains)) {
                            return true;
                        }
                        continue;
                    }
                    if (effect instanceof SpellCastingRestrictionEffect restriction
                            && restriction.preventsCasting(gameData, perm, mostRecentSpell, card, chosenX)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * The colors the most recently cast spell had when it was cast, as the cast event recorded them (a color
     * Painter's Servant gave it included): a color-changing effect that applied to it afterwards (Blind Seer)
     * doesn't change which spells Mana Maze restricts (its 2004-10-04 ruling).
     */
    private Set<CardColor> colorsWhenCast(GameData gameData, Card spell) {
        return gameData.getSpellColorsWhenCast(spell.getId())
                .orElseGet(() -> gameQueryService.getEffectiveCardColors(gameData, spell));
    }

    public boolean isSpellCastingRestrictedByTopLibraryCard(GameData gameData, Card card) {
        if (card == null || card.hasType(CardType.LAND) || gameData.planechase == null) {
            return false;
        }

        List<Card> topCards = new ArrayList<>();
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Card> deck = gameData.playerDecks.get(pid);
            if (deck != null && !deck.isEmpty()) {
                topCards.add(deck.getFirst());
            }
        }
        if (topCards.isEmpty()) {
            return false;
        }

        for (var planar : gameData.planechase.faceUp) {
            for (CardEffect effect : planar.getCard().getStaticEffects()) {
                if (!(effect instanceof SpellCastingRestrictionEffect restriction)) {
                    continue;
                }
                for (Card topCard : topCards) {
                    if (restriction.preventsCastingFromTopOfLibrary(topCard, card)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean anyPlayerControlsEtherswornCanonist(GameData gameData) {
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                if (perm.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, perm)) continue;
                for (CardEffect effect : perm.getCard().getStaticEffects()) {
                    if (effect instanceof CantCastAdditionalNonartifactSpellsEffect) return true;
                }
            }
        }
        return false;
    }

    public Set<String> getForbiddenCardNames(GameData gameData, UUID castingPlayerId) {
        Set<String> forbidden = new HashSet<>();
        Set<String> nontokenPermanentNames = null;
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                if (perm.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, perm)) {
                    continue;
                }
                for (CardEffect effect : perm.getCard().getStaticEffects()) {
                    if (effect instanceof CantCastSpellsWithSameNameAsExiledCardEffect cantCast) {
                        // If opponentsOnly, skip if the casting player is the controller
                        if (cantCast.opponentsOnly() && pid.equals(castingPlayerId)) {
                            continue;
                        }
                        // The restriction names the exiled card, so it ends once that card leaves exile.
                        Card imprinted = gameData.getImprintedCard(perm.getCard());
                        if (imprinted != null && gameData.findExiledCard(imprinted.getId()) != null) {
                            forbidden.addAll(CardNames.of(imprinted));
                        }
                        gameData.getCardsExiledWith(perm.getId(), perm.getCard()).stream()
                                .map(CardNames::of)
                                .forEach(forbidden::addAll);
                    }
                    if (effect instanceof SpellsWithChosenNameCantBeCastEffect chosenNameCast) {
                        // Gideon's Intervention restricts only opponents; the controller may still cast.
                        if (chosenNameCast.opponentsOnly() && pid.equals(castingPlayerId)) {
                            continue;
                        }
                        if (perm.getChosenName() != null) {
                            forbidden.add(perm.getChosenName());
                        }
                        if (perm.getSecondChosenName() != null) {
                            forbidden.add(perm.getSecondChosenName());
                        }
                    }
                    if (effect instanceof CardNameRestrictionEffect restriction) {
                        if (nontokenPermanentNames == null) {
                            nontokenPermanentNames = getNontokenPermanentNames(gameData);
                        }
                        forbidden.addAll(restriction.forbiddenSpellNames(nontokenPermanentNames));
                    }
                }
            }
        }
        // Comply, Conjurer's Ban: until the namer's next turn, their opponents, or nobody, can cast spells so named.
        for (FloatingContinuousEffect fe : gameData.floatingEffectsOfTypes(
                SpellsWithChosenNameCantBeCastEffect.class)) {
            var rule = (SpellsWithChosenNameCantBeCastEffect) fe.effect();
            if (!rule.opponentsOnly() || !castingPlayerId.equals(fe.you())) {
                forbidden.add(rule.name());
            }
        }
        // Reflector Mage: until its controller's next turn, the owner can't cast spells with the returned name.
        for (FloatingContinuousEffect fe : gameData.floatingEffectsOnPlayer(castingPlayerId,
                ReturnTargetCreatureToHandAndOwnerCantCastSameNameUntilNextTurnEffect.class)) {
            forbidden.add(
                    ((ReturnTargetCreatureToHandAndOwnerCantCastSameNameUntilNextTurnEffect) fe.effect()).cardName());
        }
        return forbidden;
    }

    /**
     * "Lands with the chosen names can't be played" ({@code SpellsWithChosenNameCantBeCastEffect.landsToo}, Null Chamber). Land plays deliberately bypass the
     * spell-casting filters (they aren't spells), so the name check has its own entry point here.
     */
    public boolean isLandPlayForbiddenByChosenName(GameData gameData, Card card) {
        Set<String> nontokenPermanentNames = null;
        for (GameQueryService.ActiveStaticEffect<CardEffect> active
                : gameQueryService.activeStaticEffects(gameData, CardEffect.class)) {
            Permanent perm = active.source();
            CardEffect effect = active.effect();
            if (effect instanceof SpellsWithChosenNameCantBeCastEffect chosenNames && chosenNames.landsToo()
                    && (card.hasName(perm.getChosenName())
                        || card.hasName(perm.getSecondChosenName()))) {
                return true;
            }
            if (effect instanceof CardNameRestrictionEffect restriction) {
                if (nontokenPermanentNames == null) {
                    nontokenPermanentNames = getNontokenPermanentNames(gameData);
                }
                boolean nonbasicLandRestricted = !gameData.supertypesOf(card).contains(CardSupertype.BASIC)
                        && restriction.forbiddenNonbasicLandNames(nontokenPermanentNames).stream()
                        .anyMatch(card::hasName);
                boolean landRestricted = restriction.forbiddenLandNames(nontokenPermanentNames).stream()
                        .anyMatch(card::hasName);
                if (nonbasicLandRestricted || landRestricted) {
                    return true;
                }
            }
        }
        return gameData.floatingEffectsOfTypes(SpellsWithChosenNameCantBeCastEffect.class).stream()
                .map(fe -> (SpellsWithChosenNameCantBeCastEffect) fe.effect())
                .anyMatch(rule -> rule.landsToo() && card.hasName(rule.name()));
    }

    private Set<String> getNontokenPermanentNames(GameData gameData) {
        Set<String> names = new HashSet<>();
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (!permanent.getCard().isToken()) {
                    names.addAll(gameQueryService.namesOf(gameData, permanent));
                }
            }
        }
        return names;
    }

    /**
     * Whether an effect bars the card in {@code playerId}'s hand that {@code card} is, or is the back face of, from
     * being played: the bar is on the card, so no face of a double-faced one can be played.
     */
    public boolean isCardPlayRestrictedInHand(GameData gameData, UUID playerId, Card card) {
        return gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                .filter(handCard -> handCard.getId().equals(card.getId())
                        || handCard.getBackFaceCard() != null
                        && handCard.getBackFaceCard().getId().equals(card.getId()))
                .anyMatch(handCard -> gameData.isCardPlayBarredInHand(handCard.getId(), playerId));
    }

    public boolean isSplitSecondActive(GameData gameData) {
        return gameData.stack.stream()
                .anyMatch(entry -> gameQueryService.hasSplitSecond(gameData, entry));
    }

    /**
     * Whether the names {@link #getForbiddenCardNames} gives keep {@code card} from being cast. Of a split card that
     * isn't yet cast as one of its halves only a half that can be cast from anywhere has to be allowed, as only the
     * chosen half is evaluated (CR 709.3a): {@link #isSplitModeForbiddenByName} judges that half as it is chosen.
     * A Room's doors are such halves (CR 709.5j).
     */
    public static boolean isCastForbiddenByName(Card card, Set<String> forbiddenCardNames) {
        List<OracleData> halves = card.getSplitHalves();
        if (!isWholeSplitCard(card)) {
            return forbiddenCardNames.stream().anyMatch(card::hasName);
        }
        // An aftermath half is cast only from a graveyard, where it is judged by itself (CR 702.127a).
        return card.isAftermathSplitCard()
                ? CardNames.share(forbiddenCardNames, halves.getFirst().names())
                : halves.stream().allMatch(half -> CardNames.share(forbiddenCardNames, half.names()));
    }

    /**
     * Whether the names forbidden to {@code playerId} keep the split card {@code card} from being cast by its mode
     * {@code modeIndex}: a half by that half's name, the fused spell, which has both names (CR 709.4d), by either.
     */
    public boolean isSplitModeForbiddenByName(GameData gameData, UUID playerId, Card card, int modeIndex) {
        return isWholeSplitCard(card)
                && isSplitModeForbiddenByName(card, getForbiddenCardNames(gameData, playerId), modeIndex);
    }

    /** As the instance form, over names {@link #getForbiddenCardNames} gave. */
    public static boolean isSplitModeForbiddenByName(Card card, Set<String> forbidden, int modeIndex) {
        if (!isWholeSplitCard(card)) {
            return false;
        }
        List<OracleData> halves = card.getSplitHalves();
        return modeIndex < halves.size()
                ? CardNames.share(forbidden, halves.get(modeIndex).names())
                : halves.stream().anyMatch(half -> CardNames.share(forbidden, half.names()));
    }

    /** A split card with both halves, not the runtime copy cast as one of them, which has that half's name alone. */
    private static boolean isWholeSplitCard(Card card) {
        return card.getSplitHalves().size() >= 2 && card.getName() != null && card.getName().contains(" // ");
    }

    /**
     * Whether a resolved "can't cast noncreature spells" restriction on the player stops {@code card} (Calamity's Wake,
     * Hope of Ghirapur): not a set of card types, since an artifact creature spell is a creature spell.
     */
    private boolean isNoncreatureSpellRestrictedByResolvedEffect(GameData gameData, UUID playerId, Card card) {
        return !gameQueryService.cardHasType(card, CardType.CREATURE, gameData)
                && gameData.isRestricted(playerId, PlayerRestriction.Kind.CAST_NONCREATURE_SPELLS);
    }

    public boolean controlsLegendaryCreatureOrPlaneswalker(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return false;
        for (Permanent perm : battlefield) {
            if (gameQueryService.hasEffectiveSupertype(gameData, perm, CardSupertype.LEGENDARY)) {
                if (gameQueryService.isCreature(gameData, perm)
                        || perm.getCard().hasType(CardType.PLANESWALKER)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean cardHasFlash(GameData gameData, Card card) {
        return (card.getKeywords().contains(Keyword.FLASH)
                || gameData.perpetualCardKeywords.getOrDefault(card.getId(), Set.of()).contains(Keyword.FLASH))
                && !gameData.perpetualCardRemovedKeywords.getOrDefault(card.getId(), Set.of()).contains(Keyword.FLASH);
    }
    public boolean canCastWithTiming(GameData gameData, UUID playerId, Card card,
                                     boolean isActivePlayer, boolean isMainPhase, boolean stackEmpty) {
        return canCastWithTiming(gameData, playerId, card, isActivePlayer, isMainPhase, stackEmpty, false, 0);
    }

    public boolean canCastWithTimingFromLibraryTop(GameData gameData, UUID playerId, Card card,
                                                   boolean isActivePlayer, boolean isMainPhase,
                                                   boolean stackEmpty) {
        return canCastWithTiming(gameData, playerId, card, isActivePlayer, isMainPhase, stackEmpty, true, 0);
    }

    /**
     * {@link #canCastWithTimingFromLibraryTop(GameData, UUID, Card, boolean, boolean, boolean)} with the X chosen for
     * the cast, which a timing permission's filter may read.
     */
    public boolean canCastWithTimingFromLibraryTop(GameData gameData, UUID playerId, Card card,
                                                   boolean isActivePlayer, boolean isMainPhase,
                                                   boolean stackEmpty, int xValue) {
        return canCastWithTiming(gameData, playerId, card, isActivePlayer, isMainPhase, stackEmpty, true, xValue);
    }

    public boolean canCastWithTiming(GameData gameData, UUID playerId, Card card,
                                     boolean isActivePlayer, boolean isMainPhase, boolean stackEmpty,
                                     int xValue) {
        return canCastWithTiming(gameData, playerId, card, isActivePlayer, isMainPhase, stackEmpty, false, xValue);
    }

    private boolean canCastWithTiming(GameData gameData, UUID playerId, Card card,
                                      boolean isActivePlayer, boolean isMainPhase, boolean stackEmpty,
                                      boolean fromLibraryTop, int xValue) {
        return canCastWithTiming(gameData, playerId, card, isActivePlayer, isMainPhase, stackEmpty,
                fromLibraryTop, xValue, true);
    }

    /** Checks face-down characteristics while excluding timing tied to a different alternative cost. */
    public boolean canCastFaceDownWithTiming(GameData gameData, UUID playerId, Card physicalCard) {
        return canCastWithTiming(gameData, playerId, faceDownSpellCharacteristics(physicalCard),
                playerId.equals(gameData.activePlayerId),
                gameData.currentStep == TurnStep.PRECOMBAT_MAIN || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN,
                gameData.stack.isEmpty(), false, 0, false);
    }

    private boolean canCastWithTiming(GameData gameData, UUID playerId, Card card,
                                      boolean isActivePlayer, boolean isMainPhase, boolean stackEmpty,
                                      boolean fromLibraryTop, int xValue, boolean includeAlternativeCostFlash) {
        // Teferi: a player held to sorcery timing may cast only then, whatever permission the card has (CR 307.5).
        if (gameQueryService.isHeldToSorceryTiming(gameData, playerId)) {
            return sorceryTimingAvailable(gameData, playerId);
        }
        boolean sorceryTiming = isActivePlayer && isMainPhase && stackEmpty;

        boolean isInstantSpeed = card.hasType(CardType.INSTANT)
                || cardHasFlash(gameData, card)
                || hasFlashGrantForCard(gameData, playerId, card, includeAlternativeCostFlash, xValue)
                || (fromLibraryTop && hasTopLibraryFlashGrant(gameData, playerId, card))
                || grantsItselfFlashTiming(card)
                || hasMetFlashCastCondition(gameData, playerId, card, xValue)
                || card.getFlashCastTargetPredicate() != null
                || hasAvailableFlashAlternateCast(gameData, playerId, card)
                || card.getCastingOption(FlashSurchargeCast.class).isPresent()
                || hasSneakTiming(gameData, playerId, card);
        // A card-specific timing restriction is itself the permission to cast outside normal
        // sorcery timing (e.g. Throat Wolf during an opponent's combat phase). The restriction
        // is checked again below, so this only opens the timing window it explicitly defines.
        boolean cardSpecificTiming = card.getSpellCastTimingRestriction() != null
                && canCastWithSpellTimingRestriction(gameData, playerId, card);
        return isInstantSpeed || sorceryTiming || cardSpecificTiming;
    }

    private boolean hasSneakTiming(GameData gameData, UUID playerId, Card card) {
        return playerId.equals(gameData.activePlayerId)
                && gameData.currentStep == TurnStep.DECLARE_BLOCKERS
                && card.getCastingOption(AlternateHandCast.class)
                .map(AlternateHandCast::sneak)
                .orElse(false);
    }

    /**
     * Effects that stop a player casting spells (Dosan the Falling Leaf, Grand Abolisher) prevent a cast made during
     * another effect's resolution, and so does a sorcery-timing lock (Teferi): a resolution is never a time the player
     * could cast a sorcery (CR 608.2g; Teferi, Mage of Zhalfir's ruling).
     */
    public boolean canCastDuringResolution(GameData gameData, UUID playerId) {
        return !isPlayerPreventedFromCasting(gameData, playerId)
                && !gameQueryService.isHeldToSorceryTiming(gameData, playerId);
    }

    /**
     * Whether {@code playerId} may begin to cast {@code card} while another spell or ability resolves. Such a cast
     * follows the casting steps (CR 608.2g), which a player may begin only when no rule or effect prohibits it
     * (CR 601.3), so it asks every check of {@link #isSpellCastingAllowed} (Rule of Law, Ethersworn Canonist, a type
     * or name restriction, split second) as well as the player and timing locks of
     * {@link #canCastDuringResolution(GameData, UUID)}. The effect's permission replaces only the card's own timing.
     * A cast during a resolution asks this before anything moves, for each half of a split card as it is offered, and
     * a scry offers a Scrycast cast only when it holds.
     */
    public boolean canCastDuringResolution(GameData gameData, UUID playerId, Card card) {
        return canCastDuringResolution(gameData, playerId) && isSpellCastingAllowed(gameData, playerId, card);
    }

    /**
     * Whether {@code playerId} may begin to cast {@code face}, the characteristics a spell is cast with, from
     * {@code zone} while another spell or ability resolves (CR 601.3, 608.2g): every check of
     * {@link #canCastDuringResolution(GameData, UUID, Card)}, no zone restriction stops it from that zone (a card cast
     * only from a graveyard, Haakon; Soulless Jailer, Drannith Magistrate), and its own "cast this spell only during
     * ..." restriction holds ({@link #canCastWithSpellTimingRestriction}). The effect ignores the timing of the card's
     * type, not that restriction (the Chandra, Torch of Defiance, Elite Arcanist and Mizzix's Mastery rulings). A
     * double-faced card's faces and an Adventurer's Adventure are each judged as the face cast (CR 712.8c, 716.3a); a
     * copy cast from exile is judged by the zone it was created in ({@link GameData#exileCastZone}, CR 707.12).
     */
    public boolean canCastDuringResolution(GameData gameData, UUID playerId, Card face, Zone zone) {
        return (zone == Zone.GRAVEYARD || !face.isCastOnlyFromGraveyard())
                && gameQueryService.canCastSpellFromZone(gameData, face, zone, playerId)
                && canCastDuringResolution(gameData, playerId, face)
                && canCastWithSpellTimingRestriction(gameData, playerId, face);
    }

    /**
     * {@link #canCastDuringResolution(GameData, UUID, Card)} for a card offered as a whole, before a half or a land
     * play is chosen: a land is played, not cast, and the halves of a split card are each judged as they are offered
     * (CR 709.3a, by the cast session), so only the player-level checks apply to the whole split card.
     */
    public boolean mayBeginCastDuringResolution(GameData gameData, UUID playerId, Card card) {
        if (card.hasType(CardType.LAND)) {
            return true;
        }
        return SplitCards.isSplitCard(card)
                ? canCastDuringResolution(gameData, playerId)
                : canCastDuringResolution(gameData, playerId, card);
    }

    /**
     * Whether a permission to cast {@code card} from the top of a library also lets it be cast as though it had flash
     * ({@link AllowCastFromTopOfLibraryEffect#grantsFlash()}).
     */
    public boolean hasTopLibraryFlashGrant(GameData gameData, UUID playerId, Card card) {
        if (card.hasType(CardType.LAND)) return false;
        for (LibraryTopGrant grant : libraryTopCastGrants(gameData, playerId, null)) {
            if (grant.effect() instanceof AllowCastFromTopOfLibraryEffect allow
                    && allow.grantsFlash()
                    && matchesTopLibraryPermission(gameData, playerId, grant, card, allow)
                    && !isOncePerTurnCastPermissionUsed(gameData, grant, allow)
                    && canPayTopLibraryAdditionalCosts(gameData, playerId, allow)) {
                return true;
            }
        }
        return false;
    }

    /**
     * True when the only thing letting {@code card} be cast right now is a flash-granting {@link AlternateHandCast}
     * (an offering, Qasali Ambusher's free cast). The flash timing belongs to that alternate cast, so a cast that pays
     * the normal mana cost instead is illegal at this moment. {@link #canCastWithTiming} stays permissive — the card
     * really is castable, just not for its normal cost — and the hand-cast path rejects the normal-cost cast with this
     * check.
     */
    public boolean flashTimingRequiresAlternateCast(GameData gameData, UUID playerId, Card card) {
        if (sorceryTimingAvailable(gameData, playerId)) return false;
        if (!hasAvailableFlashAlternateCast(gameData, playerId, card)
                && !hasSneakTiming(gameData, playerId, card)) return false;
        return !card.hasType(CardType.INSTANT)
                && !cardHasFlash(gameData, card)
                && !hasFlashGrantForCard(gameData, playerId, card)
                && !grantsItselfFlashTiming(card)
                && !hasMetFlashCastCondition(gameData, playerId, card);
    }

    /**
     * True when all that lets {@code card} be cast right now is a flash permission that comes with casting it without
     * paying its mana cost (Aluren), which a cast paying an alternative cost can't use (CR 118.9a).
     */
    public boolean flashTimingRequiresFreeCast(GameData gameData, UUID playerId, Card card) {
        boolean activePlayer = playerId.equals(gameData.activePlayerId);
        boolean mainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        return canCastWithTiming(gameData, playerId, card, activePlayer, mainPhase, gameData.stack.isEmpty(),
                false, 0, true)
                && !canCastWithTiming(gameData, playerId, card, activePlayer, mainPhase, gameData.stack.isEmpty(),
                false, 0, false);
    }

    /**
     * The generic mana {@code card}'s own "you may cast this spell as though it had flash if you pay {N} more"
     * ({@link FlashSurchargeCast}) adds to its total cost (CR 601.2f) when {@code playerId} casts it now: {N} when that
     * permission is what lets the card be cast now, as a sorcery couldn't be and nothing else gives it flash; else 0.
     */
    public int flashSurcharge(GameData gameData, UUID playerId, Card card) {
        FlashSurchargeCast surcharge = card.getCastingOption(FlashSurchargeCast.class).orElse(null);
        if (surcharge == null || sorceryTimingAvailable(gameData, playerId)
                || card.hasType(CardType.INSTANT)
                || cardHasFlash(gameData, card)
                || hasFlashGrantForCard(gameData, playerId, card)
                || grantsItselfFlashTiming(card)
                || hasMetFlashCastCondition(gameData, playerId, card)
                || hasAvailableFlashAlternateCast(gameData, playerId, card)) {
            return 0;
        }
        return surcharge.genericAmount();
    }

    /**
     * Returns true when the card's own conditional flash permission is the permission being used
     * outside normal sorcery timing. An additional cost tied to that permission must be paid before
     * the cast proceeds.
     */
    public boolean isUsingCardFlashPermission(GameData gameData, UUID playerId, Card card) {
        if (sorceryTimingAvailable(gameData, playerId) || !hasMetFlashCastCondition(gameData, playerId, card)) {
            return false;
        }
        return !card.hasType(CardType.INSTANT)
                && !cardHasFlash(gameData, card)
                && !hasFlashGrantForCard(gameData, playerId, card)
                && !grantsItselfFlashTiming(card)
                && !hasAvailableFlashAlternateCast(gameData, playerId, card);
    }

    public boolean isUsingCleanupSacrificeFlashPermission(GameData gameData, UUID playerId, Card card) {
        if (sorceryTimingAvailable(gameData, playerId) || !grantsItselfFlashTiming(card)) {
            return false;
        }
        return !card.hasType(CardType.INSTANT)
                && !cardHasFlash(gameData, card)
                && !hasFlashGrantForCard(gameData, playerId, card)
                && !hasMetFlashCastCondition(gameData, playerId, card)
                && !hasAvailableFlashAlternateCast(gameData, playerId, card);
    }

    /**
     * True if the card itself says "you may cast this spell as though it had flash" — the Mirage
     * flash clause. Unlike a battlefield flash grant this needs no permission source; the trade-off
     * (sacrifice at the next cleanup step) is applied when the permanent enters.
     */
    private boolean grantsItselfFlashTiming(Card card) {
        return card.getStaticEffects().stream()
                .anyMatch(FlashCastWithCleanupSacrificeEffect.class::isInstance);
    }

    /**
     * True if the card carries a condition-gated "you may cast this spell as though it had flash"
     * clause whose condition is currently met for the caster (e.g. Swift Reckoning's spell mastery).
     * The normal cost still applies — only the timing permission changes.
     */
    private boolean hasMetFlashCastCondition(GameData gameData, UUID playerId, Card card) {
        return hasMetFlashCastCondition(gameData, playerId, card, 0);
    }

    private boolean hasMetFlashCastCondition(GameData gameData, UUID playerId, Card card, int xValue) {
        Condition condition = card.getFlashCastCondition();
        return condition != null
                && conditionEvaluationService.isMet(gameData, condition,
                ConditionContext.forCasting(playerId)
                        .withXValue(xValue)
                        .withTeamworkCostPaid(hasAvailableTeamworkPayment(gameData, playerId, card)));
    }

    private boolean hasAvailableTeamworkPayment(GameData gameData, UUID playerId, Card card) {
        TeamworkCost teamworkCost = card.getCastingCosts().stream()
                .filter(TeamworkCost.class::isInstance)
                .map(TeamworkCost.class::cast)
                .findFirst()
                .orElse(null);
        if (teamworkCost == null) {
            return false;
        }
        int availablePower = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> !permanent.isTapped() && gameQueryService.isCreature(gameData, permanent))
                .mapToInt(permanent -> Math.max(0, gameQueryService.getEffectivePower(gameData, permanent)))
                .sum();
        return availablePower >= teamworkCost.requiredPower();
    }

    /**
     * Checks the target-dependent part of a conditional flash permission after targets are chosen.
     * The normal sorcery window never needs the target-dependent permission.
     */
    public boolean isFlashCastTargetPermissionSatisfied(GameData gameData, UUID playerId, Card card,
                                                        UUID targetId, List<UUID> targetIds) {
        PermanentPredicate predicate = card.getFlashCastTargetPredicate();
        if (predicate == null || sorceryTimingAvailable(gameData, playerId)) {
            return true;
        }
        if (cardHasFlash(gameData, card) || hasFlashGrantForCard(gameData, playerId, card)) {
            return true;
        }
        Stream<UUID> candidates = Stream.concat(
                targetId == null ? Stream.empty() : Stream.of(targetId),
                targetIds == null ? Stream.empty() : targetIds.stream());
        return candidates.distinct()
                .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                .filter(Objects::nonNull)
                .anyMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        permanent, predicate, new FilterContext(gameData, card.getId(), playerId,
                                null, null, null, false, null, null, null, null)));
    }

    /**
     * Whether the player could cast a sorcery right now — active player, a main phase, empty stack.
     * Read at cast time by the Mirage flash clause to decide whether the resulting permanent must be
     * sacrificed at the next cleanup step.
     */
    public boolean sorceryTimingAvailable(GameData gameData, UUID playerId) {
        return playerId.equals(gameData.activePlayerId)
                && (gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                        || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN)
                && gameData.stack.isEmpty();
    }

    /**
     * True if the card carries an {@link AlternateHandCast} that grants flash and whose availability
     * condition is currently met (e.g. Qasali Ambusher's "you may cast this creature … as though it
     * had flash" while a creature is attacking you and you control a Forest and a Plains). This makes
     * the free flash cast castable any time the player has priority.
     */
    private boolean hasAvailableFlashAlternateCast(GameData gameData, UUID playerId, Card card) {
        AlternateHandCast altCast = card.getCastingOption(AlternateHandCast.class).orElse(null);
        if (altCast == null || !altCast.grantsFlash()) return false;
        return altCast.availabilityCondition() == null
                || conditionEvaluationService.isMet(gameData, altCast.availabilityCondition(),
                        ConditionContext.forCasting(playerId));
    }

    /**
     * Returns true if the card's card-specific spell cast timing restriction (if any) is currently
     * satisfied for the caster. Cards without such a restriction always pass. Defiant Stand.
     */
    public boolean canCastWithSpellTimingRestriction(GameData gameData, UUID playerId, Card card) {
        SpellCastTimingRestriction restriction = card.getSpellCastTimingRestriction();
        if (restriction == null) return true;
        return switch (restriction) {
            case DECLARE_ATTACKERS -> gameData.currentStep == TurnStep.DECLARE_ATTACKERS;
            case YOUR_DECLARE_ATTACKERS -> gameData.currentStep == TurnStep.DECLARE_ATTACKERS
                    && playerId.equals(gameData.activePlayerId);
            case BEFORE_ATTACKERS_DECLARED -> gameData.isBeforeFirstCombats(TurnStep.DECLARE_ATTACKERS);
            case BEFORE_BLOCKERS_DECLARED -> gameData.isBeforeFirstCombats(TurnStep.DECLARE_BLOCKERS);
            case DECLARE_ATTACKERS_IF_ATTACKED ->
                    gameData.currentStep == TurnStep.DECLARE_ATTACKERS
                            && CombatHistory.playerWasAttacked(gameData.turnHistory(), playerId);
            case YOUR_END_STEP ->
                    gameData.currentStep == TurnStep.END_STEP
                            && playerId.equals(gameData.activePlayerId);
            case COMBAT_BEFORE_BLOCKERS ->
                    gameData.currentStep.isCombatPhase()
                            && gameData.currentStep.ordinal() < TurnStep.DECLARE_BLOCKERS.ordinal();
            case COMBAT -> gameData.currentStep.isCombatPhase();
            case YOUR_COMBAT ->
                    playerId.equals(gameData.activePlayerId) && gameData.currentStep.isCombatPhase();
            case YOUR_COMBAT_BEFORE_BLOCKERS ->
                    playerId.equals(gameData.activePlayerId)
                            && gameData.currentStep.isCombatPhase()
                            && gameData.currentStep.ordinal() < TurnStep.DECLARE_BLOCKERS.ordinal();
            case COMBAT_AFTER_BLOCKERS -> gameData.isCombatAfterBlockersDeclared();
            case ONLY_DURING_COMBAT -> gameData.currentStep.isCombatPhase();
            case DECLARE_BLOCKERS ->
                    gameData.currentStep == TurnStep.DECLARE_BLOCKERS;
            case OPPONENTS_DECLARE_BLOCKERS ->
                    !playerId.equals(gameData.activePlayerId)
                            && gameData.currentStep == TurnStep.DECLARE_BLOCKERS;
            case OPPONENTS_TURN_BEFORE_ATTACKERS ->
                    !playerId.equals(gameData.activePlayerId)
                            && gameData.isBeforeFirstCombats(TurnStep.DECLARE_ATTACKERS);
            case OPPONENTS_TURN -> !playerId.equals(gameData.activePlayerId);
            case OPPONENTS_COMBAT -> !playerId.equals(gameData.activePlayerId)
                    && gameData.currentStep.isCombatPhase();
            case OPPONENTS_TURN_AFTER_UPKEEP ->
                    !playerId.equals(gameData.activePlayerId)
                            && gameData.currentStep.ordinal() > TurnStep.UPKEEP.ordinal();
            case OPPONENTS_UPKEEP ->
                    gameData.currentStep == TurnStep.UPKEEP
                            && !playerId.equals(gameData.activePlayerId);
            case BEFORE_COMBAT_DAMAGE -> gameData.isBeforeFirstCombats(TurnStep.COMBAT_DAMAGE);
            case AFTER_COMBAT ->
                    gameData.currentStep.ordinal() > TurnStep.END_OF_COMBAT.ordinal();
        };
    }

    /**
     * Returns true if the card's card-specific "cast this spell only if …" condition (if any) is
     * currently satisfied for the caster. Cards without such a condition always pass. Talara's
     * Battalion ("only if you've cast another green spell this turn").
     */
    public boolean canCastWithCastCondition(GameData gameData, UUID playerId, Card card) {
        Condition condition = card.getCastCondition();
        if (condition == null) return true;
        return conditionEvaluationService.isMet(gameData, condition, ConditionContext.forCasting(playerId));
    }

    public boolean canUseFlashback(GameData gameData, UUID playerId, FlashbackCast flashbackCast) {
        Condition condition = flashbackCast.availabilityCondition();
        return condition == null
                || conditionEvaluationService.isMet(gameData, condition, ConditionContext.forCasting(playerId));
    }

    /**
     * Whether {@code playerId} may play {@code land} any time they could cast an instant: it has flash, its own or
     * granted (CR 702.8a), or an effect lets them play it as though it had flash. "You may cast spells as though they
     * had flash" doesn't, as playing a land isn't casting a spell (CR 305.1); for the same reason,
     * being held to casting spells at sorcery timing doesn't matter here.
     */
    public boolean mayPlayLandWithFlashTiming(GameData gameData, UUID playerId, Card land) {
        return cardHasFlash(gameData, land)
                || gameData.floatingEffectsOnPlayer(playerId, GrantFlashToNextMatchingSpellEffect.class).stream()
                .map(floating -> (GrantFlashToNextMatchingSpellEffect) floating.effect())
                .anyMatch(grant -> grant.playsLand() && predicateEvaluationService.matchesCardPredicate(
                        land, grant.predicate(), null, gameData, playerId))
                || gameQueryService.activeStaticEffects(gameData, playerId, GrantFlashToCardTypeEffect.class).stream()
                .anyMatch(grant -> grant.effect().grantsKeyword() && predicateEvaluationService.matchesCardPredicate(
                        land, grant.effect().filter(), null, gameData, playerId));
    }

    /**
     * Whether a cast of {@code card}, with {@code xValue} chosen, may still use the "without paying its mana cost" of
     * {@code sourceId}, whose "as though it had flash" comes with it (Aluren): not once it announced its mana cost, an
     * alternative cost or another permanent's free cast (CR 118.9a, 601.2b), and not with an X other than 0, the only
     * one a spell cast without paying its mana cost has (CR 107.3b).
     */
    private static boolean mayUseFreeCastOf(GameData gameData, UUID sourceId, Card card, int xValue) {
        String announced = gameData.announcedAlternativeCostId;
        ManaCost manaCost = gameData.manaCostOf(card);
        return (announced == null || HandAlternativeCost.FREE_CAST_ID.equals(announced)
                || HandAlternativeCost.freeCastId(sourceId).equals(announced))
                && (xValue == 0 || manaCost == null || !manaCost.hasX());
    }

    /**
     * Whether {@code grant}, which {@code grantHolderId} has, covers {@code card} as {@code playerId} would cast it.
     * "You may cast Spirit spells as though they had flash" is about the spell, which its caster controls whoever owns
     * the card (CR 112.2), so what reaches "creature spells you control" (Arcane Adaptation) is the caster's;
     * "creature cards you own have flash" ({@link GrantFlashToCardTypeEffect#grantsKeyword}) is about the holder's own
     * cards, whoever may cast them.
     */
    private boolean flashGrantCovers(GameData gameData, UUID playerId, UUID grantHolderId, Card card,
                                     GrantFlashToCardTypeEffect grant) {
        UUID cardPlayerId = grant.grantsKeyword() && card.getOwnerId() != null ? card.getOwnerId() : playerId;
        return (grant.appliesToAllPlayers() || cardPlayerId.equals(grantHolderId))
                && predicateEvaluationService.matchesCardPredicate(card, grant.filter(), null, gameData, cardPlayerId);
    }

    private boolean hasFlashGrantForCard(GameData gameData, UUID playerId, Card card) {
        return hasFlashGrantForCard(gameData, playerId, card, true, 0);
    }

    private boolean hasFlashGrantForCard(GameData gameData, UUID playerId, Card card,
                                          boolean includeAlternativeCostFlash, int xValue) {
        if (gameData.floatingEffectsOnPlayer(playerId, GrantFlashToCardTypeEffect.class).stream()
                .anyMatch(fe -> flashGrantCovers(gameData, playerId, playerId, card,
                        (GrantFlashToCardTypeEffect) fe.effect()))) {
            return true;
        }
        // Quicken: an unconsumed grant for the next spell of a given type this turn.
        if (gameData.floatingEffectsOnPlayer(playerId, GrantFlashToNextMatchingSpellEffect.class).stream()
                .anyMatch(fe -> predicateEvaluationService.matchesCardPredicate(card,
                        ((GrantFlashToNextMatchingSpellEffect) fe.effect()).predicate(), null, gameData,
                        playerId))) {
            return true;
        }
        for (UUID ownerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(ownerId);
            if (battlefield == null) continue;
            for (Permanent perm : battlefield) {
                for (CardEffect effect : gameQueryService.asTextChanged(
                        gameData, perm, perm.getCard().getStaticEffects())) {
                    CardEffect resolved = staticEffectConditionResolver.resolve(gameData, perm, ownerId, effect);
                    if (resolved instanceof FirstMatchingSpellFlashGrant grant
                            && !gameQueryService.hasLostAllAbilities(gameData, perm)
                            && ownerId.equals(playerId)
                            && predicateEvaluationService.matchesCardPredicate(
                            card, grant.predicate(), perm.getCard().getId(), gameData, playerId)
                            && gameData.getCastsThisTurn(playerId).stream().noneMatch(previousCast ->
                            predicateEvaluationService.matchesCast(
                                    previousCast, grant.predicate(), perm.getCard().getId(), gameData))) {
                        return true;
                    }
                    if (resolved instanceof GrantFlashToCardTypeEffect grant
                            && (!grant.alternativeCostOnly() || includeAlternativeCostFlash
                            && mayUseFreeCastOf(gameData, perm.getId(), card, xValue))
                            && !gameQueryService.hasLostAllAbilities(gameData, perm)
                            && flashGrantCovers(gameData, playerId, ownerId, card, grant)) {
                        return true;
                    }
                }
            }
        }
        if (gameData.planechase != null) {
            UUID planarControllerId = gameData.planechase.controllerId;
            for (var planar : gameData.planechase.faceUp) {
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    if (effect instanceof GrantFlashToCardTypeEffect grant
                            && (!grant.alternativeCostOnly() || includeAlternativeCostFlash
                            && mayUseFreeCastOf(gameData, planar.getId(), card, xValue))
                            && flashGrantCovers(gameData, playerId, planarControllerId, card, grant)) {
                        return true;
                    }
                }
            }
        }
        for (UUID sourceControllerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(sourceControllerId);
            if (battlefield == null) continue;
            for (Permanent source : battlefield) {
                for (ExiledCardEntry entry : gameData.getExiledWithPermanentEntries(
                        source.getId(), source.getCard().getId())) {
                    if (entry.card().getId().equals(card.getId())
                            && activeExileCastPermissions(gameData, source, sourceControllerId)
                            .anyMatch(permission -> permission.grantsFlash()
                                    && canAccessExiledEntry(gameData, source, sourceControllerId, permission, entry, playerId)
                                    && applies(permission, gameData, playerId, source, entry))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean canPlayLandsFromGraveyard(GameData gameData, UUID playerId) {
        if (findGraveyardLandPermission(gameData, playerId).isPresent()) {
            return true;
        }
        return gameData.emblems.stream()
                .filter(emblem -> emblem.controllerId().equals(playerId))
                .flatMap(emblem -> emblem.staticEffects().stream())
                .filter(PlayLandsFromGraveyardPermission.class::isInstance)
                .map(PlayLandsFromGraveyardPermission.class::cast)
                .anyMatch(permission -> permission.landFilter() == null);
    }

    /** Returns whether a specific land may be played from the controller's graveyard. */
    public boolean canPlayLandsFromGraveyard(GameData gameData, UUID playerId, Card card) {
        if (findGraveyardLandPermission(gameData, playerId, card).isPresent()) {
            return true;
        }
        return gameData.emblems.stream()
                .filter(emblem -> emblem.controllerId().equals(playerId))
                .flatMap(emblem -> emblem.staticEffects().stream())
                .filter(PlayLandsFromGraveyardPermission.class::isInstance)
                .map(PlayLandsFromGraveyardPermission.class::cast)
                .anyMatch(permission -> permission.landFilter() == null
                        || predicateEvaluationService.matchesCardPredicate(
                        card, permission.landFilter(), null, gameData, playerId));
    }

    /** Returns whether a specific land matches a currently available graveyard-play permission. */
    public boolean canPlayLandFromGraveyard(GameData gameData, UUID playerId, Card card) {
        if (findGraveyardLandPermission(gameData, playerId, card).isPresent()) {
            return true;
        }
        return gameData.emblems.stream()
                .filter(emblem -> emblem.controllerId().equals(playerId))
                .flatMap(emblem -> emblem.staticEffects().stream())
                .filter(PlayLandsFromGraveyardPermission.class::isInstance)
                .map(PlayLandsFromGraveyardPermission.class::cast)
                .anyMatch(permission -> matchesLandFilter(gameData, playerId, card, permission, null));
    }

    /** Returns the available permanent granting this player permission to play a land from a graveyard. */
    public Optional<GraveyardLandPermission> findGraveyardLandPermission(GameData gameData, UUID playerId) {
        return findGraveyardLandPermission(gameData, playerId, null);
    }

    /** Returns the available permanent granting permission for the specified graveyard land. */
    public Optional<GraveyardLandPermission> findGraveyardLandPermission(
            GameData gameData, UUID playerId, Card card) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        Optional<GraveyardLandPermission> limitedPermission = Optional.empty();
        for (Permanent perm : battlefield == null ? List.<Permanent>of() : battlefield) {
            if (perm.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, perm)) continue;
            for (CardEffect effect : gameQueryService.asTextChanged(
                    gameData, perm, perm.getCard().getStaticEffects())) {
                CardEffect resolved = staticEffectConditionResolver.resolve(gameData, perm, playerId, effect);
                if (!(resolved instanceof PlayLandsFromGraveyardPermission permission)) {
                    continue;
                }
                CardPredicate landFilter = permission.landFilter();
                if (landFilter != null) {
                    if (card != null) {
                        if (!predicateEvaluationService.matchesCardPredicate(
                                card, landFilter, perm.getOriginalCard().getId(), gameData, playerId)) {
                            continue;
                        }
                    } else if (gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                            .noneMatch(graveyardCard -> graveyardCard.hasType(CardType.LAND)
                                    && predicateEvaluationService.matchesCardPredicate(
                                    graveyardCard, landFilter, perm.getOriginalCard().getId(), gameData, playerId))) {
                        continue;
                    }
                }
                if (permission.oncePerControllerTurn()
                        && (!playerId.equals(gameData.activePlayerId)
                        || gameData.turnRecords.graveyardCastPermissionsUsed.contains(perm.getId()))) {
                    continue;
                }
                if (permission.oncePerControllerTurnForLand()
                        && (!playerId.equals(gameData.activePlayerId)
                        || gameData.turnRecords.graveyardLandPermissionsUsed.contains(perm.getId()))) {
                    continue;
                }
                if (permission.onlyDuringControllerTurn()
                        && !playerId.equals(gameData.activePlayerId)) {
                    continue;
                }
                if (card != null && !matchesLandFilter(gameData, playerId, card, permission,
                        perm.getOriginalCard().getId())) {
                    continue;
                }
                if (card != null && !matchesGraveyardPermission(gameData, playerId, card, permission)) {
                    continue;
                }
                GraveyardLandPermission available = new GraveyardLandPermission(perm.getId(), permission);
                if (!permission.oncePerControllerTurn() && !permission.oncePerControllerTurnForLand()) {
                    return Optional.of(available);
                }
                if (limitedPermission.isEmpty()) {
                    limitedPermission = Optional.of(available);
                }
            }
        }
        // A permission that is not limited to once per turn is used first so a limited one (Kagha)
        // is not spent on a land another permission (Crucible of Worlds) also lets the player play.
        return limitedPermission;
    }

    private boolean matchesLandFilter(GameData gameData, UUID playerId, Card card,
                                      PlayLandsFromGraveyardPermission permission,
                                      UUID sourceCardId) {
        return (!permission.onlyCardsPutIntoGraveyardFromLibraryThisTurn()
                || cardWasPutIntoGraveyardFromLibraryThisTurn(gameData, card))
                && (permission.landFilter() == null
                || predicateEvaluationService.matchesCardPredicate(
                card, permission.landFilter(), sourceCardId, gameData, playerId));
    }

    /**
     * Whether a resolved or static restriction bound to some zones stops {@code playerId} playing a land from their
     * own graveyard ("other players can't play lands … from their graveyards", Shaman's Trance; "your opponents can't
     * play land cards from graveyards", Tomik). A "can't play lands" restriction from every zone is asked apart.
     */
    public boolean isLandPlayFromGraveyardRestricted(GameData gameData, UUID playerId) {
        return gameQueryService.isPlayerRestricted(gameData, playerId,
                restriction -> restriction.isZoneBound() && restriction.stopsLandsFrom(Zone.GRAVEYARD));
    }

    /** Whether the player may play lands from the top of their own library, which then shows them its top card. */
    public boolean canPlayLandsFromTopOfLibrary(GameData gameData, UUID playerId) {
        for (LibraryTopGrant grant : libraryTopGrants(gameData, playerId)) {
            if (grant.effect() instanceof PlayLandsFromTopOfLibraryEffect
                    && coversLibraryOf(gameData, playerId, grant, playerId)
                    || grant.effect() instanceof PlayLandOrCastSpellFromTopOfLibraryOncePerTurnEffect
                    && !gameData.turnRecords.libraryPlayPermissionsUsed.contains(grant.sourceId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns true when the controller has permission to take the plot special action for a
     * nonland card on top of their library.
     */
    public boolean canPlotNonlandCardsFromTopOfLibrary(GameData gameData, UUID playerId, Card card) {
        if (card.hasType(CardType.LAND) || gameData.baseManaCostOf(card) == null
                || !ownLibraryTopPermissionCovers(gameData, playerId, card)) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return false;
        for (Permanent perm : battlefield) {
            if (gameQueryService.hasLostPrintedAbilities(gameData, perm)) continue;
            for (CardEffect effect : perm.getCard().getStaticEffects()) {
                if (effect instanceof PlotNonlandCardsFromTopOfLibraryEffect) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns true when a land discarded with madness may be played. Madness permits the land
     * play outside the normal main-phase/empty-stack timing window, but it still requires the
     * active player's turn, an available land play, and the usual land-play restrictions.
     */
    public boolean canPlayLandForMadness(GameData gameData, UUID playerId, Card card) {
        return canPlayLandDuringResolution(gameData, playerId, card)
                && !isCardPlayRestrictedInHand(gameData, playerId, card);
    }

    /**
     * Whether {@code card}, a land, may be played by {@code playerId} as a spell or ability resolves ("you may play that
     * card", Djinn of Wishes): only on their turn (CR 305.3) and with a land play left, the lands they already played
     * this turn counted (CR 305.2a), with the usual land-play restrictions; the main phase and empty stack of a land
     * play from a hand (CR 305.1) don't apply.
     */
    public boolean canPlayLandDuringResolution(GameData gameData, UUID playerId, Card card) {
        return card.hasType(CardType.LAND)
                && playerId.equals(gameData.activePlayerId)
                && gameData.landDropsUsedThisTurn(playerId)
                < gameQueryService.getMaxLandsThisTurn(gameData, playerId)
                && !gameData.isRestricted(playerId, PlayerRestriction.Kind.PLAY_LANDS)
                && !isLandPlayRestricted(gameData, playerId)
                && !isLandPlayForbiddenByChosenName(gameData, card);
    }

    /**
     * Whether a permission lets {@code playerId} play the land {@code card}, the top card of a library open to them,
     * from there: a permission to play lands from the top of that library (Courser of Kruphix, a permission to play
     * from another player's library), or, from their own library, a once-per-turn permission to play a land or cast a
     * spell from it or a free play the top card was revealed with. Whether a land may be played now is
     * {@link LandPlayLegality}'s.
     */
    public boolean hasLibraryTopLandPlayPermission(GameData gameData, UUID playerId, Card card) {
        if (!card.hasType(CardType.LAND)) {
            return false;
        }
        UUID libraryOwnerId = findLibraryTopOwners(gameData, playerId).stream()
                .filter(ownerId -> gameData.playerDecks.get(ownerId).getFirst().getId().equals(card.getId()))
                .findFirst()
                .orElse(null);
        if (libraryOwnerId == null) {
            return false;
        }
        return hasMatchingLandTopLibraryPermission(gameData, playerId, card, libraryOwnerId)
                || libraryOwnerId.equals(playerId)
                    && (hasMatchingOncePerTurnTopLibraryPermission(gameData, playerId, card)
                    || hasLibraryTopCardFreePlayPermission(gameData, playerId, card));
    }

    private boolean hasMatchingLandTopLibraryPermission(GameData gameData, UUID playerId, Card card,
                                                        UUID libraryOwnerId) {
        for (LibraryTopGrant grant : libraryTopGrants(gameData, playerId)) {
            if (grant.effect() instanceof PlayLandsFromTopOfLibraryEffect permission
                    && coversLibraryOf(gameData, playerId, grant, libraryOwnerId)
                    && predicateEvaluationService.matchesCardPredicate(
                    card, permission.filter(), grant.sourceCardId(), gameData, playerId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A permission to play from the top of a library that the player has: a static ability of a face-up permanent they
     * control whose abilities work ({@code source}), a static ability of a face-up plane while they are the planar
     * controller (CR 311.4, 901.6), or a floating copy a resolution gave them ({@code source} {@code null} for both;
     * "until end of turn, you may play cards from the top of your library" is
     * {@link com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect} over the permission records).
     * Which libraries it opens is its {@link #libraryOwners()}. {@code id} is what a cast names it by and
     * {@code sourceName} the object it comes from.
     */
    private record LibraryTopGrant(Permanent source, CardEffect effect, String id, String sourceName) {

        /** Whose libraries the permission opens: a once-each-turn shared permission opens only its holder's. */
        PlayerSubject libraryOwners() {
            if (effect instanceof AllowCastFromTopOfLibraryEffect allow) {
                return allow.libraryOwners();
            }
            if (effect instanceof PlayLandsFromTopOfLibraryEffect lands) {
                return lands.libraryOwners();
            }
            return Subjects.you();
        }

        UUID sourceId() {
            return source == null ? null : source.getId();
        }

        UUID sourceCardId() {
            return source == null ? null : source.getOriginalCard().getId();
        }
    }

    /**
     * The player's {@link AllowCastFromTopOfLibraryEffect}, {@link PlayLandsFromTopOfLibraryEffect} and
     * {@link PlayLandOrCastSpellFromTopOfLibraryOncePerTurnEffect} permissions, the floating copies first, then those
     * of the face-up planes they control, then the static abilities of their permanents with each condition applied.
     */
    private List<LibraryTopGrant> libraryTopGrants(GameData gameData, UUID playerId) {
        List<LibraryTopGrant> grants = new ArrayList<>();
        for (FloatingContinuousEffect fe : gameData.floatingEffectsOnPlayer(playerId,
                AllowCastFromTopOfLibraryEffect.class, PlayLandsFromTopOfLibraryEffect.class)) {
            grants.add(new LibraryTopGrant(null, fe.effect(), fe.id().toString(), fe.sourceCardName()));
        }
        if (gameData.planechase != null && Objects.equals(gameData.planechase.controllerId, playerId)) {
            for (var planar : gameData.planechase.faceUp) {
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    if (effect instanceof AllowCastFromTopOfLibraryEffect
                            || effect instanceof PlayLandsFromTopOfLibraryEffect) {
                        grants.add(new LibraryTopGrant(null, effect, grantId(grants, planar.getId()),
                                planar.getCard().getName()));
                    }
                }
            }
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return grants;
        for (Permanent perm : battlefield) {
            if (perm.isFaceDown() || gameQueryService.hasLostPrintedAbilities(gameData, perm)) continue;
            for (CardEffect effect : gameQueryService.asTextChanged(
                    gameData, perm, perm.getCard().getStaticEffects())) {
                CardEffect resolved = staticEffectConditionResolver.resolve(gameData, perm, playerId, effect);
                if (resolved instanceof AllowCastFromTopOfLibraryEffect
                        || resolved instanceof PlayLandsFromTopOfLibraryEffect
                        || resolved instanceof PlayLandOrCastSpellFromTopOfLibraryOncePerTurnEffect) {
                    grants.add(new LibraryTopGrant(perm, resolved, grantId(grants, perm.getId()), perm.getCard().getName()));
                }
            }
        }
        return grants;
    }

    /** The id of the next permission of the object {@code objectId}: the object's own id, numbered from its second on. */
    private static String grantId(List<LibraryTopGrant> grants, UUID objectId) {
        long earlier = grants.stream().filter(grant -> grant.id().startsWith(objectId.toString())).count();
        return earlier == 0 ? objectId.toString() : objectId + "-" + (earlier + 1);
    }

    /**
     * The permissions a cast from the top of a library by {@code playerId} may use: every one of
     * {@link #libraryTopGrants}, or only the one with the id {@code permissionId}, or, when that is {@code null}, the
     * one the cast in progress uses ({@link CastSource.LibraryTop#permissionId()}).
     */
    private List<LibraryTopGrant> libraryTopCastGrants(GameData gameData, UUID playerId, String permissionId) {
        String usedId = permissionId != null ? permissionId : usedLibraryTopPermissionId(gameData, playerId);
        List<LibraryTopGrant> grants = libraryTopGrants(gameData, playerId);
        return usedId == null ? grants : grants.stream().filter(grant -> usedId.equals(grant.id())).toList();
    }

    private static String usedLibraryTopPermissionId(GameData gameData, UUID playerId) {
        return gameData.castSourceOf(playerId) instanceof CastSource.LibraryTop top ? top.permissionId() : null;
    }

    private static boolean isOncePerTurnCastPermissionUsed(GameData gameData, LibraryTopGrant grant,
                                                           AllowCastFromTopOfLibraryEffect allow) {
        return allow.oncePerTurn() && grant.source() != null
                && gameData.turnRecords.libraryCastPermissionsUsed.contains(grant.sourceId());
    }

    /** Returns whether an unused shared top-library play/cast permission matches this land. */
    private boolean hasMatchingOncePerTurnTopLibraryPermission(GameData gameData, UUID playerId,
                                                                Card card) {
        return findOncePerTurnTopLibraryPermissionSource(gameData, playerId, card).isPresent();
    }

    /**
     * Finds the unused shared top-library permission a play of the land {@code card} uses up: none when a permission
     * without a limit lets it be played.
     */
    public Optional<UUID> findOncePerTurnTopLibraryPermissionSource(GameData gameData, UUID playerId,
                                                                    Card card) {
        if (!card.hasType(CardType.LAND) || !ownLibraryTopPermissionCovers(gameData, playerId, card)) {
            return Optional.empty();
        }
        if (hasMatchingLandTopLibraryPermission(gameData, playerId, card, playerId)) {
            return Optional.empty();
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return Optional.empty();
        for (Permanent perm : battlefield) {
            if (perm.isFaceDown() || gameQueryService.hasLostPrintedAbilities(gameData, perm)) continue;
            if (gameData.turnRecords.libraryPlayPermissionsUsed.contains(perm.getId())) continue;
            for (CardEffect effect : gameQueryService.asTextChanged(
                    gameData, perm, perm.getCard().getStaticEffects())) {
                CardEffect resolved = staticEffectConditionResolver.resolve(gameData, perm, playerId, effect);
                if (resolved instanceof PlayLandOrCastSpellFromTopOfLibraryOncePerTurnEffect permission
                        && predicateEvaluationService.matchesCardPredicate(
                        card, permission.filter(), perm.getOriginalCard().getId(), gameData, playerId)) {
                    return Optional.of(perm.getId());
                }
            }
        }
        return Optional.empty();
    }

    /** Marks a shared top-library land-play permission after the land play succeeds. */
    public void markOncePerTurnTopLibraryLandPermissionUsed(GameData gameData, UUID playerId, Card card) {
        findOncePerTurnTopLibraryPermissionSource(gameData, playerId, card)
                .ifPresent(gameData.turnRecords.libraryPlayPermissionsUsed::add);
    }

    /**
     * Returns true if a permanent, plane, emblem or effect of the player's grants permission to cast this card from
     * their graveyard as a spell matching a {@link CastSpellsFromGraveyardPermission} filter
     * (Abandoned Sarcophagus, Jaya Ballard's emblem). Lands that are not also another permanent type are not spells.
     */
    public boolean canCastViaFilteredGraveyardPermission(GameData gameData, UUID playerId, Card card) {
        return findFilteredGraveyardPermission(gameData, playerId, card).isPresent();
    }

    /** The first of {@link #filteredGraveyardPermissions}, or empty when none lets {@code card} be cast. */
    public Optional<FilteredGraveyardPermission> findFilteredGraveyardPermission(
            GameData gameData, UUID playerId, Card card) {
        return filteredGraveyardPermissions(gameData, playerId, card).stream().findFirst();
    }

    /** The one of {@link #filteredGraveyardPermissions} that {@code permission} stands for, if it still applies. */
    public Optional<FilteredGraveyardPermission> filteredGraveyardPermission(
            GameData gameData, UUID playerId, Card card, GraveyardCastPermission permission) {
        return filteredGraveyardPermissions(gameData, playerId, card).stream()
                .filter(filtered -> permission.key() == null || filtered.key().equals(permission.key()))
                .findFirst();
    }

    /**
     * The matching graveyard-cast permissions, with their additional cast costs, one for each thing that gives one: the
     * permanents', then the effects', the planes' and the emblems'. The permissions of different sources are separate,
     * so the player chooses which one a cast uses, and with it which once-each-turn permission is spent. An unlimited
     * permission equal to an earlier one offers nothing to choose and is left out.
     */
    public List<FilteredGraveyardPermission> filteredGraveyardPermissions(
            GameData gameData, UUID playerId, Card card) {
        if (!isCastableSpellCard(card)) {
            return List.of();
        }
        List<FilteredGraveyardPermission> permissions = new ArrayList<>();
        for (Permanent perm : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (gameQueryService.hasLostAllAbilities(gameData, perm)) {
                continue;
            }
            for (CardEffect effect : gameQueryService.asTextChanged(
                    gameData, perm, perm.getCard().getStaticEffects())) {
                addFilteredPermission(permissions, gameData, playerId, card,
                        staticEffectConditionResolver.resolve(gameData, perm, playerId, effect), perm.getId(),
                        perm.getOriginalCard().getId(), perm.getId().toString(), perm.getCard().getName());
            }
        }
        for (GameQueryService.ActiveStaticEffect<CastSpellsFromGraveyardPermission> granted
                : gameQueryService.grantedStaticEffects(gameData, CastSpellsFromGraveyardPermission.class)) {
            Permanent source = granted.source();
            if (playerId.equals(granted.controllerId())) {
                addFilteredPermission(permissions, gameData, playerId, card, granted.effect(), source.getId(),
                        source.getOriginalCard().getId(), source.getId().toString(), source.getCard().getName());
            }
        }
        for (FloatingContinuousEffect floating : gameData.floatingEffectsOnPlayer(
                playerId, CastSpellsFromGraveyardPermission.class)) {
            addFilteredPermission(permissions, gameData, playerId, card, floating.effect(), null, null,
                    floating.id().toString(), floating.sourceCardName());
        }
        if (gameData.planechase != null && Objects.equals(gameData.planechase.controllerId, playerId)) {
            for (var planar : gameData.planechase.faceUp) {
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    addFilteredPermission(permissions, gameData, playerId, card, effect, planar.getId(), null,
                            planar.getId().toString(), planar.getCard().getName());
                }
            }
        }
        // An emblem's static ability works from the command zone (CR 114.4); it is the emblem's, not the card's,
        // so it still applies while cards in graveyards have lost all abilities.
        for (int i = 0; i < gameData.emblems.size(); i++) {
            Emblem emblem = gameData.emblems.get(i);
            if (!emblem.controllerId().equals(playerId)) {
                continue;
            }
            Card source = emblem.sourceCard();
            for (CardEffect effect : emblem.staticEffects()) {
                addFilteredPermission(permissions, gameData, playerId, card, effect, null,
                        source == null ? null : source.getId(), "emblem-" + i,
                        source == null ? "Emblem" : source.getName());
            }
        }
        return permissions;
    }

    /**
     * Adds {@code effect} to {@code permissions} when it lets {@code playerId} cast {@code card} from a graveyard now.
     * The filter judges the card as it is in its owner's graveyard (a "milled this turn" or "put there from a library
     * this turn" card is tracked by that graveyard), for the source card {@code filterSourceCardId}. The source
     * {@code sourceId} is the permanent's or plane's ({@code null} for an effect or an emblem) and keys the
     * once-per-turn tracking, which no emblem permission has.
     */
    private void addFilteredPermission(List<FilteredGraveyardPermission> permissions, GameData gameData,
                                       UUID playerId, Card card, CardEffect effect, UUID sourceId,
                                       UUID filterSourceCardId, String key, String sourceName) {
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        if (!(effect instanceof CastSpellsFromGraveyardPermission permission)
                || !predicateEvaluationService.matchesCardPredicate(card, permission.filter(), filterSourceCardId,
                gameData, graveyardOwnerId != null ? graveyardOwnerId : playerId)
                || !matchesGraveyardPermission(gameData, playerId, card, permission)
                || !isGraveyardPermissionAvailable(gameData, playerId, sourceId, permission)) {
            return;
        }
        boolean limited = permission.oncePerControllerTurn() || permission.oncePerControllerTurnForSpell();
        boolean known = permissions.stream().anyMatch(other -> other.key().equals(key)
                || !limited && other.permission().equals(permission));
        if (!known) {
            permissions.add(new FilteredGraveyardPermission(sourceId, permission, key, sourceName));
        }
    }

    private boolean isGraveyardPermissionAvailable(GameData gameData, UUID playerId,
                                                     UUID sourceId,
                                                     CastSpellsFromGraveyardPermission permission) {
        return (permission.availabilityCondition() == null
                || conditionEvaluationService.isMet(gameData, permission.availabilityCondition(),
                ConditionContext.forCasting(playerId)))
                && (!permission.onlyDuringControllerTurn()
                || playerId.equals(gameData.activePlayerId))
                && (!permission.oncePerControllerTurn()
                || (playerId.equals(gameData.activePlayerId)
                && !gameData.turnRecords.graveyardCastPermissionsUsed.contains(sourceId)))
                && (!permission.oncePerControllerTurnForSpell()
                || (playerId.equals(gameData.activePlayerId)
                && !gameData.turnRecords.graveyardSpellPermissionsUsed.contains(sourceId)));
    }

    private boolean matchesGraveyardPermission(GameData gameData, UUID playerId, Card card,
                                               GraveyardPlayPermission permission) {
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        if (graveyardOwnerId == null) {
            return false;
        }
        if (!permission.graveyardScope().graveyardOwners(gameData.orderedPlayerIds, playerId)
                .contains(graveyardOwnerId)
                && !isTreatedAsInPlayersGraveyardThisTurn(gameData, playerId, card, graveyardOwnerId)) {
            return false;
        }
        return (!permission.onlyCardsPutIntoGraveyardFromLibraryThisTurn()
                || ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), graveyardOwnerId, card.getId(),
                ZoneMoveHistory.CardMove::fromLibrary));
    }

    /**
     * Whether a turn-wide grant (Shaman's Trance) lets the player treat this card, in another
     * graveyard, as though it were in their own graveyard, so that their own graveyard permissions
     * (Crucible of Worlds) apply to it.
     */
    private boolean isTreatedAsInPlayersGraveyardThisTurn(GameData gameData, UUID playerId, Card card,
                                                         UUID graveyardOwnerId) {
        return gameData.graveyardPlayFilterPermissions().stream()
                .anyMatch(grant -> grant.playerId().equals(playerId)
                        && grant.scope().graveyardOwners(gameData.orderedPlayerIds, playerId)
                        .contains(graveyardOwnerId)
                        && predicateEvaluationService.matchesCardPredicate(card, grant.filter(), null, gameData));
    }

    /**
     * Marks a once-per-your-turn graveyard cast permission as spent for this turn. No-op for
     * unlimited permissions (Abandoned Sarcophagus), which are not tracked.
     */
    public void markFilteredGraveyardPermissionUsed(GameData gameData, UUID playerId, UUID permanentId) {
        markOncePerTurnGraveyardPermissionUsed(gameData, playerId, permanentId, false);
    }

    /** Marks a once-per-turn land-from-graveyard permission as spent for this turn. */
    public void markGraveyardLandPermissionUsed(GameData gameData, UUID playerId, UUID permanentId) {
        markOncePerTurnGraveyardPermissionUsed(gameData, playerId, permanentId, true);
    }

    private void markOncePerTurnGraveyardPermissionUsed(GameData gameData, UUID playerId, UUID permanentId,
                                                        boolean land) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield != null) {
            Optional<Permanent> source = battlefield.stream()
                    .filter(perm -> perm.getId().equals(permanentId))
                    .findFirst();
            if (source.isPresent()) {
                Permanent perm = source.get();
                List<GraveyardPlayPermission> permissions = new ArrayList<>(gameQueryService.asTextChanged(
                        gameData, perm, perm.getCard().getStaticEffects()).stream()
                        .map(effect -> staticEffectConditionResolver.resolve(gameData, perm, playerId, effect))
                        .filter(GraveyardPlayPermission.class::isInstance)
                        .map(GraveyardPlayPermission.class::cast)
                        .toList());
                gameQueryService.grantedStaticEffects(gameData, GraveyardPlayPermission.class).stream()
                        .filter(granted -> granted.source() == perm)
                        .forEach(granted -> permissions.add(granted.effect()));
                markGraveyardPermissionsUsed(gameData, permanentId, land, permissions);
                return;
            }
        }
        if (gameData.planechase != null && Objects.equals(gameData.planechase.controllerId, playerId)) {
            List<GraveyardPlayPermission> permissions = gameData.planechase.faceUp.stream()
                    .filter(planar -> planar.getId().equals(permanentId))
                    .flatMap(planar -> planar.getCard().getStaticEffects().stream())
                    .filter(GraveyardPlayPermission.class::isInstance)
                    .map(GraveyardPlayPermission.class::cast)
                    .toList();
            markGraveyardPermissionsUsed(gameData, permanentId, land, permissions);
        }
    }

    private void markGraveyardPermissionsUsed(GameData gameData, UUID sourceId, boolean land,
                                             List<GraveyardPlayPermission> permissions) {
        if (permissions.stream().anyMatch(GraveyardPlayPermission::oncePerControllerTurn)) {
            gameData.turnRecords.graveyardCastPermissionsUsed.add(sourceId);
        }
        if (land && permissions.stream().anyMatch(GraveyardPlayPermission::oncePerControllerTurnForLand)) {
            gameData.turnRecords.graveyardLandPermissionsUsed.add(sourceId);
        }
        if (!land && permissions.stream().anyMatch(GraveyardPlayPermission::oncePerControllerTurnForSpell)) {
            gameData.turnRecords.graveyardSpellPermissionsUsed.add(sourceId);
        }
    }

    private static boolean isCastableSpellCard(Card card) {
        if (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY)
                || card.hasType(CardType.EMBLEM)) {
            return true;
        }
        CardType primary = card.getType();
        if (primary.isPermanentType() && primary != CardType.LAND) {
            return true;
        }
        for (CardType additional : card.getAdditionalTypes()) {
            if (additional.isPermanentType() && additional != CardType.LAND) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the permanent ID of the first permanent the player controls that has
     * CastPermanentSpellsFromGraveyardEffect, still has its abilities, and has an unused permanent type slot
     * for the given card, or empty if none. Permissions only work during the controller's turn.
     * The returned UUID is used to key per-instance graveyard cast tracking.
     */
    public Optional<UUID> findGraveyardCastSourcePermanentId(GameData gameData, UUID playerId, Card card) {
        if (!playerId.equals(gameData.activePlayerId)) return Optional.empty();
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return Optional.empty();
        for (Permanent perm : battlefield) {
            if (perm.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, perm)) continue;
            for (CardEffect effect : perm.getCard().getStaticEffects()) {
                if (effect instanceof CastPermanentSpellsFromGraveyardEffect
                        && hasUnusedPermanentTypeSlot(gameData, card,
                        gameData.turnRecords.permanentTypesCastFromGraveyard.getOrDefault(perm.getId(), Set.of()))) {
                    return Optional.of(perm.getId());
                }
            }
        }
        return Optional.empty();
    }

    public boolean hasGrantedGraveyardCardCastPermission(GameData gameData, Card card, UUID playerId) {
        return gameData.graveyardCardCastPermission(card.getId(), playerId).isPresent();
    }

    public boolean hasGrantedGraveyardAdventureCastPermission(GameData gameData, Card card, UUID playerId) {
        return gameData.graveyardAdventureCastPermission(card.getId())
                .filter(permission -> playerId.equals(permission.castingPlayerId())).isPresent();
    }

    public boolean hasGraveyardPlayPermission(GameData gameData, Card card, UUID playerId) {
        return hasGraveyardPlayPermission(gameData, card, playerId, true);
    }

    /**
     * Like {@link #hasGraveyardPlayPermission(GameData, Card, UUID)} but ignores the turn-wide
     * "play from other players' graveyards" grant (Shaman's Trance), which only lets a card be cast
     * as though it were in the caster's graveyard and so does not replace its flashback cost.
     */
    public boolean hasGraveyardPlayPermissionOtherThanOtherGraveyardGrant(
            GameData gameData, Card card, UUID playerId) {
        return hasGraveyardPlayPermission(gameData, card, playerId, false);
    }

    private boolean hasGraveyardPlayPermission(GameData gameData, Card card, UUID playerId,
                                               boolean includeOtherGraveyardGrant) {
        UUID permittedPlayer = gameData.graveyardPlayPermittedPlayer(card.getId());
        if (permittedPlayer != null && permittedPlayer.equals(playerId)) {
            return true;
        }
        if (hasGraveyardCastFilterPermission(gameData, card, playerId)) {
            return true;
        }
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        if (includeOtherGraveyardGrant && graveyardOwnerId != null
                && gameData.graveyardPlayFilterPermissions().stream()
                .anyMatch(permission -> permission.playerId().equals(playerId)
                        && permission.scope().graveyardOwners(gameData.orderedPlayerIds, playerId)
                        .contains(graveyardOwnerId)
                        && predicateEvaluationService.matchesCardPredicate(card, permission.filter(), null, gameData))) {
            return true;
        }
        return card.hasType(CardType.LAND) && canPlayLandsFromGraveyard(gameData, playerId, card);
    }

    private boolean cardWasPutIntoGraveyardFromLibraryThisTurn(GameData gameData, Card card) {
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        return graveyardOwnerId != null
                && ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), graveyardOwnerId, card.getId(),
                ZoneMoveHistory.CardMove::fromLibrary);
    }

    /**
     * True if a turn-scoped blanket grant (Liliana, Untouched by Death's −3) lets this player cast
     * {@code card} from their graveyard. Lands are not spells, so they never qualify.
     */
    private boolean hasGraveyardCastFilterPermission(GameData gameData, Card card, UUID playerId) {
        return findGraveyardCastFilterPermission(gameData, card, playerId).isPresent();
    }

    public Optional<GameData.GraveyardCastFilterPermission> findGraveyardCastFilterPermission(
            GameData gameData, Card card, UUID playerId) {
        if (!isCastableSpellCard(card)) {
            return Optional.empty();
        }
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        return gameData.graveyardCastFilterPermissions().stream()
                .filter(permission -> permission.playerId().equals(playerId)
                        && graveyardCastFilterPermissionAppliesToCard(permission, graveyardOwnerId)
                        && predicateEvaluationService.matchesCardPredicate(card, permission.filter(), null, gameData))
                .sorted((first, second) -> Boolean.compare(first.singleUse(), second.singleUse()))
                .findFirst();
    }

    public void consumeGraveyardCastFilterPermission(
            GameData gameData, GameData.GraveyardCastFilterPermission permission) {
        if (permission != null && permission.singleUse()) {
            gameData.endGraveyardCastFilterPermission(permission);
        }
    }

    private boolean graveyardCastFilterPermissionAppliesToCard(
            GameData.GraveyardCastFilterPermission permission, UUID graveyardOwnerId) {
        if (permission.anyGraveyard()) {
            return true;
        }
        if (permission.graveyardOwnerId() != null) {
            return permission.graveyardOwnerId().equals(graveyardOwnerId);
        }
        return true;
    }

    public boolean isGraveyardCastAvailable(GameData gameData, UUID playerId, GraveyardCast graveyardCast) {
        return isGraveyardCastAvailable(gameData, playerId, null, graveyardCast);
    }

    public boolean isGraveyardCastAvailable(GameData gameData, UUID playerId, Card card,
                                            GraveyardCast graveyardCast) {
        if (graveyardCast.availabilityCondition() != null
                && !conditionEvaluationService.isMet(gameData, graveyardCast.availabilityCondition(),
                        card == null ? ConditionContext.forCasting(playerId)
                                : ConditionContext.forCard(card, playerId))) {
            return false;
        }
        if (graveyardCast.controllerControlsPredicate() == null) {
            return true;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return false;
        }
        return battlefield.stream()
                .anyMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, graveyardCast.controllerControlsPredicate()));
    }

    /**
     * Returns the mayhem casting option granted by a permanent the player controls, if any.
     */
    public Optional<GraveyardCast> findMayhemCastOption(GameData gameData, UUID playerId, Card card) {
        if (!isCastableSpellCard(card)) {
            return Optional.empty();
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return Optional.empty();
        }
        for (Permanent permanent : battlefield) {
            if (gameQueryService.hasLostAllAbilities(gameData, permanent)) {
                continue;
            }
            for (CardEffect effect : gameQueryService.asTextChanged(
                    gameData, permanent, permanent.getCard().getStaticEffects())) {
                if (effect instanceof GrantMayhemToGraveyardCardsEffect mayhem
                        && predicateEvaluationService.matchesCardPredicate(
                                card, mayhem.filter(), null, gameData, playerId)) {
                    return Optional.of(new GraveyardCast(
                            null, null, List.of(), new CardDiscardedThisTurn()));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * The mana cost of the granted flashback the permission id {@code permissionId} names, for a cast of {@code spell}
     * (CR 702.34a): the cost its key gives ({0}, The Fugitive Doctor's {2}{R}{G}), else {@code spell}'s mana cost, that
     * of the half being cast for a split card (CR 709.3a).
     */
    public String grantedFlashbackManaCost(GameData gameData, String permissionId, Card spell) {
        String key = GraveyardCastPermission.keyOf(permissionId);
        return key == null || key.equals(GraveyardCastPermission.MANA_COST_KEY)
                ? gameData.baseManaCostOf(spell) : key;
    }

    /**
     * The flashback of kind {@code kind} at {@code cost}, or at the card's {@code manaCost} when {@code cost} is
     * {@code null}. Each cost a card's flashbacks have is a separate alternative cost its caster chooses between (CR
     * 113.2c, 118.9a).
     */
    private static GraveyardCastPermission grantedFlashback(GraveyardCastPermission.Kind kind, String cost,
                                                            String manaCost) {
        return new GraveyardCastPermission(kind, cost != null ? cost : manaCost,
                cost != null ? cost : GraveyardCastPermission.MANA_COST_KEY, null);
    }

    /**
     * The ids of the cards in {@code playerId}'s graveyard that could have a way to be cast from there: the first
     * question of a search over a whole graveyard, answered by one look at the cards and the board instead of one for
     * each card. It never leaves out a card {@link #graveyardCastPermissions} would list a way for, but may name one it
     * lists none for. So it asks only whether a source of one exists: the card's own casting option or an effect on it,
     * or, for every card there, an effect that lasts for a while or a static ability of a permanent, plane or emblem
     * (its condition, its filter and the loss of abilities aren't judged).
     */
    public Set<UUID> cardsWithPossibleGraveyardCasts(GameData gameData, UUID playerId) {
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyard == null || graveyard.isEmpty()) {
            return Set.of();
        }
        if (mayGrantGraveyardCastsToAll(gameData)) {
            return graveyard.stream().map(Card::getId).collect(Collectors.toSet());
        }
        Set<UUID> cardIds = new HashSet<>();
        for (Card card : graveyard) {
            if (hasOwnGraveyardCast(card)
                    || card.getBackFaceCard() != null && hasOwnGraveyardCast(card.getBackFaceCard())
                    || gameData.perpetualCardSpellCastingAbilityGrants.containsKey(card.getId())
                    || !gameData.cardEffects(card.getId(), CardEffect.class).isEmpty()) {
                cardIds.add(card.getId());
            }
        }
        return cardIds;
    }

    /** Whether something other than a card in a graveyard, or an effect on that one card, could let it be cast. */
    private static boolean mayGrantGraveyardCastsToAll(GameData gameData) {
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floating : gameData.floatingEffects) {
                if (floating.effect() instanceof GameData.GraveyardCastFilterPermission
                        || floating.effect() instanceof GameData.GraveyardPlayFilterPermission
                        || floating.effect() instanceof MayCastTopInstantOrSorceryFromGraveyardUntilEndOfTurnEffect
                        || mayGrantGraveyardCast(floating.effect())) {
                    return true;
                }
            }
        }
        return gameData.planechase != null && gameData.planechase.faceUp.stream()
                .anyMatch(planar -> mayGrantGraveyardCast(planar.getCard().getStaticEffects()))
                || gameData.emblems.stream().anyMatch(emblem -> mayGrantGraveyardCast(emblem.staticEffects()))
                || gameData.anyPermanentMatches(permanent -> mayGrantGraveyardCast(
                        permanent.getCard().getStaticEffects()));
    }

    private static boolean hasOwnGraveyardCast(Card card) {
        return card.getCastingOption(FlashbackCast.class).isPresent()
                || card.getCastingOption(DisturbCast.class).isPresent()
                || card.getCastingOption(HarmonizeCast.class).isPresent()
                || card.getCastingOption(JumpStartCast.class).isPresent()
                || card.getCastingOption(Retrace.class).isPresent()
                || card.getCastingOption(GraveyardCast.class).isPresent();
    }

    private static boolean mayGrantGraveyardCast(List<CardEffect> staticEffects) {
        for (CardEffect effect : staticEffects) {
            if (mayGrantGraveyardCast(effect)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether {@code effect}, or the one it applies while a condition holds or gives another object, lets cards be cast
     * from a graveyard.
     */
    private static boolean mayGrantGraveyardCast(CardEffect effect) {
        return switch (effect) {
            case ConditionalEffect conditional -> mayGrantGraveyardCast(conditional.wrapped());
            case GrantEffectEffect grant -> mayGrantGraveyardCast(grant.effect());
            case GrantAbilityToGraveyardCardsEffect ignored -> true;
            case SpellCastingAbilityGrantingEffect ignored -> true;
            case CastPermanentSpellsFromGraveyardEffect ignored -> true;
            case GrantMayhemToGraveyardCardsEffect ignored -> true;
            case CastSpellsFromGraveyardPermission ignored -> true;
            case null, default -> false;
        };
    }

    /**
     * Every way {@code playerId} may cast {@code card} from a graveyard right now, each under the id a cast request
     * names it by (CR 601.2b, 118.9a), in the order a cast that names none falls back through them. It lists what lets
     * the card be cast, not whether its cost can be paid or the timing allows it: the cast checks those.
     */
    public List<GraveyardCastPermission> graveyardCastPermissions(GameData gameData, UUID playerId, Card card) {
        if (card == null || card.hasType(CardType.LAND)) {
            return List.of();
        }
        boolean abilitiesLost = gameQueryService.graveyardCardsHaveLostAllAbilities(gameData);
        String manaCost = gameData.baseManaCostOf(card);
        List<GraveyardCastPermission> permissions = new ArrayList<>();
        if (!abilitiesLost) {
            card.effectiveFlashbackCast()
                    .filter(flashback -> canUseFlashback(gameData, playerId, flashback))
                    .ifPresent(flashback -> permissions.add(new GraveyardCastPermission(
                            GraveyardCastPermission.Kind.FLASHBACK, manaCostOf(flashback))));
            card.getCastingOption(DisturbCast.class).ifPresent(disturb -> permissions.add(
                    new GraveyardCastPermission(GraveyardCastPermission.Kind.DISTURB, manaCostOf(disturb))));
            card.getCastingOption(HarmonizeCast.class).ifPresent(harmonize -> permissions.add(
                    new GraveyardCastPermission(GraveyardCastPermission.Kind.HARMONIZE, manaCostOf(harmonize))));
            if (gameData.hasGrantedCardAbility(card.getId(), GrantedCardAbilityEffect.Ability.HARMONIZE)) {
                permissions.add(new GraveyardCastPermission(GraveyardCastPermission.Kind.GRANTED_HARMONIZE, manaCost));
            }
            if (card.getCastingOption(JumpStartCast.class).isPresent()
                    || gameQueryService.hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.JUMP_START,
                    Zone.GRAVEYARD)
                    || gameData.hasGrantedCardAbility(card.getId(), GrantedCardAbilityEffect.Ability.JUMP_START)) {
                permissions.add(new GraveyardCastPermission(GraveyardCastPermission.Kind.JUMP_START, manaCost));
            }
            if (card.getCastingOption(Retrace.class).isPresent()
                    || gameQueryService.hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.RETRACE,
                    Zone.GRAVEYARD)) {
                permissions.add(new GraveyardCastPermission(GraveyardCastPermission.Kind.RETRACE, manaCost));
            }
        }
        gameData.grantedCardAbilities(card.getId(), GrantedCardAbilityEffect.Ability.FLASHBACK).stream()
                .filter(grant -> !abilitiesLost || grant.despiteLostAbilities())
                .map(grant -> grant.withoutPayingManaCost() ? "{0}" : grant.cost())
                .distinct()
                .forEach(cost -> permissions.add(grantedFlashback(
                        GraveyardCastPermission.Kind.GRANTED_FLASHBACK, cost, manaCost)));
        if (!abilitiesLost) {
            staticFlashbackCosts(gameData, playerId, card).forEach(cost -> permissions.add(grantedFlashback(
                    GraveyardCastPermission.Kind.STATIC_FLASHBACK, cost, manaCost)));
        }
        if (hasGrantedGraveyardCardCastPermission(gameData, card, playerId)) {
            permissions.add(new GraveyardCastPermission(GraveyardCastPermission.Kind.CARD_PERMISSION, manaCost));
        }
        if (hasGraveyardPlayPermission(gameData, card, playerId)) {
            permissions.add(new GraveyardCastPermission(GraveyardCastPermission.Kind.PLAY_PERMISSION, manaCost));
        }
        if (!abilitiesLost) {
            card.getCastingOption(GraveyardCast.class)
                    .or(() -> findMayhemCastOption(gameData, playerId, card))
                    .filter(graveyardCast -> isGraveyardCastAvailable(gameData, playerId, card, graveyardCast))
                    .ifPresent(graveyardCast -> permissions.add(new GraveyardCastPermission(
                            GraveyardCastPermission.Kind.GRAVEYARD_CAST,
                            graveyardCast.alternateManaCost() != null ? graveyardCast.alternateManaCost() : manaCost)));
        }
        if (findGraveyardCastSourcePermanentId(gameData, playerId, card).isPresent()) {
            permissions.add(new GraveyardCastPermission(GraveyardCastPermission.Kind.PERMANENT_CAST, manaCost));
        }
        for (FilteredGraveyardPermission filtered : filteredGraveyardPermissions(gameData, playerId, card)) {
            String alternateManaCost = filtered.permission().alternateManaCost();
            permissions.add(new GraveyardCastPermission(GraveyardCastPermission.Kind.FILTERED_PERMISSION,
                    alternateManaCost != null ? alternateManaCost : manaCost, filtered.key(), filtered.sourceName()));
        }
        if (canCastTopInstantOrSorceryFromGraveyard(gameData, playerId, card)) {
            permissions.add(new GraveyardCastPermission(GraveyardCastPermission.Kind.TOP_OF_GRAVEYARD, manaCost));
        }
        if (hasGrantedGraveyardAdventureCastPermission(gameData, card, playerId)) {
            Card adventure = adventureSpellCharacteristics(card);
            permissions.add(new GraveyardCastPermission(GraveyardCastPermission.Kind.ADVENTURE,
                    adventure == null ? manaCost : gameData.baseManaCostOf(adventure)));
        }
        return List.copyOf(permissions);
    }

    /**
     * Whether a cast of {@code card} by {@code playerId} through the graveyard permission {@code permission} pays the
     * card's mana cost, so that its caster may pay an alternative cost instead: not a flashback, disturb, harmonize,
     * escape, sneak, mayhem or life cost, which already is the one alternative cost a spell can have (CR 118.9a).
     */
    public boolean graveyardPermissionPaysManaCost(GameData gameData, UUID playerId, Card card,
                                                   GraveyardCastPermission permission) {
        return switch (permission.kind()) {
            case FLASHBACK, GRANTED_FLASHBACK, STATIC_FLASHBACK, DISTURB, HARMONIZE, GRANTED_HARMONIZE -> false;
            // A mayhem a permanent grants is an alternative cost, though equal to the mana cost (Green Goblin).
            case GRAVEYARD_CAST -> card.getCastingOption(GraveyardCast.class)
                    .map(option -> option.alternateManaCost() == null).orElse(false);
            case FILTERED_PERMISSION -> filteredGraveyardPermission(gameData, playerId, card, permission)
                    .map(FilteredGraveyardPermission::permission)
                    .map(filtered -> !filtered.escape() && filtered.alternateManaCost() == null
                            && !(filtered.alternateCost() instanceof PayLifeEqualToSpellManaValueCost)).orElse(false);
            case CARD_PERMISSION -> gameData.graveyardCardCastPermission(card.getId(), playerId)
                    .map(grant -> !grant.escape()).orElse(true);
            case JUMP_START, RETRACE, PLAY_PERMISSION, PERMANENT_CAST, TOP_OF_GRAVEYARD, ADVENTURE -> true;
        };
    }

    /**
     * The source of a cast of {@code card}, in {@code ownerId}'s graveyard, by {@code playerId} through
     * {@code permission}, with what grants that permission found while the card is still there: an effect's
     * permission for this one card (its riders), the turn's "you may cast [cards] from your graveyard" permission a
     * player holds (its riders, unless the card itself was given to the player to play), the permanent whose
     * permanent type slots it uses (Muldrotha), or a filtered "you may cast [spells] from your graveyard" and the
     * permanent, plane or emblem it is from (Lurrus, Kess, Underworld Breach: its costs, riders and once-each-turn use).
     */
    public CastSource.Graveyard graveyardCastSource(GameData gameData, UUID playerId, UUID ownerId, Card card,
                                                     GraveyardCastPermission permission) {
        return switch (permission.kind()) {
            case CARD_PERMISSION -> {
                GameData.GraveyardCardCastPermission grant =
                        gameData.graveyardCardCastPermission(card.getId(), playerId).orElse(null);
                yield new CastSource.Graveyard(ownerId, card.getId(), permission.id(),
                        grant == null ? null : grant.sourcePermanentId(), grant);
            }
            case PLAY_PERMISSION -> new CastSource.Graveyard(ownerId, card.getId(), permission.id(), null,
                    playerId.equals(gameData.graveyardPlayPermittedPlayer(card.getId())) ? null
                            : findGraveyardCastFilterPermission(gameData, card, playerId)
                            .orElse(null));
            case PERMANENT_CAST -> new CastSource.Graveyard(ownerId, card.getId(), permission.id(),
                    findGraveyardCastSourcePermanentId(gameData, playerId, card)
                            .orElse(null), null);
            case FILTERED_PERMISSION -> {
                CastingPermissionService.FilteredGraveyardPermission filtered =
                        filteredGraveyardPermission(gameData, playerId, card, permission).orElse(null);
                yield new CastSource.Graveyard(ownerId, card.getId(), permission.id(),
                        filtered == null ? null : filtered.sourcePermanentId(),
                        filtered == null ? null : filtered.permission());
            }
            default -> new CastSource.Graveyard(ownerId, card.getId(), permission.id());
        };
    }

    private String manaCostOf(CastingOption option) {
        return option.getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost).orElse(null);
    }

    /**
     * The different costs of the flashbacks permanents and planes grant {@code card} in {@code playerId}'s graveyard,
     * {@code null} for one that is the card's mana cost, left out for a card that has none.
     */
    private Set<String> staticFlashbackCosts(GameData gameData, UUID playerId, Card card) {
        Set<String> costs = new LinkedHashSet<>();
        if (!isCastableSpellCard(card)
                || !playerId.equals(gameQueryService.findGraveyardOwnerById(gameData, card.getId()))) {
            return costs;
        }
        for (UUID sourceControllerId : gameData.orderedPlayerIds) {
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(sourceControllerId, List.of())) {
                if (gameQueryService.hasLostAllAbilities(gameData, permanent)) {
                    continue;
                }
                for (CardEffect effect : gameQueryService.asTextChanged(
                        gameData, permanent, permanent.getCard().getStaticEffects())) {
                    if (staticEffectConditionResolver.resolve(gameData, permanent, sourceControllerId, effect)
                            instanceof GrantAbilityToGraveyardCardsEffect grant
                            && staticGrantNames(gameData, permanent, sourceControllerId, playerId, card, grant)) {
                        costs.add(grant.cost());
                    }
                }
            }
        }
        if (gameData.planechase != null) {
            for (var planar : gameData.planechase.faceUp) {
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    if (effect instanceof GrantAbilityToGraveyardCardsEffect grant && staticGrantNames(gameData, null,
                            gameData.planechase.controllerId, playerId, card, grant)) {
                        costs.add(grant.cost());
                    }
                }
            }
        }
        if (gameData.baseManaCostOf(card) == null) {
            costs.remove(null);
        }
        return costs;
    }

    /**
     * Whether the static flashback grant {@code grant} of {@code source} (none for a plane) controlled by
     * {@code sourceControllerId} names {@code card} in {@code ownerId}'s graveyard: only a flashback grant over
     * {@code cardsInGraveyards(players, filter)} applies statically.
     */
    private boolean staticGrantNames(GameData gameData, Permanent source, UUID sourceControllerId, UUID ownerId,
                                     Card card, GrantAbilityToGraveyardCardsEffect grant) {
        return grant.ability() == GrantedCardAbilityEffect.Ability.FLASHBACK
                && grant.cards() instanceof CardSubject.InGraveyards in
                && SubjectResolutionService.namesPlayer(gameData, source, sourceControllerId, ownerId, in.owners())
                && (in.filter() == null || predicateEvaluationService.matchesCardPredicate(
                card, in.filter(), null, gameData, ownerId));
    }

    /**
     * Bösium Strip: until end of turn, the player may cast the top card of their graveyard if it is
     * an instant or sorcery (normal mana cost; exile instead of graveyard on resolution).
     */
    public boolean canCastTopInstantOrSorceryFromGraveyard(GameData gameData, UUID playerId, Card card) {
        return canCastTopInstantOrSorceryFromGraveyard(gameData, playerId, card, card);
    }

    public boolean canCastTopInstantOrSorceryFromGraveyard(GameData gameData, UUID playerId,
                                                         Card card, Card castingFace) {
        if (!gameData.hasFloatingEffectOnPlayer(playerId, MayCastTopInstantOrSorceryFromGraveyardUntilEndOfTurnEffect.class)) {
            return false;
        }
        if (!castingFace.hasType(CardType.INSTANT) && !castingFace.hasType(CardType.SORCERY)) {
            return false;
        }
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyard == null || graveyard.isEmpty()) {
            return false;
        }
        return graveyard.getLast().getId().equals(card.getId());
    }

    /**
     * Returns true if the card has at least one non-land permanent type whose slot
     * has not been used this turn (for Muldrotha-style graveyard casting).
     */
    private boolean hasUnusedPermanentTypeSlot(GameData gameData, Card card, Set<CardType> typesCastFromGraveyard) {
        return gameQueryService.getCardTypes(card, gameData, null).stream()
                .anyMatch(type -> type.isPermanentType() && type != CardType.LAND
                        && !typesCastFromGraveyard.contains(type));
    }

    /**
     * Returns the set of card types that the player can cast from the top of their own library,
     * based on the {@link AllowCastFromTopOfLibraryEffect} permissions covering it.
     */
    public Set<CardType> getCastableTypesFromTopOfLibrary(GameData gameData, UUID playerId) {
        Set<CardType> castableTypes = new HashSet<>();
        for (LibraryTopGrant grant : libraryTopGrants(gameData, playerId)) {
            if (grant.effect() instanceof AllowCastFromTopOfLibraryEffect allow
                    && coversLibraryOf(gameData, playerId, grant, playerId)
                    && !isOncePerTurnCastPermissionUsed(gameData, grant, allow)) {
                castableTypes.addAll(allow.castableTypes());
            }
        }
        return castableTypes;
    }

    /**
     * Returns whether {@code card} is the player's top card and has a temporary free-play permission from the library
     * ({@link GameData#endLibraryTopPermission} ends it when the card leaves the top). A cast in progress that uses
     * another permission ({@link CastSource.LibraryTop#permissionId()}) doesn't use this one.
     */
    public boolean hasLibraryTopCardFreePlayPermission(GameData gameData, UUID playerId, Card card) {
        List<Card> deck = gameData.playerDecks.get(playerId);
        return deck != null && !deck.isEmpty() && deck.getFirst().getId().equals(card.getId())
                && gameData.floatingEffectsOnPlayer(playerId, RevealTopCardGrantFreePlayUntilEndOfTurnEffect.class)
                .stream().anyMatch(fe -> card.getId().equals(
                        ((RevealTopCardGrantFreePlayUntilEndOfTurnEffect) fe.effect()).cardId()))
                && usedLibraryTopPermissionId(gameData, playerId) == null;
    }

    /**
     * Returns whether the owner may privately look at their own top card via a static ability of a
     * permanent they control, including one granted to it by another permanent (such as an equipment
     * granting the equipped creature the ability), or a floating copy a resolution gave them ("until end of turn, you
     * may look at the top card of your library any time"). A card in the library has no abilities that function there,
     * so the card on top of the library does not grant this permission to itself.
     */
    public boolean mayLookAtOwnLibraryTop(GameData gameData, UUID playerId) {
        if (gameData.hasFloatingEffectOnPlayer(playerId, LookAtTopCardOfOwnLibraryEffect.class)) {
            return true;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return false;
        }
        return battlefield.stream()
                .filter(permanent -> !permanent.isFaceDown())
                .filter(permanent -> !gameQueryService.hasLostPrintedAbilities(gameData, permanent))
                .flatMap(permanent -> Stream.concat(
                        gameQueryService.getActiveStaticEffects(gameData, permanent, playerId).stream(),
                        gameQueryService.getGrantedEffects(gameData, permanent).stream()))
                .anyMatch(effect -> effect instanceof LookAtTopCardOfOwnLibraryEffect
                        || effect instanceof ConditionalEffect conditional
                        && conditional.wrapped() instanceof LookAtTopCardOfOwnLibraryEffect
                        && conditionEvaluationService.isMet(gameData, conditional.condition(),
                                ConditionContext.forCasting(playerId)));
    }

    /**
     * Whether a permission to play lands or cast spells from the top of a library that {@code playerId} has opens
     * {@code libraryOwnerId}'s library: a permission over another player's library also shows its holder that
     * library's top card ("you may look at the top card of their library any time", Xanathar, Guild Kingpin).
     */
    public boolean mayPlayFromLibraryOf(GameData gameData, UUID playerId, UUID libraryOwnerId) {
        for (LibraryTopGrant grant : libraryTopGrants(gameData, playerId)) {
            if ((grant.effect() instanceof AllowCastFromTopOfLibraryEffect
                    || grant.effect() instanceof PlayLandsFromTopOfLibraryEffect)
                    && coversLibraryOf(gameData, playerId, grant, libraryOwnerId)) {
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
    private boolean isChoosingWhetherToExileLookedAtTopCard(GameData gameData, UUID playerId) {
        if (gameData.pendingMayAbilities.isEmpty()) {
            return false;
        }
        PendingMayAbility pending = gameData.pendingMayAbilities.getFirst();
        UUID choosingPlayerId = pending.choicePlayerId() != null
                ? pending.choicePlayerId() : pending.controllerId();
        return playerId.equals(choosingPlayerId) && pending.effects().stream().anyMatch(effect ->
                effect instanceof ExileTopCardsToSourceEffect exile
                        && exile.faceDown() && exile.exilerMayLookWhileExiled()
                        && exile.player() instanceof PlayerSubject.You);
    }

    /**
     * The players whose library's top card {@code viewerId} can see now (CR 401.5): each one an effect has play with it
     * revealed, which every player sees; their own when an effect lets them look at it, or cast or play it from there;
     * and another player's when a permission of theirs opens it ({@link #mayPlayFromLibraryOf}). It answers for an
     * empty library as well.
     */
    public Set<UUID> libraryTopsVisibleTo(GameData gameData, UUID viewerId) {
        Set<UUID> revealedPlayerIds = new HashSet<>();
        if (gameData.planechase != null) {
            for (var planar : gameData.planechase.faceUp) {
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    if (effect instanceof PlayWithTopCardRevealedEffect topCardRevealed
                            && topCardRevealed.allPlayers()) {
                        revealedPlayerIds.addAll(gameData.orderedPlayerIds);
                    }
                }
            }
        }
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Card> deck = gameData.playerDecks.get(pid);
            if (pid.equals(viewerId) && mayLookAtOwnLibraryTop(gameData, pid)) {
                revealedPlayerIds.add(pid);
            }
            // A card whose own static ability lets it be cast from the top of its owner's library also lets its
            // owner look at it there (Chittering Illuminator, Pearl Lake Warden; one ability, CR 113.6b).
            if (pid.equals(viewerId) && deck != null && !deck.isEmpty()
                    && deck.getFirst().getStaticEffects().stream()
                    .anyMatch(AllowCastSourceCardFromTopOfLibraryEffect.class::isInstance)) {
                revealedPlayerIds.add(pid);
            }
            if (pid.equals(viewerId) && isChoosingWhetherToExileLookedAtTopCard(gameData, pid)) {
                revealedPlayerIds.add(pid);
            }
            if (deck != null && !deck.isEmpty() && gameData.floatingEffectsOnPlayer(pid,
                    RevealTopCardGrantFreePlayUntilEndOfTurnEffect.class).stream().anyMatch(fe ->
                    deck.getFirst().getId().equals(
                            ((RevealTopCardGrantFreePlayUntilEndOfTurnEffect) fe.effect()).cardId()))) {
                revealedPlayerIds.add(pid);
            }
            if (!pid.equals(viewerId) && mayPlayFromLibraryOf(gameData, viewerId, pid)
                    && deck != null && !deck.isEmpty()) {
                revealedPlayerIds.add(pid);
            }
            if (pid.equals(viewerId) && canPlayLandsFromTopOfLibrary(gameData, pid)) {
                revealedPlayerIds.add(pid);
            }

            for (GameQueryService.ActiveStaticEffect<CardEffect> active
                    : gameQueryService.activeStaticEffects(gameData, pid, CardEffect.class)) {
                Permanent perm = active.source();
                if (perm.isFaceDown() || gameQueryService.hasLostPrintedAbilities(gameData, perm)) continue;
                CardEffect effect = active.effect();
                if (effect instanceof PlayWithTopCardRevealedEffect topCardRevealed) {
                    // Public: visible to all
                    if (topCardRevealed.allPlayers()) {
                        revealedPlayerIds.addAll(gameData.orderedPlayerIds);
                    } else {
                        revealedPlayerIds.add(pid);
                    }
                } else if (pid.equals(viewerId) && effect instanceof AllowCastFromTopOfLibraryEffect allow
                        && allow.filter() != null && deck != null && !deck.isEmpty()
                        && !canCastFromTopOfLibrary(gameData, pid, deck.getFirst())
                        && !canCastFromTopOfLibraryAsOtherFace(gameData, pid, deck.getFirst())) {
                    // A filtered permission only exposes a top card it lets the player cast.
                    continue;
                } else if (pid.equals(viewerId) &&
                        (effect instanceof LookAtTopCardOfOwnLibraryEffect
                                || effect instanceof AllowCastFromTopOfLibraryEffect own
                                && SubjectResolutionService.namesPlayer(gameData, perm, pid, pid, own.libraryOwners()))) {
                    // Private: only visible to the controller; a permission over other libraries shows those above
                    revealedPlayerIds.add(pid);
                }
            }
        }
        return revealedPlayerIds;
    }

    /**
     * Returns the library whose top card is exposed to the player, preferring temporary access grants: the first of
     * {@link #findLibraryTopOwners}, or {@code null} when none is.
     */
    public UUID findLibraryTopOwner(GameData gameData, UUID playerId) {
        List<UUID> owners = findLibraryTopOwners(gameData, playerId);
        return owners.isEmpty() ? null : owners.getFirst();
    }

    /**
     * Returns every nonempty library whose top card the player may play from: the libraries each of their permissions
     * opens, in the order of {@link #libraryTopGrants} (a resolution's grant over a target opponent's library first,
     * then every player's library while they control a plane letting them play from the top of any player's library,
     * Windriddle Palaces), and their own library. Each permission covers only the libraries its
     * {@code libraryOwners} names.
     */
    public List<UUID> findLibraryTopOwners(GameData gameData, UUID playerId) {
        Set<UUID> owners = new LinkedHashSet<>();
        for (LibraryTopGrant grant : libraryTopGrants(gameData, playerId)) {
            if (!(grant.effect() instanceof AllowCastFromTopOfLibraryEffect)
                    && !(grant.effect() instanceof PlayLandsFromTopOfLibraryEffect)) {
                continue;
            }
            for (UUID libraryOwnerId : gameData.orderedPlayerIds) {
                if (coversLibraryOf(gameData, playerId, grant, libraryOwnerId)
                        && hasNonemptyLibrary(gameData, libraryOwnerId)) {
                    owners.add(libraryOwnerId);
                }
            }
        }
        if (hasNonemptyLibrary(gameData, playerId)) {
            owners.add(playerId);
        }
        return List.copyOf(owners);
    }

    /**
     * Returns the library whose top card the player plays: {@code requestedOwnerId} when the request names one,
     * which must be one of {@link #findLibraryTopOwners}, and otherwise {@link #findLibraryTopOwner}.
     */
    public UUID resolveLibraryTopOwner(GameData gameData, UUID playerId, UUID requestedOwnerId) {
        if (requestedOwnerId == null) {
            return findLibraryTopOwner(gameData, playerId);
        }
        if (!findLibraryTopOwners(gameData, playerId).contains(requestedOwnerId)) {
            throw new IllegalStateException("You can't play cards from the top of that player's library");
        }
        return requestedOwnerId;
    }

    /**
     * Returns whether a permission that only ever opens its holder's own library (a once-each-turn shared land-or-spell
     * permission, the plot permission) may cover {@code card}: not when the card is the top card of another player's
     * library.
     */
    private boolean ownLibraryTopPermissionCovers(GameData gameData, UUID playerId, Card card) {
        for (UUID libraryOwnerId : gameData.orderedPlayerIds) {
            if (playerId.equals(libraryOwnerId)) {
                continue;
            }
            List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
            if (deck != null && !deck.isEmpty() && deck.getFirst().getId().equals(card.getId())) {
                return false;
            }
        }
        return true;
    }

    private boolean hasNonemptyLibrary(GameData gameData, UUID playerId) {
        List<Card> deck = gameData.playerDecks.get(playerId);
        return deck != null && !deck.isEmpty();
    }

    /** The owner of the library whose top card is {@code card}, or {@code null} when it is on top of none. */
    private static UUID libraryTopOwnerOf(GameData gameData, Card card) {
        for (UUID libraryOwnerId : gameData.orderedPlayerIds) {
            List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
            if (deck != null && !deck.isEmpty() && deck.getFirst().getId().equals(card.getId())) {
                return libraryOwnerId;
            }
        }
        return null;
    }

    /** Whether {@code grant}, held by {@code playerId}, opens {@code libraryOwnerId}'s library, judged now. */
    private static boolean coversLibraryOf(GameData gameData, UUID playerId, LibraryTopGrant grant,
                                           UUID libraryOwnerId) {
        return SubjectResolutionService.namesPlayer(gameData, grant.source(), playerId, libraryOwnerId,
                grant.libraryOwners());
    }

    /**
     * Whether {@code grant} covers {@code card}: the library whose top card it is, or, for a card on top of no library
     * (a check about a card's characteristics alone), the holder's own.
     */
    private static boolean coversCard(GameData gameData, UUID playerId, LibraryTopGrant grant, Card card) {
        UUID libraryOwnerId = libraryTopOwnerOf(gameData, card);
        return coversLibraryOf(gameData, playerId, grant, libraryOwnerId == null ? playerId : libraryOwnerId);
    }

    /**
     * Whether a spell cast from {@code card}, on top of a library, may be paid for with mana spent as though it were
     * mana of any color: a permission with {@link AllowCastFromTopOfLibraryEffect#withManaAsThoughAnyColor()} lets the
     * player cast it ("to cast spells this way", Xanathar, Guild Kingpin). It changes only how the cost is paid
     * (CR 609.4b): a {C} symbol still takes colorless mana (CR 107.4c).
     */
    public boolean spendsManaAsThoughAnyColorFromLibraryTop(GameData gameData, UUID playerId, Card card) {
        if (card.hasType(CardType.LAND) || libraryTopOwnerOf(gameData, card) == null) {
            return false;
        }
        for (LibraryTopGrant grant : libraryTopCastGrants(gameData, playerId, null)) {
            if (grant.effect() instanceof AllowCastFromTopOfLibraryEffect allow
                    && allow.manaAsThoughAnyColor()
                    && matchesTopLibraryPermission(gameData, playerId, grant, card, allow)
                    && !isOncePerTurnCastPermissionUsed(gameData, grant, allow)) {
                return true;
            }
        }
        return false;
    }

    /** Builds the characteristics used when announcing a face-down creature spell. */
    public static Card faceDownSpellCharacteristics(Card card) {
        return faceDownSpellCharacteristics(card, card.hasKeyword(Keyword.DISGUISE));
    }

    /**
     * {@code spell} as effects that care about a spell's characteristics see it: one cast face down has only the
     * characteristics listed for it (CR 708.2, 708.4), so the same object with those as its card.
     */
    public static StackEntry spellAsEffectsSeeIt(StackEntry spell) {
        if (spell == null || !spell.isCastFaceDown() || spell.getCard() == null) {
            return spell;
        }
        StackEntry seen = new StackEntry(spell);
        seen.setCastCard(faceDownSpellCharacteristics(spell.getCard(), spell.isCastWithDisguise()));
        return seen;
    }

    private static Card faceDownSpellCharacteristics(Card card, boolean disguise) {
        Card face = new Card();
        face.setName("");
        face.setType(CardType.CREATURE);
        face.setPower(2);
        face.setToughness(2);
        if (disguise) {
            face.setKeywords(Set.of(Keyword.WARD));
        }
        Card characteristics = card.createRuntimeCopyWithFace(face);
        // The printing would name the card wherever these characteristics are shown (CR 708.5).
        characteristics.setSetCode(null);
        characteristics.setCollectorNumber(null);
        return characteristics;
    }

    /**
     * Builds the characteristics used when casting an adventurer card as its Adventure: the card's
     * identity with only the Adventure's characteristics, so every castability check (a top-library
     * permission's card types included) sees the Adventure alone (CR 716.3a). Returns {@code null}
     * when the card has no Adventure that is an instant or sorcery.
     */
    public static Card adventureSpellCharacteristics(Card card) {
        Card adventure = card.getBackFaceCard();
        if (adventure == null || !card.hasInsetSpell()
                || (!adventure.hasType(CardType.INSTANT) && !adventure.hasType(CardType.SORCERY))) {
            return null;
        }
        return card.createRuntimeCopyWithFace(adventure);
    }

    /**
     * Builds the characteristics used when casting a modal double-faced card as its back face: the card's identity
     * with only the back face's characteristics, the only ones evaluated to see whether it can be cast (CR 712.8c).
     * Returns {@code null} for any other card, and for a back face that is a land, which isn't cast.
     */
    public static Card modalBackFaceSpellCharacteristics(Card card) {
        Card backFace = card.getBackFaceCard();
        return card.isModalDoubleFaced() && backFace != null && !backFace.hasType(CardType.LAND)
                ? card.createRuntimeCopyWithFace(backFace) : null;
    }

    /**
     * Builds the characteristics used when playing a modal double-faced card as its land back face: the card's identity
     * with only the back face's characteristics, the face that is put onto the battlefield (CR 712.9). Returns
     * {@code null} for any other card, and for a back face that isn't a land.
     */
    public static Card modalBackLandCharacteristics(Card card) {
        Card backFace = card.getBackFaceCard();
        return card.isModalDoubleFaced() && backFace != null && backFace.hasType(CardType.LAND)
                ? card.createRuntimeCopyWithFace(backFace) : null;
    }

    /**
     * The characteristics of the face {@code card} may be cast as besides itself: its Adventure
     * ({@link #adventureSpellCharacteristics}) or a modal double-faced card's nonland back face
     * ({@link #modalBackFaceSpellCharacteristics}); {@code null} for any other card. A card has at most one of them.
     */
    public static Card otherFaceSpellCharacteristics(Card card) {
        Card adventure = adventureSpellCharacteristics(card);
        return adventure != null ? adventure : modalBackFaceSpellCharacteristics(card);
    }

    /**
     * Whether a "you may cast that card" permission reaches {@code card}: a nonland card, or a land card with an
     * Adventure, which may be cast as its Adventure (CR 601.3e) though the land can't be cast (CR 305.9).
     */
    public static boolean castPermissionReaches(Card card) {
        return !card.hasType(CardType.LAND) || adventureSpellCharacteristics(card) != null;
    }

    /**
     * {@link #castPermissionReaches(Card)}, and, for a permission that lets the card be cast {@code payingItsCosts}
     * rather than for free or for life, a land card with morph or disguise, which may be cast face down for {3}
     * (CR 601.3e, 702.37c); another alternative cost can't be combined with that one (CR 118.9a).
     */
    public static boolean castPermissionReaches(Card card, boolean payingItsCosts) {
        return castPermissionReaches(card) || payingItsCosts && card.getMorphCost() != null;
    }

    /**
     * The spell filter of a "you may cast that card" permission granted on {@code card}, which also carries
     * {@code filter} (or none): on a land card, or a modal double-faced card whose back face is a land, it permits
     * only nonland spells, so the land card's Adventure may be cast, or the card face down, but the land not played
     * (CR 305.1, 305.9).
     */
    public static CardPredicate castOnlySpellFilter(Card card, CardPredicate filter) {
        if (!card.hasType(CardType.LAND) && modalBackLandCharacteristics(card) == null) {
            return filter;
        }
        CardPredicate nonland = new CardNotPredicate(new CardTypePredicate(CardType.LAND));
        return filter == null ? nonland : new CardAllOfPredicate(List.of(filter, nonland));
    }

    /** {@code permission}, granted on {@code card}, as "you may cast that card" ({@link #castOnlySpellFilter}). */
    public static ExilePlayPermissionEffect castOnly(Card card, ExilePlayPermissionEffect permission) {
        return permission.withSpellFilter(castOnlySpellFilter(card, permission.spellFilter()));
    }

    /**
     * {@code permission}, granted on {@code card} as it is exiled with a source whose static ability {@code source}
     * lasts after the source leaves, with what that ability lets be played: its filter's cards, and only spells when it
     * says "cast".
     */
    public static ExilePlayPermissionEffect playableAs(Card card, ExilePlayPermissionEffect permission,
                                                       AllowCastFromCardsExiledWithSourceEffect source) {
        ExilePlayPermissionEffect filtered = permission.withSpellFilter(source.filter());
        return source.castOnly() ? castOnly(card, filtered) : filtered;
    }

    /**
     * Returns whether {@code card} may be cast from the top of the library as its other face
     * ({@link #otherFaceSpellCharacteristics}): an adventurer card as its Adventure, a modal double-faced card as its
     * nonland back face, each judged by that face's characteristics alone (CR 716.3a, 712.8c).
     */
    public boolean canCastFromTopOfLibraryAsOtherFace(GameData gameData, UUID playerId, Card card) {
        Card otherFace = otherFaceSpellCharacteristics(card);
        return otherFace != null && canCastFromTopOfLibrary(gameData, playerId, otherFace);
    }

    /** Returns whether a specific card may be cast from the top of the player's library. */
    public boolean canCastFromTopOfLibrary(GameData gameData, UUID playerId, Card card) {
        return canCastFromTopOfLibrary(gameData, playerId, card, null);
    }

    /**
     * As {@link #canCastFromTopOfLibrary(GameData, UUID, Card)}, checking a permission's mana value
     * filter with the {@code X} chosen for the cast (Glarb: X must make the mana value 4 or more).
     * A {@code null} X means it isn't chosen yet, so a card with {X} may still qualify.
     */
    public boolean canCastFromTopOfLibrary(GameData gameData, UUID playerId, Card card, Integer xValue) {
        if (!card.hasType(CardType.LAND) && hasLibraryTopCardFreePlayPermission(gameData, playerId, card)) {
            return true;
        }
        return canCastFromTopOfLibraryNormally(gameData, playerId, card, xValue)
                || canCastFromTopOfLibraryByPayingLifeEqualToManaValue(gameData, playerId, card);
    }

    /**
     * Returns whether a specific card may be cast from the library top paying life equal to its mana value rather than
     * its mana cost: an {@link AllowCastFromTopOfLibraryEffect#payingLifeEqualToManaValue()} permission covers it.
     */
    public boolean canCastFromTopOfLibraryByPayingLifeEqualToManaValue(
            GameData gameData, UUID playerId, Card card) {
        if (card.hasType(CardType.LAND)) return false;
        for (LibraryTopGrant grant : libraryTopCastGrants(gameData, playerId, null)) {
            if (grant.effect() instanceof AllowCastFromTopOfLibraryEffect allow
                    && allow.paysLifeEqualToManaValue()
                    && matchesTopLibraryPermission(gameData, playerId, grant, card, allow)
                    && !isOncePerTurnCastPermissionUsed(gameData, grant, allow)) {
                return true;
            }
        }
        return false;
    }

    /** Returns whether a specific card may be cast from the top by paying its normal cost. */
    public boolean canCastFromTopOfLibraryNormally(GameData gameData, UUID playerId, Card card) {
        return canCastFromTopOfLibraryNormally(gameData, playerId, card, null);
    }

    /**
     * As {@link #canCastFromTopOfLibraryNormally(GameData, UUID, Card)}, checking a permission's mana value filter with
     * the {@code X} chosen for the cast ({@link #canCastFromTopOfLibrary(GameData, UUID, Card, Integer)}).
     */
    public boolean canCastFromTopOfLibraryNormally(GameData gameData, UUID playerId, Card card, Integer xValue) {
        return hasSourceCardTopLibraryCastPermission(gameData, playerId, card)
                || findTopLibraryCastPermissionInternal(gameData, playerId, card, xValue) != null;
    }

    /** The id of the permission a card's own ability gives to cast it from the top of its player's library. */
    private static final String OWN_LIBRARY_TOP_PERMISSION_ID = "own";

    private boolean hasSourceCardTopLibraryCastPermission(GameData gameData, UUID playerId, Card card) {
        if (card == null || card.hasType(CardType.LAND)) return false;
        String usedId = usedLibraryTopPermissionId(gameData, playerId);
        if (usedId != null && !usedId.equals(OWN_LIBRARY_TOP_PERMISSION_ID)) return false;
        List<Card> deck = gameData.playerDecks.get(playerId);
        return deck != null && !deck.isEmpty()
                && deck.getFirst().getId().equals(card.getId())
                && card.getStaticEffects().stream()
                .anyMatch(TopLibraryCardCastPermissionEffect.class::isInstance);
    }

    /** Returns the source permanent granting a normal-cost top-library cast. */
    public Optional<UUID> findTopLibraryCastPermissionSource(GameData gameData, UUID playerId, Card card) {
        TopLibraryCastPermission source = findTopLibraryCastPermissionInternal(gameData, playerId, card, null);
        return source == null ? Optional.empty() : Optional.ofNullable(source.permanentId());
    }

    /**
     * The normal-cost permission a cast of {@code card} from the top of a library uses, with the X chosen for it
     * ({@link #canCastFromTopOfLibrary(GameData, UUID, Card, Integer)}), read while the card is still on top; null when
     * none covers it. {@link #markTopLibraryCastPermissionUsed(GameData, TopLibraryCastPermission)} marks it used
     * once the cast is paid for.
     */
    public TopLibraryCastPermission findTopLibraryCastPermission(GameData gameData, UUID playerId, Card card,
                                                                 Integer xValue) {
        return findTopLibraryCastPermissionInternal(gameData, playerId, card, xValue);
    }

    /**
     * Marks {@code source}, the permission a cast from the top of a library used, used for the turn when it is once
     * each turn.
     */
    public void markTopLibraryCastPermissionUsed(GameData gameData, TopLibraryCastPermission source) {
        if (source != null && source.oncePerTurn()) {
            if (source.sharedLandAndCast()) {
                gameData.turnRecords.libraryPlayPermissionsUsed.add(source.permanentId());
            } else {
                gameData.turnRecords.libraryCastPermissionsUsed.add(source.permanentId());
            }
        }
    }

    private TopLibraryCastPermission findTopLibraryCastPermissionInternal(
            GameData gameData, UUID playerId, Card card, Integer xValue) {
        return defaultPermission(gameData, playerId, card,
                topLibraryCastPermissions(gameData, playerId, card, xValue).stream()
                        .filter(permission -> !permission.paysLife()).toList());
    }

    /**
     * Every permission that lets {@code playerId} cast {@code card} from the top of a library now, its additional costs
     * payable: each is a permission of its own, a once-each-turn one used up separately, and the cast uses the one its
     * caster names by its {@link TopLibraryCastPermission#id()}. Only the one the cast in progress uses, while it uses
     * one. A free play of that very card is not among them ({@link #hasLibraryTopCardFreePlayPermission}).
     */
    public List<TopLibraryCastPermission> topLibraryCastPermissions(GameData gameData, UUID playerId, Card card,
                                                                    Integer xValue) {
        if (card.hasType(CardType.LAND)) {
            return List.of();
        }
        boolean onOwnLibrary = ownLibraryTopPermissionCovers(gameData, playerId, card);
        List<TopLibraryCastPermission> permissions = new ArrayList<>();
        if (hasSourceCardTopLibraryCastPermission(gameData, playerId, card)) {
            permissions.add(new TopLibraryCastPermission(OWN_LIBRARY_TOP_PERMISSION_ID, null, card.getName(), false, 0,
                    false, Set.of(), false, false, false, List.of()));
        }
        for (LibraryTopGrant grant : libraryTopCastGrants(gameData, playerId, null)) {
            if (grant.effect() instanceof PlayLandOrCastSpellFromTopOfLibraryOncePerTurnEffect permission
                    && onOwnLibrary
                    && !gameData.turnRecords.libraryPlayPermissionsUsed.contains(grant.sourceId())
                    && predicateEvaluationService.matchesCardPredicate(
                    card, permission.filter(), grant.sourceCardId(), gameData, playerId)) {
                permissions.add(new TopLibraryCastPermission(grant.id(), grant.sourceId(), grant.sourceName(), true, 0,
                        true, Set.of(), false, false, false, List.of()));
            } else if (grant.effect() instanceof AllowCastFromTopOfLibraryEffect allow
                    && matchesTopLibraryPermission(gameData, playerId, grant, card, allow, xValue)
                    && !isOncePerTurnCastPermissionUsed(gameData, grant, allow)
                    && canPayTopLibraryAdditionalCosts(gameData, playerId, allow)
                    && (allow.alternativeCost() == null || allow.paysLifeEqualToManaValue())) {
                permissions.add(new TopLibraryCastPermission(grant.id(), grant.sourceId(), grant.sourceName(),
                        allow.oncePerTurn() && grant.source() != null, allow.enterWithCounterCount(), false,
                        allow.grantedKeywords(), allow.paysLifeEqualToManaValue(), allow.grantsFlash(),
                        allow.manaAsThoughAnyColor(), allow.additionalCosts()));
            }
        }
        return permissions;
    }

    /**
     * The id of the permission a cast of {@code card} from the top of a library that names none uses, or {@code null}
     * when none lets it be cast: with {@code payingLife} one to pay life equal to its mana value rather than its mana
     * cost, otherwise one to pay its costs, or, with none of those, that life. Among several,
     * {@link #defaultPermission} picks.
     */
    public String defaultTopLibraryCastPermissionId(GameData gameData, UUID playerId, Card card, boolean payingLife,
                                                    Integer xValue) {
        List<TopLibraryCastPermission> permissions = topLibraryCastPermissions(gameData, playerId, card, xValue);
        List<TopLibraryCastPermission> forCosts = payingLife ? List.of()
                : permissions.stream().filter(permission -> !permission.paysLife()).toList();
        TopLibraryCastPermission permission = defaultPermission(gameData, playerId, card, !forCosts.isEmpty() ? forCosts
                : permissions.stream().filter(TopLibraryCastPermission::paysLife).toList());
        return permission == null ? null : permission.id();
    }

    /**
     * The permissions to cast {@code card} from the top of a library for its costs that its player has a reason to
     * choose among: none that a permission without a limit or an additional cost makes pointless, and one of several
     * alike.
     */
    public List<TopLibraryCastPermission> topLibraryCastPermissionChoices(GameData gameData, UUID playerId, Card card) {
        List<TopLibraryCastPermission> choices = new ArrayList<>();
        usableNow(gameData, playerId, card, topLibraryCastPermissions(gameData, playerId, card, null).stream()
                .filter(permission -> !permission.paysLife()).toList()).stream()
                .sorted(DEFAULT_PERMISSION_FIRST)
                .filter(permission -> choices.stream().noneMatch(choice -> choice.makesPointless(permission)))
                .forEach(choices::add);
        return choices;
    }

    /**
     * The permission a cast that names none of {@code permissions} uses, {@code null} when there is none: one it can
     * use now, that costs nothing more, then one that isn't used up, then one that isn't also for a land play.
     */
    private TopLibraryCastPermission defaultPermission(GameData gameData, UUID playerId, Card card,
                                                       List<TopLibraryCastPermission> permissions) {
        return usableNow(gameData, playerId, card, permissions).stream().min(DEFAULT_PERMISSION_FIRST).orElse(null);
    }

    /**
     * Those of {@code permissions} that let {@code card} be cast at this time: only the ones that let it be cast as
     * though it had flash when nothing else does. All of them when there is no choice to make.
     */
    private List<TopLibraryCastPermission> usableNow(GameData gameData, UUID playerId, Card card,
                                                     List<TopLibraryCastPermission> permissions) {
        List<TopLibraryCastPermission> withFlash =
                permissions.stream().filter(TopLibraryCastPermission::grantsFlash).toList();
        if (withFlash.isEmpty() || withFlash.size() == permissions.size()) {
            return permissions;
        }
        boolean mainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        boolean castableWithoutIt = canCastWithTiming(gameData, playerId, card,
                playerId.equals(gameData.activePlayerId), mainPhase, gameData.stack.isEmpty())
                && !flashTimingRequiresAlternateCast(gameData, playerId, card);
        return castableWithoutIt ? permissions : withFlash;
    }

    private static final Comparator<TopLibraryCastPermission> DEFAULT_PERMISSION_FIRST =
            Comparator.<TopLibraryCastPermission>comparingInt(permission -> permission.additionalCosts().size())
                    .thenComparing(TopLibraryCastPermission::oncePerTurn)
                    .thenComparing(TopLibraryCastPermission::sharedLandAndCast)
                    .thenComparing(permission -> !permission.benefitsSpell())
                    .thenComparing(permission -> permission.permanentId() != null);

    /**
     * A permission to cast a spell from the top of a library ({@link #topLibraryCastPermissions}).
     *
     * @param id                    the identity a cast names it by
     * @param permanentId           the permanent that grants it, {@code null} for one an effect or plane gave or the
     *                              card's own
     * @param sourceName            the name of the object it comes from
     * @param oncePerTurn           whether it is used up for the turn by a cast
     * @param enterWithCounterCount how many more counters a creature spell cast with it enters with
     * @param sharedLandAndCast     whether a land play uses it up too
     * @param grantedKeywords       the keywords it gives the spell
     * @param paysLife              whether the spell is cast for life equal to its mana value, not its mana cost
     * @param grantsFlash           whether the spell may be cast as though it had flash
     * @param manaAsThoughAnyColor  whether mana may be spent on the spell as though it were mana of any color
     * @param additionalCosts       what the cast pays besides the spell's own costs
     */
    public record TopLibraryCastPermission(String id, UUID permanentId, String sourceName, boolean oncePerTurn,
                                           int enterWithCounterCount, boolean sharedLandAndCast,
                                           Set<Keyword> grantedKeywords, boolean paysLife, boolean grantsFlash,
                                           boolean manaAsThoughAnyColor, List<CastingCost> additionalCosts) {

        /** Whether a spell cast with it gets more than leave to be cast. */
        boolean benefitsSpell() {
            return enterWithCounterCount > 0 || !grantedKeywords.isEmpty() || manaAsThoughAnyColor;
        }

        /** Whether nobody able to use this one has a reason to use {@code other}. */
        boolean makesPointless(TopLibraryCastPermission other) {
            return !oncePerTurn && additionalCosts.isEmpty()
                    && enterWithCounterCount >= other.enterWithCounterCount
                    && grantedKeywords.containsAll(other.grantedKeywords)
                    && (manaAsThoughAnyColor || !other.manaAsThoughAnyColor)
                    || !oncePerTurn && !other.oncePerTurn && additionalCosts.equals(other.additionalCosts)
                    && enterWithCounterCount == other.enterWithCounterCount
                    && grantedKeywords.equals(other.grantedKeywords)
                    && manaAsThoughAnyColor == other.manaAsThoughAnyColor;
        }
    }

    /**
     * Returns the additional counter cost imposed by the applicable top-library permission. A
     * present zero means the card is castable without a counter cost; an empty result means no
     * applicable permission was found.
     */
    public OptionalInt findAdditionalCounterCostFromTopOfLibrary(GameData gameData, UUID playerId,
                                                                  Card card) {
        return findAdditionalCounterCostFromTopOfLibrary(gameData, playerId, card, null);
    }

    /**
     * {@link #findAdditionalCounterCostFromTopOfLibrary(GameData, UUID, Card)} of the permission with the id
     * {@code permissionId}; with {@code null}, of the one the cast in progress uses, else of the one a cast that names
     * none would use, else the lowest there is.
     */
    public OptionalInt findAdditionalCounterCostFromTopOfLibrary(GameData gameData, UUID playerId, Card card,
                                                                 String permissionId) {
        if (card.hasType(CardType.LAND)) {
            return OptionalInt.empty();
        }
        OptionalInt lowestCounterCost = OptionalInt.empty();
        for (LibraryTopGrant grant : libraryTopCastGrants(gameData, playerId,
                costPermissionId(gameData, playerId, card, permissionId))) {
            if (!(grant.effect() instanceof AllowCastFromTopOfLibraryEffect allow)
                    || allow.alternativeCost() != null
                    || !matchesTopLibraryPermission(gameData, playerId, grant, card, allow)
                    || isOncePerTurnCastPermissionUsed(gameData, grant, allow)) {
                continue;
            }
            if (allow.additionalCosts().isEmpty()) return OptionalInt.of(0);
            OptionalInt counterCost = allow.counterRemovalCost();
            if (counterCost.isPresent()
                    && (lowestCounterCost.isEmpty()
                    || counterCost.getAsInt() < lowestCounterCost.getAsInt())) {
                lowestCounterCost = counterCost;
            }
        }
        return lowestCounterCost;
    }

    private String costPermissionId(GameData gameData, UUID playerId, Card card, String permissionId) {
        if (permissionId != null || usedLibraryTopPermissionId(gameData, playerId) != null) {
            return permissionId;
        }
        TopLibraryCastPermission permission = findTopLibraryCastPermissionInternal(gameData, playerId, card, null);
        return permission == null ? null : permission.id();
    }

    private boolean canPayTopLibraryAdditionalCosts(GameData gameData, UUID playerId,
                                                     AllowCastFromTopOfLibraryEffect permission) {
        if (permission.additionalCosts().isEmpty()) return true;
        OptionalInt counterCost = permission.counterRemovalCost();
        if (counterCost.isPresent()) {
            return hasSufficientCountersAmongControlledCreatures(gameData, playerId, counterCost.getAsInt());
        }
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        for (CastingCost cost : permission.additionalCosts()) {
            if (!(cost instanceof SacrificePermanentsCost sacrificeCost)) {
                return false;
            }
            long matching = battlefield.stream()
                    .filter(permanent -> gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                    .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                            permanent, sacrificeCost.filter(),
                            FilterContext.of(gameData).withSourceControllerId(playerId)))
                    .count();
            if (matching < sacrificeCost.count()) {
                return false;
            }
        }
        return true;
    }

    /** Returns the additional casting costs imposed by the selected top-library permission. */
    public List<CastingCost> findTopLibraryAdditionalCosts(GameData gameData, UUID playerId, Card card) {
        return findTopLibraryAdditionalCosts(gameData, playerId, card, null);
    }

    /**
     * The additional costs of the permission with the id {@code permissionId}; with {@code null}, of the one the cast
     * in progress uses, else of the one a cast that names none would use.
     */
    public List<CastingCost> findTopLibraryAdditionalCosts(GameData gameData, UUID playerId, Card card,
                                                           String permissionId) {
        if (card.hasType(CardType.LAND)) {
            return List.of();
        }
        for (LibraryTopGrant grant : libraryTopCastGrants(gameData, playerId,
                costPermissionId(gameData, playerId, card, permissionId))) {
            if (!(grant.effect() instanceof AllowCastFromTopOfLibraryEffect allow)
                    || allow.alternativeCost() != null
                    || !matchesTopLibraryPermission(gameData, playerId, grant, card, allow)
                    || isOncePerTurnCastPermissionUsed(gameData, grant, allow)
                    || !canPayTopLibraryAdditionalCosts(gameData, playerId, allow)) {
                continue;
            }
            return allow.additionalCosts();
        }
        return List.of();
    }

    private boolean matchesTopLibraryPermission(GameData gameData, UUID playerId, LibraryTopGrant grant,
                                                Card card, AllowCastFromTopOfLibraryEffect permission) {
        return matchesTopLibraryPermission(gameData, playerId, grant, card, permission, null);
    }

    /**
     * A {@code null} X is not chosen yet: a card with {X} in its cost is checked as if a large X were
     * chosen, so a mana value filter that some X satisfies still offers the cast.
     */
    private boolean matchesTopLibraryPermission(GameData gameData, UUID playerId, LibraryTopGrant grant,
                                                Card card, AllowCastFromTopOfLibraryEffect permission,
                                                Integer xValue) {
        Integer filterXValue = xValue != null ? xValue
                : gameData.manaCostOf(card) != null && gameData.manaCostOf(card).getXSymbolCount() > 0
                ? UNCHOSEN_X_FOR_PERMISSION_CHECK : null;
        if (!coversCard(gameData, playerId, grant, card)) {
            return false;
        }
        return permission.matches(gameData, card)
                || (card.getType() != CardType.LAND && permission.filter() != null
                && predicateEvaluationService.matchesCardPredicate(
                card, permission.filter(), grant.sourceCardId(), gameData, playerId,
                null, null, filterXValue));
    }

    /**
     * Vizier of the Menagerie etc.: returns true if the player controls a permanent that lets them
     * spend mana of any type to cast spells sharing one of this card's types (e.g. creature spells). Xanathar's
     * library-top grant lets mana be spent only as though it were mana of any color
     * ({@link #spendsManaAsThoughAnyColorFromLibraryTop}), so it is not one of these (CR 107.4c).
     */
    public boolean canSpendAnyManaTypeToCast(GameData gameData, UUID playerId, Card card) {
        if (canSpendAnyManaTypeFromCard(card)) {
            return true;
        }
        if (gameData.hasPendingAnyManaTypeForNextSpellThisTurn(playerId)) {
            return true;
        }
        return canSpendAnyManaTypeFromBattlefield(gameData, playerId, card);
    }

    /** Returns whether the card itself carries a perpetual any-color casting permission. */
    public boolean canSpendAnyManaTypeFromCard(Card card) {
        return card != null && card.getStaticEffects().stream()
                .anyMatch(PerpetualAnyManaTypeToCastSelfEffect.class::isInstance);
    }

    /** Whether a permanent the player controls lets them spend mana of any type to cast {@code card} (Vizier). */
    public boolean canSpendAnyManaTypeFromBattlefield(GameData gameData, UUID playerId, Card card) {
        return hasBattlefieldSpendPermission(gameData, playerId, card, false);
    }

    /**
     * Whether a permanent the player controls lets them spend mana as though it were mana of any color to cast
     * {@code card} (Oath of Nissa, Case File Auditor, Nathan Drake): unlike any type, a {C} symbol is still paid only
     * with colorless mana (CR 107.4c).
     */
    public boolean canSpendManaAsAnyColorToCastFromBattlefield(GameData gameData, UUID playerId, Card card) {
        return hasBattlefieldSpendPermission(gameData, playerId, card, true);
    }

    private boolean hasBattlefieldSpendPermission(GameData gameData, UUID playerId, Card card,
                                                  boolean asThoughAnyColor) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return false;
        for (Permanent perm : battlefield) {
            for (CardEffect resolved : gameQueryService.getActiveStaticEffects(gameData, perm, playerId)) {
                if (resolved instanceof SpendAnyManaTypeToCastEffect anyMana
                        && anyMana.asThoughAnyColor() == asThoughAnyColor
                        && predicateEvaluationService.matchesCardPredicate(card, anyMana.spellFilter(),
                        perm.getOriginalCard().getId(), gameData, playerId)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns the set of exiled card IDs that the player can play or cast via static permissions
     * on their permanents.
     */
    public Set<UUID> getCastableExiledCardIds(GameData gameData, UUID playerId) {
        Set<UUID> castableIds = new HashSet<>();
        for (ExiledCardEntry entry : List.copyOf(gameData.exiledCards)) {
            UUID cardId = entry.card().getId();
            if (playableFaces(entry.card()).stream()
                    .anyMatch(face -> sourceLetsPlay(gameData, playerId, cardId, face))) {
                castableIds.add(cardId);
            }
        }
        return castableIds;
    }

    /**
     * Whether a permission to play cards exiled with a source, with a counter or from among exiled cards lets
     * {@code playerId} cast or play the exiled card {@code cardId} as {@code face}, for whatever cost it asks.
     */
    public boolean sourceLetsPlay(GameData gameData, UUID playerId, UUID cardId, Card face) {
        return hasCastFromExiledWithSourcePermission(gameData, playerId, cardId, face)
                || hasWaterbendCastFromExiledWithSourcePermission(gameData, playerId, cardId, face);
    }

    /** Whether the permanent is still on the battlefield with the static ability that grants a permission. */
    private boolean staticAbilitySourceStillGrants(GameData gameData, UUID sourcePermanentId) {
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent permanent : battlefield) {
                if (sourcePermanentId.equals(permanent.getId())) {
                    return gameQueryService.hasActiveStaticEffect(gameData, permanent,
                            UbaMaskDrawReplacementEffect.class);
                }
            }
        }
        return false;
    }

    /** Returns whether the player has an active direct permission to play the exiled card. */
    public boolean hasExilePlayPermission(GameData gameData, UUID playerId, UUID cardId) {
        for (var battlefield : gameData.playerBattlefields.entrySet()) {
            for (Permanent permanent : battlefield.getValue()) {
                if (permanent.isPrepared() && cardId.equals(permanent.getPreparedSpellCardId())) {
                    return playerId.equals(battlefield.getKey());
                }
            }
        }
        ExiledCardEntry exiledCard = gameData.findExiledCard(cardId);
        if (exiledCard != null
                && !exiledCard.faceDown()
                && playerId.equals(exiledCard.ownerId())
                && gameData.hasFloatingEffectOnPlayer(playerId, AllowPlayFaceUpCardsFromExileThisTurnEffect.class)) {
            return true;
        }
        ExilePlayPermissionEffect permission = gameData.exilePlayPermission(cardId).orElse(null);
        if (permission == null || !playerId.equals(permission.holderId())) return false;
        UUID staticSourceId = permission.staticSourcePermanentId();
        if (staticSourceId != null && !staticAbilitySourceStillGrants(gameData, staticSourceId)) return false;
        if (!gameData.hasExilePlayPermissionRemaining(cardId)) return false;
        Condition condition = permission.condition();
        return condition == null || conditionEvaluationService.isMet(
                gameData, condition, ConditionContext.forCasting(playerId));
    }

    /**
     * Whether the player's own permission to play the exiled card {@code cardId}
     * ({@link #hasExilePlayPermission}) lets it be played as {@code face}: the card, or as its Adventure when
     * {@code asAdventure} is set. A permission that casts only some spells admits only a face that is one
     * ({@link ExilePlayPermissionEffect#spellFilter()}), one that casts a spell of each card type only a face of a type
     * not cast with it yet, and the one an Adventure gives as it exiles itself never
     * casts it as an Adventure (CR 716.3d).
     */
    public boolean exilePlayPermissionAdmits(GameData gameData, UUID playerId, UUID cardId, Card face,
                                             boolean asAdventure) {
        if (!hasExilePlayPermission(gameData, playerId, cardId)) {
            return false;
        }
        ExilePlayPermissionEffect permission = gameData.exilePlayPermission(cardId).orElse(null);
        if (permission == null) {
            return true;
        }
        if (asAdventure && permission.notAsAdventure()) {
            return false;
        }
        return (permission.spellFilter() == null
                || predicateEvaluationService.matchesCardPredicate(face, permission.spellFilter(), null, gameData,
                playerId))
                && gameData.hasExileSpellTypePermission(cardId, face);
    }

    /**
     * Whether some permission lets {@code playerId} cast the exiled card {@code cardId} as {@code face} for its mana
     * cost, or for an alternative cost of its own such as evoke. One that lets it be cast only without paying its mana
     * cost is an alternative cost already, and no other can be paid with it (CR 118.9a).
     */
    public boolean exileCastPaysItsCosts(GameData gameData, UUID playerId, UUID cardId, Card face,
                                         boolean asAdventure) {
        if (exilePlayPermissionAdmits(gameData, playerId, cardId, face, asAdventure)
                && gameData.exilePlayPermission(cardId).filter(ExilePlayPermissionEffect::castsOnlyFree).isEmpty()) {
            return true;
        }
        ExiledCardEntry entry = exiledAs(gameData, cardId, face);
        return entry != null && (sourcePermissionAdmits(gameData, playerId, entry,
                permission -> !permission.withoutPayingManaCost(), temporary -> !temporary.withoutPayingManaCost())
                || ownSourceCastPaysItsCosts(gameData, playerId, entry));
    }

    /**
     * Whether an ability {@link #findAdditionalCounterCostFromSource} reads, of the permanent {@code playerId} controls
     * that {@code entry} was exiled with, lets the card be cast for its costs.
     */
    private boolean ownSourceCastPaysItsCosts(GameData gameData, UUID playerId, ExiledCardEntry entry) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(source -> source.getId().equals(entry.sourcePermanentId()))
                .anyMatch(source -> activeExileCastPermissions(gameData, source, playerId)
                        .anyMatch(permission -> !permission.waterbendManaValue()
                                && !permission.withoutPayingManaCost()
                                && keepsAccessAfterControlChange(permission, source)
                                && applies(permission, gameData, playerId, source, entry)));
    }

    /**
     * Whether the player's own permission to play the exiled card {@code cardId} ({@link #exilePlayPermissionAdmits})
     * lets {@code card} be cast as some spell other than an Adventure: a split card as either half, each judged alone
     * (CR 709.3a), its aftermath half excepted, which is cast only from a graveyard (CR 702.127a); any other card as
     * itself.
     */
    public boolean exilePlayPermissionAdmitsSomeSpell(GameData gameData, UUID playerId, UUID cardId, Card card) {
        if (!isWholeSplitCard(card)) {
            return exilePlayPermissionAdmits(gameData, playerId, cardId, card, false);
        }
        List<OracleData> halves = card.isAftermathSplitCard()
                ? card.getSplitHalves().subList(0, 1) : card.getSplitHalves();
        return halves.stream().anyMatch(half -> {
            Card spell = card.createRuntimeCopy();
            spell.applySplitHalf(half);
            return exilePlayPermissionAdmits(gameData, playerId, cardId, spell, false);
        });
    }

    /**
     * Whether a permission lets {@code playerId} cast the exiled card {@code cardId} face down for {3}, judged by
     * {@code faceDown}, its face-down characteristics (CR 702.37c, 708.4): the player's own permission to play that card
     * or one to cast cards exiled with a source. One that casts the card without paying its mana cost, or for life, is
     * an alternative cost of its own and can't be combined with the face-down cost (CR 118.9a).
     */
    public boolean exileFaceDownCastPermitted(GameData gameData, UUID playerId, UUID cardId, Card faceDown) {
        if (exilePlayPermissionAdmits(gameData, playerId, cardId, faceDown, false)
                && gameData.exilePlayPermission(cardId)
                .filter(ExilePlayPermissionEffect::withoutPayingManaCost).isEmpty()
                && !hasExilePlayForLifeEqualToManaValuePermission(gameData, playerId, cardId)) {
            return true;
        }
        ExiledCardEntry entry = gameData.findExiledCard(cardId);
        return entry != null
                && !hasFreeCastFromExiledWithSource(gameData, playerId, cardId, faceDown)
                && !hasManaValueLifeAlternativeFromExile(gameData, playerId, cardId, faceDown)
                && !hasManaValueLifeAlternativeFromExiledWithSource(gameData, playerId, cardId, faceDown)
                && hasCastFromExiledWithSourcePermission(gameData, playerId, entry.withCard(faceDown));
    }

    /** Returns whether the player's temporary exile permission also offers the mana-value life alternative. */
    public boolean hasExilePlayForLifeEqualToManaValuePermission(
            GameData gameData, UUID playerId, UUID cardId) {
        return gameData.exilePlayPermission(cardId).filter(ExilePlayPermissionEffect::forLifeEqualToManaValue).isPresent()
                && hasExilePlayPermission(gameData, playerId, cardId);
    }

    /**
     * Whether a permission lets {@code playerId} play {@code land}, an exiled land card or the land face of one, from
     * exile: the player's own permission to play that card ({@link #exilePlayPermissionAdmits}), a counter's, or a
     * permission to play cards exiled with a source, with or without a counter cost, each judged by the land face. One
     * that says only "cast" plays no land, which is never a spell (CR 305.1, {@link #admitsFace}). A foretold card is
     * cast for its foretell
     * cost (CR 702.143a), so foretelling is no permission to play a land.
     */
    public boolean exileLandPlayPermitted(GameData gameData, UUID playerId, Card land) {
        UUID cardId = land.getId();
        if (exilePlayPermissionAdmits(gameData, playerId, cardId, land, false)) {
            return true;
        }
        ExiledCardEntry entry = gameData.findExiledCard(cardId);
        return entry != null && sourcePermissionAdmits(gameData, playerId, entry.withCard(land),
                permission -> true, temporary -> true);
    }

    /**
     * Whether a permission of {@link #hasCastFromExiledWithSourcePermission} other than one for foretold cards covers
     * {@code entry}, among the static ones {@code admitted} and the temporary ones {@code admittedTemporary}.
     */
    private boolean sourcePermissionAdmits(GameData gameData, UUID playerId, ExiledCardEntry entry,
                                           Predicate<AllowCastFromCardsExiledWithSourceEffect> admitted,
                                           Predicate<GameData.ExileCastPermission> admittedTemporary) {
        if (hasPlanarExilePlayPermission(gameData, playerId, entry)
                || hasPlayFromAmongExiledCardsPermission(gameData, playerId, entry, false)) {
            return true;
        }
        if (temporaryExileCastPermissions(gameData, playerId, entry).anyMatch(admittedTemporary)) {
            return true;
        }
        if (Stream.of(stashCounterPermissions(gameData, playerId, entry),
                        collectionCounterPermissions(gameData, playerId, entry),
                        fetchCounterPermissions(gameData, playerId, entry))
                .flatMap(permissions -> permissions)
                .anyMatch(admitted)) {
            return true;
        }
        return staticSourcePermissionApplies(gameData, playerId, entry, admitted);
    }

    /**
     * Whether a permission lets {@code playerId} play the exiled card {@code cardId} as {@code face} without paying its
     * mana cost now: their own permission to play that card, one to cast cards exiled with a source, or its plot
     * ({@link #plotCastAvailable}).
     */
    public boolean exileCastIsFree(GameData gameData, UUID playerId, UUID cardId, Card face) {
        return gameData.exilePlayWithoutPayingManaCost(cardId)
                && (gameData.exilePlayPermission(cardId).isEmpty()
                || exilePlayPermissionAdmits(gameData, playerId, cardId, face, false))
                || hasFreeCastFromExiledWithSource(gameData, playerId, cardId, face)
                || plotCastAvailable(gameData, playerId, cardId, face);
    }

    /**
     * Whether {@code playerId} may now cast the exiled card {@code cardId} as {@code face} without paying its mana cost
     * because it is plotted: its owner may, during their main phase while the stack is empty, on a later turn than the
     * one it became plotted in (CR 702.170d). Every other permission to cast the card keeps its own timing and costs.
     */
    public boolean plotCastAvailable(GameData gameData, UUID playerId, UUID cardId, Card face) {
        ExiledCardEntry entry = gameData.findExiledCard(cardId);
        return entry != null && gameData.plottedCardIds.contains(cardId) && playerId.equals(entry.ownerId())
                && isCastableSpellCard(face) && gameData.turnNumber > entry.exiledTurnNumber()
                && sorceryTimingAvailable(gameData, playerId);
    }

    /**
     * The exile entry of {@code cardId} as the permissions to play cards from exile judge it for a card played as
     * {@code face}: only the characteristics it is cast or played with (CR 601.3e, 709.3a, 712.8c, 716.3a); {@code null}
     * when it isn't in exile.
     */
    private static ExiledCardEntry exiledAs(GameData gameData, UUID cardId, Card face) {
        ExiledCardEntry entry = gameData.findExiledCard(cardId);
        return entry == null || face == null ? entry : entry.withCard(face);
    }

    /** {@link #admitsFace(GameData, boolean, CardPredicate, Card)} for a static "cards exiled with this" permission. */
    private boolean admitsFace(GameData gameData, AllowCastFromCardsExiledWithSourceEffect permission, Card face) {
        return admitsFace(gameData, permission.castOnly(), permission.filter(), face);
    }

    /**
     * Whether a permission to play exiled cards that match {@code filter} ({@code null}: any) lets one be played as
     * {@code face}. One that says only "cast" ({@code castOnly}) plays no land, which is never a spell
     * (CR 305.1, 305.9).
     */
    private static boolean admitsFace(PredicateEvaluationService predicates, GameData gameData, boolean castOnly,
                                      CardPredicate filter, Card face) {
        return (!castOnly || !face.hasType(CardType.LAND))
                && (filter == null || predicates.matchesCardPredicate(face, filter, null, gameData));
    }

    private boolean admitsFace(GameData gameData, boolean castOnly, CardPredicate filter, Card face) {
        return admitsFace(predicateEvaluationService, gameData, castOnly, filter, face);
    }

    /**
     * Whether the static "cards exiled with this" ability {@code permission} lets {@code card} be played as one of the
     * faces it may be cast or played as ({@link #playableFaces}).
     */
    public static boolean permissionReaches(PredicateEvaluationService predicates, GameData gameData, Card card,
                                            AllowCastFromCardsExiledWithSourceEffect permission) {
        return permissionReaches(predicates, gameData, card, permission.castOnly(), permission.filter());
    }

    /**
     * Whether a permission to play exiled cards that match {@code filter}, only to cast them when {@code castOnly},
     * lets {@code card} be played as one of the faces it may be cast or played as.
     */
    public static boolean permissionReaches(PredicateEvaluationService predicates, GameData gameData, Card card,
                                            boolean castOnly, CardPredicate filter) {
        return playableFaces(card).stream().anyMatch(face -> admitsFace(predicates, gameData, castOnly, filter, face));
    }

    /**
     * Every set of characteristics {@code card} may be cast or played with from exile: each half of a split card
     * (CR 709.3a), else the card itself with its Adventure or a modal double-faced card's back face, and face down when
     * it has morph or disguise.
     */
    private static List<Card> playableFaces(Card card) {
        List<Card> faces = new ArrayList<>(SplitCards.castableHalvesOrWhole(card));
        Card otherSpell = otherFaceSpellCharacteristics(card);
        Card backLand = modalBackLandCharacteristics(card);
        if (otherSpell != null) {
            faces.add(otherSpell);
        }
        if (backLand != null) {
            faces.add(backLand);
        }
        if (card.getMorphCost() != null) {
            faces.add(faceDownSpellCharacteristics(card));
        }
        return faces;
    }

    public boolean hasCastFromExiledWithSourcePermission(GameData gameData, UUID playerId, UUID cardId, Card face) {
        ExiledCardEntry entry = exiledAs(gameData, cardId, face);
        return entry != null && hasCastFromExiledWithSourcePermission(gameData, playerId, entry);
    }

    private boolean hasCastFromExiledWithSourcePermission(GameData gameData, UUID playerId, ExiledCardEntry entry) {
        if (findForetoldCardCastPermission(gameData, playerId, entry) != null) return true;
        if (hasPlanarExilePlayPermission(gameData, playerId, entry)) return true;
        if (findTemporaryExileCastPermission(gameData, playerId, entry, false) != null) return true;
        if (hasStashCounterPermission(gameData, playerId, entry, false)) return true;
        if (hasPlayFromAmongExiledCardsPermission(gameData, playerId, entry, false)) return true;
        if (hasCollectionCounterPermission(gameData, playerId, entry, false)) return true;
        if (hasFetchCounterPermission(gameData, playerId, entry, false)) return true;
        return staticSourcePermissionApplies(gameData, playerId, entry, permission -> true);
    }

    /**
     * Whether a static ability of the permanent {@code entry} was exiled with, among those {@code admitted}, lets
     * {@code playerId} play or cast that card, other than for a waterbend cost.
     */
    private boolean staticSourcePermissionApplies(GameData gameData, UUID playerId, ExiledCardEntry entry,
                                                  Predicate<AllowCastFromCardsExiledWithSourceEffect> admitted) {
        for (UUID sourceControllerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(sourceControllerId);
            if (battlefield == null) continue;
            for (Permanent perm : battlefield) {
                if (!perm.getId().equals(entry.sourcePermanentId())) continue;
                if (activeExileCastPermissions(gameData, perm, sourceControllerId)
                        .anyMatch(permission -> !permission.waterbendManaValue()
                                && admitted.test(permission)
                                && canAccessExiledEntry(
                                gameData, perm, sourceControllerId, permission, entry, playerId)
                                && applies(permission, gameData, playerId, perm, entry))) return true;
            }
        }
        return false;
    }

    /**
     * Whether a face-up planar object grants {@code playerId} a "you may play cards exiled with this" permission over
     * {@code entry}: the card was exiled with that object (its id in the entry's source field), which has an
     * {@link AllowCastFromCardsExiledWithSourceEffect} among its static abilities, working from the command zone
     * (CR 311.4). The planar controller is the permission's controller (CR 901.6). Once the object leaves, its id is no
     * longer face up and the link ends. Only the permission's player, turn, owner, exiled-this-turn and card-filter
     * options are read here; a permission with any other option grants nothing from a planar object.
     */
    private boolean hasPlanarExilePlayPermission(GameData gameData, UUID playerId,
                                                  ExiledCardEntry entry) {
        if (entry.faceDown() || entry.sourcePermanentId() == null || gameData.planechase == null) {
            return false;
        }
        UUID planarControllerId = gameData.planechase.controllerId;
        return gameData.planechase.faceUp.stream()
                .filter(planar -> planar.getId().equals(entry.sourcePermanentId()))
                .flatMap(planar -> planar.getCard().getStaticEffects().stream())
                .anyMatch(effect -> effect instanceof AllowCastFromCardsExiledWithSourceEffect permission
                        && planarExilePermissionApplies(gameData, playerId, planarControllerId, permission, entry));
    }

    private boolean planarExilePermissionApplies(GameData gameData, UUID playerId, UUID planarControllerId,
                                                 AllowCastFromCardsExiledWithSourceEffect permission,
                                                 ExiledCardEntry entry) {
        boolean readableFromPlanarObject = !permission.anyManaType() && permission.additionalCounterCost() == 0
                && permission.manaValueLimit() == null && !permission.oncePerTurn()
                && !permission.withoutPayingManaCost() && !permission.stashCounterOnly()
                && !permission.collectionCounterOnly() && !permission.persistsAfterSourceLeaves()
                && !permission.grantsFlash() && !permission.waterbendManaValue()
                && permission.entryCounterType() == null && !permission.oneShot()
                && !permission.payLifeEqualToManaValue() && !permission.fetchCounterOnly();
        if (!readableFromPlanarObject) return false;
        boolean mayAccess = switch (permission.accessScope()) {
            case CONTROLLER, CONTROLLER_WITHOUT_CONTROL_CHANGE -> playerId.equals(planarControllerId);
            case EXILER -> playerId.equals(entry.exilerId());
            case ACTIVE_PLAYER -> playerId.equals(gameData.activePlayerId);
        };
        if (!mayAccess) return false;
        if (permission.controllerTurnOnly() && !playerId.equals(gameData.activePlayerId)) return false;
        if (permission.ownOnly() && !playerId.equals(entry.ownerId())) return false;
        if (permission.notOwnedOnly() && playerId.equals(entry.ownerId())) return false;
        if (permission.thisTurnOnly() && entry.exiledTurnNumber() != gameData.turnNumber) return false;
        return admitsFace(gameData, permission, entry.card());
    }

    /** Whether a temporary exile permission to cast the card as {@code face} replaces its mana cost with life. */
    public boolean hasManaValueLifeAlternativeFromExile(GameData gameData, UUID playerId,
                                                         UUID cardId, Card face) {
        ExiledCardEntry entry = exiledAs(gameData, cardId, face);
        if (entry == null) return false;
        GameData.ExileCastPermission permission =
                findTemporaryExileCastPermission(gameData, playerId, entry, false);
        return permission != null && permission.payLifeEqualToManaValue();
    }

    public boolean hasManaValueLifeAlternativeFromExiledWithSource(GameData gameData,
                                                                    UUID playerId, UUID cardId, Card face) {
        ExiledCardEntry entry = exiledAs(gameData, cardId, face);
        if (entry == null || entry.card().hasType(CardType.LAND)) return false;
        for (UUID sourceControllerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(sourceControllerId);
            if (battlefield == null) continue;
            for (Permanent perm : battlefield) {
                if (!perm.getId().equals(entry.sourcePermanentId())) continue;
                if (activeExileCastPermissions(gameData, perm, sourceControllerId)
                        .anyMatch(permission -> permission.payLifeEqualToManaValue()
                                && canAccessExiledEntry(
                                gameData, perm, sourceControllerId, permission, entry, playerId)
                                && applies(permission, gameData, playerId, perm, entry))) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean hasWaterbendCastFromExiledWithSourcePermission(GameData gameData, UUID playerId,
                                                                   UUID cardId, Card face) {
        ExiledCardEntry entry = exiledAs(gameData, cardId, face);
        if (entry == null) return false;
        for (UUID sourceControllerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(sourceControllerId);
            if (battlefield == null) continue;
            for (Permanent perm : battlefield) {
                if (!perm.getId().equals(entry.sourcePermanentId())) continue;
                if (activeExileCastPermissions(gameData, perm, sourceControllerId)
                        .anyMatch(permission -> permission.waterbendManaValue()
                                && canAccessExiledEntry(gameData, perm, sourceControllerId, permission, entry, playerId)
                                && applies(permission, gameData, playerId, perm, entry))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Returns an entry counter granted by the source permission used for an exiled card cast. */
    public Optional<CounterType> findEntryCounterTypeFromExiledWithSource(
            GameData gameData, UUID playerId, UUID cardId, Card face) {
        ExiledCardEntry entry = exiledAs(gameData, cardId, face);
        if (entry == null) return Optional.empty();
        for (UUID sourceControllerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(sourceControllerId);
            if (battlefield == null) continue;
            for (Permanent perm : battlefield) {
                if (!perm.getId().equals(entry.sourcePermanentId())) continue;
                Optional<CounterType> counterType = activeExileCastPermissions(
                        gameData, perm, sourceControllerId)
                        .filter(permission -> canAccessExiledEntry(
                                gameData, perm, sourceControllerId, permission, entry, playerId))
                        .filter(permission -> applies(permission, gameData, playerId, perm, entry))
                        .map(AllowCastFromCardsExiledWithSourceEffect::entryCounterType)
                        .filter(java.util.Objects::nonNull)
                        .findFirst();
                if (counterType.isPresent()) return counterType;
            }
        }
        return Optional.empty();
    }

    public boolean hasFreeCastFromExiledWithSource(GameData gameData, UUID playerId, UUID cardId, Card face) {
        return findFreeCastPermission(gameData, playerId, cardId, face, false);
    }

    public boolean consumeFreeCastFromExiledWithSource(GameData gameData, UUID playerId, UUID cardId, Card face) {
        return findFreeCastPermission(gameData, playerId, cardId, face, true);
    }

    /** Consumes a temporary normal-cost source-linked exile-cast grant that casts the card as {@code face}, if any. */
    public boolean consumeTemporaryCastFromExiledWithSource(GameData gameData, UUID playerId, UUID cardId, Card face) {
        ExiledCardEntry entry = exiledAs(gameData, cardId, face);
        if (entry == null) return false;
        GameData.ExileCastPermission permission = temporaryExileCastPermissions(gameData, playerId, entry)
                .filter(candidate -> !candidate.withoutPayingManaCost())
                .findFirst()
                .orElse(null);
        if (permission == null) return false;
        gameData.endExileCastGrant(permission.grantId());
        return true;
    }

    /** Marks a once-per-turn or one-shot normal-cost exile-cast permission after a successful spell cast. */
    public void markOncePerTurnExileCastPermissionUsed(GameData gameData, UUID playerId, UUID cardId, Card face) {
        ExiledCardEntry entry = exiledAs(gameData, cardId, face);
        if (entry == null || entry.sourcePermanentId() == null) return;

        for (UUID sourceControllerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(sourceControllerId);
            if (battlefield == null) continue;
            for (Permanent source : battlefield) {
                if (!source.getId().equals(entry.sourcePermanentId())) continue;
                List<AllowCastFromCardsExiledWithSourceEffect> permissions =
                        activeExileCastPermissions(gameData, source, sourceControllerId).toList();
                boolean hasUnlimitedPermission = permissions.stream()
                        .filter(permission -> !permission.waterbendManaValue())
                        .anyMatch(permission -> !permission.oncePerTurn() && !permission.oneShot()
                                && canAccessExiledEntry(gameData, source, sourceControllerId, permission, entry, playerId)
                                && applies(permission, gameData, playerId, source, entry));
                if (hasUnlimitedPermission) return;

                boolean hasOncePerTurnPermission = permissions.stream()
                        .filter(AllowCastFromCardsExiledWithSourceEffect::oncePerTurn)
                        .filter(permission -> !permission.waterbendManaValue())
                        .anyMatch(permission -> canAccessExiledEntry(
                                gameData, source, sourceControllerId, permission, entry, playerId)
                                && applies(permission, gameData, playerId, source, entry));
                if (hasOncePerTurnPermission && (!entry.card().hasType(CardType.LAND)
                        || permissions.stream().anyMatch(permission -> permission.oncePerTurn()
                        && permission.countsLandPlayForOncePerTurn()
                        && canAccessExiledEntry(gameData, source, sourceControllerId,
                        permission, entry, playerId)
                        && applies(permission, gameData, playerId, source, entry)))) {
                    gameData.turnRecords.exileCastPermissionsUsed.add(source.getId());
                }
                boolean hasOneShotPermission = permissions.stream()
                        .filter(AllowCastFromCardsExiledWithSourceEffect::oneShot)
                        .filter(permission -> !permission.waterbendManaValue())
                        .anyMatch(permission -> canAccessExiledEntry(
                                gameData, source, sourceControllerId, permission, entry, playerId)
                                && applies(permission, gameData, playerId, source, entry));
                if (hasOneShotPermission) {
                    gameData.oneShotExileCastPermissionsUsed.add(source.getId());
                }
                return;
            }
        }
    }

    /** Marks an Evelyn-style collection-counter permission as used after a successful cast/play. */
    public boolean consumeCollectionCounterPermission(GameData gameData, UUID playerId, UUID cardId, Card face) {
        ExiledCardEntry entry = exiledAs(gameData, cardId, face);
        if (entry == null || !gameData.exiledCardHasCounter(cardId, CounterType.COLLECTION)
                || !playerId.equals(entry.exilerId())) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return false;
        for (Permanent source : battlefield) {
            for (AllowCastFromCardsExiledWithSourceEffect permission : activeExileCastPermissions(
                    gameData, source, playerId).toList()) {
                if (!permission.collectionCounterOnly()
                        || !admitsFace(gameData, permission, entry.card())
                        || (permission.oncePerTurn()
                        && gameData.turnRecords.freeCastPermissionsUsed.contains(source.getId()))) {
                    continue;
                }
                if (permission.oncePerTurn()) {
                    gameData.turnRecords.freeCastPermissionsUsed.add(source.getId());
                }
                return true;
            }
        }
        return false;
    }

    public boolean putsExileCastOnBottomOfOwnersLibrary(GameData gameData, UUID playerId, UUID cardId, Card face) {
        ExiledCardEntry entry = exiledAs(gameData, cardId, face);
        if (entry == null) {
            return false;
        }
        GameData.ExileCastPermission permission =
                findTemporaryExileCastPermission(gameData, playerId, entry, false);
        return permission != null && permission.putOnBottomOfOwnersLibrary();
    }

    private boolean findFreeCastPermission(GameData gameData, UUID playerId, UUID cardId, Card face,
                                           boolean consume) {
        ExiledCardEntry entry = exiledAs(gameData, cardId, face);
        if (entry == null) return false;
        GameData.ForetoldCardCastPermission foretoldPermission =
                findForetoldCardCastPermission(gameData, playerId, entry);
        if (foretoldPermission != null) {
            if (consume && foretoldPermission.singleUse()) {
                gameData.endForetoldCardCastPermission(foretoldPermission);
            }
            return true;
        }
        GameData.ExileCastPermission temporaryPermission =
                findTemporaryExileCastPermission(gameData, playerId, entry, true);
        if (temporaryPermission != null) {
            if (consume) {
                gameData.endExileCastGrant(temporaryPermission.grantId());
            }
            return true;
        }
        for (UUID sourceControllerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(sourceControllerId);
            if (battlefield == null) continue;
            for (Permanent perm : battlefield) {
                if (!perm.getId().equals(entry.sourcePermanentId())) continue;
                for (AllowCastFromCardsExiledWithSourceEffect permission :
                        activeExileCastPermissions(gameData, perm, sourceControllerId).toList()) {
                    if (!permission.withoutPayingManaCost()
                            || permission.waterbendManaValue()
                            || !canAccessExiledEntry(gameData, perm, sourceControllerId, permission, entry, playerId)
                            || !applies(permission, gameData, playerId, perm, entry)) continue;
                    if (consume) {
                        if (permission.oncePerTurn()) {
                            gameData.turnRecords.freeCastPermissionsUsed.add(perm.getId());
                        }
                        if (permission.oneShot()) {
                            gameData.oneShotExileCastPermissionsUsed.add(perm.getId());
                        }
                    }
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns the additional counter cost imposed by the applicable source permission for an
     * exiled card. A present zero means the card is castable without a counter cost; an empty
     * result means no source permission applies.
     */
    public OptionalInt findAdditionalCounterCostFromSource(GameData gameData, UUID playerId, UUID cardId, Card face) {
        ExiledCardEntry entry = exiledAs(gameData, cardId, face);
        if (entry == null) return OptionalInt.empty();
        if (findTemporaryExileCastPermission(gameData, playerId, entry, false) != null) {
            return OptionalInt.of(0);
        }
        if (hasStashCounterPermission(gameData, playerId, entry, false)) {
            return OptionalInt.of(0);
        }
        if (hasPlayFromAmongExiledCardsPermission(gameData, playerId, entry, false)) {
            return OptionalInt.of(0);
        }
        if (hasCollectionCounterPermission(gameData, playerId, entry, false)) {
            return OptionalInt.of(0);
        }
        if (hasFetchCounterPermission(gameData, playerId, entry, false)) {
            return OptionalInt.of(0);
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return OptionalInt.empty();
        for (Permanent perm : battlefield) {
            if (!perm.getId().equals(entry.sourcePermanentId())) continue;
            OptionalInt cost = additionalCounterCostFromSource(gameData, playerId, perm, entry);
            if (cost.isPresent() && cost.getAsInt() == 0) return cost;
            if (cost.isPresent()) return cost;
        }
        return OptionalInt.empty();
    }

    /**
     * Whether the creatures {@code playerId} controls have {@code required} counters among them that a "remove a
     * counter from a creature you control" cast cost can take: none of the stun counters an opponent's Fear of Sleep
     * Paralysis keeps on them ({@link GameQueryService#removableCounterTotal}, CR 118.3).
     */
    public boolean hasSufficientCountersAmongControlledCreatures(GameData gameData, UUID playerId, int required) {
        if (required <= 0) return true;
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return false;
        int available = 0;
        for (Permanent permanent : battlefield) {
            if (!gameQueryService.isCreature(gameData, permanent)) continue;
            available += gameQueryService.removableCounterTotal(gameData, permanent);
            if (available >= required) return true;
        }
        return false;
    }

    /**
     * Whether a permission that is lost for good once its source changes control (Taster of Wares: "for as long
     * as you control this creature") still applies; permissions with any other scope always do.
     */
    private boolean keepsAccessAfterControlChange(AllowCastFromCardsExiledWithSourceEffect permission,
                                                  Permanent source) {
        return permission.accessScope() != ExileAccessScope.CONTROLLER_WITHOUT_CONTROL_CHANGE
                || source.getControlChangeSequence() == 0;
    }

    private OptionalInt additionalCounterCostFromSource(GameData gameData, UUID playerId,
                                                        Permanent source, ExiledCardEntry entry) {
        if (activeExileCastPermissions(gameData, source, playerId)
                .noneMatch(permission -> !permission.waterbendManaValue()
                        && keepsAccessAfterControlChange(permission, source)
                        && applies(permission, gameData, playerId, source, entry))) {
            return OptionalInt.empty();
        }
        return activeExileCastPermissions(gameData, source, playerId)
                .filter(permission -> !permission.waterbendManaValue())
                .filter(permission -> keepsAccessAfterControlChange(permission, source))
                .filter(permission -> applies(permission, gameData, playerId, source, entry))
                .mapToInt(AllowCastFromCardsExiledWithSourceEffect::additionalCounterCost)
                .min();
    }

    /**
     * Whether the static {@code permission} of {@code source} covers the exiled card {@code entry} for
     * {@code playerId}. A card exiled with the source by an ability of another copy effect than the one supplying the
     * source's abilities now isn't one "exiled with" it for this permission (CR 607.1, 707.7).
     */
    private boolean applies(AllowCastFromCardsExiledWithSourceEffect permission,
                             GameData gameData, UUID playerId, Permanent source,
                             ExiledCardEntry entry) {
        if (source.getId().equals(entry.sourcePermanentId())
                && !entry.exiledWithUnderScope(source.getId(), source.getCard().getCopyScopeId())) return false;
        if (permission.persistsAfterSourceLeaves() && entry.exilerId() != null
                && !playerId.equals(entry.exilerId())) return false;
        if (permission.collectionCounterOnly() || permission.fetchCounterOnly()) return false;
        if (permission.stashCounterOnly() && playerId.equals(entry.ownerId())) return false;
        if (permission.controllerTurnOnly() && !playerId.equals(gameData.activePlayerId)) return false;
        if (permission.ownOnly() && !playerId.equals(entry.ownerId())) return false;
        if (permission.notOwnedOnly() && playerId.equals(entry.ownerId())) return false;
        if (permission.thisTurnOnly() && entry.exiledTurnNumber() != gameData.turnNumber) return false;
        if (permission.oncePerTurn()
                && (!entry.card().hasType(CardType.LAND) || permission.countsLandPlayForOncePerTurn())
                && (gameData.turnRecords.freeCastPermissionsUsed.contains(source.getId())
                || gameData.turnRecords.exileCastPermissionsUsed.contains(source.getId()))) return false;
        if (permission.oneShot()
                && (gameData.oneShotExileCastPermissionsUsed.contains(source.getId())
                || source.getControlChangeSequence() > 0)) return false;
        if (permission.waterbendManaValue() && source.getControlChangeSequence() > 0) return false;
        if (!admitsFace(gameData, permission, entry.card())) return false;
        if (permission.manaValueLimit() != null) {
            int limit = amountEvaluationService.evaluate(gameData, permission.manaValueLimit(),
                    AmountContext.forStaticEffect(source, playerId));
            if (gameData.manaValueOf(entry.card()) > limit) return false;
        }
        return true;
    }

    private Stream<AllowCastFromCardsExiledWithSourceEffect> activeExileCastPermissions(
            GameData gameData, Permanent source, UUID sourceControllerId) {
        if (source.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, source)) {
            return Stream.empty();
        }
        return source.getCard().getStaticEffects().stream()
                .flatMap(effect -> activeExileCastPermissions(
                        gameData, source, sourceControllerId, effect));
    }

    private Stream<AllowCastFromCardsExiledWithSourceEffect> activeExileCastPermissions(
            GameData gameData, Permanent source, UUID sourceControllerId, CardEffect effect) {
        if (effect instanceof AllowCastFromCardsExiledWithSourceEffect permission) {
            return Stream.of(permission);
        }
        if (effect instanceof ConditionalEffect conditional
                && conditionEvaluationService.isMet(gameData, conditional.condition(),
                ConditionContext.forStaticEffect(source, sourceControllerId))) {
            return activeExileCastPermissions(gameData, source, sourceControllerId, conditional.wrapped());
        }
        return Stream.empty();
    }

    private GameData.ExileCastPermission findTemporaryExileCastPermission(
            GameData gameData, UUID playerId, ExiledCardEntry entry, boolean freeOnly) {
        return temporaryExileCastPermissions(gameData, playerId, entry)
                .filter(permission -> !freeOnly || permission.withoutPayingManaCost())
                .findFirst()
                .orElse(null);
    }

    /** The one-card, source-linked grants of this turn that let {@code playerId} cast {@code entry}'s card, oldest first. */
    private Stream<GameData.ExileCastPermission> temporaryExileCastPermissions(
            GameData gameData, UUID playerId, ExiledCardEntry entry) {
        return gameData.floatingEffectsOfTypes(GameData.ExileCastPermission.class,
                        GameData.ExileCastWildcardPermission.class).stream()
                .map(FloatingContinuousEffect::effect)
                .map(grant -> grant instanceof GameData.ExileCastWildcardPermission wildcard
                        ? permissionFor(gameData, wildcard, entry) : (GameData.ExileCastPermission) grant)
                .filter(Objects::nonNull)
                .filter(permission -> permission.cardId().equals(entry.card().getId()))
                .filter(permission -> permission.sourcePermanentId().equals(entry.sourcePermanentId()))
                .filter(permission -> permission.castingPlayerId().equals(playerId))
                .filter(permission -> admitsFace(gameData, permission.castOnly(), permission.filter(), entry.card()));
    }

    /**
     * What {@code wildcard} grants for {@code entry}'s card, or {@code null} when it doesn't cover it: judged as it is
     * read, so a card exiled after the grant was created is covered too (CR 611.2c).
     */
    private GameData.ExileCastPermission permissionFor(GameData gameData,
                                                       GameData.ExileCastWildcardPermission wildcard,
                                                       ExiledCardEntry entry) {
        UUID cardId = entry.card().getId();
        return gameData.getExiledWithEntries(wildcard.sourcePermanentId(), wildcard.sourceCardId(),
                        wildcard.sourceCopyScopeId()).stream()
                .filter(exiled -> exiled.card().getId().equals(cardId))
                .filter(exiled -> !wildcard.ownOnly() || wildcard.castingPlayerId().equals(exiled.ownerId()))
                .filter(exiled -> permissionReaches(predicateEvaluationService, gameData, exiled.card(),
                        wildcard.castOnly(), wildcard.filter()))
                .findFirst()
                .map(exiled -> new GameData.ExileCastPermission(
                        wildcard.grantId(), wildcard.sourcePermanentId(), wildcard.castingPlayerId(), cardId,
                        wildcard.withoutPayingManaCost(), wildcard.putOnBottomOfOwnersLibrary(), false,
                        wildcard.castOnly(), wildcard.filter()))
                .orElse(null);
    }

    private GameData.ForetoldCardCastPermission findForetoldCardCastPermission(
            GameData gameData, UUID playerId, ExiledCardEntry entry) {
        if (entry == null || !playerId.equals(entry.ownerId())
                || !gameData.foretoldCardIds.contains(entry.card().getId())
                || !isCastableSpellCard(entry.card())) {
            return null;
        }
        return gameData.foretoldCardCastPermissions().stream()
                .filter(permission -> permission.playerId().equals(playerId))
                .findFirst()
                .orElse(null);
    }

    public boolean hasAnyManaTypePermission(GameData gameData, UUID playerId, UUID cardId) {
        return anyManaSpending(gameData, playerId, cardId, null).isAny();
    }

    /**
     * How the permissions that apply to {@code playerId} casting {@code cardId} from outside their hand let mana be
     * spent: {@link AnyManaSpending#ANY_TYPE} if any one of them lets mana of any type be spent (CR 118.14),
     * {@link AnyManaSpending#AS_THOUGH_ANY_COLOR} if they only let it be spent as though it were mana of any color, which
     * leaves a {C} symbol to colorless mana (CR 107.4c).
     */
    public AnyManaSpending anyManaSpending(GameData gameData, UUID playerId, UUID cardId, Card face) {
        AnyManaSpending spending = AnyManaSpending.NONE;
        if (gameData.hasPendingAnyManaTypeForNextSpellThisTurn(playerId)) {
            return AnyManaSpending.ANY_TYPE;
        }
        GameData.GraveyardCardCastPermission graveyardPermission =
                gameData.graveyardCardCastPermission(cardId, playerId).orElse(null);
        if (graveyardPermission != null && graveyardPermission.anyManaType()) {
            return AnyManaSpending.ANY_TYPE;
        }
        Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
        if (card != null) {
            spending = spending.or(findGraveyardCastFilterPermission(gameData, card, playerId)
                    .map(GameData.GraveyardCastFilterPermission::manaSpending)
                    .orElse(AnyManaSpending.NONE));
        }
        ExiledCardEntry exiled = exiledAs(gameData, cardId, face);
        spending = spending.or(stashCounterManaSpending(gameData, playerId, exiled));
        spending = spending.or(collectionCounterManaSpending(gameData, playerId, exiled));
        spending = spending.or(fetchCounterManaSpending(gameData, playerId, exiled));
        // Per-card any-mana grant from a "this turn" exile-cast permission (e.g. Nita, Forum Conciliator).
        spending = spending.or(gameData.exileManaSpending(cardId));
        AnyManaSpending playPermission = gameData.exilePlayPermission(cardId)
                .map(ExilePlayPermissionEffect::manaSpending).orElse(AnyManaSpending.NONE);
        if (playPermission.isAny() && hasExilePlayPermission(gameData, playerId, cardId)) {
            spending = spending.or(playPermission);
        }

        for (UUID sourceControllerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(sourceControllerId);
            if (battlefield == null) continue;
            for (Permanent perm : battlefield) {
                for (ExiledCardEntry entry : gameData.getExiledWithPermanentEntries(
                        perm.getId(), perm.getCard().getId())) {
                    if (!entry.card().getId().equals(cardId)) {
                        continue;
                    }
                    for (AllowCastFromCardsExiledWithSourceEffect effect
                            : activeExileCastPermissions(gameData, perm, sourceControllerId).toList()) {
                        if (!effect.waterbendManaValue() && effect.anyManaType()
                                && canAccessExiledEntry(gameData, perm, sourceControllerId, effect, exiled, playerId)
                                && applies(effect, gameData, playerId, perm, exiled)) {
                            spending = spending.or(effect.manaSpending());
                        }
                    }
                }
            }
        }
        return spending;
    }

    public boolean hasCollectionCounterPermission(GameData gameData, UUID playerId, UUID cardId, Card face) {
        return hasCollectionCounterPermission(gameData, playerId, exiledAs(gameData, cardId, face), false);
    }

    private boolean hasCollectionCounterPermission(GameData gameData, UUID playerId, ExiledCardEntry entry,
                                                    boolean anyManaTypeRequired) {
        return collectionCounterPermissions(gameData, playerId, entry)
                .anyMatch(effect -> !anyManaTypeRequired || effect.anyManaType());
    }

    private AnyManaSpending collectionCounterManaSpending(GameData gameData, UUID playerId, ExiledCardEntry entry) {
        return collectionCounterPermissions(gameData, playerId, entry)
                .map(AllowCastFromCardsExiledWithSourceEffect::manaSpending)
                .reduce(AnyManaSpending.NONE, AnyManaSpending::or);
    }

    private Stream<AllowCastFromCardsExiledWithSourceEffect> collectionCounterPermissions(GameData gameData,
            UUID playerId, ExiledCardEntry entry) {
        if (entry == null || !gameData.exiledCardHasCounter(entry.card().getId(), CounterType.COLLECTION)
                || !playerId.equals(entry.exilerId())) {
            return Stream.empty();
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return Stream.empty();
        return battlefield.stream().flatMap(source -> activeExileCastPermissions(gameData, source, playerId)
                .filter(effect -> effect.collectionCounterOnly()
                        && (!effect.oncePerTurn()
                        || !gameData.turnRecords.freeCastPermissionsUsed.contains(source.getId()))
                        && admitsFace(gameData, effect, entry.card())))
                .toList().stream();
    }

    private boolean hasFetchCounterPermission(GameData gameData, UUID playerId, ExiledCardEntry entry,
                                               boolean anyManaTypeRequired) {
        return fetchCounterPermissions(gameData, playerId, entry)
                .anyMatch(effect -> !anyManaTypeRequired || effect.anyManaType());
    }

    private AnyManaSpending fetchCounterManaSpending(GameData gameData, UUID playerId, ExiledCardEntry entry) {
        return fetchCounterPermissions(gameData, playerId, entry)
                .map(AllowCastFromCardsExiledWithSourceEffect::manaSpending)
                .reduce(AnyManaSpending.NONE, AnyManaSpending::or);
    }

    private Stream<AllowCastFromCardsExiledWithSourceEffect> fetchCounterPermissions(GameData gameData,
            UUID playerId, ExiledCardEntry entry) {
        if (entry == null || !gameData.exiledCardHasCounter(entry.card().getId(), CounterType.FETCH)
                || !playerId.equals(entry.exilerId())) return Stream.empty();
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return Stream.empty();
        return battlefield.stream()
                .flatMap(source -> activeExileCastPermissions(gameData, source, playerId)
                        .filter(effect -> effect.fetchCounterOnly()
                                && admitsFace(gameData, effect, entry.card())))
                .toList().stream();
    }

    /** Returns whether the player may spend snow mana as any color for an exiled card (Draugr Necromancer). */
    public boolean hasSnowManaAsAnyColorPermission(GameData gameData, UUID playerId, UUID cardId) {
        return hasPlayFromAmongExiledCardsPermission(gameData, playerId, cardId, true);
    }

    private boolean hasStashCounterPermission(GameData gameData, UUID playerId, ExiledCardEntry entry,
                                              boolean anyManaTypeRequired) {
        return stashCounterPermissions(gameData, playerId, entry)
                .anyMatch(permission -> !anyManaTypeRequired || permission.anyManaType());
    }

    private AnyManaSpending stashCounterManaSpending(GameData gameData, UUID playerId, ExiledCardEntry entry) {
        return stashCounterPermissions(gameData, playerId, entry)
                .map(AllowCastFromCardsExiledWithSourceEffect::manaSpending)
                .reduce(AnyManaSpending.NONE, AnyManaSpending::or);
    }

    private Stream<AllowCastFromCardsExiledWithSourceEffect> stashCounterPermissions(GameData gameData,
            UUID playerId, ExiledCardEntry entry) {
        if (entry == null || !gameData.exiledCardHasCounter(entry.card().getId(), CounterType.STASH)) {
            return Stream.empty();
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return Stream.empty();
        return battlefield.stream()
                .flatMap(source -> activeExileCastPermissions(gameData, source, playerId)
                        .filter(permission -> permission.stashCounterOnly()
                                && applies(permission, gameData, playerId, source, entry)))
                .toList().stream();
    }

    /**
     * Whether a {@link PlayFromAmongExiledCardsEffect} of a permanent {@code playerId} controls names the exiled card
     * {@code cardId} (with {@code snowManaRequired}, one that also lets snow mana be spent as any color). The
     * permissions are read as active static abilities, so a face-down source or one that lost its abilities grants
     * none (CR 613.1f, 708.2).
     */
    private boolean hasPlayFromAmongExiledCardsPermission(GameData gameData, UUID playerId, UUID cardId,
                                                          boolean snowManaRequired) {
        ExiledCardEntry entry = gameData.findExiledCard(cardId);
        return entry != null && hasPlayFromAmongExiledCardsPermission(gameData, playerId, entry, snowManaRequired);
    }

    private boolean hasPlayFromAmongExiledCardsPermission(GameData gameData, UUID playerId, ExiledCardEntry entry,
                                                          boolean snowManaRequired) {
        for (GameQueryService.ActiveStaticEffect<PlayFromAmongExiledCardsEffect> permission
                : gameQueryService.activeStaticEffects(gameData, playerId, PlayFromAmongExiledCardsEffect.class)) {
            if ((!snowManaRequired || permission.effect().snowManaAsAnyColor())
                    && SubjectResolutionService.namesExiledCard(permission.source(), playerId, entry,
                    permission.effect().cards(), (card, ownerId, filter) -> predicateEvaluationService
                            .matchesCardPredicate(card, filter, permission.source().getCard().getId(), gameData, ownerId))) {
                return true;
            }
        }
        return false;
    }

    private boolean canAccessExiledEntry(GameData gameData, Permanent source, UUID sourceControllerId,
                                         AllowCastFromCardsExiledWithSourceEffect effect,
                                         ExiledCardEntry entry, UUID playerId) {
        return switch (effect.accessScope()) {
            case CONTROLLER -> sourceControllerId.equals(playerId);
            case EXILER -> playerId.equals(entry.exilerId());
            case ACTIVE_PLAYER -> gameData.activePlayerId != null
                    && gameData.activePlayerId.equals(playerId);
            case CONTROLLER_WITHOUT_CONTROL_CHANGE -> sourceControllerId.equals(playerId)
                    && source.getControlChangeSequence() == 0;
        };
    }
}
