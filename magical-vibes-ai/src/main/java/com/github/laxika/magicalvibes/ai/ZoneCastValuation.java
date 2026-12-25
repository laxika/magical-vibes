package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.cost.CostValuation;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.ExileCardFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExileNCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExilePermanentCastingCost;
import com.github.laxika.magicalvibes.model.FlashforwardCast;
import com.github.laxika.magicalvibes.model.ForetellCost;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LifeCastingCost;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.spell.CastCosts;

import java.util.List;
import java.util.UUID;

/**
 * What a cast from a graveyard, exile, outside the game or the top of a library gives up beside its mana, so an AI can
 * weigh it against a cast from its hand: the permission that lets the card be cast there may ask for life rather than
 * mana, a discard, other graveyard cards or a sacrifice. It also tells how much mana the permission takes and whether
 * it ends with the turn.
 */
final class ZoneCastValuation {

    /** What a point of life paid rather than mana is worth. */
    private static final double LIFE_POINT = 1.5;
    /** What another card of the AI's graveyard is worth. */
    private static final double GRAVEYARD_CARD = 0.5;
    /** How many graveyard cards a forage exiles (CR 701.61a). */
    private static final int FORAGED_CARDS = 3;

    private final CastLegality castLegality;
    private final CastingPermissionService castingPermissionService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameQueryService gameQueryService;
    private final SpellEvaluator spellEvaluator;

    ZoneCastValuation(CastLegality castLegality, CastingPermissionService castingPermissionService,
                      PredicateEvaluationService predicateEvaluationService, GameQueryService gameQueryService,
                      SpellEvaluator spellEvaluator) {
        this.castLegality = castLegality;
        this.castingPermissionService = castingPermissionService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.gameQueryService = gameQueryService;
        this.spellEvaluator = spellEvaluator;
    }

    /** The price of the card itself: the mana value of what is paid before cost changes, or life paid rather than it. */
    private record Price(int mana, int life) {
    }

    /**
     * {@code spellValue}, what {@code spell} is worth to {@code playerId}, less what casting it as {@code option} says
     * takes: {@link #LIFE_POINT} for each point of life, {@link #GRAVEYARD_CARD} for each other graveyard card, and what
     * the cheapest hand cards ({@code valuation}) and permanents it could take are worth. Zero for a cast whose life
     * would leave the player at 0 or within reach of the opponent's creatures' next attack.
     */
    double value(GameData gameData, UUID playerId, CastOption option, Card spell, double spellValue,
                 CostValuation valuation) {
        int life = priceOf(gameData, playerId, option, spell).life();
        double given = 0;
        for (Object cost : castLegality.permissionCosts(gameData, playerId, option)) {
            if (cost instanceof LifeCastingCost paid) {
                life += paid.amount();
            } else {
                given += worthOfTaken(gameData, playerId, cost, valuation);
            }
        }
        if (life > 0 && gameData.getLife(playerId) - life <= opposingPower(gameData, playerId)) {
            return 0;
        }
        return spellValue - life * LIFE_POINT - given;
    }

    /** What the objects {@code cost}, a cost of a cast permission, takes are worth, 0 for one that takes none for good. */
    private double worthOfTaken(GameData gameData, UUID playerId, Object cost, CostValuation valuation) {
        return switch (cost) {
            case ExileNCardsFromGraveyardCastingCost exile -> exile.count() * GRAVEYARD_CARD;
            case ExileCardFromGraveyardCastingCost ignored -> GRAVEYARD_CARD;
            case CastCosts.EscapeExile escape -> escape.count() * GRAVEYARD_CARD;
            case CastCosts.Forage ignored -> FORAGED_CARDS * GRAVEYARD_CARD;
            case CastCosts.PermissionDiscard discard -> cheapestHandCards(gameData, playerId,
                    discard.landCard() ? new CardTypePredicate(CardType.LAND) : null, 1, valuation);
            case DiscardCardCastingCost discard -> cheapestHandCards(gameData, playerId, discard.predicate(),
                    discard.count(), valuation);
            case SacrificePermanentsCost sacrifice -> spellEvaluator.cheapestSacrifices(gameData, playerId,
                    AiUtils.getOpponentId(gameData, playerId), sacrifice.filter(), sacrifice.count());
            case ExilePermanentCastingCost exile -> spellEvaluator.cheapestSacrifices(gameData, playerId,
                    AiUtils.getOpponentId(gameData, playerId), exile.filter(), 1);
            default -> 0;
        };
    }

    /** What the {@code count} least valuable hand cards matching {@code filter} are worth together. */
    private double cheapestHandCards(GameData gameData, UUID playerId, CardPredicate filter, int count,
                                     CostValuation valuation) {
        return gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                .filter(card -> filter == null || predicateEvaluationService.matchesCardPredicate(card, filter, null,
                        gameData))
                .mapToDouble(card -> Math.max(0, valuation.handCardValue(gameData, playerId, card)))
                .sorted().limit(count).sum();
    }

    /** The mana value of what {@code option} pays for {@code spell} before cost changes, 0 for a cast without mana. */
    int manaValue(GameData gameData, UUID playerId, CastOption option, Card spell) {
        return priceOf(gameData, playerId, option, spell).mana();
    }

    /** Whether the permission {@code option} casts through was given for a while that ends with this turn. */
    boolean endsThisTurn(GameData gameData, CastOption option) {
        return switch (option.route()) {
            case CastOption.Route.GraveyardPermission permission -> switch (kindOf(permission)) {
                case GRANTED_FLASHBACK, GRANTED_HARMONIZE, JUMP_START, CARD_PERMISSION, ADVENTURE ->
                        grantEndsThisTurn(gameData, option.cardId(), CardEffect.class);
                // Without a grant on the card itself, it is a turn's "you may cast ... from your graveyard".
                case PLAY_PERMISSION -> !gameData.hasFloatingEffectOnCard(option.cardId(), CardEffect.class)
                        || grantEndsThisTurn(gameData, option.cardId(), CardEffect.class);
                default -> false;
            };
            default -> grantEndsThisTurn(gameData, option.cardId(), ExilePlayPermissionEffect.class);
        };
    }

    private static boolean grantEndsThisTurn(GameData gameData, UUID cardId, Class<? extends CardEffect> type) {
        for (FloatingContinuousEffect grant : gameData.floatingEffectsOnCard(cardId, type)) {
            if (DurationClock.endsThisTurn(gameData, grant)) {
                return true;
            }
        }
        return false;
    }

    private Price priceOf(GameData gameData, UUID playerId, CastOption option, Card spell) {
        return switch (option.zone()) {
            case GRAVEYARD -> graveyardPrice(gameData, playerId, option, spell);
            case LIBRARY -> libraryTopPrice(gameData, playerId, spell);
            default -> exilePrice(gameData, playerId, option, spell);
        };
    }

    private static Price manaOnly(int mana) {
        return new Price(mana, 0);
    }

    private static Price lifeOnly(int life) {
        return new Price(0, life);
    }

    private Price libraryTopPrice(GameData gameData, UUID playerId, Card spell) {
        int manaValue = gameData.manaValueOf(spell);
        if (castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId, spell)) {
            return manaOnly(0);
        }
        return castingPermissionService.canCastFromTopOfLibraryByPayingLifeEqualToManaValue(gameData, playerId, spell)
                && !castingPermissionService.canCastFromTopOfLibraryNormally(gameData, playerId, spell)
                ? lifeOnly(manaValue) : manaOnly(manaValue);
    }

    private Price exilePrice(GameData gameData, UUID playerId, CastOption option, Card spell) {
        UUID cardId = option.cardId();
        int manaValue = gameData.manaValueOf(spell);
        if (castingPermissionService.exileCastIsFree(gameData, playerId, cardId, spell)) {
            return manaOnly(0);
        }
        if (castingPermissionService.hasExilePlayForLifeEqualToManaValuePermission(gameData, playerId, cardId)
                || castingPermissionService.hasManaValueLifeAlternativeFromExiledWithSource(gameData, playerId, cardId,
                spell)) {
            return lifeOnly(manaValue);
        }
        ForetellCost foretold = gameData.foretoldCardIds.contains(cardId) ? gameData.foretoldCardCosts.get(cardId)
                : null;
        ManaCost foretellCost = foretold == null ? null : foretold.forFace(gameData, spell);
        if (foretellCost != null) {
            return manaOnly(foretellCost.getManaValue());
        }
        return spell.getCastingOption(FlashforwardCast.class)
                .flatMap(flashforward -> flashforward.getCost(ManaCastingCost.class))
                .map(cost -> manaOnly(new ManaCost(cost.manaCost()).getManaValue()))
                .orElse(manaOnly(manaValue));
    }

    private Price graveyardPrice(GameData gameData, UUID playerId, CastOption option, Card spell) {
        GraveyardCastPermission permission = castLegality.graveyardPermissionOf(gameData, playerId, option)
                .orElse(null);
        if (permission == null) {
            return manaOnly(gameData.manaValueOf(spell));
        }
        if (permission.kind() == GraveyardCastPermission.Kind.FILTERED_PERMISSION
                && castingPermissionService.filteredGraveyardPermission(gameData, playerId, spell, permission)
                .filter(filtered -> filtered.permission().alternateCost() instanceof PayLifeEqualToSpellManaValueCost)
                .isPresent()) {
            return lifeOnly(gameData.manaValueOf(spell));
        }
        return manaOnly(permission.manaCost() == null ? 0 : new ManaCost(permission.manaCost()).getManaValue());
    }

    private static GraveyardCastPermission.Kind kindOf(CastOption.Route.GraveyardPermission permission) {
        return GraveyardCastPermission.Kind.fromId(permission.permissionId()).orElseThrow();
    }

    /** The power of the opponent's creatures that could attack on their next turn, tapped or summoning sick now or not. */
    private int opposingPower(GameData gameData, UUID playerId) {
        UUID opponentId = AiUtils.getOpponentId(gameData, playerId);
        int power = 0;
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(opponentId, List.of())) {
            if (gameQueryService.isCreature(gameData, permanent)
                    && !gameQueryService.hasKeyword(gameData, permanent, Keyword.DEFENDER)) {
                power += Math.max(0, gameQueryService.getEffectivePower(gameData, permanent));
            }
        }
        return power;
    }
}
