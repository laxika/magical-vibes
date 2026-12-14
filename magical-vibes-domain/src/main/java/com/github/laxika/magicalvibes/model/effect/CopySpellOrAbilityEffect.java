package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;

import java.util.Objects;
import java.util.Set;

/**
 * "Copy that spell or ability" / "copy target instant spell, sorcery spell, activated ability, or triggered ability.
 * You may choose new targets for the copy.": puts a copy of a stack object of any kind (a spell, an activated ability or
 * a triggered ability) on the stack for this effect's controller, with every decision made for the original: its
 * modes, targets, X and the costs paid for it (CR 707.10). The copy's controller may then choose new targets for it
 * (CR 707.10c). A spell is copied as {@code CopyControllerCastSpellEffectHandler} copies one, an ability as
 * {@code CopyControllerActivatedAbilityEffectHandler#copy} copies one.
 * <p>
 * Which object is copied is {@code spellOrAbility}:
 * <ul>
 *   <li>{@link Subjects#triggeringSpell()} ({@link #triggering()}): the spell or ability the trigger event was about.
 *       A spell is copied as it is on the stack, else as it last existed there (CR 608.2h); an activated ability
 *       ({@code StackEntry.getTriggeringActivatedAbility()}) or a triggered ability (Firebender Ascension) as it was
 *       put on the stack, even once it has left it. An ability with an activation trigger and this effect, alone or
 *       behind a "you may" ({@link MayEffect}), a "you may pay" ({@link UnlessPaysEffect}: Verrak's life equal to the
 *       life paid to activate it, the entry's event value) or an "if", is collected once the activated ability is on
 *       the stack, so the copy has its targets and X; the activation trigger's stack-entry and payment filters
 *       ({@code AbilityTrigger.withStackEntryFilter}, {@code withPayment}) are judged then. A "you may" is asked as the
 *       ability resolves (CR 603.5).</li>
 *   <li>{@link Subjects#targetSpell()} ({@link #target(StackEntryPredicate)}, {@link #target()}): the stack object this
 *       effect targets. {@code targetFilter} restricts it ("target instant spell, sorcery spell, activated ability, or
 *       triggered ability", Return the Favor; "target instant or sorcery spell you control" of an enters trigger, Naru
 *       Meha); without one the spell's or ability's own target filter does (Twincast, Strionic Resonator). Nothing is
 *       copied when it has left the stack or no longer matches the filter (CR 608.2b). A trigger about an ability
 *       records that ability as its non-targeting target ("copy that ability", Mirror-Shield Hoplite).</li>
 * </ul>
 * The {@code with…} methods add the copy's options: how many copies, who copies, no new-target choice, and the
 * "except …" of a copied spell (its colour, a permanent spell's copy becoming a token, gaining haste, not legendary).
 *
 * @param spellOrAbility             {@link Subjects#triggeringSpell()} or {@link Subjects#targetSpell()}
 * @param targetFilter               which stack objects a {@code targetSpell()} copy may target, or {@code null} for
 *                                   the card's own target filter; always {@code null} for {@code triggeringSpell()}
 * @param copies                     how many copies are made as one copy event, counted as the effect resolves
 *                                   ("copy that spell or ability twice"; "X times", Gogo); none when it counts zero
 * @param copier                     the player who copies it and controls the copies ("the controller of target
 *                                   instant or sorcery spell copies it", Meletis Charlatan), or {@code null} for this
 *                                   effect's controller
 * @param mayChooseNewTargets        whether the copy's controller may choose new targets for it (CR 707.10c); cleared
 *                                   for a copy whose text says nothing of new targets, which keeps the original's
 *                                   ("The copies become tokens", Myojin of Cryptic Dreams)
 * @param permanentSpellToken        whether a copy of a permanent spell becomes a token ("A copy of a permanent spell
 *                                   becomes a token", Magus Lucea Kane; CR 707.10f)
 * @param grantHasteToPermanentSpell whether a copy of a permanent spell gains haste
 * @param sacrificeAtEndStep         whether a token copy has "At the beginning of the end step, sacrifice this token"
 * @param removedSupertypes          supertypes the copy doesn't have ("except the copy isn't legendary")
 * @param color                      the copy's only colour ("except that the copy is red", Fork), or {@code null}
 * @param uncopyable                 "This ability can't be copied" (Gogo, Master of Mimicry): an ability resolving this
 *                                   effect can't itself be copied ({@code CopySupport.isAbilityThatCantBeCopied})
 */
public record CopySpellOrAbilityEffect(PermanentSubject spellOrAbility, StackEntryPredicate targetFilter,
                                       DynamicAmount copies, PlayerSubject copier, boolean mayChooseNewTargets,
                                       boolean permanentSpellToken, boolean grantHasteToPermanentSpell,
                                       boolean sacrificeAtEndStep, Set<CardSupertype> removedSupertypes,
                                       CardColor color, boolean uncopyable) implements CardEffect {

    public CopySpellOrAbilityEffect {
        Objects.requireNonNull(spellOrAbility, "spellOrAbility");
        Objects.requireNonNull(copies, "copies");
        if (spellOrAbility instanceof PermanentSubject.TriggeringSpell) {
            if (targetFilter != null) {
                throw new IllegalArgumentException("The triggering spell or ability declares no target");
            }
        } else if (!(spellOrAbility instanceof PermanentSubject.TargetSpell)) {
            throw new IllegalArgumentException("Not a spell or ability subject: " + spellOrAbility);
        }
        if (copies instanceof Fixed fixed && fixed.value() < 1) {
            throw new IllegalArgumentException("A copy effect creates at least one copy, got " + fixed.value());
        }
        removedSupertypes = removedSupertypes == null ? Set.of() : Set.copyOf(removedSupertypes);
    }

    private CopySpellOrAbilityEffect(PermanentSubject spellOrAbility, StackEntryPredicate targetFilter) {
        this(spellOrAbility, targetFilter, new Fixed(1), null, true, false, false, false, Set.of(), null, false);
    }

    /** "Copy that spell or ability": the spell or ability the trigger event was about. */
    public static CopySpellOrAbilityEffect triggering() {
        return new CopySpellOrAbilityEffect(Subjects.triggeringSpell(), null);
    }

    /** "Copy target spell or ability", the stack objects it may target being those {@code filter} matches. */
    public static CopySpellOrAbilityEffect target(StackEntryPredicate filter) {
        return new CopySpellOrAbilityEffect(Subjects.targetSpell(), Objects.requireNonNull(filter, "filter"));
    }

    /**
     * "Copy target spell or ability", the stack objects it may target being those the spell's or ability's own target
     * filter allows ({@code StackEntryPredicateTargetFilter}).
     */
    public static CopySpellOrAbilityEffect target() {
        return new CopySpellOrAbilityEffect(Subjects.targetSpell(), null);
    }

    /** The same copy effect, creating {@code copies} copies as one copy event ("copy it twice"). */
    public CopySpellOrAbilityEffect withCopies(int copies) {
        return withCopies(new Fixed(copies));
    }

    /** The same copy effect, creating as many copies as {@code copies} counts as it resolves ("copy it X times"). */
    public CopySpellOrAbilityEffect withCopies(DynamicAmount copies) {
        return new CopySpellOrAbilityEffect(spellOrAbility, targetFilter, copies, copier, mayChooseNewTargets,
                permanentSpellToken, grantHasteToPermanentSpell, sacrificeAtEndStep, removedSupertypes, color,
                uncopyable);
    }

    /** The same copy effect, made and controlled by the player {@code player} names ("its controller copies it"). */
    public CopySpellOrAbilityEffect copiedBy(PlayerSubject player) {
        return new CopySpellOrAbilityEffect(spellOrAbility, targetFilter, copies,
                Objects.requireNonNull(player, "player"), mayChooseNewTargets, permanentSpellToken,
                grantHasteToPermanentSpell, sacrificeAtEndStep, removedSupertypes, color, uncopyable);
    }

    /** The same copy effect, the copy keeping the original's targets (no new-target choice). */
    public CopySpellOrAbilityEffect withoutNewTargetChoice() {
        return new CopySpellOrAbilityEffect(spellOrAbility, targetFilter, copies, copier, false, permanentSpellToken,
                grantHasteToPermanentSpell, sacrificeAtEndStep, removedSupertypes, color, uncopyable);
    }

    /** The same copy effect, a copy of a permanent spell becoming a token ("A copy of a permanent spell becomes a token"). */
    public CopySpellOrAbilityEffect permanentSpellCopiesAreTokens() {
        return new CopySpellOrAbilityEffect(spellOrAbility, targetFilter, copies, copier, mayChooseNewTargets, true,
                grantHasteToPermanentSpell, sacrificeAtEndStep, removedSupertypes, color, uncopyable);
    }

    /** The same copy effect, a copy of a permanent spell gaining haste ("The copy gains haste"). */
    public CopySpellOrAbilityEffect permanentSpellCopiesGainHaste() {
        return new CopySpellOrAbilityEffect(spellOrAbility, targetFilter, copies, copier, mayChooseNewTargets,
                permanentSpellToken, true, sacrificeAtEndStep, removedSupertypes, color, uncopyable);
    }

    /** The same copy effect, a token copy having "At the beginning of the end step, sacrifice this token". */
    public CopySpellOrAbilityEffect sacrificedAtEndStep() {
        return new CopySpellOrAbilityEffect(spellOrAbility, targetFilter, copies, copier, mayChooseNewTargets,
                permanentSpellToken, grantHasteToPermanentSpell, true, removedSupertypes, color, uncopyable);
    }

    /** The same copy effect, the copy not having {@code supertypes} ("except the copy isn't legendary"). */
    public CopySpellOrAbilityEffect withoutSupertypes(Set<CardSupertype> supertypes) {
        return new CopySpellOrAbilityEffect(spellOrAbility, targetFilter, copies, copier, mayChooseNewTargets,
                permanentSpellToken, grantHasteToPermanentSpell, sacrificeAtEndStep, supertypes, color, uncopyable);
    }

    /** The same copy effect, the copy being {@code color} only ("except that the copy is red"). */
    public CopySpellOrAbilityEffect withColor(CardColor color) {
        return new CopySpellOrAbilityEffect(spellOrAbility, targetFilter, copies, copier, mayChooseNewTargets,
                permanentSpellToken, grantHasteToPermanentSpell, sacrificeAtEndStep, removedSupertypes,
                Objects.requireNonNull(color, "color"), uncopyable);
    }

    /** This effect on an ability that "can't be copied". */
    public CopySpellOrAbilityEffect thatCantBeCopied() {
        return new CopySpellOrAbilityEffect(spellOrAbility, targetFilter, copies, copier, mayChooseNewTargets,
                permanentSpellToken, grantHasteToPermanentSpell, sacrificeAtEndStep, removedSupertypes, color, true);
    }

    /**
     * A {@code targetSpell()} copy targets a spell or ability its filter matches, or any its source's target filter
     * allows; a triggering one targets nothing.
     */
    @Override
    public TargetSpec targetSpec() {
        if (spellOrAbility instanceof PermanentSubject.TriggeringSpell) {
            return TargetSpec.NONE;
        }
        return TargetSpec.benign(targetFilter == null ? TargetPredicates.spellOnStack()
                : TargetPredicates.spells(targetFilter));
    }
}
