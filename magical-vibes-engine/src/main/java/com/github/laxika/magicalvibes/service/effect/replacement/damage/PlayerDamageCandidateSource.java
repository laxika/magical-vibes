package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

/** Shared base for the families of effects that modify damage to a player. */
abstract class PlayerDamageCandidateSource extends DamageCandidateSource<PlayerDamageContext> {

    protected final GameQueryService gameQueryService;
    protected final GameLogService gameLogService;

    protected PlayerDamageCandidateSource(GameQueryService gameQueryService, GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
    }

    protected static Rule<PlayerDamageContext> pure(String family, ReplacementOption.Kind kind,
                                                    Predicate<PlayerDamageContext> applies,
                                                    Function<PlayerDamageContext, GameText> label,
                                                    Function<PlayerDamageContext, DamageEvent> transform,
                                                    BiFunction<PlayerDamageContext, DamageEvent, Void> log) {
        return pureRule(family, kind, applies, label, transform, log);
    }

    protected static Rule<PlayerDamageContext> effect(String family, ReplacementOption.Kind kind,
                                                      Predicate<PlayerDamageContext> applies,
                                                      Function<PlayerDamageContext, GameText> label,
                                                      Function<PlayerDamageContext, DamageEvent> apply) {
        return effectRule(family, kind, applies, label, apply);
    }

    @Override
    protected Permanent findPermanent(GameData gameData, UUID permanentId) {
        return gameQueryService.findPermanentById(gameData, permanentId);
    }

    @Override
    protected UUID controllerOf(GameData gameData, UUID permanentId) {
        return gameQueryService.findPermanentController(gameData, permanentId);
    }

    @Override
    protected boolean handles(DamageEvent event) {
        return !event.toPermanent();
    }

    @Override
    protected PlayerDamageContext context(GameData gameData, DamageEvent event) {
        StackEntry entry = event.entry();
        Permanent sourcePermanent = entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        UUID sourceControllerId = gameQueryService.findDamageSourceController(gameData, entry, sourcePermanent);
        boolean otherObjectDealsDamage = sourcePermanent != null && entry.getDamageSourceCard() != null
                && entry.getDamageSourceCard() != sourcePermanent.getCard();
        Set<CardColor> sourceColors = sourceColors(gameData, gameQueryService, entry,
                otherObjectDealsDamage ? null : sourcePermanent);
        UUID damageSourceId = sourcePermanent != null ? sourcePermanent.getId()
                : entry.getSourcePermanentId() != null ? entry.getSourcePermanentId()
                : entry.getCard().getId();
        return new PlayerDamageContext(gameData, event, entry.getEffectiveDamageSourceCard(), sourcePermanent,
                sourceControllerId, gameQueryService.getDamageSourceColors(gameData, sourceColors), damageSourceId,
                new FoundPreventions());
    }

    /**
     * Applies the option; when a prevention effect lowered the damage, the player is told that much damage that would
     * have been dealt to them was prevented, which "whenever damage that would be dealt to you is prevented" sees
     * whichever prevention effect it was (Selfless Squire's ruling).
     */
    @Override
    public ApplyResult<DamageEvent> apply(GameData gameData, DamageEvent event, ReplacementOption option) {
        ApplyResult<DamageEvent> result = super.apply(gameData, event, option);
        if (option.kind() == ReplacementOption.Kind.PREVENTION
                && result instanceof ApplyResult.Applied<DamageEvent> applied) {
            int prevented = event.amount() - applied.event().amount()
                    + (applied.event().undivided() == null ? 0 : applied.event().undivided().amount());
            if (prevented > 0) {
                DamageDealtEvent.PreventedToPlayer notice =
                        new DamageDealtEvent.PreventedToPlayer(event.recipientPlayerId(), prevented);
                gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(notice));
            }
        }
        return result;
    }

    /** "Source's damage to Player is prevented." */
    @Override
    protected void logPrevented(PlayerDamageContext ctx) {
        gameLogService.append(ctx.gameData(), GameLog.cardThen(ctx.source(),
                "'s damage to " + ctx.playerName() + " is prevented."));
    }

    protected Void logPrevented(PlayerDamageContext ctx, DamageEvent ignored) {
        logPrevented(ctx);
        return null;
    }

    /** "N of Source's damage to Player is prevented." */
    @Override
    protected void logPartPrevented(PlayerDamageContext ctx, int prevented) {
        gameLogService.append(ctx.gameData(), GameLog.textCardText(prevented + " of ", ctx.source(),
                "'s damage to " + ctx.playerName() + " is prevented."));
    }

    protected static Void noLog(PlayerDamageContext ctx, DamageEvent ignored) {
        return null;
    }
}
