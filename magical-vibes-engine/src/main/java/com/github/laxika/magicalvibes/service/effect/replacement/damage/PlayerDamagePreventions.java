package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.EyeForAnEyeReflection;
import com.github.laxika.magicalvibes.model.EyeForAnEyeShield;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.DamagePreventionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import java.util.ArrayList;
import java.util.stream.Stream;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Prevention effects (CR 615) for damage to a player that aren't {@code PreventDamageEffect}s (whose options
 * {@link DamagePreventionRules} makes): protection and the Cleric-counting "you may prevent"; and the replacements that
 * watch the next damage a chosen source deals.
 */
@Component
class PlayerDamagePreventions extends PlayerDamageCandidateSource
        implements DamagePreventionRules.PreventableDamage<PlayerDamageContext> {

    private static final ReplacementOption.Kind PREVENTION = ReplacementOption.Kind.PREVENTION;

    private final DamagePreventionService prevention;
    private final DamageMatcher damageMatcher;
    private final ObjectProvider<DamageSupport> damageSupport;
    private final List<Rule<PlayerDamageContext>> rules;

    PlayerDamagePreventions(GameQueryService gameQueryService, GameLogService gameLogService,
                            DamagePreventionService prevention, DamagePreventions preventions, PreventionRiders riders,
                            DamageMatcher damageMatcher,
                            ObjectProvider<DamageSupport> damageSupport) {
        super(gameQueryService, gameLogService);
        this.prevention = prevention;
        this.damageMatcher = damageMatcher;
        this.damageSupport = damageSupport;
        List<Rule<PlayerDamageContext>> all = new ArrayList<>(List.of(
                pure("Flying", PREVENTION,
                        ctx -> preventable(ctx)
                                && gameQueryService.playerHasFlying(ctx.gameData(), ctx.playerId())
                                && gameQueryService.isDamageSourceCreature(ctx.gameData(), ctx.entry(), ctx.sourcePermanent())
                                && !gameQueryService.sourceHasKeyword(
                                ctx.gameData(), ctx.entry(), ctx.sourcePermanent(), Keyword.FLYING),
                        ctx -> GameText.plain("Flying prevents the damage"),
                        PlayerDamageCandidateSource::prevented,
                        (ctx, result) -> {
                            gameLogService.append(ctx.gameData(), GameLog.cardThen(ctx.source(),
                                    "'s damage to " + ctx.playerName() + " is prevented by flying."));
                            return null;
                        }),
                pure("PlayerProtection", PREVENTION,
                        ctx -> preventable(ctx) && protection(ctx) != null,
                        ctx -> GameText.plain("Protection from " + protection(ctx)),
                        PlayerDamageCandidateSource::prevented, this::logPrevented),
                new Rule<PlayerDamageContext>("EyeForAnEye", ReplacementOption.Kind.REPLACEMENT, false,
                        // Which of several for the same source's damage applies first makes no difference.
                        ctx -> eyesForAnEye(ctx).limit(1).map(eye -> eye.id().toString()).toList(),
                        (ctx, instance) -> named("Eye for an Eye: ", ctx.sourceName(),
                                "'s controller is dealt that much damage too"),
                        (ctx, instance) -> ctx.event(), this::reflectForEye),
                nextDamageDoubledRule(this, damageMatcher),
                pure("ControllerAndCreaturesPerSource", PREVENTION,
                        ctx -> preventable(ctx) && controllerAndCreaturesPrevented(ctx) > 0,
                        ctx -> GameText.plain("Prevent " + controllerAndCreaturesPrevented(ctx) + " of the damage"),
                        ctx -> ctx.event().withAmount(ctx.amount() - controllerAndCreaturesPrevented(ctx)),
                        PlayerDamageCandidateSource::noLog),
                new Rule<PlayerDamageContext>("ClericPrevention", PREVENTION, false,
                        ctx -> !prevention.clericPreventionSources(ctx.gameData()).isEmpty() && preventable(ctx)
                                ? ONCE : List.of(),
                        (ctx, instance) -> GameText.plain("Let Clerics prevent some of the damage"),
                        (ctx, instance) -> ctx.event(),
                        (ctx, instance) -> prevention.queueClericPreventionChoice(ctx.gameData(), ctx.entry(),
                                ctx.playerId(), ctx.amount(), ctx.combat(),
                                prevention.clericPreventionSources(ctx.gameData()))
                                ? new ApplyResult.Suspended<>(ctx.event())
                                : new ApplyResult.Applied<>(ctx.event()))));
        all.addAll(new DamagePreventionRules<>(this, this, preventions, riders).rules("you"));
        this.rules = List.copyOf(all);
    }

    @Override
    protected List<Rule<PlayerDamageContext>> rules() {
        return rules;
    }

    /**
     * The quality of the damage source the damaged player has protection from, or {@code null} (CR 702.16e): the
     * source's colors for damage purposes (after Ghostly Flame), its controller, card type and name.
     */
    private String protection(PlayerDamageContext ctx) {
        return gameQueryService.playerProtectionFrom(ctx.gameData(), ctx.playerId(),
                new GameQueryService.ProtectionSource(ctx.source(), ctx.sourcePermanent(), ctx.sourceControllerId(),
                        ctx.damageSourceColors()));
    }

    @Override
    public DamageMatcher.Damage damage(PlayerDamageContext ctx) {
        return new DamageMatcher.Damage(ctx.playerId(), null, null, ctx.entry(), ctx.source(), ctx.sourcePermanent(),
                ctx.sourceControllerId(), ctx.combat(), ctx.event().explicitSource() == null, ctx.damageSourceColors());
    }

    @Override
    public boolean canBePrevented(PlayerDamageContext ctx) {
        return preventable(ctx) && (ctx.sourcePermanent() == null || !gameQueryService.damageCantBePreventedFromSource(
                ctx.gameData(), ctx.sourcePermanent(), ctx.combat()));
    }

    private boolean preventable(PlayerDamageContext ctx) {
        return gameQueryService.isDamagePreventable(ctx.gameData(), ctx.combat());
    }

    private Rule<PlayerDamageContext> preventAll(String family, String label, Predicate<PlayerDamageContext> applies) {
        return pure(family, PREVENTION, applies, ctx -> GameText.plain(label), PlayerDamageCandidateSource::prevented,
                this::logPrevented);
    }

    /** The Eyes for an Eye waiting for damage this source would deal this player. */
    private Stream<FloatingContinuousEffect> eyesForAnEye(PlayerDamageContext ctx) {
        return ctx.gameData().shieldEffects(EyeForAnEyeShield.class).stream().filter(waiting -> {
            var eye = (EyeForAnEyeShield) waiting.effect();
            return eye.protectedPlayerId().equals(ctx.playerId())
                    && damageMatcher.isDealtBy(ctx.gameData(), damage(ctx), eye.sourceId());
        });
    }

    private ApplyResult<DamageEvent> reflectForEye(PlayerDamageContext ctx, String instance) {
        FloatingContinuousEffect waiting = eyesForAnEye(ctx).filter(eye -> eye.id().toString().equals(instance))
                .findFirst().orElseThrow();
        var eye = (EyeForAnEyeShield) waiting.effect();
        ctx.gameData().endFloatingEffect(waiting);
        UUID sourceControllerId = ctx.sourceControllerId() != null ? ctx.sourceControllerId() : eye.sourceControllerId();
        if (sourceControllerId != null) {
            ctx.gameData().pendingEyeForAnEyeReflections.add(new EyeForAnEyeReflection(sourceControllerId, ctx.amount(),
                    eye.eyeCard(), eye.eyeControllerId()));
        }
        return new ApplyResult.Applied<>(ctx.event());
    }

    private int controllerAndCreaturesPrevented(PlayerDamageContext ctx) {
        return prevention.controllerAndCreaturesPerSourcePrevention(
                ctx.gameData(), ctx.playerId(), ctx.amount(), ctx.combat(), ctx.sourcePermanent(), null);
    }
}
