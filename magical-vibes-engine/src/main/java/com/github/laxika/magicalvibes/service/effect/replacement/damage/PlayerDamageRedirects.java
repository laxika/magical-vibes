package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.DamagePreventionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Redirection effects (CR 614.9) for damage to a player: the {@code RedirectDamageEffect}s in force and the permanents
 * that absorb their controller's damage (Palisade Giant, Pariah). What they move is dealt to its new recipient at once,
 * whose own effects then apply to it (CR 616.2) while effects already applied stay spent (CR 614.5).
 */
@Component
class PlayerDamageRedirects extends PlayerDamageCandidateSource {

    private static final ReplacementOption.Kind REDIRECT = ReplacementOption.Kind.REDIRECT;

    private final DamagePreventionService prevention;
    private final List<Rule<PlayerDamageContext>> rules;

    PlayerDamageRedirects(GameQueryService gameQueryService, GameLogService gameLogService,
                          DamagePreventionService prevention, DamageModifications modifications,
                          ObjectProvider<DamageSupport> damageSupport) {
        super(gameQueryService, gameLogService);
        this.prevention = prevention;
        DamageRedirectionRules<PlayerDamageContext> redirections =
                new DamageRedirectionRules<>(prevention, modifications, gameQueryService, damageSupport);
        List<Rule<PlayerDamageContext>> all = new ArrayList<>(redirections.rules());
        all.add(
                new Rule<PlayerDamageContext>(RedirectedDamageRules.PERMANENT_ABSORBS_DAMAGE, REDIRECT, false,
                        ctx -> absorbers(ctx).stream().map(permanent -> permanent.getId().toString()).toList(),
                        (ctx, instance) -> GameText.builder().append(absorberName(ctx, instance))
                                .text(": deal the damage to it instead").build(),
                        (ctx, instance) -> ctx.event(),
                        (ctx, instance) -> new ApplyResult.Applied<>(redirections.redirect(ctx, ctx.amount(),
                                UUID.fromString(instance)))));
        this.rules = List.copyOf(all);
    }

    /** The permanents that would be dealt this damage instead of the player (Palisade Giant, Royal Guard). */
    private List<Permanent> absorbers(PlayerDamageContext ctx) {
        return prevention.playerDamageAbsorbers(ctx.gameData(), ctx.playerId(), ctx.entry(), ctx.source(),
                ctx.entry().getSourcePermanentId(), ctx.combat());
    }

    /**
     * An absorber in its option label. Absorbers that read the same to the chooser are numbered apart when the prompt
     * is rendered for them, and the option is answered by its key.
     */
    private GameText absorberName(PlayerDamageContext ctx, String instance) {
        Permanent absorber = gameQueryService.findPermanentById(ctx.gameData(), UUID.fromString(instance));
        return absorber == null ? GameText.plain("A permanent") : GameText.of(ctx.ref(absorber));
    }

    @Override
    protected List<Rule<PlayerDamageContext>> rules() {
        return rules;
    }
}
