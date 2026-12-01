package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Puts the permanent {@code subject} names into its owner's library at a specific position from the top.
 * Position is 0-indexed: 0 = top, 1 = second from top, 2 = third from top, etc. A library with fewer cards takes it
 * at the bottom.
 *
 * <p>{@link Subjects#target()} (the default) targets a permanent; {@link Subjects#source()} ({@link #self}) is "put
 * this permanent into its owner's library"; {@link Subjects#attached()} is "put enchanted creature into its owner's
 * library" (Shattered Ego), the creature the Aura enchants as the ability resolves, else as the Aura last existed
 * (CR 608.2h).
 *
 * <p>A target form can narrow its permanent with {@link #targetFilter} ({@link #withTargetFilter}), and
 * {@link #canTargetSpell} (built by {@link #orTargetSpell()}) makes it "target spell or permanent" (Commit): a spell
 * target is removed from the stack and put into its owner's library. That is not countering it, so a spell that
 * can't be countered is still removed; a copy of a spell ceases to exist (CR 704.5e), and a spell cast with
 * flashback or aftermath is exiled instead (CR 702.34a, 702.127a).
 *
 * @param position       the dynamic 0-indexed position from the top of the library
 * @param subject        the permanent put into its owner's library
 * @param targetFilter   narrows a permanent target ("nonland permanent"), or {@code null}
 * @param canTargetSpell whether the target may also be a spell on the stack
 */
public record PutTargetPermanentIntoLibraryNFromTopEffect(DynamicAmount position, PermanentSubject subject,
                                                          PermanentPredicate targetFilter, boolean canTargetSpell)
        implements CardEffect {

    public PutTargetPermanentIntoLibraryNFromTopEffect {
        if (subject == null) {
            subject = Subjects.target();
        }
        if (!(subject instanceof PermanentSubject.Target) && !(subject instanceof PermanentSubject.Source)
                && !(subject instanceof PermanentSubject.Attached)) {
            throw new IllegalArgumentException("Puts the target, the source or the attached permanent: " + subject);
        }
        if ((targetFilter != null || canTargetSpell) && !(subject instanceof PermanentSubject.Target)) {
            throw new IllegalArgumentException("Only a target can be narrowed or also be a spell: " + subject);
        }
    }

    public PutTargetPermanentIntoLibraryNFromTopEffect(DynamicAmount position, PermanentSubject subject) {
        this(position, subject, null, false);
    }

    public PutTargetPermanentIntoLibraryNFromTopEffect(DynamicAmount position) {
        this(position, Subjects.target());
    }

    public PutTargetPermanentIntoLibraryNFromTopEffect(int position) {
        this(new Fixed(position), Subjects.target());
    }

    /** Puts {@code subject} into its owner's library {@code position} from the top. */
    public PutTargetPermanentIntoLibraryNFromTopEffect(PermanentSubject subject, int position) {
        this(new Fixed(position), subject);
    }

    /** Puts {@code subject} into its owner's library {@code position} from the top. */
    public PutTargetPermanentIntoLibraryNFromTopEffect(PermanentSubject subject, DynamicAmount position) {
        this(position, subject);
    }

    /** "Put this permanent into its owner's library {@code position} from the top." */
    public static PutTargetPermanentIntoLibraryNFromTopEffect self(int position) {
        return new PutTargetPermanentIntoLibraryNFromTopEffect(new Fixed(position), Subjects.source());
    }

    /** The same placement of a target permanent that matches {@code filter}. */
    public PutTargetPermanentIntoLibraryNFromTopEffect withTargetFilter(PermanentPredicate filter) {
        return new PutTargetPermanentIntoLibraryNFromTopEffect(position, subject, filter, canTargetSpell);
    }

    /** The same placement of "target spell or permanent": a target that is a spell on the stack is moved too. */
    public PutTargetPermanentIntoLibraryNFromTopEffect orTargetSpell() {
        return new PutTargetPermanentIntoLibraryNFromTopEffect(position, subject, targetFilter, true);
    }

    @Override
    public TargetSpec targetSpec() {
        if (subject.declaresTarget()) {
            return TargetSpec.benign(canTargetSpell
                    ? TargetPredicates.anyOf(TargetPredicates.permanent(), TargetPredicates.spellOnStack())
                    : TargetPredicates.permanent(), targetFilter);
        }
        // The Aura form keeps the self-targeting marker the old enchanted record declared.
        return subject instanceof PermanentSubject.Attached
                ? new TargetSpec(null, false, null, true, 1)
                : TargetSpec.NONE;
    }

    @Override
    public boolean resolvesAgainstAttachedPermanent() {
        return subject instanceof PermanentSubject.Attached;
    }
}
