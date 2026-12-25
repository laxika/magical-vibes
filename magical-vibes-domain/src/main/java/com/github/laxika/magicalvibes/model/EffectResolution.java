package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.IndependentlyTargetedGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.TargetedGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ChangeColorTextEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DivisionMode;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.EarthbendTargetLandEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDividedDamageEffect;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.condition.Overloaded;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.amount.ManaSpentToCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.amount.ColorManaPairsSpentToCast;
import com.github.laxika.magicalvibes.model.amount.Divided;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.HalvedRoundedUp;
import com.github.laxika.magicalvibes.model.amount.Max;
import com.github.laxika.magicalvibes.model.amount.Min;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.ColorSpentToCast;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.TeamworkCostPaid;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Utility class for computing targeting from a resolved effect list.
 * <p>
 * All targeting decisions should go through this class instead of asking Card directly.
 * Effects are "resolved" by unwrapping conditional wrappers (kicker, modal) based on
 * casting choices, then computing targeting from the concrete effects that will actually fire.
 */
public final class EffectResolution {

    private EffectResolution() {}

    /**
     * Resolves a raw effect list by unwrapping conditional wrappers based on casting choices.
     * <ul>
     *   <li>Kicker {@link ConditionalReplacementEffect}: resolves to the base or upgraded effect</li>
     *   <li>{@link ChooseOneEffect}: resolves to the chosen mode's effect</li>
     *   <li>Other {@link ConditionalReplacementEffect} conditions (metalcraft, morbid, etc.):
     *       kept as-is because their condition depends on game state at resolution time,
     *       not casting time</li>
     * </ul>
     *
     * @param rawEffects the unresolved effect list from the card
     * @param kicked     whether the spell is kicked (null if unknown or not a kicker spell)
     * @param modeIndex  the chosen modal index for ChooseOneEffect (null if not modal)
     * @return the resolved effect list containing only the effects that will fire
     */
    public static List<CardEffect> resolveEffects(List<CardEffect> rawEffects, Boolean kicked, Integer modeIndex) {
        return resolveEffects(rawEffects, kicked, null, modeIndex);
    }

    /**
     * Expands conditional branches when locating effects that contribute specialized cast-time
     * targeting behavior. The actual condition is still evaluated only during resolution.
     */
    public static List<CardEffect> expandConditionalTargetingEffects(List<CardEffect> rawEffects) {
        List<CardEffect> expanded = new ArrayList<>();
        for (CardEffect effect : rawEffects) {
            collectConditionalTargetingEffects(effect, expanded);
        }
        return List.copyOf(expanded);
    }

    /**
     * The "up to N target cards in graveyards" a spell's steps name ({@link CardSubject.TargetGraveyardCards}), which the
     * cast path asks for as the spell is cast; {@code null} when no step names one. The steps looked into are those
     * that can name it ({@link PutCardsIntoLibraryEffect}, {@link PutCardsIntoHandEffect},
     * {@link PutCardsOntoBattlefieldEffect}, {@link ChooseCardEffect},
     * {@link ExileCardsEffect#cards}),
     * also as "the rest" ({@link CardSubject.Except}), inside a {@link SequenceEffect} or either branch of a condition.
     */
    public static CardSubject.TargetGraveyardCards targetGraveyardCards(List<CardEffect> rawEffects) {
        for (CardEffect effect : expandConditionalTargetingEffects(rawEffects)) {
            CardSubject.TargetGraveyardCards found = switch (effect) {
                case SequenceEffect sequence -> targetGraveyardCards(sequence.steps());
                case PutCardsIntoLibraryEffect put -> targetGraveyardCards(put.cards());
                case PutCardsIntoHandEffect put -> targetGraveyardCards(put.cards());
                case PutCardsOntoBattlefieldEffect put -> targetGraveyardCards(put.cards());
                case ChooseCardEffect choose -> targetGraveyardCards(choose.cards());
                case ExileCardsEffect exile when exile.cards() != null -> targetGraveyardCards(exile.cards());
                default -> null;
            };
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static CardSubject.TargetGraveyardCards targetGraveyardCards(CardSubject cards) {
        return switch (cards) {
            case CardSubject.TargetGraveyardCards targets -> targets;
            case CardSubject.Except except -> targetGraveyardCards(except.cards());
            default -> null;
        };
    }

    /**
     * Selects spell-effect branches whose condition depends only on whether the spell was cast for
     * an alternate cost. This choice is made during casting, before targets are announced, so
     * specialized target selectors (such as graveyard card choices) see only the branch that will
     * resolve.
     */
    public static List<CardEffect> resolveAlternateCostEffects(List<CardEffect> rawEffects,
                                                                 boolean alternateCost) {
        List<CardEffect> resolved = new ArrayList<>(rawEffects.size());
        for (CardEffect effect : rawEffects) {
            if (effect instanceof ConditionalReplacementEffect replacement) {
                Boolean conditionResult = alternateCostConditionResult(replacement.condition(), alternateCost);
                if (conditionResult != null) {
                    resolved.add(conditionResult ? replacement.upgradedEffect() : replacement.baseEffect());
                    continue;
                }
            } else if (effect instanceof ConditionalEffect conditional) {
                Boolean conditionResult = alternateCostConditionResult(conditional.condition(), alternateCost);
                if (conditionResult != null) {
                    if (conditionResult) {
                        resolved.add(conditional.wrapped());
                    }
                    continue;
                }
            }
            resolved.add(effect);
        }
        return resolved;
    }

    private static Boolean alternateCostConditionResult(Condition condition, boolean alternateCost) {
        if (condition instanceof CastForAlternateCost) {
            return alternateCost;
        }
        if (condition instanceof NotCondition not && not.inner() instanceof CastForAlternateCost) {
            return !alternateCost;
        }
        return null;
    }

    private static void collectConditionalTargetingEffects(CardEffect effect, List<CardEffect> expanded) {
        if (effect == null) {
            return;
        }
        if (effect instanceof ConditionalReplacementEffect replacement) {
            collectConditionalTargetingEffects(replacement.baseEffect(), expanded);
            collectConditionalTargetingEffects(replacement.upgradedEffect(), expanded);
        } else if (effect instanceof ConditionalEffect conditional) {
            collectConditionalTargetingEffects(conditional.wrapped(), expanded);
        } else {
            expanded.add(effect);
        }
    }

    /**
     * As {@link #resolveEffects(List, Boolean, Integer)}, but also unwraps the overload text change
     * (CR 702.96a): an {@code Overloaded} {@link ConditionalReplacementEffect} resolves to its
     * upgraded ("each") branch when the spell was cast for its overload cost and to the printed
     * ("target") branch otherwise. Because the two branches differ in target shape — CR 702.96b says
     * an overloaded spell has no targets — the cast path must resolve with this flag before asking
     * whether a target is required.
     *
     * @param overloaded whether the spell is being cast for its overload cost (null if unknown)
     */
    public static List<CardEffect> resolveEffects(List<CardEffect> rawEffects, Boolean kicked,
                                                  Boolean overloaded, Integer modeIndex) {
        return resolveEffects(rawEffects, kicked, overloaded, modeIndex, null);
    }

    /**
     * Resolves a raw effect list while also selecting the branch of a Teamwork replacement whose
     * target restriction depends on whether the additional cost was paid.
     */
    public static List<CardEffect> resolveEffects(List<CardEffect> rawEffects, Boolean kicked,
                                                  Boolean overloaded, Integer modeIndex,
                                                  Boolean teamworkCostPaid) {
        List<CardEffect> resolved = new ArrayList<>(rawEffects.size());
        for (CardEffect effect : rawEffects) {
            if (effect instanceof ConditionalReplacementEffect cre
                    && cre.condition() instanceof Overloaded && overloaded != null) {
                resolved.add(overloaded ? cre.upgradedEffect() : cre.baseEffect());
            } else if (effect instanceof ConditionalReplacementEffect cre
                    && cre.condition() instanceof Kicked && kicked != null) {
                resolved.add(kicked ? cre.upgradedEffect() : cre.baseEffect());
            } else if (effect instanceof ConditionalReplacementEffect cre
                    && cre.condition() instanceof TeamworkCostPaid && teamworkCostPaid != null) {
                resolved.add(teamworkCostPaid ? cre.upgradedEffect() : cre.baseEffect());
            } else if (effect instanceof ConditionalEffect ce
                    && ce.condition() instanceof Kicked && kicked != null) {
                if (kicked) {
                    resolved.add(ce.wrapped());
                }
            } else if (effect instanceof ChooseOneEffect coe && modeIndex != null) {
                if (coe.choicesRequired() == 1 && coe.choicesMax() == 1) {
                    List<ChooseOneEffect.ChooseOneOption> options = coe.options();
                    if (modeIndex >= 0 && modeIndex < options.size()) {
                        resolved.addAll(options.get(modeIndex).effectsForSelection());
                    } else {
                        resolved.add(effect);
                    }
                } else if (modeIndex < 0) {
                    for (int chosenModeIndex : coe.decodeModeIndices(modeIndex)) {
                        resolved.addAll(coe.options().get(chosenModeIndex).effectsForSelection());
                    }
                } else {
                    resolved.add(effect);
                }
            } else {
                resolved.add(effect);
            }
        }
        return resolved;
    }

    /**
     * Computes the set of target types from a list of effects.
     *
     * @param spellEffects the SPELL slot effects (resolved or unresolved)
     * @param etbEffects   the "when this enters" effects (may be empty)
     * @param isAura       whether the card is an aura
     * @param isEnchantPlayer whether the card is a player-enchanting aura (curse)
     * @return the set of target types these effects can target
     */
    public static Set<TargetType> computeAllowedTargets(List<CardEffect> spellEffects,
                                                         List<CardEffect> etbEffects,
                                                         boolean isAura,
                                                         boolean isEnchantPlayer) {
        Set<TargetType> result = EnumSet.noneOf(TargetType.class);
        if (isAura) {
            if (isEnchantPlayer) {
                result.add(TargetType.PLAYER);
            } else if (!enchantsGraveyardCard(spellEffects) && !enchantsHandCard(spellEffects)) {
                result.add(TargetType.PERMANENT);
            }
        }
        for (CardEffect e : spellEffects) {
            if (e instanceof CostEffect) continue;
            collectTargetTypes(e, result);
        }
        for (CardEffect e : etbEffects) {
            // A "may" ETB ability (e.g. Leonin Relic-Warder's "you may exile target
            // artifact or enchantment") chooses its target when the trigger is put on the
            // stack after the permanent enters (CR 603.3d), never at cast time. It must not
            // make the spell report a cast-time target requirement — otherwise the permanent
            // couldn't be cast when no legal target exists, which is illegal (CR 601.2c only
            // the spell's own targets gate casting). The trigger still resolves its own
            // targeting after entry, doing nothing when there are no legal targets.
            if (e instanceof MayEffect) continue;
            // "You may pay {X}. If you don't, [targeted effect]" (Knight of the Mists) — and the
            // "if you do" shape — choose targets as the trigger goes on the stack
            // after the permanent enters (CR 603.3d), never at cast time. Cast-time targeting
            // would miss the entering permanent itself as a legal target.
            if (e instanceof UnlessPaysEffect) continue;
            TargetSpec spec = e.targetSpec();
            if (spec.admits(TargetPredicate.Kind.PLAYER)) result.add(TargetType.PLAYER);
            if (spec.admits(TargetPredicate.Kind.PERMANENT)) result.add(TargetType.PERMANENT);
        }
        return result;
    }

    /**
     * Returns true if the given effects require a non-spell target (player, permanent, graveyard, or exile).
     */
    public static boolean needsTarget(List<CardEffect> spellEffects,
                                       List<CardEffect> etbEffects,
                                       boolean isAura,
                                       boolean isEnchantPlayer) {
        Set<TargetType> t = computeAllowedTargets(spellEffects, etbEffects, isAura, isEnchantPlayer);
        return t.contains(TargetType.PLAYER) || t.contains(TargetType.PERMANENT)
                || t.contains(TargetType.GRAVEYARD) || t.contains(TargetType.EXILE)
                || t.contains(TargetType.HAND);
    }

    /**
     * Returns true if the spell itself requires a target to be cast (MTG rule 601.2c).
     * Excludes ETB effects (separate from casting) and {@link CostEffect}s (not "targeting" in MTG terms).
     */
    public static boolean needsSpellCastTarget(List<CardEffect> spellEffects,
                                                boolean isAura,
                                                boolean isEnchantPlayer) {
        Set<TargetType> result = EnumSet.noneOf(TargetType.class);
        if (isAura) {
            if (isEnchantPlayer) {
                result.add(TargetType.PLAYER);
            } else if (!enchantsGraveyardCard(spellEffects) && !enchantsHandCard(spellEffects)) {
                result.add(TargetType.PERMANENT);
            }
        }
        for (CardEffect e : spellEffects) {
            if (e instanceof CostEffect) continue;
            collectTargetTypes(e, result);
        }
        return result.contains(TargetType.PLAYER) || result.contains(TargetType.PERMANENT)
                || result.contains(TargetType.GRAVEYARD) || result.contains(TargetType.EXILE)
                || result.contains(TargetType.HAND);
    }

    /**
     * Returns true if the given effects target a spell on the stack.
     */
    public static boolean needsSpellTarget(List<CardEffect> spellEffects) {
        return spellEffects.stream().anyMatch(EffectResolution::targetsSpellOnStack);
    }

    /**
     * Whether the effect can target a spell on the stack — the successor to the deleted
     * {@code CardEffect.canTargetSpell()}. Almost every effect answers this from its
     * {@link CardEffect#targetSpec()} declaring a {@link TargetPredicate.Kind#SPELL} leaf.
     * The dual spell-or-permanent {@link ChangeColorTextEffect} ALSO targets a spell independently
     * of its permanent spec; spell targets are validated on the stack path, never by the spec
     * interpreter.
     */
    public static boolean targetsSpellOnStack(CardEffect e) {
        return e.targetSpec().admits(TargetPredicate.Kind.SPELL)
                || (e instanceof ChangeColorTextEffect c && c.canTargetSpell());
    }

    /**
     * The permanent-target predicate for the effect — the successor to the deleted
     * {@code CardEffect.targetPredicate()}. Almost every effect carries it on its
     * {@link CardEffect#targetSpec()} predicate. {@link PutCountersEffect} is the one
     * case that keeps its targeting restriction on a dedicated {@code targetPredicate} record
     * component (its spec predicate stays {@code null} to avoid a cast-time gate); the saga-chapter
     * and end-step targeting pipelines read the restriction through this component.
     */
    public static PermanentPredicate targetPredicateOf(CardEffect e) {
        return e instanceof PutCountersEffect p
                ? p.targetPredicate()
                : e.targetSpec().predicate();
    }

    /**
     * The restriction a target slot that carries no {@code TargetFilter} of its own inherits from
     * the effects that will use it: every permanent restriction those effects declare, conjoined.
     * Empty when none of them declares one — a bare {@code PERMANENT} spec, and one that accepts
     * every player <em>and</em> every permanent, say nothing about which permanent is legal.
     *
     * <p>This is what "any target" (CR 115.4 — a creature, player, planeswalker or battle) is
     * expressed by now. It used to be <em>inferred</em> in target enumeration, from every
     * permanent-targeting effect also accepting players; that test could not tell "any target"
     * apart from "a player or any permanent", so the effects that declared the latter as an
     * unchecked escape hatch silently received the former's creature/planeswalker narrowing while
     * their real restriction ("among any number of target creatures") went unexpressed. See
     * {@code agent-docs/TARGET_PREDICATE_PLAN.md}, Step 2b.</p>
     */
    public static Optional<PermanentPredicate> declaredPermanentRestriction(List<CardEffect> effects) {
        List<PermanentPredicate> declared = new ArrayList<>();
        for (CardEffect e : effects) {
            if (e instanceof PutCountersEffect putCounter
                    && putCounter.targetPredicate() != null) {
                declared.add(putCounter.targetPredicate());
                continue;
            }
            TargetPredicate predicate = e.targetSpec().targetPredicate();
            if (predicate == null) {
                continue;
            }
            PermanentPredicate restriction = predicate.permanentRestriction().orElse(null);
            if (restriction == null || restriction instanceof PermanentTruePredicate) {
                continue;
            }
            declared.add(restriction);
        }
        if (declared.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(declared.size() == 1 ? declared.getFirst() : new PermanentAllOfPredicate(declared));
    }

    /**
     * Whether a player may be chosen for a target slot that carries no {@code TargetFilter} of its
     * own — true when some effect that will use the slot accepts one. Mirrors
     * {@code Card.doesPositionAllowPlayerTargets}, which asks the same question of a spell's
     * declared target groups.
     */
    public static boolean allowsPlayerTargets(List<CardEffect> effects) {
        return effects.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PLAYER));
    }

    /**
     * Returns true if the given effects require damage distribution (divided damage spells).
     */
    public static boolean needsDamageDistribution(List<CardEffect> effects) {
        return effects.stream().anyMatch(effect ->
                distributesAmountsAmongTargets(effect)
                        || effect instanceof ConditionalReplacementEffect conditional
                        && distributesAmountsAmongTargets(conditional.baseEffect())
                        && distributesAmountsAmongTargets(conditional.upgradedEffect()));
    }

    /**
     * An effect whose per-target integer amounts are announced by the controller (CR 601.2d) and
     * carried on {@code StackEntry.damageAssignments}: divided damage (CHOSEN mode reading the
     * standard targeting buffer, not a triggered ability's {@code etbAssignments} division), divided
     * prevention (Remedy) or a chosen counter distribution (Spoils of War).
     *
     * <p>Its targets live in that assignment map rather than in the stack entry's single
     * {@code targetId}, so the target-validation pipeline must not demand a {@code targetId} for
     * it. {@code TargetValidationService} reads this instead of inferring the tolerance from the
     * spec's shape, which is what let these effects declare a deliberately no-op target
     * ({@code playerOrPermanent()}) and hide what they really target.
     */
    public static boolean distributesAmountsAmongTargets(CardEffect e) {
        return isChosenDivision(e)
                || e instanceof PreventDividedDamageEffect
                || (e instanceof DistributeCountersAmongTargetsEffect d && d.mode() == DivisionMode.CHOSEN)
                || (e instanceof ConditionalEffect conditional
                && distributesAmountsAmongTargets(conditional.wrapped()));
    }

    private static boolean isChosenDivision(CardEffect e) {
        return e instanceof DealDividedDamageEffect d
                && d.mode() == DivisionMode.CHOSEN && !d.etbAssignments();
    }

    // ===== Card convenience overloads (union semantics, no casting context) =====

    /**
     * Computes the set of target types the card's spell chooses as it is cast (union of all possible
     * targets). Use this when no casting context (kicked, mode) is available.
     *
     * <p>ETB abilities are left out: a permanent spell's ETB abilities choose their targets as they
     * are put on the stack (CR 603.3d), never while the spell is cast.</p>
     */
    public static Set<TargetType> computeAllowedTargets(Card card) {
        return computeAllowedTargets(
                card.getCastingCostsAndSpellEffects(), List.of(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
    }

    /**
     * Returns true if the card's spell chooses a non-spell target as it is cast (union semantics).
     * ETB abilities choose their targets when they trigger (CR 603.3d), so they never count.
     */
    public static boolean needsTarget(Card card) {
        return needsTarget(
                card.getCastingCostsAndSpellEffects(), List.of(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer())
                || requiresTargetOnlyThroughTargetGroup(card, card.getCastingCostsAndSpellEffects(),
                card.getTargetFilter());
    }

    /**
     * True for an instant or sorcery whose spell declares a required permanent or player target that no spell effect
     * declares itself: the target comes only from the spell's target group. That covers a spell with no effect to
     * carry the target ("Target permanent.", Indicate) and one whose steps only read the target through a subject
     * ({@code Subjects.targetPlayerDeclaredElsewhere()}: Intuition's "target opponent chooses one", Early Harvest's
     * "target player untaps"). The effect-based checks miss such a target, yet the spell must still be cast with it
     * (CR 601.2c). A group bound only to another ability of the card (a haunt or cycling trigger's target) is not the
     * spell's, and a modal spell's targets belong to its modes.
     *
     * @param spellEffects the spell effects the cast resolves with, including casting costs
     * @param targetFilter the filter of the target group the cast uses
     */
    public static boolean requiresTargetOnlyThroughTargetGroup(Card card, List<CardEffect> spellEffects,
                                                               TargetFilter targetFilter) {
        return targetsOnlyThroughTargetGroup(card, spellEffects, targetFilter)
                && card.getSpellTargetGroups().stream().anyMatch(group -> group.getMinTargets() > 0);
    }

    /**
     * Whether the number of permanents {@code sacrifice}, a cost of {@code card}, takes is the X its targets number
     * ("sacrifice any number of creatures", "destroy X target creatures"): it is announced as X, before the targets
     * (CR 601.2b, 601.2c).
     */
    public static boolean sacrificeSetsTargets(Card card, SacrificePermanentCost sacrifice) {
        return sacrifice.anyNumberForm() && card.getTargetGroups().stream().anyMatch(TargetGroup::isExactlyXScaled);
    }

    /**
     * As {@link #requiresTargetOnlyThroughTargetGroup}, but true also when every target its groups declare is optional
     * ("Choose up to four target creatures", each step reading them through a subject).
     */
    public static boolean targetsOnlyThroughTargetGroup(Card card, List<CardEffect> spellEffects,
                                                        TargetFilter targetFilter) {
        return (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY))
                && spellEffects.stream().noneMatch(ChooseOneEffect.class::isInstance)
                && !needsSpellCastTarget(spellEffects, false, false)
                && !needsSpellTarget(spellEffects)
                && !card.getSpellTargetGroups().isEmpty()
                && targetFilter != null
                && !(targetFilter instanceof StackEntryPredicateTargetFilter)
                && !(targetFilter instanceof GraveyardCardPredicateTargetFilter);
    }

    /**
     * True for a modal spell, {@code card} holding only the target groups of the modes chosen, that a mode's target
     * filter gives a permanent or player to target, whether or not one of its effects targets it too (CR 601.2c).
     */
    public static boolean chosenModesDeclareTarget(Card card) {
        return card.getSelectedRoomDoor() == null
                && Stream.concat(card.getTargetGroups().stream().map(TargetGroup::getFilter),
                        Stream.ofNullable(card.getCastTimeTargetFilter()))
                .anyMatch(filter -> filter != null
                        && !(filter instanceof StackEntryPredicateTargetFilter)
                        && !(filter instanceof GraveyardCardPredicateTargetFilter));
    }

    /**
     * True for a permanent card whose spell chooses no targets as it is cast (CR 601.2c): it is not
     * an Aura, has no mutate and no targeting spell effects. Every target such a card names belongs
     * to an ETB ability, which chooses it as the ability is put on the stack (CR 603.3d).
     */
    public static boolean isTargetlessPermanentSpell(Card card) {
        boolean permanentSpell = card.hasType(CardType.CREATURE)
                || !card.hasType(CardType.INSTANT) && !card.hasType(CardType.SORCERY);
        return permanentSpell && !card.hasType(CardType.LAND)
                && !card.isAura() && !card.getKeywords().contains(Keyword.MUTATE)
                && !needsSpellCastTarget(card) && !needsSpellTarget(card);
    }

    /**
     * True for a {@linkplain #isTargetlessPermanentSpell targetless permanent spell} that has an ETB
     * ability with targets, so any target named while casting it can only be meant for that ability.
     * A bestow card's target is the Aura it becomes when cast bestowed (CR 702.103a), so it is never
     * one of those.
     */
    public static boolean targetsOnlyWithEtbAbilities(Card card) {
        if (!isTargetlessPermanentSpell(card) || card.getCastingOption(BestowCast.class).isPresent()) {
            return false;
        }
        List<CardEffect> etbEffects = card.getOwnEntryEffects();
        return !card.getTargetGroups().isEmpty()
                || !computeAllowedTargets(List.of(), card.getOwnEntryEffectsSureToTrigger(), false, false).isEmpty()
                || etbEffects.stream().anyMatch(EffectResolution::targetsSpellOnStack)
                || etbEffects.stream().anyMatch(EffectResolution::hasTargetedModalOption);
    }

    /** Whether a modal ability has a mode that chooses a target (the mode itself is chosen separately). */
    private static boolean hasTargetedModalOption(CardEffect effect) {
        return effect instanceof ChooseOneEffect modal && modal.options().stream().anyMatch(option ->
                option.targetFilter() != null
                        || !computeAllowedTargets(List.of(), option.effects(), false, false).isEmpty()
                        || option.effects().stream().anyMatch(EffectResolution::targetsSpellOnStack));
    }

    /**
     * Returns true if the spell itself requires a target to be cast (MTG rule 601.2c, union semantics).
     */
    public static boolean needsSpellCastTarget(Card card) {
        return needsSpellCastTarget(card.getCastingCostsAndSpellEffects(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
    }

    /**
     * Returns true if the card's effects target a spell on the stack (union semantics).
     */
    public static boolean needsSpellTarget(Card card) {
        return needsSpellTarget(card.getCastingCostsAndSpellEffects());
    }

    /**
     * Returns true if the card's effects require damage distribution (union semantics).
     * Checks both spell effects and activated ability effects.
     */
    public static boolean needsDamageDistribution(Card card) {
        boolean inSpell = needsDamageDistribution(card.getCastingCostsAndSpellEffects());
        boolean inAbility = card.getActivatedAbilities(Zone.BATTLEFIELD).stream()
                .flatMap(a -> a.getEffects().stream())
                .anyMatch(EffectResolution::isChosenDivision);
        return inSpell || inAbility;
    }

    /**
     * Returns true if any of the given effects use the Converge mechanic.
     */
    public static boolean hasConvergeEffect(List<CardEffect> effects) {
        boolean dealsConvergeDamage = effects.stream()
                .filter(DealDamageEffect.class::isInstance)
                .map(DealDamageEffect.class::cast)
                .anyMatch(effect -> effect.recipient() == DealDamageEffect.Recipient.CREATURE
                        && effect.damage() instanceof XValue);
        boolean usesExcessDamage = effects.stream()
                .filter(ExileTopCardMayPlayThisTurnEffect.class::isInstance)
                .map(ExileTopCardMayPlayThisTurnEffect.class::cast)
                .anyMatch(effect -> effect.count() instanceof EventValue);
        return dealsConvergeDamage && usesExcessDamage;
    }

    /**
     * Returns true if the card has converge (the keyword or a converge-scaling spell effect).
     */
    public static boolean hasConvergeEffect(Card card) {
        return card.getKeywords().contains(Keyword.CONVERGE)
                || hasConvergeEffect(card.getCastingCostsAndSpellEffects());
    }

    /**
     * Returns true if a spell, its enters trigger or its "enters with" ability is gated on which mana color was
     * spent to cast it ({@link com.github.laxika.magicalvibes.model.condition.ColorSpentToCast}).
     * Signals that spell payment must snapshot the colors and amounts of mana spent (e.g. Repel
     * Intruders and Catharsis).
     */
    public static boolean hasColorSpentCondition(Card card) {
        return java.util.stream.Stream.of(card.getCastingCostsAndSpellEffects(),
                        card.getOwnEntryEffects(), card.getStaticEffects())
                .flatMap(List::stream)
                .anyMatch(EffectResolution::effectUsesColorSpentMana);
    }

    private static boolean effectUsesColorSpentMana(CardEffect effect) {
        if (effect instanceof ConditionalEffect conditional) {
            return conditionUsesColorSpentMana(conditional.condition());
        }
        if (effect instanceof ConditionalReplacementEffect replacement) {
            return conditionUsesColorSpentMana(replacement.condition());
        }
        return effect instanceof ReturnCardFromGraveyardEffect graveyardReturn
                && graveyardReturn.plusOneCountersIfCondition() != null
                && conditionUsesColorSpentMana(graveyardReturn.plusOneCountersIfCondition());
    }

    private static boolean conditionUsesColorSpentMana(Condition condition) {
        return switch (condition) {
            case ColorSpentToCast ignored -> true;
            case AllConditions c -> c.conditions().stream().anyMatch(EffectResolution::conditionUsesColorSpentMana);
            case AnyOf c -> c.conditions().stream().anyMatch(EffectResolution::conditionUsesColorSpentMana);
            case NotCondition c -> conditionUsesColorSpentMana(c.inner());
            default -> false;
        };
    }

    /**
     * Returns true if a spell, its enters trigger or its "enters with" ability reads the number of complete pairs of
     * one color spent to cast it. The cast path must retain the per-color payment snapshot until
     * the permanent's entry replacements and entry triggers have resolved.
     */
    public static boolean hasColorManaPairsSpentToCastAmount(Card card) {
        return java.util.stream.Stream.of(card.getCastingCostsAndSpellEffects(),
                        card.getOwnEntryEffects(), card.getStaticEffects())
                .flatMap(List::stream)
                .anyMatch(EffectResolution::effectUsesColorManaPairsSpentToCast);
    }

    private static boolean effectUsesColorManaPairsSpentToCast(CardEffect effect) {
        if (effect instanceof EnterWithCountersEffect enter) {
            return amountUsesColorManaPairsSpentToCast(enter.count());
        }
        if (effect instanceof PutCountersEffect putCounter) {
            return amountUsesColorManaPairsSpentToCast(putCounter.amount());
        }
        if (effect instanceof ConditionalEffect conditional) {
            return effectUsesColorManaPairsSpentToCast(conditional.wrapped());
        }
        return false;
    }

    private static boolean amountUsesColorManaPairsSpentToCast(DynamicAmount amount) {
        if (amount instanceof ColorManaPairsSpentToCast) return true;
        if (amount instanceof Scaled scaled) {
            return amountUsesColorManaPairsSpentToCast(scaled.amount());
        }
        if (amount instanceof Divided divided) {
            return amountUsesColorManaPairsSpentToCast(divided.amount());
        }
        if (amount instanceof HalvedRoundedUp halved) {
            return amountUsesColorManaPairsSpentToCast(halved.amount());
        }
        if (amount instanceof Sum sum) {
            return sum.amounts().stream().anyMatch(EffectResolution::amountUsesColorManaPairsSpentToCast);
        }
        if (amount instanceof Min min) {
            return min.amounts().stream().anyMatch(EffectResolution::amountUsesColorManaPairsSpentToCast);
        }
        if (amount instanceof Max max) {
            return max.amounts().stream().anyMatch(EffectResolution::amountUsesColorManaPairsSpentToCast);
        }
        return false;
    }

    public static boolean hasManaSpentToCastDamageEffect(List<CardEffect> effects) {
        return hasManaSpentToCastAmount(effects);
    }

    public static boolean hasManaSpentToCastDamageEffect(Card card) {
        return hasManaSpentToCastAmount(card);
    }

    /**
     * True when any spell, self-cast, enters-trigger or "enters with" effect reads {@link ManaSpentToCast} — the cast path
     * must snapshot total mana spent into the stack entry's {@code xValue}.
     */
    public static boolean hasManaSpentToCastAmount(Card card) {
        return java.util.stream.Stream.of(card.getCastingCostsAndSpellEffects(),
                        card.getTriggerEffects(Triggers.youCastThisSpell()), card.getOwnEntryEffects(),
                        card.getStaticEffects())
                .flatMap(List::stream)
                .anyMatch(EffectResolution::effectUsesManaSpentToCast);
    }

    public static boolean hasManaSpentToCastAmount(List<CardEffect> effects) {
        return effects.stream().anyMatch(EffectResolution::effectUsesManaSpentToCast);
    }

    private static boolean effectUsesManaSpentToCast(CardEffect e) {
        if (e instanceof EarthbendTargetLandEffect earthbend) {
            return earthbend.counterCount() instanceof ManaSpentToCast;
        }
        if (e instanceof EnterWithCountersEffect enterWithCounters) {
            return enterWithCounters.count() instanceof ManaSpentToCast;
        }
        if (e instanceof DealDamageEffect d && d.recipient() == DealDamageEffect.Recipient.CREATURE) {
            return d.damage() instanceof ManaSpentToCast;
        }
        if (e instanceof LookAtTopCardsEffect look) {
            return look.lookCount() instanceof ManaSpentToCast
                    || look.chooseCount() instanceof ManaSpentToCast;
        }
        if (e instanceof ReturnCardFromGraveyardEffect returnEffect) {
            return returnEffect.dynamicMaxManaValue() instanceof ManaSpentToCast;
        }
        if (e instanceof CreateTokenEffect createToken) {
            return createToken.amount() instanceof ManaSpentToCast;
        }
        return false;
    }

    /**
     * Whether an Aura's SPELL effects make it enchant a card in a graveyard rather than a permanent
     * on the battlefield (a reanimation Aura such as Animate Dead). When true the Aura's cast-time
     * target is the graveyard card, so the default battlefield-permanent target must not be added.
     */
    private static boolean enchantsGraveyardCard(List<CardEffect> spellEffects) {
        return spellEffects.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
    }

    private static boolean enchantsHandCard(List<CardEffect> spellEffects) {
        return spellEffects.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.HAND_CARD));
    }

    private static void collectTargetTypes(CardEffect e, Set<TargetType> out) {
        if (e == null) {
            return;
        }
        if (e instanceof ConditionalReplacementEffect replacement) {
            collectTargetTypes(replacement.baseEffect(), out);
            collectTargetTypes(replacement.upgradedEffect(), out);
            return;
        }
        TargetSpec spec = e.targetSpec();
        if (spec.admits(TargetPredicate.Kind.PLAYER)) out.add(TargetType.PLAYER);
        if (spec.admits(TargetPredicate.Kind.PERMANENT)) out.add(TargetType.PERMANENT);
        if (targetsSpellOnStack(e)) out.add(TargetType.SPELL_ON_STACK);
        if (spec.admits(TargetPredicate.Kind.GRAVEYARD_CARD)) out.add(TargetType.GRAVEYARD);
        if (spec.admits(TargetPredicate.Kind.EXILED_CARD)) out.add(TargetType.EXILE);
        if (spec.admits(TargetPredicate.Kind.HAND_CARD)) out.add(TargetType.HAND);
    }

    /**
     * Whether {@code effects}, a spell's effects that belong to no target group, declare targets and each of them may
     * be given none ("up to two target cards", "any number of targets"), so the spell may be cast choosing no target
     * (CR 115.6). An effect that returns X target cards counts: its caster may announce 0 for X.
     */
    public static boolean declaresOnlyOptionalTargets(List<CardEffect> effects) {
        List<CardEffect> targeting = expandConditionalTargetingEffects(effects).stream()
                .filter(effect -> effect.targetSpec().declaredTarget() != null)
                .toList();
        return !targeting.isEmpty() && targeting.stream().allMatch(EffectResolution::declaresOptionalTarget);
    }

    private static boolean declaresOptionalTarget(CardEffect effect) {
        return switch (effect) {
            case ReturnTargetCardsFromGraveyardToBattlefieldEffect returned ->
                    returned.xScaled() || returned.minTargets() == 0;
            case ReturnTargetCardsFromGraveyardToHandEffect returned when returned.targetGroups().isEmpty() ->
                    returned.xScaled() || !returned.exactTargets() && returned.minTargets() == 0;
            case ReturnCardFromGraveyardEffect returned -> returned.upTo();
            case DealDividedDamageEffect divided -> divided.allowsZeroTargetsWithPositiveTotal();
            case TargetedGraveyardCardsEffect cards when !cards.targetPlayer() -> true;
            case IndependentlyTargetedGraveyardCardsEffect cards -> cards.hasOptionalTarget();
            case ExileCardsEffect exiled -> exiled.hasOptionalTarget();
            default -> false;
        };
    }
}
