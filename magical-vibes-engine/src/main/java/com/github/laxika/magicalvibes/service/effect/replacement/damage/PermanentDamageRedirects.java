package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import java.util.Set;
import com.github.laxika.magicalvibes.model.effect.RedirectAllCreatureDamageToControllerEffect;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.DamagePreventionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.CombatDamageService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Redirection effects (CR 614.9) for damage to a permanent: the {@code RedirectDamageEffect}s in force, the permanents
 * that absorb their controller's permanents' damage (Palisade Giant), the "have it dealt to you instead" choice (Blood
 * of the Martyr) and Treacherous Link. Damage that can't be redirected skips all of them. What they move is dealt to
 * its new recipient at once, which the new recipient's own effects apply to (CR 616.2).
 */
@Component
class PermanentDamageRedirects extends PermanentDamageCandidateSource {

    private static final ReplacementOption.Kind REDIRECT = ReplacementOption.Kind.REDIRECT;

    private final DamagePreventionService prevention;
    private final ObjectProvider<DamageSupport> damageSupport;
    private final ObjectProvider<CombatDamageService> combatDamageService;
    private final DamageRedirectionRules<PermanentDamageContext> redirections;
    private final List<Rule<PermanentDamageContext>> rules;

    PermanentDamageRedirects(GameQueryService gameQueryService, GameLogService gameLogService,
                             DamagePreventionService prevention, DamageModifications modifications,
                             ObjectProvider<DamageSupport> damageSupport,
                             ObjectProvider<CombatDamageService> combatDamageService) {
        super(gameQueryService, gameLogService);
        this.prevention = prevention;
        this.damageSupport = damageSupport;
        this.combatDamageService = combatDamageService;
        this.redirections = new DamageRedirectionRules<>(prevention, modifications, gameQueryService, damageSupport);
        List<Rule<PermanentDamageContext>> all = new ArrayList<>(redirections.rules());
        all.addAll(List.of(
                new Rule<PermanentDamageContext>(RedirectedDamageRules.PERMANENT_ABSORBS_DAMAGE, REDIRECT, false,
                        ctx -> DamageRedirectionRules.isRedirectable(ctx)
                                ? prevention.staticPermanentDamageRedirectSources(ctx.gameData(),
                                ctx.targetControllerId(), ctx.target().getId()).stream()
                                .map(permanent -> permanent.getId().toString()).toList()
                                : List.of(),
                        (ctx, instance) -> named("", ctx.ref(absorber(ctx, instance)), ": deal the damage to it instead"),
                        (ctx, instance) -> ctx.event(),
                        (ctx, instance) -> new ApplyResult.Applied<>(redirections.redirect(ctx, ctx.amount(),
                                UUID.fromString(instance)))),
                new Rule<PermanentDamageContext>("AllCreatureDamageRedirectChoice", REDIRECT, false,
                        ctx -> DamageRedirectionRules.isRedirectable(ctx)
                                && !allCreatureRedirectControllers(ctx).isEmpty() ? ONCE : List.of(),
                        (ctx, instance) -> GameText.plain("Let a player have the damage dealt to them instead"),
                        (ctx, instance) -> ctx.event(),
                        (ctx, instance) -> {
                            if (ctx.combat()) {
                                combatDamageService.getObject().queueCombatCreatureRedirectChoice(ctx.gameData(),
                                        ctx.damageSource(), ctx.target(), ctx.amount(), allCreatureRedirectControllers(ctx));
                                return new ApplyResult.Suspended<>(ctx.event());
                            }
                            damageSupport.getObject().queueCreatureDamageRedirectChoice(ctx.gameData(), ctx.entry(),
                                    ctx.target().getId(), ctx.amount(), allCreatureRedirectControllers(ctx));
                            return new ApplyResult.Applied<>(prevented(ctx));
                        }).wholeInCombat(),
                new Rule<PermanentDamageContext>("EnchantedCreatureRedirectToController", REDIRECT, false,
                        ctx -> DamageRedirectionRules.isRedirectable(ctx)
                                && prevention.hasEnchantedCreatureDamageRedirectToController(ctx.gameData(), ctx.target())
                                ? List.of(ctx.target().getId().toString()) : List.of(),
                        (ctx, instance) -> GameText.plain("Its controller is dealt the damage instead"),
                        (ctx, instance) -> ctx.event(),
                        (ctx, instance) -> new ApplyResult.Applied<>(redirections.redirect(ctx, ctx.amount(),
                                ctx.targetControllerId())))));
        this.rules = List.copyOf(all);
    }

    @Override
    protected List<Rule<PermanentDamageContext>> rules() {
        return rules;
    }

    private List<UUID> allCreatureRedirectControllers(PermanentDamageContext ctx) {
        if (ctx.gameData().resolvingDeclinedAllCreatureDamageRedirect
                || !ctx.gameData().hasShields(RedirectAllCreatureDamageToControllerEffect.class)) {
            return List.of();
        }
        Set<UUID> redirecting = ctx.gameData().playersWithFloatingEffect(
                RedirectAllCreatureDamageToControllerEffect.class);
        return ctx.gameData().orderedPlayerIds.stream().filter(redirecting::contains).toList();
    }

    private Permanent absorber(PermanentDamageContext ctx, String instance) {
        return gameQueryService.findPermanentById(ctx.gameData(), UUID.fromString(instance));
    }
}
