package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;

import java.util.Objects;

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
 *   <li>{@link Subjects#targetSpell()} ({@link #target(StackEntryPredicate)}): the stack object this effect targets,
 *       which {@code targetFilter} restricts ("target instant spell, sorcery spell, activated ability, or triggered
 *       ability", Return the Favor). Nothing is copied when it has left the stack or no longer matches the filter
 *       (CR 608.2b).</li>
 * </ul>
 *
 * @param spellOrAbility      {@link Subjects#triggeringSpell()} or {@link Subjects#targetSpell()}
 * @param targetFilter        which stack objects a {@code targetSpell()} copy may target; {@code null} for
 *                            {@code triggeringSpell()}
 * @param copies              how many copies are made as one copy event ("copy that spell or ability twice")
 * @param permanentSpellToken whether a copy of a permanent spell becomes a token ("A copy of a permanent spell becomes a
 *                            token", Magus Lucea Kane; CR 707.10f)
 */
public record CopySpellOrAbilityEffect(PermanentSubject spellOrAbility, StackEntryPredicate targetFilter, int copies,
                                       boolean permanentSpellToken) implements CardEffect {

    public CopySpellOrAbilityEffect {
        Objects.requireNonNull(spellOrAbility, "spellOrAbility");
        if (spellOrAbility instanceof PermanentSubject.TargetSpell) {
            Objects.requireNonNull(targetFilter, "a target spell or ability needs a target filter");
        } else if (spellOrAbility instanceof PermanentSubject.TriggeringSpell) {
            if (targetFilter != null) {
                throw new IllegalArgumentException("The triggering spell or ability declares no target");
            }
        } else {
            throw new IllegalArgumentException("Not a spell or ability subject: " + spellOrAbility);
        }
        if (copies < 1) {
            throw new IllegalArgumentException("A copy effect creates at least one copy, got " + copies);
        }
    }

    /** "Copy that spell or ability": the spell or ability the trigger event was about. */
    public static CopySpellOrAbilityEffect triggering() {
        return new CopySpellOrAbilityEffect(Subjects.triggeringSpell(), null, 1, false);
    }

    /** "Copy target spell or ability", the stack objects it may target being those {@code filter} matches. */
    public static CopySpellOrAbilityEffect target(StackEntryPredicate filter) {
        return new CopySpellOrAbilityEffect(Subjects.targetSpell(), filter, 1, false);
    }

    /** The same copy effect, creating {@code copies} copies as one copy event ("copy it twice"). */
    public CopySpellOrAbilityEffect withCopies(int copies) {
        return new CopySpellOrAbilityEffect(spellOrAbility, targetFilter, copies, permanentSpellToken);
    }

    /** The same copy effect, a copy of a permanent spell becoming a token ("A copy of a permanent spell becomes a token"). */
    public CopySpellOrAbilityEffect permanentSpellCopiesAreTokens() {
        return new CopySpellOrAbilityEffect(spellOrAbility, targetFilter, copies, true);
    }

    /** A {@code targetSpell()} copy targets a spell or ability its filter matches; a triggering one targets nothing. */
    @Override
    public TargetSpec targetSpec() {
        return targetFilter == null ? TargetSpec.NONE : TargetSpec.benign(TargetPredicates.spells(targetFilter));
    }
}
