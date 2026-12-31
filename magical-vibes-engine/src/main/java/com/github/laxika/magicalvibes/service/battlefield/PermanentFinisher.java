package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardPowerToughnessModifier;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TextReplacement;
import com.github.laxika.magicalvibes.model.effect.BoostCreaturesOfChosenColorEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentBecomesCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.GainActivatedAbilitiesOfOwnCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantAllCreatureTypesToOwnCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardStaticEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PowerToughnessBoostEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.WrappedStackStaticEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.layer.ModifierLine;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService.ExplainedBonus;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService.StaticBonus;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionBoardStability;
import com.github.laxika.magicalvibes.service.effect.GrantedEffectAttribution;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator;
import com.github.laxika.magicalvibes.service.effect.StaticEffectContext;
import com.github.laxika.magicalvibes.service.effect.StaticEffectHandler;
import com.github.laxika.magicalvibes.service.effect.StaticEffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.TextChangeTransformer;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.ArrayList;
import java.util.Comparator;

/**
 * Finishes a permanent on the board a layered pass computed: its characteristic-defined power and toughness (CR
 * 613.4a), what changes them (CR 613.4c), and everything the pass decided, as the {@link StaticBonus} the rules code
 * and the view read. {@link GameQueryService#computeStaticBonus} is the way in; nothing else asks for it.
 */
@Component
@RequiredArgsConstructor
public class PermanentFinisher {

    private final GameQueryService gameQueryService;
    private final LayerSystemService layerSystemService;
    private final StaticEffectHandlerRegistry staticEffectRegistry;
    private final AmountEvaluationService amountEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    /**
     * The permanents whose static-bonus assembly is on this thread's call stack. Purely a
     * cycle detector for {@link GameQueryService#powerForStaticFilter}: a layer-7c boost whose own filter reads
     * the boosted permanent's power ("creatures with power 2 or less get +1/+1") would ask for
     * a number this very assembly is in the middle of producing. Recording is unconditional and
     * never blocks re-entry — only the P/T leaves consult it, and only to pick their fallback.
     */
    private static final ThreadLocal<Set<UUID>> ASSEMBLY_IN_PROGRESS =
            ThreadLocal.withInitial(HashSet::new);

    /**
     * The permanents whose P/T leaves must answer from the layered board alone. Populated by
     * {@link #preliminaryBonus} for the duration of the one extra assembly it runs, which is
     * what terminates the "filter reads the P/T of the permanent being assembled" recursion.
     */
    private static final ThreadLocal<Set<UUID>> PT_LEAF_FROM_BOARD =
            ThreadLocal.withInitial(HashSet::new);

    /** Test JVMs set {@code -DverifyStaticSourceCache=true}: see {@link #staticSources}. */
    private static final boolean STATIC_SOURCE_CACHE_VERIFIED = Boolean.getBoolean("verifyStaticSourceCache");

    int ptForStaticFilter(Permanent permanent, boolean wantPower) {
        LayerSystemService.Pass pass = LayerSystemService.activePass();
        if (pass == null
                || !pass.isBoardReady()
                // Off-battlefield targets (AI hypothetical scoring) have no state in the pass;
                // assembling a bonus for one would reconstruct it from legacy intrinsics anyway.
                || !pass.board().states().containsKey(permanent.getId())
                || PT_LEAF_FROM_BOARD.get().contains(permanent.getId())) {
            return ptFromBoard(pass, permanent, wantPower);
        }
        StaticBonus bonus = ASSEMBLY_IN_PROGRESS.get().contains(permanent.getId())
                ? preliminaryBonus(pass, permanent)
                : gameQueryService.computeStaticBonus(pass.gameData(), permanent);
        return wantPower
                ? gameQueryService.getEffectivePower(permanent, bonus)
                : gameQueryService.getEffectiveToughness(permanent, bonus);
    }

    /**
     * The layer-7 numbers of a permanent whose own static-bonus assembly is already running.
     * Re-runs the assembly for it with the permanent added to {@link #PT_LEAF_FROM_BOARD}, so
     * any P/T leaf reached inside answers from the board instead of recursing a third time. Only
     * the power and toughness of the result are trustworthy — every other field was decided with
     * those leaves degraded — which is why it is memoized apart from the real bonus.
     *
     * <p>What still cannot be answered is a layer-7c boost whose own filter reads the power it
     * contributes to ("creatures with power 2 or less get +1/+1"): that is circular in the rules,
     * not just in this implementation, and it lands on the board-derived reading.
     */
    private StaticBonus preliminaryBonus(LayerSystemService.Pass pass, Permanent permanent) {
        StaticBonus memoized = pass.preliminaryBonusMemo().get(permanent.getId());
        if (memoized != null) {
            return memoized;
        }
        Set<UUID> fromBoard = PT_LEAF_FROM_BOARD.get();
        fromBoard.add(permanent.getId());
        try {
            StaticBonus bonus = assembleStaticBonusInternal(
                    pass.gameData(), pass.board(), permanent, null, null, null);
            pass.preliminaryBonusMemo().put(permanent.getId(), bonus);
            return bonus;
        } finally {
            fromBoard.remove(permanent.getId());
        }
    }

    /**
     * P/T from the layered board alone — everything the pass resolved without running a
     * per-target assembly: the sublayer-7b winner (CR 613.4b) over the permanent's own base,
     * its counters and the floating 7c effects on it (its share of 7c), and the sublayer-7d
     * switch (CR 613.4d).
     * Boosts contributed by OTHER permanents are absent; so is the object's own 7a CDA, which
     * the assembly computes. Falls back to the plain {@link Permanent} accessors with no pass.
     */
    int ptFromBoard(LayerSystemService.Pass pass, Permanent permanent, boolean wantPower) {
        LayerSystemService.LayeredBoardState board = pass == null ? null : pass.board();
        if (board == null) {
            return wantPower ? permanent.getEffectivePower() : permanent.getEffectiveToughness();
        }
        LayerSystemService.BasePt base = board.basePt7b().get(permanent.getId());
        GameData gameData = pass.gameData();
        int power = SaturatingMath.add(base != null && base.power() != null
                ? SaturatingMath.add(base.power(), permanent.getPowerModifiers())
                : permanent.getEffectivePower(), gameData.floatingPowerBoost(permanent.getId()));
        int toughness = SaturatingMath.add(base != null && base.toughness() != null
                ? SaturatingMath.add(base.toughness(), permanent.getToughnessModifiers())
                : permanent.getEffectiveToughness(), gameData.floatingToughnessBoost(permanent.getId()));
        boolean switched = board.switchedPt7d().contains(permanent.getId());
        if (switched) {
            return wantPower ? toughness : power;
        }
        return wantPower ? power : toughness;
    }

    ExplainedBonus explain(GameData gameData, LayerSystemService.LayeredBoardState board, Permanent target) {
        List<ModifierLine> lines = new ArrayList<>();
        List<GrantedEffectAttribution> effectAttributions = new ArrayList<>();
        StaticBonus bonus = assembleStaticBonus(gameData, board, target, lines, effectAttributions);
        // Board-recorded lines (layer 6 keyword grants/removals, 7b base setters in resolved
        // order, 7d switches) follow the assembly lines: base lines must fold AFTER the 7a CDA
        // line the assembly may have emitted, mirroring the merge in assembleStaticBonus.
        List<ModifierLine> recorded = board.provenance().get(target.getId());
        if (recorded != null) {
            lines.addAll(recorded);
        }
        List<GrantedEffectAttribution> recordedEffects =
                board.grantedEffectProvenance().get(target.getId());
        if (recordedEffects != null) {
            effectAttributions.addAll(recordedEffects);
        }
        if (bonus == StaticBonus.NONE) {
            return new ExplainedBonus(bonus, List.of(), List.of());
        }
        Set<CardEffect> finalGrantedEffects = Collections.newSetFromMap(new IdentityHashMap<>());
        finalGrantedEffects.addAll(bonus.grantedEffects());
        effectAttributions.removeIf(attribution -> {
            if (finalGrantedEffects.contains(attribution.effect())) {
                return false;
            }
            if (!(attribution.effect() instanceof ProtectionGrantingEffect protection)) {
                return true;
            }
            Set<CardColor> colors = gameQueryService.protectionRules().protectionColors(gameData, protection, target);
            return colors.isEmpty() || !bonus.protectionColors().containsAll(colors);
        });
        return new ExplainedBonus(bonus, mergeModifierLines(lines),
                List.copyOf(effectAttributions));
    }

    /** Merges the additive/keyword lines of one source into a single display line; base-setting
     *  and switch lines keep their identity and relative order (folding is order-sensitive). Sources
     *  every player reads alike merge by name; a face-down one stays apart, so its controller reads
     *  each of their face-down sources on a line of its own (CR 708.6). */
    private static List<ModifierLine> mergeModifierLines(List<ModifierLine> lines) {
        Map<Object, ModifierLine> merged = new LinkedHashMap<>();
        List<ModifierLine> orderSensitive = new ArrayList<>();
        for (ModifierLine line : lines) {
            if (line.basePower() != null || line.baseToughness() != null || line.switchesPt()) {
                orderSensitive.add(line);
                continue;
            }
            Object key = line.source().isSameForEveryone() ? line.source().renderPublic() : line.source();
            merged.merge(key, line, (a, b) -> {
                Set<Keyword> gained = new HashSet<>(a.gainedKeywords());
                gained.addAll(b.gainedKeywords());
                Set<Keyword> removed = new HashSet<>(a.removedKeywords());
                removed.addAll(b.removedKeywords());
                return new ModifierLine(a.source(), a.power() + b.power(), a.toughness() + b.toughness(),
                        null, null, gained, removed, a.losesAllAbilities() || b.losesAllAbilities(), false);
            });
        }
        List<ModifierLine> result = new ArrayList<>(merged.values());
        result.addAll(orderSensitive);
        return result;
    }

    /**
     * The explain diff baseline: the accumulator's display-relevant state before one source's
     * handlers ran. {@link #diff} turns the delta into that source's attribution line (base
     * overrides are deliberately NOT diffed here — every 7b setter is already recorded with
     * attribution by the layered pass; only the self-CDA section diffs the base).
     */
    private record AccumulatorSnapshot(int power, int toughness, Set<Keyword> keywords,
                                       Set<Keyword> removedKeywords, boolean losesAllAbilities,
                                       boolean basePTOverridden, Integer basePowerOverride, Integer baseToughnessOverride,
                                       int grantedEffectCount) {
        static AccumulatorSnapshot of(StaticBonusAccumulator accumulator) {
            return new AccumulatorSnapshot(accumulator.getPower(), accumulator.getToughness(),
                    Set.copyOf(accumulator.getKeywords()), Set.copyOf(accumulator.getRemovedKeywords()),
                    accumulator.isLosesAllAbilities(), accumulator.isBasePTOverridden(),
                    accumulator.getBasePowerOverride(), accumulator.getBaseToughnessOverride(),
                    accumulator.getGrantedEffects().size());
        }

        ModifierLine diff(GameText source, StaticBonusAccumulator accumulator, boolean includeBase) {
            Set<Keyword> gained = new HashSet<>(accumulator.getKeywords());
            gained.removeAll(keywords);
            Set<Keyword> removed = new HashSet<>(accumulator.getRemovedKeywords());
            removed.removeAll(removedKeywords);
            boolean baseChanged = includeBase && accumulator.isBasePTOverridden()
                    && (!basePTOverridden
                        || !Objects.equals(accumulator.getBasePowerOverride(), basePowerOverride)
                        || !Objects.equals(accumulator.getBaseToughnessOverride(), baseToughnessOverride));
            return new ModifierLine(source,
                    accumulator.getPower() - power, accumulator.getToughness() - toughness,
                    baseChanged ? accumulator.getBasePowerOverride() : null,
                    baseChanged ? accumulator.getBaseToughnessOverride() : null,
                    gained, removed,
                    !losesAllAbilities && accumulator.isLosesAllAbilities(), false);
        }

        List<CardEffect> newlyGrantedEffects(StaticBonusAccumulator accumulator) {
            if (accumulator.getGrantedEffects().size() <= grantedEffectCount) {
                return List.of();
            }
            return List.copyOf(accumulator.getGrantedEffects()
                    .subList(grantedEffectCount, accumulator.getGrantedEffects().size()));
        }
    }

    private static void recordGrantedEffectDiff(
            AccumulatorSnapshot before,
            GameText source,
            StaticBonusAccumulator accumulator,
            List<GrantedEffectAttribution> explainEffects) {
        if (explainEffects == null) {
            return;
        }
        for (CardEffect effect : before.newlyGrantedEffects(accumulator)) {
            explainEffects.add(new GrantedEffectAttribution(source, effect));
        }
    }

    /**
     * What a board's static abilities do, the same whichever permanent is finished: every source with something to
     * apply, in CR 613.7 order. Collected once per finished board ({@link BoardWork}).
     */
    public record StaticSources(List<StaticSource> entries) {

        /** Whether {@code other}, collected later, holds the same abilities of the same objects. */
        public boolean sameAs(StaticSources other) {
            if (entries.size() != other.entries.size()) {
                return false;
            }
            for (int i = 0; i < entries.size(); i++) {
                if (!entries.get(i).sameAs(other.entries.get(i))) {
                    return false;
                }
            }
            return true;
        }
    }

    /**
     * One source of static abilities and what they do. {@code permanent} is the source itself, or stands for the
     * graveyard card, face-up scheme or spell on the stack that {@code object} is.
     */
    public record StaticSource(Permanent permanent, Object object, UUID controllerId, long timestamp, int position,
                               List<AppliedAbility> abilities) {

        private boolean sameAs(StaticSource other) {
            return object == other.object && controllerId.equals(other.controllerId) && timestamp == other.timestamp
                    && position == other.position && abilities.size() == other.abilities.size()
                    && IntStream.range(0, abilities.size())
                    .allMatch(i -> abilities.get(i).sameAs(other.abilities.get(i)));
        }
    }

    /**
     * One static ability in force, in the words the text changes of its source leave it (CR 613.1c).
     *
     * @param handler      applies it to another permanent
     * @param ownHandler   applies it to its source, {@code null} for an ability {@link #finish} applies there itself
     * @param afterThePass whether it does anything the pass left to be done; the rest counts only for an object the
     *                     pass has no state for
     */
    public record AppliedAbility(CardEffect effect, StaticEffectHandler handler, StaticEffectHandler ownHandler,
                                 boolean afterThePass) {

        /** Handlers count by class: two engines over one game, as in the AI's tests, have instances of their own. */
        private boolean sameAs(AppliedAbility other) {
            return effect.equals(other.effect) && afterThePass == other.afterThePass
                    && typeOf(handler) == typeOf(other.handler) && typeOf(ownHandler) == typeOf(other.ownHandler);
        }

        private static Class<?> typeOf(StaticEffectHandler handler) {
            return handler == null ? null : handler.getClass();
        }
    }

    /**
     * What this class keeps on a board: it lives as long as the board does, and a changed game state computes another
     * board ({@link LayerSystemService#beginPass}).
     */
    public static final class BoardWork {
        private StaticSources sources;
        /**
         * The bonus of each permanent on the battlefield finished so far, or {@code null} when none may be kept.
         * Threads that share a board may fill it at once: every permanent has its key before the map is published, so
         * keeping a bonus never changes the map's structure, and two threads keep equal ones.
         */
        private volatile Map<Permanent, StaticBonus> bonuses;
        private volatile boolean bonusesDecided;
    }

    /**
     * The static-ability sources for {@code board}, collected once it is finished and a permanent on it asks. Nothing
     * the collection reads changes without the board's fingerprint. Test JVMs collect again on every reuse and throw
     * when the two differ.
     */
    private StaticSources staticSources(GameData gameData, LayerSystemService.LayeredBoardState board) {
        LayerSystemService.Pass pass = layerSystemService.activePass(gameData);
        if (pass == null || pass.board() != board || !pass.isBoardReady()) {
            return collectStaticSources(gameData, board);
        }
        StaticSources known = board.finish().sources;
        if (known == null) {
            known = collectStaticSources(gameData, board);
            board.finish().sources = known;
        } else if (STATIC_SOURCE_CACHE_VERIFIED) {
            StaticSources fresh = collectStaticSources(gameData, board);
            if (!fresh.sameAs(known)) {
                throw new IllegalStateException("The static-ability sources changed on one layered board: the game"
                        + " state changed inside a query scope, or the fingerprint misses what they read (known "
                        + known.entries().size() + " sources, now " + fresh.entries().size() + ")");
            }
        }
        return known;
    }

    /**
     * Every static-ability source an assembly against {@code board} applies, in CR 613.7 order (timestamp, then
     * position: battlefield order, then each player's graveyard and command-zone sources, then spells on the stack).
     */
    private StaticSources collectStaticSources(GameData gameData, LayerSystemService.LayeredBoardState board) {
        List<StaticSource> entries = new ArrayList<>();
        List<TextReplacement> globalWordChange = TextChangeTransformer.globalColorWordReplacements(gameData);
        int position = 0;
        // Board-wide, so read at most once per collection, and only once a graveyard holds a static source.
        Boolean graveyardAbilitiesLost = null;
        Set<UUID> selfStaticGrantSourceIds = floatingSelfStaticGrantSourceIds(gameData);
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(playerId);
            if (bf == null) continue;
            for (Permanent source : bf) {
                int sourcePosition = position++;
                if (!hasStaticEffectsToApply(board, source, selfStaticGrantSourceIds)) {
                    continue;
                }
                List<AppliedAbility> abilities = abilitiesOf(gameData, board, source,
                        selfStaticGrantSourceIds.contains(source.getId()), globalWordChange);
                if (!abilities.isEmpty()) {
                    entries.add(new StaticSource(source, source, playerId, source.getTimestamp(), sourcePosition,
                            abilities));
                }
            }
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard != null) {
                for (Card card : graveyard) {
                    if (card.getStaticEffects().stream()
                            .noneMatch(GraveyardStaticEffect.class::isInstance)) {
                        continue;
                    }
                    if (graveyardAbilitiesLost == null) {
                        graveyardAbilitiesLost = gameQueryService.graveyardCardsHaveLostAllAbilities(gameData);
                    }
                    if (graveyardAbilitiesLost) {
                        break;
                    }
                    entries.add(new StaticSource(new Permanent(card), card, playerId,
                            gameData.graveyardTimestamp(card.getId()), position++,
                            abilitiesOutside(card, GraveyardStaticEffect.class::isInstance, globalWordChange)));
                }
            }
            // CR 314.4: a face-up scheme's static abilities affect the game from the command zone.
            for (Card scheme : gameData.faceUpSchemes(playerId)) {
                entries.add(new StaticSource(new Permanent(scheme), scheme, playerId, 0, position++,
                        abilitiesOutside(scheme, effect -> !(effect instanceof GraveyardStaticEffect)
                                && !(effect instanceof WrappedStackStaticEffect), globalWordChange)));
            }
        }
        // CR 614.12: an entering permanent is judged with its own static abilities, which apply to it alone.
        Permanent entering = enteringPermanent(gameData);
        if (entering != null && board.states().containsKey(entering.getId())
                && gameData.findControllerOf(entering) == null) {
            List<AppliedAbility> abilities = abilitiesOf(gameData, board, entering, false, globalWordChange);
            if (!abilities.isEmpty()) {
                entries.add(new StaticSource(entering, entering, layerSystemService.findEntering(gameData,
                        entering.getId(), (playerId, permanent) -> playerId), Long.MAX_VALUE, position++, abilities));
            }
        }
        // CR 113.6: an instant or sorcery's abilities function while it is on the stack.
        for (StackEntry spell : LayerSystemService.stackStaticSources(gameData)) {
            entries.add(new StaticSource(Permanent.forSpellOnStack(spell), spell, spell.getControllerId(),
                    spell.getStackTimestamp(), position++, abilitiesOutside(spell.getCard(),
                    WrappedStackStaticEffect.class::isInstance, globalWordChange)));
        }
        entries.sort(Comparator.comparingLong(StaticSource::timestamp).thenComparingInt(StaticSource::position));
        return new StaticSources(List.copyOf(entries));
    }

    /** The permanent the running pass judges as it enters, or {@code null}. */
    private Permanent enteringPermanent(GameData gameData) {
        LayerSystemService.Pass pass = layerSystemService.activePass(gameData);
        return pass == null ? null : pass.enteringPermanent();
    }

    /**
     * What the static abilities of a permanent on the battlefield do: those it gained from an effect of its own, its
     * printed ones and those the pass gave it. A permanent that lost its abilities, or a land whose printed ones a new
     * land type removed (CR 305.7), has none of the first two in layer 7 either (CR 613.8a).
     */
    private List<AppliedAbility> abilitiesOf(GameData gameData, LayerSystemService.LayeredBoardState board,
                                             Permanent source, boolean gainedFromItself,
                                             List<TextReplacement> globalWordChange) {
        List<AppliedAbility> abilities = new ArrayList<>();
        CharacteristicState state = board.states().get(source.getId());
        boolean abilitiesGone = state != null && (state.isLosesAllAbilities() || state.isLosesAllNonManaAbilities()
                || state.isPrintedAbilitiesRemoved());
        List<TextReplacement> textChanges = gameData.textReplacements(source.getId());
        if (!abilitiesGone && gainedFromItself && !source.isAttached()) {
            synchronized (gameData.floatingEffects) {
                for (FloatingContinuousEffect floating : gameData.floatingEffects) {
                    if (floating.effect() instanceof GrantStaticEffectToSourceEffect grant
                            && source.getId().equals(floating.sourcePermanentId())
                            && source.getId().equals(floating.affectedPermanentId())) {
                        StaticEffectHandler handler = staticEffectRegistry.getHandler(grant.staticEffect());
                        StaticEffectHandler own = staticEffectRegistry.getSelfHandler(grant.staticEffect());
                        addAbility(abilities, TextChangeTransformer.transform(grant.staticEffect(), textChanges,
                                globalWordChange), handler, own != null ? own : handler);
                    }
                }
            }
        }
        if (!abilitiesGone && !source.isFaceDown()) {
            for (CardEffect effect : source.getCard().getStaticEffects()) {
                if (effect instanceof GraveyardStaticEffect || effect instanceof WrappedStackStaticEffect
                        || layerSystemService.isExcludedProtectionGrant(gameData, source.getId(), effect)) {
                    continue;
                }
                StaticEffectHandler handler = staticEffectRegistry.getHandler(effect);
                addAbility(abilities, TextChangeTransformer.transform(effect, textChanges, globalWordChange), handler,
                        appliesToItsOwnSourceInStaticPass(board, source, effect) ? handler : null);
            }
        }
        if (state != null) {
            for (CardEffect effect : state.getGrantedStaticEffects()) {
                // The wrapper marks a triggered ability the source has now; it grants nothing onward.
                if (effect instanceof GrantTriggeredAbilityEffect) {
                    continue;
                }
                StaticEffectHandler handler = staticEffectRegistry.getHandler(effect);
                // A boost the source was given is applied to the source with its own abilities.
                addAbility(abilities, effect, handler, effect instanceof StaticBoostEffect ? null : handler);
            }
        }
        return List.copyOf(abilities);
    }

    /** The static abilities of an object that isn't a permanent, those that {@code function} where it is. */
    private List<AppliedAbility> abilitiesOutside(Card card, Predicate<CardEffect> function,
                                                  List<TextReplacement> globalWordChange) {
        List<AppliedAbility> abilities = new ArrayList<>();
        for (CardEffect effect : card.getStaticEffects()) {
            if (function.test(effect)) {
                addAbility(abilities, TextChangeTransformer.transform(effect, List.of(), globalWordChange),
                        staticEffectRegistry.getHandler(effect), null);
            }
        }
        return List.copyOf(abilities);
    }

    private static void addAbility(List<AppliedAbility> abilities, CardEffect effect, StaticEffectHandler handler,
                                   StaticEffectHandler ownHandler) {
        if (handler != null || ownHandler != null) {
            abilities.add(new AppliedAbility(effect, handler, ownHandler,
                    LayerSystemService.appliesAfterThePass(effect)));
        }
    }

    StaticBonus finish(
            GameData gameData, LayerSystemService.LayeredBoardState board,
            Permanent target, UUID targetControllerId) {
        LayerSystemService.Pass pass = layerSystemService.activePass(gameData);
        // Asked in the middle of another finish, a permanent's answer may be a preliminary one.
        boolean mayBeKept = targetControllerId == null && !isFinishing() && pass != null && pass.board() == board
                && pass.isBoardReady();
        BoardWork work = board.finish();
        Map<Permanent, StaticBonus> kept = mayBeKept ? work.bonuses : null;
        StaticBonus known = kept != null ? kept.get(target) : null;
        if (known != null && !STATIC_SOURCE_CACHE_VERIFIED) {
            return known;
        }
        StaticBonus bonus = assembleStaticBonusInternal(gameData, board, target, targetControllerId, null, null);
        if (known != null && !known.equals(bonus)) {
            throw new IllegalStateException("The static bonus of " + target.getCard().getName() + " changed on one"
                    + " layered board: what it reads is missing in the fingerprint (known " + known + ", now " + bonus
                    + ")");
        }
        if (mayBeKept && known == null) {
            decideKeptBonuses(gameData, work);
            kept = work.bonuses;
            // A snapshot of a permanent has its id, but nothing tells when it changes.
            if (kept != null && kept.containsKey(target) && ownPowerToughnessIsSettled(board, target)) {
                kept.put(target, bonus);
            }
        }
        return bonus;
    }

    /**
     * Prepares the bonuses kept on a board, with a {@code null} value for each permanent on the battlefield, unless an
     * ability that changes power and toughness reads what the board's fingerprint doesn't cover: then each query has
     * to finish a permanent again. The first finish collects the sources this judges.
     */
    private void decideKeptBonuses(GameData gameData, BoardWork work) {
        if (work.bonusesDecided || work.sources == null) {
            return;
        }
        if (gameData.planechase == null && emblemsAreSettled(gameData)
                && work.sources.entries().stream().allMatch(source -> source.abilities().stream()
                .allMatch(ability -> !ability.afterThePass()
                        || ConditionBoardStability.settlesPowerToughness(ability.effect())))) {
            Map<Permanent, StaticBonus> bonuses = new IdentityHashMap<>();
            gameData.forEachPermanent((controllerId, permanent) -> bonuses.put(permanent, null));
            work.bonuses = bonuses;
        }
        work.bonusesDecided = true;
    }

    private static boolean emblemsAreSettled(GameData gameData) {
        for (Emblem emblem : gameData.emblems) {
            for (CardEffect effect : emblem.staticEffects()) {
                if (LayerSystemService.appliesAfterThePass(effect)
                        && !ConditionBoardStability.settlesPowerToughness(effect)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether the abilities that define or change the permanent's own power and toughness read the board alone. */
    private boolean ownPowerToughnessIsSettled(LayerSystemService.LayeredBoardState board, Permanent permanent) {
        return areSettled(permanent.getCard().getStaticEffects())
                && areSettled(board.states().get(permanent.getId()).getGrantedStaticEffects());
    }

    private boolean areSettled(List<CardEffect> effects) {
        for (CardEffect effect : effects) {
            if (staticEffectRegistry.getSelfHandler(effect) != null && LayerSystemService.appliesAfterThePass(effect)
                    && !ConditionBoardStability.settlesPowerToughness(effect)) {
                return false;
            }
        }
        return true;
    }

    /** With a non-null {@code explain} list, additionally records one attribution line per
     *  contributing source by diffing the accumulator around each source's handlers. Only the
     *  view-building path passes a recorder; rules-code callers pay no diffing cost. */
    private StaticBonus assembleStaticBonus(GameData gameData, LayerSystemService.LayeredBoardState board,
                                            Permanent target, List<ModifierLine> explain,
                                            List<GrantedEffectAttribution> explainEffects) {
        return assembleStaticBonusInternal(gameData, board, target, null, explain, explainEffects);
    }

    private StaticBonus assembleStaticBonusInternal(
            GameData gameData, LayerSystemService.LayeredBoardState board,
            Permanent target, UUID targetControllerId, List<ModifierLine> explain,
            List<GrantedEffectAttribution> explainEffects) {
        Set<UUID> inProgress = ASSEMBLY_IN_PROGRESS.get();
        boolean tracked = inProgress.add(target.getId());
        try {
            return assembleStaticBonusUnguarded(
                    gameData, board, target, targetControllerId, explain, explainEffects);
        } finally {
            if (tracked) {
                inProgress.remove(target.getId());
            }
        }
    }

    private StaticBonus assembleStaticBonusUnguarded(
            GameData gameData, LayerSystemService.LayeredBoardState board,
            Permanent target, UUID targetControllerId, List<ModifierLine> explain,
            List<GrantedEffectAttribution> explainEffects) {
        boolean isNaturalCreature = gameQueryService.hasCardType(target, CardType.CREATURE);
        // The pass applied layers 3 to 7b (CR 613.1): what a handler run here gives in layers 5 and 6 is discarded.
        StaticBonusAccumulator accumulator = new StaticBonusAccumulator();
        accumulator.setLayeredOutputsSuppressed(true);
        boolean onBoard = board.states().containsKey(target.getId());
        UUID resolvedTargetControllerId = targetControllerId;
        if (resolvedTargetControllerId == null) {
            for (UUID playerId : gameData.orderedPlayerIds) {
                List<Permanent> bf = gameData.playerBattlefields.get(playerId);
                if (bf != null && bf.contains(target)) {
                    resolvedTargetControllerId = playerId;
                    break;
                }
            }
            if (resolvedTargetControllerId == null) {
                resolvedTargetControllerId = layerSystemService.findEntering(gameData, target.getId(),
                        (playerId, entering) -> playerId);
            }
        }
        Permanent entering = enteringPermanent(gameData);
        for (StaticSource entry : staticSources(gameData, board).entries()) {
            Permanent source = entry.permanent();
            boolean itself = source.getId().equals(target.getId());
            if (source == entering && !itself) {
                continue;
            }
            StaticEffectContext context = null;
            AccumulatorSnapshot beforeSource = null;
            for (AppliedAbility ability : entry.abilities()) {
                StaticEffectHandler handler = itself ? ability.ownHandler() : ability.handler();
                if (handler == null || onBoard && !ability.afterThePass()) {
                    continue;
                }
                // "As long as enchanted artifact isn't a creature" is judged as the pass applies it: an artifact that
                // isn't on the board was never found not to be one.
                if (!onBoard && ability.effect() instanceof EnchantedPermanentBecomesCreatureEffect becomes
                        && becomes.powerToughnessEqualsManaValue()
                        && !board.earlyTargets(becomes).contains(target.getId())) {
                    continue;
                }
                if (context == null) {
                    context = new StaticEffectContext(source, target, entry.controllerId(),
                            entry.controllerId().equals(resolvedTargetControllerId), gameData);
                    beforeSource = explain != null ? AccumulatorSnapshot.of(accumulator) : null;
                }
                handler.apply(context, ability.effect(), accumulator);
            }
            if (beforeSource != null) {
                GameText sourceText = GameText.of(FaceDownVisibility.ref(gameData, source));
                ModifierLine line = beforeSource.diff(sourceText, accumulator, false);
                if (!line.isEmpty()) {
                    explain.add(line);
                }
                recordGrantedEffectDiff(beforeSource, sourceText, accumulator, explainEffects);
            }
        }
        List<TextReplacement> globalWordChange = TextChangeTransformer.globalColorWordReplacements(gameData);
        if (gameData.planechase != null) {
            UUID controller = gameData.planechase.controllerId;
            for (var planar : gameData.planechase.faceUp) {
                StaticEffectContext context = new StaticEffectContext(null, target, controller,
                        controller.equals(resolvedTargetControllerId), gameData, planar);
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    StaticEffectHandler handler = onBoard && !LayerSystemService.appliesAfterThePass(effect)
                            ? null : staticEffectRegistry.getHandler(effect);
                    if (handler != null) {
                        handler.apply(context, effect, accumulator);
                    }
                }
            }
        }

        // An object with no state isn't in the pass: what gives it abilities below is kept.
        accumulator.setLayeredOutputsSuppressed(onBoard);
        for (Emblem emblem : gameData.emblems) {
            if (!emblem.controllerId().equals(resolvedTargetControllerId)) continue;
            AccumulatorSnapshot beforeEmblem = explain != null ? AccumulatorSnapshot.of(accumulator) : null;
            for (CardEffect effect : emblem.staticEffects()) {
                if (effect instanceof GrantActivatedAbilityEffect grant && !onBoard
                        && emblemNames(gameData, emblem, target, grant.subject())
                        && emblemFilterMatches(gameData, emblem, target, grant.filter())) {
                    accumulator.addActivatedAbility(grant.ability());
                } else if (effect instanceof DynamicStaticBoostEffect boost
                        && emblemNames(gameData, emblem, target, boost.subject())
                        && emblemFilterMatches(gameData, emblem, target, boost.filter())) {
                    AmountContext amountContext = boost.amountsFromTarget()
                            ? AmountContext.forStaticEffect(target, resolvedTargetControllerId)
                            : AmountContext.forStaticEffect(null, emblem.controllerId());
                    accumulator.addPower(amountEvaluationService.evaluate(gameData, boost.powerBoost(), amountContext));
                    accumulator.addToughness(amountEvaluationService.evaluate(gameData, boost.toughnessBoost(), amountContext));
                } else if (effect instanceof StaticBoostEffect boost
                        // Recursion-safe: isCreature(gameData, target) re-enters computeStaticBonus for
                        // this same target (this method IS the assembly), so an emblem's "creatures you
                        // control get +1/+0" (Sorin, Lord of Innistrad) is judged on the board the pass
                        // already computed (emblemNames).
                        && emblemNames(gameData, emblem, target, boost.subject())
                        && emblemFilterMatches(gameData, emblem, target, boost.filter())) {
                    accumulator.addPower(boost.powerBoost());
                    accumulator.addToughness(boost.toughnessBoost());
                    accumulator.addKeywords(boost.grantedKeywords());
                } else if (effect instanceof GrantKeywordEffect grant && !onBoard
                        && emblemNames(gameData, emblem, target, grant.subject())
                        && emblemFilterMatches(gameData, emblem, target, grant.filter())) {
                    accumulator.addKeywords(grant.keywords());
                } else if (effect instanceof SetBasePowerToughnessEffect setPT && !onBoard
                        && emblemNames(gameData, emblem, target, setPT.subject())
                        && emblemFilterMatches(gameData, emblem, target, setPT.filter())) {
                    accumulator.setBasePTOverride(setPT.power(), setPT.toughness());
                } else if (effect instanceof GrantTriggeredAbilityEffect grant && !onBoard
                        && emblemNames(gameData, emblem, target, grant.subject())
                        && emblemFilterMatches(gameData, emblem, target, grant.filter())) {
                    accumulator.addGrantedEffect(grant);
                }
            }
            if (beforeEmblem != null) {
                ModifierLine line = beforeEmblem.diff(emblem.source(), accumulator, false);
                if (!line.isEmpty()) {
                    explain.add(line);
                }
                recordGrantedEffectDiff(beforeEmblem, emblem.source(), accumulator, explainEffects);
            }
        }

        // Resolved P/T boosts ("gets +3/+3 until end of turn", Riding the Dilu Horse's indefinite buff): floating
        // PowerToughnessBoostEffects on this permanent with their own durations. They have no static-slot
        // source, so they are read here rather than through a handler: the additive +X/+Y (7c, CR 613.4c) applies
        // while the effect lasts; several stack additively. Each is attributed to the card that made it.
        // A permanent that left has the boosts it had as it left: its last-known information (CR 608.2h).
        List<FloatingContinuousEffect> departedEffects = gameData.departedPermanentEffects.get(target.getId());
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floating : departedEffects == null ? gameData.floatingEffects
                    : gameQueryService.concat(gameData.floatingEffects, departedEffects)) {
                if (floating.effect() instanceof PowerToughnessBoostEffect buff
                        && target.getId().equals(floating.affectedPermanentId())) {
                    AccumulatorSnapshot beforeBuff = explain != null ? AccumulatorSnapshot.of(accumulator) : null;
                    accumulator.addPower(buff.powerBoost());
                    accumulator.addToughness(buff.toughnessBoost());
                    if (beforeBuff != null) {
                        ModifierLine line = beforeBuff.diff(floating.sourceCardName() != null
                                ? FaceDownVisibility.effectSource(gameData, floating)
                                : GameText.plain("Indefinite buff"), accumulator, false);
                        if (!line.isEmpty()) {
                            explain.add(line);
                        }
                    }
                }
            }
        }
        AccumulatorSnapshot beforeIndefinite = explain != null ? AccumulatorSnapshot.of(accumulator) : null;
        // A perpetual P/T change is made to the card; a face-down permanent has none of its card's characteristics
        // (CR 708.2a), so it applies once the permanent is turned face up.
        CardPowerToughnessModifier perpetualModifier = target.isFaceDown() ? null
                : gameData.perpetualCardPowerToughnessModifiers.get(target.getCard().getId());
        if (perpetualModifier != null) {
            accumulator.addPower(perpetualModifier.power());
            accumulator.addToughness(perpetualModifier.toughness());
        }
        // A change made to the physical card while it was elsewhere (in a hand, a library) stays with it when it
        // enters as a copy of something else; a copy's own card is read above.
        CardPowerToughnessModifier physicalCardModifier = target.isFaceDown() || target.getOriginalCard() == null
                || target.getOriginalCard().getId().equals(target.getCard().getId()) ? null
                : gameData.perpetualCardPowerToughnessModifiers.get(target.getOriginalCard().getId());
        if (physicalCardModifier != null) {
            accumulator.addPower(physicalCardModifier.power());
            accumulator.addToughness(physicalCardModifier.toughness());
        }
        if (beforeIndefinite != null) {
            ModifierLine line = beforeIndefinite.diff(GameText.plain("Indefinite buff"), accumulator, false);
            if (!line.isEmpty()) {
                explain.add(line);
            }
        }

        // Handle characteristic-defining abilities (self-referencing static effects like */* P/T)
        CharacteristicState state = board.states().get(target.getId());
        AccumulatorSnapshot beforeSelf = explain != null ? AccumulatorSnapshot.of(accumulator) : null;
        accumulator.setLayeredOutputsSuppressed(true);
        for (CardEffect effect : target.getCard().getStaticEffects()) {
            if (target.isFaceDown()) continue;
            if (onBoard && !LayerSystemService.appliesAfterThePass(effect)) continue;
            if (effect instanceof GraveyardStaticEffect || effect instanceof WrappedStackStaticEffect) {
                continue;
            }
            // An ability borrower's only output is the layer-6 abilities the layered pass gives it at its place in
            // the layer's order (CR 613.8b). Read while the pass is still applying layer 6, a borrower has only what
            // layer 6 gave it so far, so a borrower applied earlier doesn't see a lender's borrowing that comes later.
            if (effect instanceof GainActivatedAbilitiesOfOwnCreaturesEffect) {
                continue;
            }
            if (state != null
                    && (state.isLosesAllAbilities() || state.isLosesAllNonManaAbilities()
                    || state.isPrintedAbilitiesRemoved())
                    && !LayerSystemService.appliesDespiteAbilityLoss(effect)) {
                continue;
            }
            StaticEffectHandler selfHandler = staticEffectRegistry.getSelfHandler(effect);
            if (selfHandler != null) {
                // CR 613.4a: an object whose own static abilities were removed in layer 6
                // ("loses all abilities") contributes no characteristic-defining P/T in 7a —
                // Maro under Merfolk Trickster is 0/0. The removal is NOT retroactive on
                // layers 2-5: type/color contributions the removed abilities already made in
                // earlier layers stay applied (CR 613 layers apply in order; see
                // agent-docs/LAYER_SYSTEM.md §3).
                if (effect instanceof SetPowerToughnessToAmountEffect
                        && state != null && state.isLosesAllAbilities()) {
                    continue;
                }
                selfHandler.apply(new StaticEffectContext(
                                target, target, resolvedTargetControllerId, true, gameData),
                        TextChangeTransformer.transform(effect, gameData.textReplacements(target.getId()),
                                globalWordChange),
                        accumulator);
            }
        }
        if (state != null) {
            for (CardEffect effect : state.getGrantedStaticEffects()) {
                // The wrapper is returned below as a granted ability, not re-applied as a grant.
                if (effect instanceof GrantTriggeredAbilityEffect || !LayerSystemService.appliesAfterThePass(effect)) {
                    continue;
                }
                StaticEffectHandler selfHandler = staticEffectRegistry.getSelfHandler(effect);
                if (selfHandler != null) {
                    selfHandler.apply(new StaticEffectContext(
                            target, target, resolvedTargetControllerId, true, gameData), effect, accumulator);
                }
            }
        }
        accumulator.setLayeredOutputsSuppressed(onBoard);
        if (beforeSelf != null) {
            // The 7a CDA base line — emitted before the board's 7b lines fold over it.
            GameText targetText = GameText.of(FaceDownVisibility.ref(gameData, target));
            ModifierLine line = beforeSelf.diff(targetText, accumulator, true);
            if (!line.isEmpty()) {
                explain.add(line);
            }
            recordGrantedEffectDiff(beforeSelf, targetText, accumulator, explainEffects);
        }

        int honePower = honeCounterPowerBonus(gameData, target);
        if (honePower > 0 && (isNaturalCreature
                || gameQueryService.isCreatureInStaticPass(board, target)
                || accumulator.isAnimatedCreature()
                || accumulator.isSelfBecomeCreature())) {
            accumulator.addPower(honePower);
        }

        // Sublayer 7b: the timestamp-resolved base P/T from the layered pass overrides the base
        // decided so far (the 7a CDA applied just above, or the intrinsic base). CR 613.4:
        // 7a applies before 7b, so the latest-timestamp setter beats the CDA regardless of when
        // either arrived; a component no 7b entry set (power-only exchange) keeps the 7a/ladder
        // value. Precedence between setters lives entirely in LayerSystemService.applyLayer7b.
        LayerSystemService.BasePt basePt7b = board.basePt7b().get(target.getId());
        if (basePt7b != null) {
            Integer accumulatedBasePower = accumulator.getBasePowerOverride();
            Integer accumulatedBaseToughness = accumulator.getBaseToughnessOverride();
            int basePower = basePt7b.power() != null ? basePt7b.power()
                    : accumulatedBasePower != null ? accumulatedBasePower
                    : target.getBasePower();
            int baseToughness = basePt7b.toughness() != null ? basePt7b.toughness()
                    : accumulatedBaseToughness != null ? accumulatedBaseToughness
                    : target.getBaseToughness();
            accumulator.setBasePTOverride(basePower, baseToughness);
        } else if (state == null) {
            // A departed snapshot has no 7b entry on the board: the base-P/T setters still on its id are part
            // of its last-known characteristics (CR 608.2h), applied in timestamp order (CR 613.7).
            GameQueryService.BasePtOnId base = gameQueryService.floatingBasePt(gameData, target.getId());
            if (base != null) {
                Integer accumulatedBasePower = accumulator.getBasePowerOverride();
                Integer accumulatedBaseToughness = accumulator.getBaseToughnessOverride();
                accumulator.setBasePTOverride(
                        base.power() != null ? base.power()
                                : accumulatedBasePower != null ? accumulatedBasePower : target.getBasePower(),
                        base.toughness() != null ? base.toughness()
                                : accumulatedBaseToughness != null ? accumulatedBaseToughness : target.getBaseToughness());
            }
        }

        // A permanent off the battlefield (a departed snapshot) has no layered state: its one-shot
        // type and keyword grants and keyword removals are still floating effects on its id and count
        // as its last-known characteristics, with the keywords baked into the snapshot (CR 608.2h).
        if (state == null) {
            for (var floating : gameData.floatingEffectsOnPermanent(target.getId(),
                    GrantCardTypeEffect.class, GrantSubtypeEffect.class,
                    GrantAllCreatureTypesToOwnCreaturesEffect.class, GrantKeywordEffect.class,
                    RemoveKeywordEffect.class)) {
                if (floating.effect() instanceof GrantCardTypeEffect grant) {
                    accumulator.getGrantedCardTypes().add(grant.cardType());
                } else if (floating.effect() instanceof GrantSubtypeEffect grant && !grant.overriding()) {
                    accumulator.addGrantedSubtype(grant.subtype());
                } else if (floating.effect() instanceof GrantAllCreatureTypesToOwnCreaturesEffect) {
                    CardSubtype.creatureTypes().forEach(accumulator::addGrantedSubtype);
                } else if (floating.effect() instanceof GrantKeywordEffect grant
                        && !gameData.losesAllAbilitiesByEffect(target)) {
                    accumulator.addKeywords(grant.keywords());
                } else if (floating.effect() instanceof RemoveKeywordEffect removal) {
                    accumulator.removeKeyword(removal.keyword());
                }
            }
            if (target.getLastKnownKeywords() != null) {
                accumulator.addKeywords(target.getLastKnownKeywords());
            }
        }

        TypeChange types = state != null ? typeChange(gameData, target, state)
                : new TypeChange(accumulator.getGrantedSubtypes(), Set.of(), accumulator.getGrantedCardTypes(),
                        accumulator.isCardTypeOverriding(), Set.of(), accumulator.getName());

        // Sublayer 7d: the parity of the active floating switch effects, resolved by the
        // layered pass; the effective-P/T queries swap the finished 7a-7c values when set.
        boolean ptSwitched = board.switchedPt7d().contains(target.getId());

        boolean layeredTouched = state != null
                && (board.l56Touched().contains(target.getId()) || basePt7b != null || ptSwitched);
        // Whether an effect made it a creature: the finished layer 4 says so (CR 613.1d).
        boolean animatedCreature = state != null ? !isNaturalCreature && state.hasCardType(CardType.CREATURE)
                : accumulator.isAnimatedCreature() || accumulator.isSelfBecomeCreature()
                || gameData.animatedByFloatingEffect(target.getId());
        if (!isNaturalCreature
                && !animatedCreature
                && !layeredTouched
                && (onBoard || accumulator.getKeywords().isEmpty()
                && accumulator.getRemovedKeywords().isEmpty()
                && accumulator.getGrantedActivatedAbilities().isEmpty()
                && accumulator.getGrantedEffects().isEmpty())
                && types.changesNothing()
                && accumulator.getPower() == 0
                && accumulator.getToughness() == 0
                && !accumulator.isBasePTOverridden()) {
            return StaticBonus.NONE;
        }

        ColorsAndAbilities layered = state != null ? colorsAndAbilities(state)
                : colorsAndAbilitiesOffTheBoard(gameData, target, accumulator);
        return new StaticBonus(accumulator.getPower(), accumulator.getToughness(), layered.keywords(),
                layered.protectionColors(), layered.removedProtectionColors(),
                state != null && state.isPrintedProtectionRemoved(), animatedCreature,
                layered.activatedAbilities(), layered.effects(), layered.colors(),
                types.grantedSubtypes(), types.removedSubtypes(), types.grantedCardTypes(),
                types.grantedSupertypes(), layered.colorOverriding(), types.cardTypeOverriding(),
                layered.removedKeywords(), accumulator.isBasePTOverridden(),
                accumulator.getBasePowerOverride() != null ? accumulator.getBasePowerOverride() : 0,
                accumulator.getBaseToughnessOverride() != null ? accumulator.getBaseToughnessOverride() : 0,
                state != null ? state.isLosesAllAbilities() : accumulator.isLosesAllAbilities(),
                state != null ? state.isLosesAllNonManaAbilities() : accumulator.isLosesAllNonManaAbilities(),
                ptSwitched, types.name(), state != null && state.isTurnFaceUpPrevented(),
                state != null && state.isTokenized());
    }

    /** What the finished layers 5 and 6 say about a permanent, as a {@link StaticBonus} words it. */
    private record ColorsAndAbilities(Set<Keyword> keywords, Set<Keyword> removedKeywords, Set<CardColor> colors,
                                      boolean colorOverriding, Set<CardColor> protectionColors,
                                      Set<CardColor> removedProtectionColors,
                                      List<ActivatedAbility> activatedAbilities, List<CardEffect> effects) {
    }

    /** Every keyword the permanent has, and what else it has beyond its own colors and abilities. */
    private static ColorsAndAbilities colorsAndAbilities(CharacteristicState state) {
        Set<Keyword> keywords = EnumSet.noneOf(Keyword.class);
        keywords.addAll(state.getKeywords());
        Set<Keyword> removedKeywords = EnumSet.noneOf(Keyword.class);
        for (Keyword seeded : state.getSeededKeywords()) {
            if (!keywords.contains(seeded)) {
                removedKeywords.add(seeded);
            }
        }
        Set<CardColor> colors = EnumSet.noneOf(CardColor.class);
        colors.addAll(state.getColors());
        if (!state.isColorsOverridden()) {
            colors.removeAll(state.getSeededColors());
        }
        Set<CardColor> protectionColors = EnumSet.noneOf(CardColor.class);
        protectionColors.addAll(state.getProtectionColors());
        Set<CardColor> removedProtectionColors = EnumSet.noneOf(CardColor.class);
        removedProtectionColors.addAll(state.getRemovedProtectionColors());
        removedProtectionColors.removeAll(protectionColors);
        return new ColorsAndAbilities(keywords, removedKeywords, colors, state.isColorsOverridden(), protectionColors,
                removedProtectionColors, new ArrayList<>(state.getGrantedActivatedAbilities()),
                new ArrayList<>(state.getGrantedStaticEffects()));
    }

    /**
     * The same for a permanent the pass has no state for, which left the battlefield or never entered: the keywords of
     * its card and what the assembly found on its id (CR 608.2h).
     */
    private static ColorsAndAbilities colorsAndAbilitiesOffTheBoard(GameData gameData, Permanent permanent,
                                                                    StaticBonusAccumulator found) {
        Set<Keyword> keywords = new HashSet<>(found.getKeywords());
        if (!gameData.losesAllAbilitiesByEffect(permanent)) {
            keywords.addAll(permanent.getCard().getKeywords());
        }
        keywords.removeAll(found.getRemovedKeywords());
        return new ColorsAndAbilities(keywords, found.getRemovedKeywords(), found.getGrantedColors(),
                found.isColorOverriding(), found.getProtectionColors(), Set.of(),
                found.getGrantedActivatedAbilities(), found.getGrantedEffects());
    }

    /**
     * What the effects of layers 3 and 4 made of a permanent, as the difference from its card (or from what it is face
     * down): the subtypes it gained and lost, all its card types if they changed, its new supertypes and its new name.
     */
    private record TypeChange(List<CardSubtype> grantedSubtypes, Set<CardSubtype> removedSubtypes,
                              Set<CardType> grantedCardTypes, boolean cardTypeOverriding,
                              Set<CardSupertype> grantedSupertypes, String name) {

        boolean changesNothing() {
            return grantedSubtypes.isEmpty() && removedSubtypes.isEmpty() && grantedCardTypes.isEmpty()
                    && !cardTypeOverriding && grantedSupertypes.isEmpty() && name == null;
        }
    }

    private TypeChange typeChange(GameData gameData, Permanent permanent, CharacteristicState state) {
        Collection<CardSubtype> ownSubtypes = permanent.isFaceDown() ? permanent.getFaceDownSubtypes()
                : permanent.getCard().getSubtypes();
        // The keyword stands for every creature type of a changeling (CR 702.73a).
        boolean changeling = state.hasKeyword(Keyword.CHANGELING);
        List<CardSubtype> grantedSubtypes = new ArrayList<>();
        for (CardSubtype subtype : state.getSubtypes()) {
            if (!(changeling && subtype.isCreatureType()) && !ownSubtypes.contains(subtype)) {
                grantedSubtypes.add(subtype);
            }
        }
        Set<CardSubtype> removedSubtypes = EnumSet.noneOf(CardSubtype.class);
        for (CardSubtype subtype : ownSubtypes) {
            if (!state.hasSubtype(subtype)) {
                removedSubtypes.add(subtype);
            }
        }
        boolean cardTypeOverriding = state.isCardTypesOverridden()
                || !state.getCardTypes().equals(gameQueryService.baseCardTypes(permanent));
        Set<CardSupertype> grantedSupertypes = EnumSet.noneOf(CardSupertype.class);
        grantedSupertypes.addAll(state.getSupertypes());
        grantedSupertypes.removeAll(gameData.supertypesOf(permanent.getCard()));
        if (permanent.getOriginalCard() != null) {
            grantedSupertypes.removeAll(gameData.perpetualCardSupertypes
                    .getOrDefault(permanent.getOriginalCard().getId(), Set.of()));
        }
        // In the order of the enum: the view shows the first as the main type when the printed one is gone.
        Set<CardType> cardTypes = EnumSet.noneOf(CardType.class);
        if (cardTypeOverriding) {
            cardTypes.addAll(state.getCardTypes());
        }
        return new TypeChange(grantedSubtypes, removedSubtypes, cardTypes, cardTypeOverriding, grantedSupertypes,
                Objects.equals(state.getName(), permanent.getCard().getName()) ? null : state.getName());
    }

    /** Hone counters grant their power bonus independently of any ability on the Equipment. */
    private int honeCounterPowerBonus(GameData gameData, Permanent target) {
        int powerBonus = 0;
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            if (battlefield == null) continue;
            for (Permanent equipment : battlefield) {
                if (equipment.isAttached()
                        && target.getId().equals(equipment.getAttachedTo())
                        && gameQueryService.hasEffectiveSubtype(gameData, equipment, CardSubtype.EQUIPMENT)) {
                    powerBonus += equipment.getCounterCount(CounterType.HONE);
                }
            }
        }
        return powerBonus;
    }

    /**
     * Whether a battlefield permanent has anything for a static-bonus assembly to run: a static ability, printed or
     * granted by the layered pass, that sets or changes power and toughness, or a floating static grant to itself. A
     * source with none would add nothing, so the assembly leaves it out instead of visiting every permanent on the
     * battlefield. An ability that sets base power and toughness counts for the objects outside the pass.
     */
    private boolean hasStaticEffectsToApply(LayerSystemService.LayeredBoardState board, Permanent source,
                                                   Set<UUID> selfStaticGrantSourceIds) {
        if (anyAffectsPowerToughness(source.getCard().getStaticEffects())
                || selfStaticGrantSourceIds.contains(source.getId())) {
            return true;
        }
        CharacteristicState state = board.states().get(source.getId());
        return state != null && anyAffectsPowerToughness(state.getGrantedStaticEffects());
    }

    /** Asked for every permanent each time the sources are collected, and most have no static ability: no stream. */
    private boolean anyAffectsPowerToughness(List<CardEffect> effects) {
        if (effects.isEmpty()) {
            return false;
        }
        for (CardEffect effect : effects) {
            if (staticEffectRegistry.getHandler(effect) != null && LayerSystemService.affectsPowerToughness(effect)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The permanents a floating effect grants a static ability of their own, the grants
     * {@link #abilitiesOf} collects.
     */
    private static Set<UUID> floatingSelfStaticGrantSourceIds(GameData gameData) {
        Set<UUID> sourceIds = null;
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floating : gameData.floatingEffects) {
                if (floating.effect() instanceof GrantStaticEffectToSourceEffect
                        && floating.sourcePermanentId() != null
                        && floating.sourcePermanentId().equals(floating.affectedPermanentId())) {
                    if (sourceIds == null) {
                        sourceIds = new HashSet<>();
                    }
                    sourceIds.add(floating.sourcePermanentId());
                }
            }
        }
        return sourceIds == null ? Set.of() : sourceIds;
    }

    /**
     * Whether an emblem's static ability names {@code target}, a permanent of the emblem's controller: an emblem has
     * no source permanent, so its sets are the ones it names of its controller's.
     */
    private boolean emblemNames(GameData gameData, Emblem emblem, Permanent target, PermanentSubject subject) {
        return subject instanceof PermanentSubject.ControlledBy
                && subjectResolutionService.names(gameData, null, emblem.controllerId(), emblem.controllerId(),
                target, subject, gameQueryService.assemblyReads());
    }

    /**
     * Whether {@code target} matches the filter of an emblem's static ability, judged on the board the running pass has
     * computed, so the types continuous effects give and take in layer 4 count (CR 613.1d) without computing the static
     * bonus of {@code target} again.
     */
    private boolean emblemFilterMatches(GameData gameData, Emblem emblem, Permanent target, PermanentPredicate filter) {
        return predicateEvaluationService.matchesStaticFilter(target, filter,
                FilterContext.of(gameData).withSourceControllerId(emblem.controllerId()));
    }

    /**
     * Whether a source's own static effect applies to the source itself in the regular (non-self)
     * static pass. Only {@link BoostCreaturesOfChosenColorEffect} does: it has no self handler, yet
     * "creatures you control of the chosen color" covers its own source once that is a creature.
     * Scopes with an explicit self-inclusive variant ({@code ALL_OWN_CREATURES}) are applied once by
     * their self handlers instead.
     */
    private boolean appliesToItsOwnSourceInStaticPass(LayerSystemService.LayeredBoardState board,
                                                      Permanent source, CardEffect effect) {
        return effect instanceof BoostCreaturesOfChosenColorEffect && gameQueryService.isCreatureInStaticPass(board, source);
    }

    /** Whether this thread is finishing a permanent. */
    static boolean isFinishing() {
        return !ASSEMBLY_IN_PROGRESS.get().isEmpty();
    }
}
