package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource.ApplyResult;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** The {@link PreventDamageEffect}s in force as options of a damage pool, for players and permanents alike. */
class DamagePreventionRules<C extends DamageCandidateSource.DamageContext> {

    private final DamageCandidateSource<C> source;
    private final Predicate<C> canBePrevented;
    private final DamageModifications modifications;
    private final PreventionRiders riders;

    /** @param canBePrevented whether nothing stops the damage from being prevented (CR 615.12) */
    DamagePreventionRules(DamageCandidateSource<C> source, Predicate<C> canBePrevented,
                          DamageModifications modifications, PreventionRiders riders) {
        this.source = source;
        this.canBePrevented = canBePrevented;
        this.modifications = modifications;
        this.riders = riders;
    }

    /**
     * The {@link PreventDamageEffect}s in force, static or resolved. Every one that only prevents all the damage is one
     * option together with the others like it, since nothing is left to choose between them. One that prevents part of
     * each source's damage, is used up, or does something else too is an option of its own, so a second one still applies
     * once a multiplier raised what the first left (CR 616.1f).
     *
     * @param recipient how the options name the recipient ("it", "you")
     */
    List<DamageCandidateSource.Rule<C>> rules(String recipient) {
        ReplacementOption.Kind prevention = ReplacementOption.Kind.PREVENTION;
        List<DamageCandidateSource.Rule<C>> rules = new ArrayList<>(List.of(
                allPreventedRule("Prevention", "Prevent the damage to " + recipient,
                        found -> preventsAll(found) && found.effect().damage().coversAnySource()).whole(),
                allPreventedRule("SourcePrevention", "Prevent the damage from this source to " + recipient,
                        found -> preventsAll(found) && !found.effect().damage().coversAnySource()),
                new DamageCandidateSource.Rule<C>(RedirectedDamageRules.PARTIAL_PREVENTION, prevention, true,
                        ctx -> instances(ctx, DamagePreventionRules::preventsPart),
                        (ctx, instance) -> partialLabel(find(ctx, instance)),
                        (ctx, instance) -> ctx.event().withAmount(ctx.amount() - find(ctx, instance).amount()),
                        (ctx, instance) -> {
                            int prevented = find(ctx, instance).amount();
                            source.logPartPrevented(ctx, prevented);
                            return new ApplyResult.Applied<>(ctx.event().withAmount(ctx.amount() - prevented));
                        }),
                effectRule("UsedUpPrevention", found -> isShield(found) && isAboutTheWhole(found)).whole(),
                effectRule("SourceUsedUpPrevention", found -> isShield(found) && !isAboutTheWhole(found)
                        && found.effect().damage().sourceId() == null).eachSourceOffered(),
                effectRule("ChosenSourceUsedUpPrevention", found -> isShield(found)
                        && found.effect().damage().sourceId() != null),
                effectRule("PreventionWithRider", found -> doesMore(found, false) && isAboutTheWhole(found)).whole(),
                effectRule("SourcePreventionWithRider", found -> doesMore(found, false) && !isAboutTheWhole(found)),
                effectRule("PreventionAndMore", found -> doesMore(found, true) && isAboutTheWhole(found))
                        .wholeIncludingUnpreventable(),
                effectRule("SourcePreventionAndMore", found -> doesMore(found, true) && !isAboutTheWhole(found))));
        return List.copyOf(rules);
    }

    private DamageCandidateSource.Rule<C> allPreventedRule(String family, String label,
                                                           Predicate<DamageModifications.Applicable<PreventDamageEffect>> which) {
        return new DamageCandidateSource.Rule<C>(family, ReplacementOption.Kind.PREVENTION, true,
                ctx -> canBePrevented.test(ctx) && inForce(ctx).stream().anyMatch(which)
                        ? DamageCandidateSource.ONCE : List.of(),
                (ctx, instance) -> GameText.plain(label),
                (ctx, instance) -> DamageCandidateSource.prevented(ctx),
                (ctx, instance) -> {
                    source.logPrevented(ctx);
                    return new ApplyResult.Applied<>(DamageCandidateSource.prevented(ctx));
                });
    }

    /**
     * The effects matching {@code which} that change more than the damage: they are used up by it, or do something else
     * too, for the damage they prevent or for all of "that damage".
     */
    private DamageCandidateSource.Rule<C> effectRule(String family, Predicate<DamageModifications.Applicable<PreventDamageEffect>> which) {
        return new DamageCandidateSource.Rule<C>(family, ReplacementOption.Kind.PREVENTION, false,
                ctx -> instances(inForce(ctx), found -> which.test(found)
                        && !RedirectedDamageRules.isAppliedHere(ctx.event(), family, found.instance())
                        && (doesMore(found, true) || canBePrevented.test(ctx))
                        && !(found.effect().amount() instanceof PreventedAmount.NextTime
                        && RedirectedDamageRules.isApplied(ctx.event(), family, found.instance()))),
                (ctx, instance) -> effectLabel(ctx, find(ctx, instance)),
                (ctx, instance) -> ctx.event(),
                (ctx, instance) -> {
                    DamageModifications.Applicable<PreventDamageEffect> found = find(ctx, instance);
                    int prevented = canBePrevented.test(ctx)
                            ? Math.min(found.amount(), ctx.event().preventableAmount()) : 0;
                    modifications.use(ctx.gameData(), found, ctx.damage(), prevented);
                    PreventionRider rider = found.effect().rider();
                    if (rider != null) {
                        riders.prevented(ctx.gameData(), modifications.rider(ctx.gameData(), found, ctx.damage(),
                                rider.evenIfNotPrevented() ? found.amount() : prevented), ctx.combat());
                    }
                    if (prevented >= ctx.amount()) {
                        source.logPrevented(ctx);
                    } else if (prevented > 0) {
                        source.logPartPrevented(ctx, prevented);
                    }
                    return new ApplyResult.Applied<>(ctx.event().withAmount(ctx.amount() - prevented));
                });
    }

    private static boolean preventsAll(DamageModifications.Applicable<PreventDamageEffect> found) {
        return found.effect().rider() == null && found.effect().amount() instanceof PreventedAmount.All;
    }

    private static boolean preventsPart(DamageModifications.Applicable<PreventDamageEffect> found) {
        return found.effect().rider() == null && !found.effect().isUsedUp()
                && !(found.effect().amount() instanceof PreventedAmount.All);
    }

    private static boolean isShield(DamageModifications.Applicable<PreventDamageEffect> found) {
        return found.effect().isUsedUp() && !doesMore(found, true);
    }

    private static boolean doesMore(DamageModifications.Applicable<PreventDamageEffect> found, boolean evenIfNotPrevented) {
        PreventionRider rider = found.effect().rider();
        return rider != null && rider.evenIfNotPrevented() == evenIfNotPrevented
                && (evenIfNotPrevented || !found.effect().isUsedUp());
    }

    /** Whether it applies to all the damage the recipient is dealt at once rather than to each source's. */
    private static boolean isAboutTheWhole(DamageModifications.Applicable<PreventDamageEffect> found) {
        PreventionRider rider = found.effect().rider();
        PreventedAmount amount = found.effect().amount();
        return found.effect().damage().coversAnySource()
                && (amount instanceof PreventedAmount.All || amount instanceof PreventedAmount.Next
                || amount instanceof PreventedAmount.OfTheWhole)
                && (rider == null || rider.each() != PreventionRider.Each.SOURCE && rider.sources() == null);
    }

    private List<DamageModifications.Applicable<PreventDamageEffect>> inForce(C ctx) {
        return ctx.preventions().get(() -> DamageModifications.withoutOthersOfThisTime(ctx.gameData(),
                modifications.applicable(ctx.gameData(), PreventDamageEffect.class, ctx.damage(), ctx.amount())));
    }

    private List<String> instances(C ctx, Predicate<DamageModifications.Applicable<PreventDamageEffect>> which) {
        return canBePrevented.test(ctx) ? instances(inForce(ctx), which) : List.of();
    }

    /** The matching effects, one for several interchangeable ones: which of those applies first makes no difference. */
    private static List<String> instances(List<DamageModifications.Applicable<PreventDamageEffect>> inForce,
                                          Predicate<DamageModifications.Applicable<PreventDamageEffect>> which) {
        List<DamageModifications.Applicable<PreventDamageEffect>> offered = new ArrayList<>();
        for (DamageModifications.Applicable<PreventDamageEffect> found : inForce) {
            if (which.test(found) && offered.stream().noneMatch(found::interchangeableWith)) {
                offered.add(found);
            }
        }
        return offered.stream().map(DamageModifications.Applicable::instance).toList();
    }

    private DamageModifications.Applicable<PreventDamageEffect> find(C ctx, String instance) {
        return inForce(ctx).stream().filter(found -> found.instance().equals(instance)).findFirst().orElseThrow();
    }

    private GameText effectLabel(C ctx, DamageModifications.Applicable<PreventDamageEffect> found) {
        PreventionRider rider = found.effect().rider();
        String more = "";
        if (rider != null) {
            more = switch (rider.effects().getFirst()) {
                case GainLifeEffect ignored -> "; " + ctx.gameData().playerIdToName.get(found.controllerId())
                        + " gains that much life";
                case PutCountersEffect ignored -> " and put that many counters on it";
                default -> " and more";
            };
        }
        String what = switch (found.effect().amount()) {
            case PreventedAmount.Next ignored -> "Prevent the next " + found.effect().left() + " damage";
            case PreventedAmount.NextTime next -> next.ofIt() instanceof PreventedAmount.All
                    ? "Prevent the damage this one time" : "Prevent " + found.amount() + " of the damage this one time";
            case PreventedAmount.All ignored -> "Prevent the damage";
            default -> "Prevent " + found.amount() + " of the damage";
        };
        return sourcedLabel(what + more, found);
    }

    private static GameText partialLabel(DamageModifications.Applicable<PreventDamageEffect> prevention) {
        String prevented = switch (prevention.effect().amount()) {
            case PreventedAmount.AllBut allBut -> "all but " + allBut.left() + " of";
            case PreventedAmount.HalfRoundedUp ignored -> "half";
            default -> prevention.amount() + " of";
        };
        return sourcedLabel("Prevent " + prevented + " the damage", prevention);
    }

    private static GameText sourcedLabel(String what, DamageModifications.Applicable<PreventDamageEffect> prevention) {
        return GameText.builder().text(what + " (").append(prevention.sourceName()).text(")").build();
    }
}
