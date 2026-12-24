package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource.ApplyResult;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** The {@link PreventDamageEffect}s in force as options of a damage pool, for players and permanents alike. */
class DamagePreventionRules<C extends DamageCandidateSource.DamageContext> {

    /** What the rules ask and do about the damage of one kind of recipient. */
    interface PreventableDamage<C> {

        /** The preventions in force about the damage, whether or not it can be prevented. */
        List<DamagePreventions.Applicable> inForce(C ctx);

        /** Whether nothing stops the damage from being prevented (CR 615.12). */
        boolean canBePrevented(C ctx);

        /** Has {@code prevention}'s controller gain life for the damage it prevents, once for all of it (CR 615.5). */
        void gainLifeForPrevented(C ctx, DamagePreventions.Applicable prevention);

        /** Puts {@code count} +1/+1 counters on the permanent the damage would be dealt to. */
        void putPlusOneCounters(C ctx, int count);
    }

    private final DamageCandidateSource<C> source;
    private final PreventableDamage<C> damage;

    DamagePreventionRules(DamageCandidateSource<C> source, PreventableDamage<C> damage) {
        this.source = source;
        this.damage = damage;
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
                        (ctx, instance) -> ctx.event().withAmount(ctx.amount() - find(ctx, instance).prevented()),
                        (ctx, instance) -> {
                            int prevented = find(ctx, instance).prevented();
                            source.logPartPrevented(ctx, prevented);
                            return new ApplyResult.Applied<>(ctx.event().withAmount(ctx.amount() - prevented));
                        }),
                new DamageCandidateSource.Rule<C>("NextTimePrevention", prevention, false,
                        ctx -> instances(ctx, found -> found.effect().amount() instanceof PreventedAmount.NextTime),
                        (ctx, instance) -> sourcedLabel("Prevent the damage this one time", find(ctx, instance)),
                        (ctx, instance) -> DamageCandidateSource.prevented(ctx),
                        (ctx, instance) -> {
                            ctx.gameData().endFloatingEffect(find(ctx, instance).floating());
                            source.logPrevented(ctx);
                            return new ApplyResult.Applied<>(DamageCandidateSource.prevented(ctx));
                        }).eachSourceOffered(),
                riderRule("PreventionWithRider", found -> found.effect().damage().coversAnySource()).whole(),
                riderRule("SourcePreventionWithRider", found -> !found.effect().damage().coversAnySource()),
                new DamageCandidateSource.Rule<C>("PreventionAndCounters", prevention, false,
                        ctx -> instances(damage.inForce(ctx), found ->
                                found.effect().rider() == PreventionRider.THAT_MANY_PLUS_ONE_COUNTERS),
                        (ctx, instance) -> sourcedLabel("Prevent the damage and put that many +1/+1 counters on it",
                                find(ctx, instance)),
                        (ctx, instance) -> ctx.event(),
                        (ctx, instance) -> {
                            int preventable = damage.canBePrevented(ctx) ? ctx.event().preventableAmount() : 0;
                            damage.putPlusOneCounters(ctx, ctx.amount());
                            return new ApplyResult.Applied<>(ctx.event().withAmount(ctx.amount() - preventable));
                        }).wholeIncludingUnpreventable()));
        return List.copyOf(rules);
    }

    private DamageCandidateSource.Rule<C> allPreventedRule(String family, String label,
                                                           Predicate<DamagePreventions.Applicable> which) {
        return new DamageCandidateSource.Rule<C>(family, ReplacementOption.Kind.PREVENTION, true,
                ctx -> damage.canBePrevented(ctx) && damage.inForce(ctx).stream().anyMatch(which)
                        ? DamageCandidateSource.ONCE : List.of(),
                (ctx, instance) -> GameText.plain(label),
                (ctx, instance) -> DamageCandidateSource.prevented(ctx),
                (ctx, instance) -> {
                    source.logPrevented(ctx);
                    return new ApplyResult.Applied<>(DamageCandidateSource.prevented(ctx));
                });
    }

    /** "Prevent that damage. [Something] for each 1 damage prevented this way." */
    private DamageCandidateSource.Rule<C> riderRule(String family, Predicate<DamagePreventions.Applicable> which) {
        return new DamageCandidateSource.Rule<C>(family, ReplacementOption.Kind.PREVENTION, false,
                ctx -> instances(ctx, found -> which.test(found) && doesMoreForPreventedDamage(found)),
                (ctx, instance) -> {
                    DamagePreventions.Applicable found = find(ctx, instance);
                    return sourcedLabel(found.effect().rider() == PreventionRider.YOU_GAIN_LIFE
                            ? "Prevent the damage; " + ctx.gameData().playerIdToName.get(found.controllerId())
                            + " gains that much life"
                            : "Prevent the damage and put a +1/+1 counter on it for each 1 prevented", found);
                },
                (ctx, instance) -> ctx.event(),
                (ctx, instance) -> {
                    DamagePreventions.Applicable found = find(ctx, instance);
                    if (found.effect().rider() == PreventionRider.YOU_GAIN_LIFE) {
                        damage.gainLifeForPrevented(ctx, found);
                    } else {
                        damage.putPlusOneCounters(ctx, ctx.amount());
                    }
                    source.logPrevented(ctx);
                    return new ApplyResult.Applied<>(DamageCandidateSource.prevented(ctx));
                });
    }

    private static boolean preventsAll(DamagePreventions.Applicable found) {
        return found.effect().rider() == null && found.effect().amount() instanceof PreventedAmount.All;
    }

    private static boolean preventsPart(DamagePreventions.Applicable found) {
        return !(found.effect().amount() instanceof PreventedAmount.All
                || found.effect().amount() instanceof PreventedAmount.NextTime);
    }

    private static boolean doesMoreForPreventedDamage(DamagePreventions.Applicable found) {
        PreventionRider rider = found.effect().rider();
        return rider != null && rider != PreventionRider.THAT_MANY_PLUS_ONE_COUNTERS;
    }

    private List<String> instances(C ctx, Predicate<DamagePreventions.Applicable> which) {
        return damage.canBePrevented(ctx) ? instances(damage.inForce(ctx), which) : List.of();
    }

    /** The matching effects, one for several interchangeable ones: which of those applies first makes no difference. */
    private static List<String> instances(List<DamagePreventions.Applicable> inForce,
                                          Predicate<DamagePreventions.Applicable> which) {
        List<DamagePreventions.Applicable> offered = new ArrayList<>();
        for (DamagePreventions.Applicable found : inForce) {
            if (which.test(found) && offered.stream().noneMatch(found::interchangeableWith)) {
                offered.add(found);
            }
        }
        return offered.stream().map(DamagePreventions.Applicable::instance).toList();
    }

    private DamagePreventions.Applicable find(C ctx, String instance) {
        return damage.inForce(ctx).stream().filter(found -> found.instance().equals(instance)).findFirst().orElseThrow();
    }

    private static GameText partialLabel(DamagePreventions.Applicable prevention) {
        String prevented = switch (prevention.effect().amount()) {
            case PreventedAmount.AllBut allBut -> "all but " + allBut.left() + " of";
            case PreventedAmount.HalfRoundedUp ignored -> "half";
            default -> prevention.prevented() + " of";
        };
        return sourcedLabel("Prevent " + prevented + " the damage", prevention);
    }

    private static GameText sourcedLabel(String what, DamagePreventions.Applicable prevention) {
        return GameText.builder().text(what + " (").append(prevention.sourceName()).text(")").build();
    }
}
