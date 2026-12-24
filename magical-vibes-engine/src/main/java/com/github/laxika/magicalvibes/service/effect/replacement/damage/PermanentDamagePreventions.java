package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.CreatureDamageStep;
import com.github.laxika.magicalvibes.service.DamagePreventionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.CombatDamageService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Prevention effects (CR 615) for damage to a permanent: the source- and spell-based preventions,
 * protection-like color and name effects, the static {@code PreventDamageEffect}s, Swans of Bryn
 * Argoll, Gloom Surgeon, Comeuppance for planeswalkers, Dralnu's sacrifice replacement, and every step of
 * {@link DamagePreventionService#creatureDamageSteps()} (counters, shields, Temper, …). Steps that
 * don't care about the source are asked once about all the combat damage the permanent is dealt.
 */
@Component
class PermanentDamagePreventions extends PermanentDamageCandidateSource
        implements DamagePreventionRules.PreventableDamage<PermanentDamageContext> {

    private static final ReplacementOption.Kind PREVENTION = ReplacementOption.Kind.PREVENTION;

    private final DamagePreventionService prevention;
    private final DamageMatcher damageMatcher;
    private final DamagePreventions preventions;
    private final PreventionRiders riders;
    private final ObjectProvider<DamageSupport> damageSupport;
    private final ObjectProvider<CombatDamageService> combatDamageService;
    private volatile List<Rule<PermanentDamageContext>> rules;

    /** Steps about the source of the damage; every other step is about all the damage the permanent is dealt. */
    private static final Set<String> PER_SOURCE_STEPS = Set.of("CombatDamageToPlusOneCounter",
            "ControllerAndCreaturesPerSource",
            "ControlledCreaturesReduction", "ChosenSourceControlledPermanentRedirectShield");

    /** Preventions whose other instructions also apply to the damage that can't be prevented (CR 615.12). */
    private static final Set<String> STEPS_INCLUDING_UNPREVENTABLE = Set.of("PreventToPlusOneCounters",
            "PreventToMinusOneCounters", "ThatManyCounters", "ShieldCounter",
            "PreventAndRemovePlusOneCounters", "SelfDamageControlChange");

    PermanentDamagePreventions(GameQueryService gameQueryService, GameLogService gameLogService,
                               DamagePreventionService prevention, DamagePreventions preventions, PreventionRiders riders,
                               DamageMatcher damageMatcher,
                               ObjectProvider<DamageSupport> damageSupport,
                               ObjectProvider<CombatDamageService> combatDamageService) {
        super(gameQueryService, gameLogService);
        this.prevention = prevention;
        this.damageMatcher = damageMatcher;
        this.preventions = preventions;
        this.riders = riders;
        this.damageSupport = damageSupport;
        this.combatDamageService = combatDamageService;
    }

    @Override
    protected List<Rule<PermanentDamageContext>> rules() {
        List<Rule<PermanentDamageContext>> built = rules;
        if (built == null) {
            built = buildRules();
            rules = built;
        }
        return built;
    }

    private List<Rule<PermanentDamageContext>> buildRules() {
        List<Rule<PermanentDamageContext>> all = new ArrayList<>();
        all.add(preventAll("Protection", "Prevent the damage (protection)", this::protectionPrevents).wholeInCombat());
        all.add(effect("Dralnu", ReplacementOption.Kind.REPLACEMENT,
                ctx -> damageSupport.getObject().hasDralnuDamageReplacement(ctx.gameData(), ctx.target()),
                ctx -> GameText.plain("Dralnu: sacrifice that many permanents instead"),
                ctx -> {
                    if (ctx.combat()) {
                        combatDamageService.getObject().queueDralnuReplacement(ctx.gameData(), ctx.target(), ctx.amount());
                        return prevented(ctx);
                    }
                    return ctx.event().withAmount(ctx.amount()
                            - damageSupport.getObject().applyDralnuReplacement(ctx.gameData(), ctx.target(), ctx.amount()));
                }).whole());
        all.add(nextDamageDoubledRule(this, damageMatcher));
        all.add(effect("PreventAndSourceControllerDraws", PREVENTION,
                ctx -> !ctx.targetProtectedFromPrevention()
                        && prevention.hasSwansSourceControllerDraw(ctx.gameData(), ctx.target(), ctx.combat()),
                ctx -> GameText.plain("Prevent the damage; the source's controller draws that many cards"),
                ctx -> {
                    prevention.applySwansSourceControllerDraw(ctx.gameData(), ctx.target(), ctx.amount(),
                            ctx.sourceControllerId(), ctx.combat());
                    logPrevented(ctx, null);
                    return prevented(ctx);
                }));
        all.add(effect("PreventCombatDamageAndExile", PREVENTION,
                ctx -> ctx.combat()
                        && prevention.hasPreventCombatDamageToSelfAndExile(ctx.gameData(), ctx.target()),
                ctx -> named("", ctx.ref(ctx.target()), ": prevent the combat damage and exile that many cards"),
                ctx -> {
                    if (!prevention.applyPreventCombatDamageToSelfAndExile(ctx.gameData(), ctx.target(), ctx.amount())
                            || ctx.targetProtectedFromPrevention()) {
                        return ctx.event();
                    }
                    logPrevented(ctx, null);
                    return prevented(ctx);
                }).wholeIncludingUnpreventable());
        all.addAll(new DamagePreventionRules<>(this, this, preventions, riders).rules("it"));
        all.add(effect("PreventCombatDamageAndShuffle", PREVENTION,
                ctx -> ctx.combat() && ctx.damageSource() != null
                        && gameQueryService.shufflesTargetIntoOwnersLibraryAfterCombatDamagePrevention(
                        ctx.gameData(), ctx.damageSource(), ctx.target()),
                ctx -> named("Prevent the damage and shuffle ", ctx.ref(ctx.target()), " into its owner's library"),
                ctx -> {
                    combatDamageService.getObject().queueShuffleAfterCombatDamage(ctx.gameData(), ctx.target());
                    boolean preventable = !ctx.targetProtectedFromPrevention()
                            && gameQueryService.isDamagePreventable(ctx.gameData(), true)
                            && !gameQueryService.damageCantBePreventedFromSource(
                            ctx.gameData(), ctx.damageSource(), true);
                    return preventable ? prevented(ctx) : ctx.event();
                }));
        all.add(preventAll("NamedPlanePrevented", "Prevent damage from the named plane",
                ctx -> !ctx.combat() && gameQueryService.isDamageFromNamedPlanePreventedForControlledPermanent(
                        ctx.gameData(), ctx.entry(), ctx.targetControllerId())));
        for (CreatureDamageStep step : prevention.creatureDamageSteps()) {
            all.add(stepRule(step));
        }
        return List.copyOf(all);
    }

    @Override
    public DamageMatcher.Damage damage(PermanentDamageContext ctx) {
        return new DamageMatcher.Damage(null, ctx.target(), ctx.targetControllerId(), ctx.entry(), ctx.sourceCard(),
                ctx.damageSource(), ctx.sourceControllerId(), ctx.combat(), ctx.dealtByStackEntry(),
                ctx.damageSourceColors());
    }

    @Override
    public boolean canBePrevented(PermanentDamageContext ctx) {
        return !ctx.targetProtectedFromPrevention() && !sourceUnpreventable(ctx)
                && gameQueryService.isDamagePreventable(ctx.gameData(), ctx.combat());
    }

    private boolean sourceUnpreventable(PermanentDamageContext ctx) {
        return ctx.damageSource() != null && gameQueryService.damageCantBePreventedFromSource(
                ctx.gameData(), ctx.damageSource(), ctx.combat());
    }

    /** One {@link CreatureDamageStep} as an option. */
    private Rule<PermanentDamageContext> stepRule(CreatureDamageStep step) {
        Rule<PermanentDamageContext> rule = new Rule<>(step.family(), step.kind(), step.pure(),
                ctx -> step.applies().test(ctx.gameData(), stepContext(ctx), ctx.amount()) ? ONCE : List.of(),
                (ctx, instance) -> GameText.plain(step.label()),
                (ctx, instance) -> ctx.event().withAmount(
                        step.apply().apply(ctx.gameData(), stepContext(ctx), ctx.amount())),
                (ctx, instance) -> {
                    // CR 616.1f: the departure this step performs instead of the damage is asked about first.
                    if (damageSupport.getObject().askBeforeDamageDeparture(
                            ctx.gameData(), step, stepContext(ctx), ctx.amount())) {
                        return new ApplyResult.Suspended<>(ctx.event());
                    }
                    return new ApplyResult.Applied<>(ctx.event().withAmount(
                            step.apply().apply(ctx.gameData(), stepContext(ctx), ctx.amount())));
                });
        if (PER_SOURCE_STEPS.contains(step.family())) {
            return rule;
        }
        return STEPS_INCLUDING_UNPREVENTABLE.contains(step.family()) ? rule.wholeIncludingUnpreventable() : rule.whole();
    }

    private static CreatureDamageStep.Context stepContext(PermanentDamageContext ctx) {
        return new CreatureDamageStep.Context(ctx.target(), ctx.combat(), ctx.damageSource(), ctx.damageSourceKey());
    }

    private Rule<PermanentDamageContext> preventAll(String family, String label,
                                                    Predicate<PermanentDamageContext> applies) {
        return pure(family, PREVENTION, ctx -> !ctx.targetProtectedFromPrevention() && applies.test(ctx),
                ctx -> GameText.plain(label), PermanentDamageCandidateSource::prevented, this::logPrevented);
    }

    /**
     * Protection (CR 702.16e): damage from a source with the stated quality is prevented. A spell or ability's own
     * damage is judged by its card and controller; noncombat damage a permanent deals as itself (the entry's own
     * source, read live or as it last existed; a fight or bite carrier's dealer; the creature an Aura's ability makes
     * deal damage) by that permanent, as is combat damage, so its controller orders protection against the other
     * preventions of the damage (CR 616.1).
     */
    private boolean protectionPrevents(PermanentDamageContext ctx) {
        if (!gameQueryService.isDamagePreventable(ctx.gameData(), ctx.combat())) {
            return false;
        }
        Permanent source = ctx.damageSource();
        if (source != null
                && !gameQueryService.damageCantBePreventedFromSource(ctx.gameData(), source, ctx.combat())
                && gameQueryService.hasProtectionFromDamageSource(ctx.gameData(), ctx.target(), source)) {
            return true;
        }
        return !ctx.combat() && ctx.dealtByStackEntry()
                && gameQueryService.hasProtectionFromDamageSource(ctx.gameData(), ctx.target(),
                ctx.entry().getEffectiveDamageSourceCard(), ctx.entry().getControllerId());
    }
}
