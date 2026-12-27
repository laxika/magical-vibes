package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.DamagePreventionService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource.ApplyResult;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The {@link RedirectDamageEffect}s in force as options of a damage pool, for players and permanents alike, and the
 * redirection itself (CR 614.9): what it moves is dealt to its new recipient, whose own effects then apply to it.
 */
class DamageRedirectionRules<C extends DamageCandidateSource.DamageContext> {

    private final DamagePreventionService prevention;
    private final DamageModifications modifications;
    private final GameQueryService gameQueryService;
    private final ObjectProvider<DamageSupport> damageSupport;

    DamageRedirectionRules(DamagePreventionService prevention, DamageModifications modifications,
                           GameQueryService gameQueryService, ObjectProvider<DamageSupport> damageSupport) {
        this.prevention = prevention;
        this.modifications = modifications;
        this.gameQueryService = gameQueryService;
        this.damageSupport = damageSupport;
    }

    /** The effects about all the damage the recipient is dealt at once, and the ones about one source's. */
    List<DamageCandidateSource.Rule<C>> rules() {
        return List.of(rule(RedirectedDamageRules.REDIRECTION, true).whole(),
                rule(RedirectedDamageRules.SOURCE_REDIRECTION, false));
    }

    private DamageCandidateSource.Rule<C> rule(String family, boolean aboutTheWhole) {
        return new DamageCandidateSource.Rule<C>(family, ReplacementOption.Kind.REDIRECT, false,
                ctx -> instances(ctx, family, aboutTheWhole),
                (ctx, instance) -> label(ctx, find(ctx, instance)),
                (ctx, instance) -> ctx.event(),
                (ctx, instance) -> new ApplyResult.Applied<>(apply(ctx, find(ctx, instance))));
    }

    /** Whether nothing stops the damage from being redirected. */
    static boolean isRedirectable(DamageCandidateSource.DamageContext ctx) {
        DamageEvent event = ctx.event();
        return !event.cantBeRedirected() && (!event.toPermanent()
                || !ctx.gameData().damageCantBePreventedOrRedirected(event.recipientPermanentId()));
    }

    /** This damage once {@code amount} of it is dealt to {@code destinationId} instead. */
    DamageEvent redirect(C ctx, int amount, UUID destinationId) {
        DamageEvent event = ctx.event();
        if (amount < event.amount() && event.hasSeveralSources(true)) {
            return event.withRedirectionToDivide(amount, destinationId);
        }
        damageSupport.getObject().redirect(ctx.gameData(), event.withAmount(amount), destinationId);
        return event.withAmount(event.amount() - amount);
    }

    private DamageEvent apply(C ctx, DamageModifications.Applicable<RedirectDamageEffect> found) {
        modifications.use(ctx.gameData(), found, ctx.damage(), found.amount());
        UUID destinationId = destinationId(ctx, found.effect());
        return isRecipient(ctx, destinationId) ? ctx.event() : redirect(ctx, found.amount(), destinationId);
    }

    private List<String> instances(C ctx, String family, boolean aboutTheWhole) {
        List<DamageModifications.Applicable<RedirectDamageEffect>> inForce = inForce(ctx);
        if (inForce.isEmpty() || !isRedirectable(ctx)) {
            return List.of();
        }
        List<DamageModifications.Applicable<RedirectDamageEffect>> left = inForce.stream()
                .filter(found -> isAboutTheWhole(found) == aboutTheWhole
                        && !RedirectedDamageRules.isAppliedHere(ctx.event(), family, found.instance())
                        && prevention.isRedirectDestination(ctx.gameData(), destinationId(ctx, found.effect()))
                        && !isGatheredByAnother(ctx, found)).toList();
        List<DamageModifications.Applicable<RedirectDamageEffect>> offered = new ArrayList<>();
        for (var found : DamageModifications.withoutOthersOfThisTime(ctx.gameData(), left)) {
            if (doesSomething(ctx, found, left) && offered.stream().noneMatch(found::interchangeableWith)) {
                offered.add(found);
            }
        }
        return offered.stream().map(DamageModifications.Applicable::instance).toList();
    }

    /**
     * Whether applying {@code found} changes anything. One that names the recipient itself moves nothing, but the next
     * time is used up, and of several that gather a player's damage it is the choice to leave the damage here.
     */
    private boolean doesSomething(C ctx, DamageModifications.Applicable<RedirectDamageEffect> found,
                                  List<DamageModifications.Applicable<RedirectDamageEffect>> left) {
        return !isRecipient(ctx, destinationId(ctx, found.effect()))
                || found.effect().amount() instanceof PreventedAmount.NextTime
                || found.effect().gathersDamage() && left.stream().anyMatch(other -> other.effect().gathersDamage()
                && Objects.equals(other.controllerId(), found.controllerId())
                && !isRecipient(ctx, destinationId(ctx, other.effect())));
    }

    /**
     * Whether another effect that gathers the same player's damage already sent this damage where it is. All the damage
     * dealt at once goes to one of the chosen permanents, never on to the next (Saving Grace ruling, 2017-07-14).
     */
    private static boolean isGatheredByAnother(DamageCandidateSource.DamageContext ctx,
                                               DamageModifications.Applicable<RedirectDamageEffect> found) {
        return found.effect().gathersDamage() && found.floating() != null
                && ctx.gameData().shieldEffects(RedirectDamageEffect.class).stream()
                .anyMatch(other -> !other.id().equals(found.floating().id())
                        && ((RedirectDamageEffect) other.effect()).gathersDamage()
                        && Objects.equals(other.controllerId(), found.controllerId())
                        && ctx.event().appliedKeys().stream().anyMatch(
                                key -> key.startsWith(RedirectedDamageRules.REDIRECTION + ":" + other.id())));
    }

    private static boolean isAboutTheWhole(DamageModifications.Applicable<RedirectDamageEffect> found) {
        return found.effect().damage().coversAnySource() && !found.effect().isToItsController();
    }

    private static UUID destinationId(DamageCandidateSource.DamageContext ctx, RedirectDamageEffect effect) {
        return effect.isToItsController() ? ctx.damage().sourceControllerId() : effect.destinationId();
    }

    private static boolean isRecipient(DamageCandidateSource.DamageContext ctx, UUID id) {
        DamageEvent event = ctx.event();
        return id.equals(event.toPermanent() ? event.recipientPermanentId() : event.recipientPlayerId());
    }

    private List<DamageModifications.Applicable<RedirectDamageEffect>> inForce(C ctx) {
        return ctx.redirections().get(() -> modifications.applicable(ctx.gameData(), RedirectDamageEffect.class,
                ctx.damage(), ctx.amount()));
    }

    private DamageModifications.Applicable<RedirectDamageEffect> find(C ctx, String instance) {
        return inForce(ctx).stream().filter(found -> found.instance().equals(instance)).findFirst().orElseThrow();
    }

    private GameText label(C ctx, DamageModifications.Applicable<RedirectDamageEffect> found) {
        UUID destinationId = destinationId(ctx, found.effect());
        boolean stays = isRecipient(ctx, destinationId);
        String what = switch (found.effect().amount()) {
            case PreventedAmount.Next ignored -> "Redirect the next " + found.effect().left() + " damage to ";
            case PreventedAmount.All ignored when stays -> "Keep the damage on ";
            default -> "Redirect the damage to ";
        };
        return GameText.builder().text(what).append(name(ctx.gameData(), ctx, destinationId))
                .text(found.effect().amount() instanceof PreventedAmount.NextTime ? " this one time" : "").build();
    }

    private GameText name(GameData gameData, C ctx, UUID destinationId) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, destinationId);
        return permanent != null ? GameText.of(ctx.ref(permanent))
                : GameText.plain(gameData.playerIdToName.get(destinationId));
    }
}
