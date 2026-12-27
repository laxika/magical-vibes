package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.NextDamageDoublingShield;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GlobalDamageMultiplyingEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.replacement.DamagePortion;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import java.util.HashMap;
import java.util.stream.Stream;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.effect.MaroGoneNutsSupport;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Shared base for families of effects that modify damage. Each family is a {@link Rule}: when it
 * applies, how its option reads, and what it does. A rule whose {@code instances} function returns
 * several ids offers one option per effect instance, so two Delaying Shields are two choices.
 *
 * <p>Combat damage to one recipient is one event with a portion per source (CR 510.2). A
 * {@link Scope#PER_SOURCE} rule ("if a source would deal damage to you…") is asked about each
 * portion as damage from that source alone and changes only that portion; a {@link Scope#WHOLE}
 * rule ("prevent all damage that would be dealt to you") is asked once about the whole event. A
 * whole-event prevention leaves damage that can't be prevented alone. A
 * {@link Scope#WHOLE_INCLUDING_UNPREVENTABLE} prevention is asked about all of the damage, including
 * damage that can't be prevented, because what it does besides preventing depends on the full amount
 * (Gloom Surgeon still exiles cards for damage it can't prevent); it still only removes the damage
 * that can be prevented. A per-source rule is offered
 * for one portion at a time: applying it to each source's damage gives the same result in any
 * order, so only its order against other rules is the player's to choose, and the next portion's
 * option appears once the first is applied.
 *
 * @param <C> what a rule reads about the damage it may modify
 */
abstract class DamageCandidateSource<C extends DamageCandidateSource.DamageContext>
        implements ReplacementCandidateSource<DamageEvent> {

    /** The single instance of a rule that is one effect however many sources contribute to it. */
    protected static final List<String> ONCE = List.of("");

    private static final String PORTION_SEPARATOR = "@";

    /** The damage a rule is asked about. */
    interface DamageContext {
        DamageEvent event();

        default int amount() {
            return event().amount();
        }

        default boolean combat() {
            return event().combat();
        }

        GameData gameData();

        /** The {@code PreventDamageEffect}s that apply to this damage. */
        FoundModifications<PreventDamageEffect> preventions();

        /** The {@code RedirectDamageEffect}s that apply to this damage. */
        FoundModifications<RedirectDamageEffect> redirections();

        /** This damage as {@link DamageMatcher} judges it. */
        DamageMatcher.Damage damage();

        /**
         * The damage source in an option label: named to each player who may look at it and masked for everyone else
         * (CR 708.5, 708.6), {@link Permanent#displayName} for a nameless one.
         */
        GameText.ObjectRef sourceName();

        /**
         * {@code permanent} in an option label: a face-down permanent is named only to the players who may look at it,
         * so its controller can tell it from their others (CR 708.6). The label is rendered for whoever the prompt is
         * sent to; the option is answered by its key.
         */
        default GameText.ObjectRef ref(Permanent permanent) {
            return FaceDownVisibility.ref(gameData(), permanent);
        }
    }

    /** Whether a rule is about each source's damage or about all the damage the recipient is dealt. */
    protected enum Scope {
        PER_SOURCE,
        /** About one source's damage, once: which source's, when several deal damage at once, is the player's choice. */
        ONE_SOURCE,
        /** About all of a recipient's combat damage, but about each source's part of other damage. */
        WHOLE_IN_COMBAT,
        WHOLE,
        WHOLE_INCLUDING_UNPREVENTABLE
    }

    /**
     * One family of damage replacement or prevention effects.
     *
     * @param instances the effect instances that apply now; empty when the family doesn't apply
     * @param transform the damage as the instance would leave it, without touching the game; only
     *                  read for pure rules
     * @param apply     applies the instance to the game and returns the modified damage
     */
    protected record Rule<C>(String family, ReplacementOption.Kind kind, boolean pure, Scope scope,
                             Function<C, List<String>> instances,
                             BiFunction<C, String, GameText> label,
                             BiFunction<C, String, DamageEvent> transform,
                             BiFunction<C, String, ApplyResult<DamageEvent>> apply) {

        protected Rule(String family, ReplacementOption.Kind kind, boolean pure,
                       Function<C, List<String>> instances, BiFunction<C, String, GameText> label,
                       BiFunction<C, String, DamageEvent> transform,
                       BiFunction<C, String, ApplyResult<DamageEvent>> apply) {
            this(family, kind, pure, Scope.PER_SOURCE, instances, label, transform, apply);
        }

        String key(String instance) {
            return instance.isEmpty() ? family : family + ":" + instance;
        }

        /** This rule, asked once about all the damage the recipient is dealt. */
        Rule<C> whole() {
            return new Rule<>(family, kind, pure, Scope.WHOLE, instances, label, transform, apply);
        }

        /** This rule, offered for each source's damage at the same time because it is used up by one. */
        Rule<C> eachSourceOffered() {
            return new Rule<>(family, kind, pure, Scope.ONE_SOURCE, instances, label, transform, apply);
        }

        /** This rule, asked once about all combat damage the recipient is dealt, and about each source's other damage. */
        Rule<C> wholeInCombat() {
            return new Rule<>(family, kind, pure, Scope.WHOLE_IN_COMBAT, instances, label, transform, apply);
        }

        /** This rule, asked once about all the damage the recipient is dealt, even damage that can't be prevented. */
        Rule<C> wholeIncludingUnpreventable() {
            return new Rule<>(family, kind, pure, Scope.WHOLE_INCLUDING_UNPREVENTABLE, instances, label, transform,
                    apply);
        }
    }

    /** A rule that only changes the damage: its preview is its effect, followed by {@code log}. */
    protected static <C extends DamageContext> Rule<C> pureRule(String family, ReplacementOption.Kind kind,
                                                                Predicate<C> applies, Function<C, GameText> label,
                                                                Function<C, DamageEvent> transform,
                                                                BiFunction<C, DamageEvent, Void> log) {
        return new Rule<>(family, kind, true,
                ctx -> applies.test(ctx) ? ONCE : List.of(),
                (ctx, instance) -> label.apply(ctx),
                (ctx, instance) -> transform.apply(ctx),
                (ctx, instance) -> {
                    DamageEvent result = transform.apply(ctx);
                    log.apply(ctx, result);
                    return new ApplyResult.Applied<>(result);
                });
    }

    /** A rule with effects beyond the damage itself (a consumed shield, a rider, a prompt). */
    protected static <C extends DamageContext> Rule<C> effectRule(String family, ReplacementOption.Kind kind,
                                                                  Predicate<C> applies, Function<C, GameText> label,
                                                                  Function<C, DamageEvent> apply) {
        return new Rule<>(family, kind, false,
                ctx -> applies.test(ctx) ? ONCE : List.of(),
                (ctx, instance) -> label.apply(ctx),
                (ctx, instance) -> ctx.event(),
                (ctx, instance) -> new ApplyResult.Applied<>(apply.apply(ctx)));
    }

    /**
     * A family of "deals that much damage plus N" effects with one option per effect instance, so
     * the affected player can apply a multiplier between two of them (CR 616.1).
     */
    protected static <C extends DamageContext> Rule<C> bonusRule(
            String family, Function<C, List<GameQueryService.DamageBonus>> bonuses) {
        return new Rule<C>(family, ReplacementOption.Kind.REPLACEMENT, true,
                ctx -> bonuses.apply(ctx).stream().map(GameQueryService.DamageBonus::instance).toList(),
                (ctx, instance) -> {
                    GameQueryService.DamageBonus bonus = bonus(bonuses.apply(ctx), instance);
                    GameText.Builder label = GameText.builder().text("Deal " + bonus.amount() + " more damage");
                    if (bonus.sourceName() != null) {
                        label.text(" (").append(bonus.sourceName()).text(")");
                    }
                    return label.build();
                },
                (ctx, instance) -> ctx.event().withAmount(ctx.amount() + bonus(bonuses.apply(ctx), instance).amount()),
                (ctx, instance) -> new ApplyResult.Applied<>(
                        ctx.event().withAmount(ctx.amount() + bonus(bonuses.apply(ctx), instance).amount())));
    }

    /**
     * A family of damage-multiplying effects with one option per effect instance (Gisela and Goldnight Castigator, two
     * Fiery Emancipations), so the affected player can apply a "plus N" between two of them (CR 616.1).
     */
    protected static <C extends DamageContext> Rule<C> multiplierRule(
            String family, Function<C, List<GameQueryService.DamageMultiplier>> multipliers) {
        return new Rule<C>(family, ReplacementOption.Kind.REPLACEMENT, true,
                ctx -> multipliers.apply(ctx).stream().filter(multiplier -> multiplier.factor() > 1)
                        .map(GameQueryService.DamageMultiplier::instance).toList(),
                (ctx, instance) -> {
                    GameQueryService.DamageMultiplier multiplier = multiplier(multipliers.apply(ctx), instance);
                    GameText.Builder label = GameText.builder();
                    if (multiplier.sourceName() != null) {
                        label.append(multiplier.sourceName()).text(": ");
                    }
                    return label.text("multiply damage by " + multiplier.factor()).build();
                },
                (ctx, instance) -> ctx.event().withAmount(
                        SaturatingMath.multiply(ctx.amount(), multiplier(multipliers.apply(ctx), instance).factor())),
                (ctx, instance) -> new ApplyResult.Applied<>(ctx.event().withAmount(
                        SaturatingMath.multiply(ctx.amount(), multiplier(multipliers.apply(ctx), instance).factor()))));
    }

    /** "The next time this source would deal damage, it deals double that damage", one option per effect. */
    protected static <C extends DamageContext> Rule<C> nextDamageDoubledRule(DamageMatcher matcher) {
        Function<C, List<FloatingContinuousEffect>> applicable = ctx -> Stream.concat(
                        ctx.gameData().shieldEffects(NextDamageDoublingShield.class).stream(),
                        List.copyOf(ctx.gameData().nextDamageShieldsUsedInOpenEvent).stream()
                                .filter(used -> used.effect() instanceof NextDamageDoublingShield))
                .filter(doubling -> {
                    var shield = (NextDamageDoublingShield) doubling.effect();
                    return (!shield.combatOnly() || ctx.combat())
                            && matcher.isDealtBy(ctx.gameData(), ctx.damage(), shield.sourceId());
                }).toList();
        return new Rule<C>(RedirectedDamageRules.NEXT_DAMAGE_DOUBLED, ReplacementOption.Kind.REPLACEMENT, false,
                // Which of several that double the same source's damage applies first makes no difference.
                ctx -> applicable.apply(ctx).stream().map(doubling -> doubling.id().toString())
                        .filter(id -> !RedirectedDamageRules.isApplied(ctx.event(),
                                RedirectedDamageRules.NEXT_DAMAGE_DOUBLED, id)).limit(1).toList(),
                (ctx, instance) -> named("Double ", ctx.sourceName(), "'s next damage"),
                (ctx, instance) -> ctx.event(),
                (ctx, instance) -> {
                    FloatingContinuousEffect doubling = applicable.apply(ctx).stream()
                            .filter(effect -> effect.id().toString().equals(instance)).findFirst().orElseThrow();
                    ctx.gameData().endFloatingEffect(doubling);
                    // All the damage the source deals at once is doubled, so it still applies to the rest of it.
                    if (PreventionRiders.isDamageEventOpen(ctx.gameData(), ctx.combat())
                            && !ctx.gameData().nextDamageShieldsUsedInOpenEvent.contains(doubling)) {
                        ctx.gameData().nextDamageShieldsUsedInOpenEvent.add(doubling);
                    }
                    return new ApplyResult.Applied<>(ctx.event().withAmount(SaturatingMath.multiply(
                            SaturatingMath.multiply(ctx.amount(), 2), MaroGoneNutsSupport.doublingFactor(ctx.gameData()))));
                });
    }

    /** Logs that all of the damage is prevented. */
    protected abstract void logPrevented(C ctx);

    /** Logs that {@code prevented} of the source's damage is prevented. */
    protected abstract void logPartPrevented(C ctx, int prevented);

    private static GameQueryService.DamageMultiplier multiplier(List<GameQueryService.DamageMultiplier> multipliers,
                                                                String instance) {
        return multipliers.stream().filter(multiplier -> multiplier.instance().equals(instance)).findFirst()
                .orElse(new GameQueryService.DamageMultiplier(instance, null, 1));
    }

    private static GameQueryService.DamageBonus bonus(List<GameQueryService.DamageBonus> bonuses, String instance) {
        return bonuses.stream().filter(bonus -> bonus.instance().equals(instance)).findFirst()
                .orElse(new GameQueryService.DamageBonus(instance, null, 0));
    }

    /** One effect instance: its option label and the number it multiplies or subtracts by. */
    protected record NumericInstance(GameText label, int value) {}

    /**
     * Furnace of Rath-style multipliers ({@link GlobalDamageMultiplyingEffect}), one option per
     * effect instance, for any damage whoever deals it.
     */
    protected static <C extends DamageContext> Rule<C> globalMultiplierRule(GameQueryService gameQueryService) {
        return new Rule<C>("GlobalDamageMultiplier", ReplacementOption.Kind.REPLACEMENT, true,
                ctx -> List.copyOf(globalMultipliers(ctx.gameData(), gameQueryService).keySet()),
                (ctx, instance) -> globalMultipliers(ctx.gameData(), gameQueryService).get(instance).label(),
                (ctx, instance) -> ctx.event().withAmount(
                        ctx.amount() * globalMultipliers(ctx.gameData(), gameQueryService).get(instance).value()),
                (ctx, instance) -> new ApplyResult.Applied<>(ctx.event().withAmount(
                        ctx.amount() * globalMultipliers(ctx.gameData(), gameQueryService).get(instance).value())));
    }

    private static Map<String, NumericInstance> globalMultipliers(GameData gameData, GameQueryService gameQueryService) {
        Map<String, NumericInstance> multipliers = new LinkedHashMap<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            if (permanent.isFaceDown()) return;
            Card card = LayerSystemService.currentCard(gameData, permanent);
            if (card.getStaticEffects().stream().noneMatch(GlobalDamageMultiplyingEffect.class::isInstance)
                    || gameQueryService.hasLostPrintedAbilities(gameData, permanent)) return;
            collectGlobalMultipliers(gameData, permanent.getId().toString(), card, multipliers);
        });
        if (gameData.planechase != null) {
            for (var plane : gameData.planechase.faceUp) {
                collectGlobalMultipliers(gameData, plane.getCard().getId().toString(), plane.getCard(), multipliers);
            }
        }
        return multipliers;
    }

    private static void collectGlobalMultipliers(GameData gameData, String sourceKey, Card card,
                                                 Map<String, NumericInstance> multipliers) {
        List<CardEffect> statics = card.getStaticEffects();
        for (int i = 0; i < statics.size(); i++) {
            if (statics.get(i) instanceof GlobalDamageMultiplyingEffect global) {
                int factor = MaroGoneNutsSupport.apply(gameData, global, global.damageMultiplierFactor());
                if (factor > 1) {
                    multipliers.put(sourceKey + "#" + i,
                            new NumericInstance(GameText.builder().ref(GameText.ObjectRef.visible(card))
                                    .text(": multiply damage by " + factor).build(), factor));
                }
            }
        }
    }

    /**
     * The departed permanent that deals {@code entry}'s damage, as it last existed on the battlefield (CR 608.2h), or
     * {@code null} when the entry has no such source or another object (a granting Equipment) deals the damage. Read it
     * once the entry's source is no longer on the battlefield.
     */
    protected static Permanent departedSource(StackEntry entry) {
        Permanent snapshot = entry.getSourcePermanentSnapshot();
        boolean otherObjectDealsDamage = snapshot != null && entry.getDamageSourceCard() != null
                && entry.getDamageSourceCard() != snapshot.getCard();
        return otherObjectDealsDamage ? null : snapshot;
    }

    /**
     * The colors of the source of {@code entry}'s damage as it is dealt (CR 609.7b): those {@code livePermanent} has
     * now, those a departed source last had, or those of the spell or other object that deals it.
     */
    protected static Set<CardColor> sourceColors(GameData gameData, GameQueryService gameQueryService,
                                                 StackEntry entry, Permanent livePermanent) {
        Permanent source = livePermanent;
        if (source == null && gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) == null) {
            source = departedSource(entry);
        }
        return source != null ? gameQueryService.getEffectiveColors(gameData, source)
                : gameQueryService.getEffectiveCardColors(gameData, entry.getEffectiveDamageSourceCard());
    }

    /** A label that names {@code object} between fixed text: "{@code before}object{@code after}". */
    protected static GameText named(String before, GameText.ObjectRef object, String after) {
        return GameText.builder().text(before).ref(object).text(after).build();
    }

    protected static DamageEvent prevented(DamageContext ctx) {
        return ctx.event().withAmount(0);
    }

    protected abstract List<Rule<C>> rules();

    /** Whether this source's rules are about {@code event}'s kind of recipient. */
    protected abstract boolean handles(DamageEvent event);

    /** What the rules read about {@code event}, or {@code null} when the recipient is gone. */
    protected abstract C context(GameData gameData, DamageEvent event);

    /** The permanent with {@code permanentId} while it is on the battlefield. */
    protected abstract Permanent findPermanent(GameData gameData, UUID permanentId);

    /** The controller of the permanent with {@code permanentId}, or {@code null}. */
    protected abstract UUID controllerOf(GameData gameData, UUID permanentId);

    @Override
    public Class<DamageEvent> eventType() {
        return DamageEvent.class;
    }

    @Override
    public List<ReplacementOption> applicable(GameData gameData, DamageEvent event) {
        if (event.amount() <= 0 || !handles(event) || event.undivided() != null) {
            return List.of();
        }
        List<ReplacementOption> options = new ArrayList<>();
        Map<Object, C> contexts = new HashMap<>();
        for (Rule<C> rule : rules()) {
            if (!event.hasPortions()) {
                collect(gameData, rule, event, "", contexts, options);
            } else if (rule.scope() != Scope.PER_SOURCE && rule.scope() != Scope.ONE_SOURCE
                    && (event.combat() || rule.scope() != Scope.WHOLE_IN_COMBAT)) {
                collect(gameData, rule, wholeView(gameData, event, rule), "", contexts, options);
            } else {
                for (DamagePortion portion : event.portions()) {
                    int before = options.size();
                    if (portion.amount() > 0) {
                        collect(gameData, rule, portionView(gameData, event, portion),
                                PORTION_SEPARATOR + portion.sourceId(), contexts, options);
                    }
                    if (options.size() > before && rule.scope() == Scope.PER_SOURCE) {
                        break;
                    }
                }
            }
        }
        return options;
    }

    /**
     * Adds the options {@code rule} has for {@code view}. What the rules read about the same view of the damage is the
     * same for all of them, so {@code contexts} keeps it for the next rule.
     */
    private void collect(GameData gameData, Rule<C> rule, DamageEvent view, String suffix, Map<Object, C> contexts,
                         List<ReplacementOption> options) {
        if (view.amount() <= 0) {
            return;
        }
        withUnpreventable(gameData, view, () -> {
            C ctx = contexts.computeIfAbsent(suffix.isEmpty() ? viewKind(rule) : suffix, ignored -> context(gameData, view));
            if (ctx == null) {
                return null;
            }
            for (String instance : rule.instances().apply(ctx)) {
                if (view.appliedKeys().contains(rule.key(instance) + suffix)) {
                    continue;
                }
                GameText label = rule.label().apply(ctx, instance);
                options.add(new ReplacementOption(rule.key(instance) + suffix, suffix.isEmpty() ? label
                        : GameText.builder().append(label).text(" (").append(sourceName(gameData, view)).text(")").build(),
                        rule.kind(), rule.pure()));
            }
            return null;
        });
    }

    @Override
    public DamageEvent transform(GameData gameData, DamageEvent event, ReplacementOption option) {
        return run(gameData, event, option, false) instanceof ApplyResult.Applied<DamageEvent> applied
                ? applied.event() : event;
    }

    @Override
    public ApplyResult<DamageEvent> apply(GameData gameData, DamageEvent event, ReplacementOption option) {
        return run(gameData, event, option, true);
    }

    private ApplyResult<DamageEvent> run(GameData gameData, DamageEvent event, ReplacementOption option,
                                         boolean forReal) {
        String key = option.key();
        String portionSourceId = null;
        int separator = key.lastIndexOf(PORTION_SEPARATOR);
        if (event.hasPortions() && separator >= 0) {
            portionSourceId = key.substring(separator + 1);
            key = key.substring(0, separator);
        }
        Selected<C> selected = select(key);
        Rule<C> rule = selected.rule();
        if (!event.hasPortions()) {
            return invoke(gameData, rule, event, selected.instance(), forReal);
        }
        if (portionSourceId == null) {
            DamageEvent view = wholeView(gameData, event, rule);
            ApplyResult<DamageEvent> result = invoke(gameData, rule, view, selected.instance(), forReal);
            if (rule.scope() == Scope.WHOLE_INCLUDING_UNPREVENTABLE) {
                return mapResult(result, after -> event.withPrevented(view.amount() - after.amount()));
            }
            if (view == event) {
                return result;
            }
            return mapResult(result, after -> rule.kind() == ReplacementOption.Kind.PREVENTION
                    ? event.withPrevented(event.preventableAmount() - after.amount())
                    : event.withAmount(after.amount()));
        }
        for (int i = 0; i < event.portions().size(); i++) {
            DamagePortion portion = event.portions().get(i);
            if (portion.sourceId().toString().equals(portionSourceId)) {
                int index = i;
                ApplyResult<DamageEvent> result = invoke(gameData, rule, portionView(gameData, event, portion),
                        selected.instance(), forReal);
                return mapResult(result, after -> event.withPortionAmount(index, after.amount()));
            }
        }
        return new ApplyResult.Applied<>(event);
    }

    private ApplyResult<DamageEvent> invoke(GameData gameData, Rule<C> rule, DamageEvent view, String instance,
                                            boolean forReal) {
        return withUnpreventable(gameData, view, () -> {
            C ctx = context(gameData, view);
            if (ctx == null) {
                return new ApplyResult.Applied<>(view);
            }
            return forReal
                    ? rule.apply().apply(ctx, instance)
                    : new ApplyResult.Applied<>(rule.transform().apply(ctx, instance));
        });
    }

    private static ApplyResult<DamageEvent> mapResult(ApplyResult<DamageEvent> result,
                                                      Function<DamageEvent, DamageEvent> merge) {
        return switch (result) {
            case ApplyResult.Applied<DamageEvent> applied -> new ApplyResult.Applied<>(merge.apply(applied.event()));
            case ApplyResult.Suspended<DamageEvent> suspended ->
                    new ApplyResult.Suspended<>(merge.apply(suspended.event()));
        };
    }

    /**
     * The whole event as damage from one source alone. A prevention sees only the damage that can be prevented,
     * and one that also acts on the rest (CR 615.12) sees all of it, with {@link DamageEvent#preventableAmount()} the
     * part it can prevent; either is asked about the first source whose damage can be prevented, so that another
     * source's unpreventable damage doesn't stop it. A redirection sees the event as it is, so each source's part it
     * moves stays that source's damage.
     */
    private DamageEvent wholeView(GameData gameData, DamageEvent event, Rule<C> rule) {
        if (rule.scope() == Scope.WHOLE_INCLUDING_UNPREVENTABLE) {
            int preventable = event.preventableAmount();
            return singleSource(gameData, event, firstPreventable(event), event.amount(), preventable == 0,
                    event.amount() - preventable);
        }
        if (rule.kind() == ReplacementOption.Kind.PREVENTION) {
            return singleSource(gameData, event, firstPreventable(event), event.preventableAmount(), false, 0);
        }
        if (rule.kind() == ReplacementOption.Kind.REDIRECT && rule.scope() == Scope.WHOLE) {
            return event;
        }
        return singleSource(gameData, event, event.portions().getFirst(), event.amount(), false, 0);
    }

    /** Which of the views {@link #wholeView} gives a rule about all the damage it sees. */
    private static List<Object> viewKind(Rule<?> rule) {
        return List.of(rule.scope(), rule.kind());
    }

    private static DamagePortion firstPreventable(DamageEvent event) {
        return event.portions().stream().filter(portion -> portion.amount() > 0 && !portion.unpreventable())
                .findFirst().orElse(event.portions().getFirst());
    }

    /** One portion of an event as damage from that source alone. */
    private DamageEvent portionView(GameData gameData, DamageEvent event, DamagePortion portion) {
        return singleSource(gameData, event, portion, portion.amount(), portion.unpreventable(), 0);
    }

    private DamageEvent singleSource(GameData gameData, DamageEvent event, DamagePortion portion, int amount,
                                     boolean unpreventable, int unpreventablePart) {
        DamageEvent view = event.dealtBy(portion, amount, unpreventable || event.unpreventable(), unpreventablePart);
        if (!event.combat() || !event.toPermanent()) {
            return view;
        }
        Permanent live = findPermanent(gameData, portion.sourceId());
        return view.dealtByPermanent(live != null ? live : view.entry().getSourcePermanentSnapshot());
    }

    /**
     * The source of {@code view}, one portion of combat damage: a face-down creature is named only to the players who
     * may look at it (CR 708.5, 708.6).
     */
    private static GameText sourceName(GameData gameData, DamageEvent view) {
        StackEntry entry = view.entry();
        if (entry.getCard() == null) {
            return GameText.plain("a source");
        }
        Permanent source = entry.getSourcePermanentSnapshot();
        if (source == null || !source.isFaceDown()) {
            return GameText.of(GameText.ObjectRef.visible(entry.getCard()));
        }
        return GameText.of(FaceDownVisibility.ref(gameData, source));
    }

    private static <T> T withUnpreventable(GameData gameData, DamageEvent view, Supplier<T> body) {
        boolean previous = gameData.unpreventableDamageInProgress;
        gameData.unpreventableDamageInProgress = previous || view.unpreventable();
        try {
            return body.get();
        } finally {
            gameData.unpreventableDamageInProgress = previous;
        }
    }

    private record Selected<C>(Rule<C> rule, String instance) {}

    private Selected<C> select(String key) {
        for (Rule<C> rule : rules()) {
            if (key.equals(rule.family())) {
                return new Selected<>(rule, "");
            }
            if (key.startsWith(rule.family() + ":")) {
                return new Selected<>(rule, key.substring(rule.family().length() + 1));
            }
        }
        throw new IllegalArgumentException("Unknown damage replacement: " + key);
    }
}
