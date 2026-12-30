package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.BeholdCostPaid;
import com.github.laxika.magicalvibes.model.condition.BuybackPaid;
import com.github.laxika.magicalvibes.model.condition.CastCondition;
import com.github.laxika.magicalvibes.model.condition.CastDuringMainPhase;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.condition.CastForForetellCost;
import com.github.laxika.magicalvibes.model.condition.CastForMadnessCost;
import com.github.laxika.magicalvibes.model.condition.CastForProwlCost;
import com.github.laxika.magicalvibes.model.condition.CastForSpectacleCost;
import com.github.laxika.magicalvibes.model.condition.CastFromZone;
import com.github.laxika.magicalvibes.model.condition.CastNotFromHand;
import com.github.laxika.magicalvibes.model.condition.CastUsingWebSlinging;
import com.github.laxika.magicalvibes.model.condition.CasualtyCostPaid;
import com.github.laxika.magicalvibes.model.condition.CollectEvidenceCostPaid;
import com.github.laxika.magicalvibes.model.condition.ControlledCommanderAsCast;
import com.github.laxika.magicalvibes.model.condition.ControlledDragonAsCast;
import com.github.laxika.magicalvibes.model.condition.ControlledFaerieAsCast;
import com.github.laxika.magicalvibes.model.condition.ControlledModifiedCreatureAsCast;
import com.github.laxika.magicalvibes.model.condition.ControlledMountAsCast;
import com.github.laxika.magicalvibes.model.condition.EnteredFromZone;
import com.github.laxika.magicalvibes.model.condition.GiftPromised;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.condition.NoManaSpentToCast;
import com.github.laxika.magicalvibes.model.condition.NotKicked;
import com.github.laxika.magicalvibes.model.condition.Overloaded;
import com.github.laxika.magicalvibes.model.condition.PutCounterCostPaid;
import com.github.laxika.magicalvibes.model.condition.RevealCardFromHandCostPaid;
import com.github.laxika.magicalvibes.model.condition.TeamworkCostPaid;
import com.github.laxika.magicalvibes.model.condition.WasCast;
import com.github.laxika.magicalvibes.model.condition.WaterbendCostPaid;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link CastCondition}, a condition about how the spell was cast. */
@RequiredArgsConstructor
final class CastConditionEvaluator {

    private final ConditionEvaluationService conditions;
    private final GameQueryService gameQueryService;

    boolean isMet(GameData gameData, CastCondition condition, ConditionContext ctx) {
        return switch (condition) {
            case Kicked ignored ->
                    ctx.kicked();
            // As an entering permanent's own enters ability judges it, the promise is the permanent's.
            case GiftPromised ignored -> ctx.giftPromised()
                    || ctx.sourcePermanent() != null && ctx.sourcePermanent().isGiftPromised();
            case NotKicked ignored ->
                    !ctx.kicked();
            case BuybackPaid ignored ->
                    ctx.buyback();
            case CasualtyCostPaid ignored ->
                    ctx.casualtyCostPaid();
            case BeholdCostPaid ignored ->
                    ctx.beholdCostPaid();
            case RevealCardFromHandCostPaid ignored -> ctx.revealCardFromHandCostPaid()
                    || ctx.sourcePermanent() != null && ctx.sourcePermanent().isRevealCardFromHandCostPaid();
            case WaterbendCostPaid ignored ->
                    ctx.waterbendCostPaid();
            case TeamworkCostPaid ignored ->
                    ctx.teamworkCostPaid();
            case CollectEvidenceCostPaid ignored ->
                    ctx.collectEvidenceCostPaid();
            case PutCounterCostPaid ignored ->
                    ctx.putCounterCostPaid();
            case CastForForetellCost ignored ->
                    ctx.castForForetell();
            case CastForAlternateCost ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield ctx.alternateCost() || (source != null && source.isAlternateCost());
            }
            case CastForMadnessCost ignored ->
                    ctx.madness();
            case CastForProwlCost ignored ->
                    ctx.prowl();
            case CastUsingWebSlinging ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && source.isCastUsingWebSlinging();
            }
            case CastForSpectacleCost ignored ->
                    ctx.spectacle();
            case Overloaded ignored ->
                    ctx.overloaded();
            case ControlledMountAsCast ignored -> ctx.controlledMountAsCast();
            case ControlledDragonAsCast ignored -> ctx.controlledDragonAsCast()
                    || ctx.sourcePermanent() != null && ctx.sourcePermanent().isControlledDragonAsCast();
            case ControlledCommanderAsCast ignored -> controlsCommander(gameData, ctx);
            case ControlledFaerieAsCast ignored -> ctx.controlledFaerieAsCast();
            case ControlledModifiedCreatureAsCast ignored -> ctx.controlledModifiedCreatureAsCast();
            case CastFromZone c ->
                    !ctx.copiedSpell() && c.sourceZone() == ctx.sourceZone()
                            && (c.sourceZone() != Zone.HAND || isCastFromControllersHand(gameData, ctx))
                            && (!c.fromControllersZone() || isCastFromControllersZone(gameData, ctx));
            case EnteredFromZone c -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && c.sourceZone() == source.getEnteredFromZone()
                        && (!c.played() || source.isPlayedAsLand())
                        && (!c.fromControllersZone() || (c.sourceZone() == Zone.LIBRARY
                        ? isOwnedBy(gameData, source.getCard(), ctx.controllerId())
                        : java.util.Objects.equals(ctx.controllerId(),
                        source.getEnteredFromGraveyardOwnerId())));
            }
            case CastNotFromHand ignored ->
                    !ctx.copiedSpell() && ctx.sourceZone() != null
                            && (ctx.sourceZone() != Zone.HAND || isCastFromAnotherPlayersHand(gameData, ctx));
            case NoManaSpentToCast ignored -> {
                Permanent castPermanent = ctx.triggeringPermanentId() == null
                        ? ctx.sourcePermanent()
                        : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                yield castPermanent == null || !castPermanent.isCast()
                        || castPermanent.getManaSpentOnCast().total() == 0;
            }
            case WasCast wasCastCondition -> {
                if (ctx.copiedSpell()) yield false;
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                if (wasCastCondition.byController()) {
                    Permanent castPermanent = triggeringPermanent != null
                            ? triggeringPermanent : ctx.sourcePermanent();
                    if (castPermanent == null) {
                        yield ctx.sourceZone() != null && ctx.resolvingEntry() != null
                                && isResolvingSpellsCasterItsController(ctx);
                    }
                    yield castPermanent.isCast()
                            && java.util.Objects.equals(castPermanent.getCastControllerId(), ctx.controllerId());
                }
                yield triggeringPermanent != null
                        ? triggeringPermanent.isCast()
                        : ctx.sourcePermanent() != null
                        ? ctx.sourcePermanent().isCast()
                        : ctx.sourceZone() != null;
            }
            case CastDuringMainPhase ignored ->
                    ctx.castDuringMainPhase() && isResolvingSpellsCasterItsController(ctx);
        };
    }

    /**
     * Resolves the source permanent from the context, preferring the permanent handed in by
     * the call site and falling back to a battlefield lookup by id.
     */
    private boolean isCastFromControllersZone(GameData gameData, ConditionContext ctx) {
        Permanent source = conditions.sourcePermanent(gameData, ctx);
        return source != null && ctx.controllerId() != null
                && ctx.controllerId().equals(source.getCastFromGraveyardOwnerId());
    }

    /**
     * Whether the spell or permanent {@code ctx} reads, cast from a hand, was cast from another player's hand (Sen
     * Triplets) rather than its caster's: the spell being resolved, or else the source permanent its spell made.
     */
    private boolean isCastFromAnotherPlayersHand(GameData gameData, ConditionContext ctx) {
        StackEntry entry = ctx.resolvingEntry();
        if (entry != null && entry.getSourceZone() == Zone.HAND) {
            return !entry.wasCastFrom(Zone.HAND);
        }
        Permanent source = conditions.sourcePermanent(gameData, ctx);
        return source != null && source.isCastFromAnotherPlayersHand();
    }

    /**
     * "You cast it from your hand": the spell or permanent {@code ctx} reads was cast from its caster's own hand, and
     * that caster is its controller, not a player it was taken from (CR 109.5).
     */
    private boolean isCastFromControllersHand(GameData gameData, ConditionContext ctx) {
        if (isCastFromAnotherPlayersHand(gameData, ctx)) {
            return false;
        }
        Permanent source = conditions.sourcePermanent(gameData, ctx);
        return source != null
                ? java.util.Objects.equals(source.getCastControllerId(), ctx.controllerId())
                : isResolvingSpellsCasterItsController(ctx);
    }

    /**
     * Whether the player controlling the resolving spell is the one who cast it: a player who gained control of the
     * spell didn't cast it (CR 109.5). True for a context with no stack entry, which has no other player to name.
     */
    private static boolean isResolvingSpellsCasterItsController(ConditionContext ctx) {
        return ctx.resolvingEntry() == null
                || java.util.Objects.equals(ctx.resolvingEntry().getCasterId(), ctx.controllerId());
    }

    private boolean isOwnedBy(GameData gameData, Card card, UUID playerId) {
        if (playerId == null) return false;
        if (card.getOwnerId() != null) return playerId.equals(card.getOwnerId());
        return gameData.startingDeckCardIds.getOrDefault(playerId, java.util.Set.of()).contains(card.getId());
    }

    /**
     * Matches controlled permanents against every player's designated commander identities.
     */
    private boolean controlsCommander(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return false;

        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return false;

        return battlefield.stream().anyMatch(permanent -> !gameData.commanderCardsOf(permanent).isEmpty());
    }
}
