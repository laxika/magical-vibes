package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * On resolution, prompts a player to choose a color (and optionally "colorless" or "artifacts"),
 * then grants protection from that choice until end of turn to the permanents selected by
 * {@code subject} and the players selected by {@code players}. A single color is chosen and applied to all of them
 * (Faith's Shield's ruling: one color, not one per player and permanent).
 * <p>
 * When {@code includeArtifacts} is {@code true}, the player may also choose "artifacts"
 * instead of a color (e.g. Apostle's Blessing).
 * When {@code includeColorless} is {@code true}, the player may also choose "colorless"
 * instead of a color (e.g. Angelic Intervention).
 * <p>
 * When {@code targetControllerChooses} is {@code true}, the choice is made by the target
 * permanent's controller rather than the ability's controller (e.g. Pale Wayfarer's
 * "protection from the color of its controller's choice").
 * <p>
 * Subject {@link Subjects#target()} is the "target permanent gains …" shape. Subject
 * {@link Subjects#source()} is "this creature gains protection from the color of your choice"
 * (Knight of Dawn) — no target is chosen and the grant resolves against the ability's source
 * permanent. Subject {@link Subjects#creaturesYouControl()} is the untargeted mass form (Brave the
 * Elements) — every creature the controller controls that matches {@code filter}, determined on
 * resolution; {@code null} means "each creature you control". Subject {@link Subjects#permanentsYouControl()} with a
 * {@code filter} is the same for wordings that name a subtype alone, noncreature permanents included ("Allies you
 * control gain protection from the color of your choice", Kabira Evangel). {@code filter} is only meaningful for these
 * two subjects.
 * Subject {@link Subjects#allCreatures()} is the untargeted global form; it applies the chosen
 * protection to every creature on the battlefield.
 * Subject {@link Subjects#withCreaturesSharingAColor} of the target is the radiance form: the target creature and
 * each other creature that shares a color with it (Bathe in Light).
 * Subject {@link Subjects#permanentsYouControl()} with players {@link Subjects#you()} is "you and each permanent you
 * control gain protection from the color of your choice" (Faith's Shield's fateful hour, {@link #toYouAndPermanentsYouControl()});
 * no subject with players {@code you()} is "you gain protection from the color of your choice" (Seht's Tiger,
 * {@link #toYou()}). A player's protection from a color is read by {@code GameQueryService.playerProtectionFrom}: it
 * can't be dealt damage, enchanted or targeted by anything of that color. A player is offered only the five colors.
 */
public record GrantProtectionChoiceUntilEndOfTurnEffect(boolean includeArtifacts,
                                                        boolean targetControllerChooses,
                                                        PermanentSubject subject,
                                                        PermanentPredicate filter,
                                                        boolean includeColorless,
                                                        PlayerSubject players) implements CardEffect {

    public GrantProtectionChoiceUntilEndOfTurnEffect {
        if (players != null && (includeArtifacts || includeColorless || targetControllerChooses)) {
            throw new IllegalArgumentException("A player gains protection only from a color the controller chooses");
        }
        if (subject == null && players == null) {
            throw new IllegalArgumentException("GrantProtectionChoiceUntilEndOfTurnEffect grants to someone");
        }
        if (subject != null && !(subject instanceof PermanentSubject.Target) && !(subject instanceof PermanentSubject.Source)
                && !(subject instanceof PermanentSubject.WithCreaturesSharingAColor sharing && sharing.declaresTarget())
                && !Subjects.creaturesYouControl().equals(subject) && !Subjects.allCreatures().equals(subject)
                && !Subjects.permanentsYouControl().equals(subject)) {
            throw new IllegalArgumentException("GrantProtectionChoiceUntilEndOfTurnEffect supports only target(), "
                    + "source(), withCreaturesSharingAColor(target()), creaturesYouControl(), allCreatures() and "
                    + "permanentsYouControl(), got "
                    + subject);
        }
        if (filter != null && !Subjects.creaturesYouControl().equals(subject)
                && !Subjects.permanentsYouControl().equals(subject)) {
            throw new IllegalArgumentException("A filter is only consulted for creaturesYouControl() and "
                    + "permanentsYouControl(), not " + subject);
        }
    }

    /**
     * Color-only variant (no artifact option), chosen by the ability's controller.
     */
    public GrantProtectionChoiceUntilEndOfTurnEffect() {
        this(false, false, Subjects.target(), null, false, null);
    }

    public GrantProtectionChoiceUntilEndOfTurnEffect(boolean includeArtifacts,
                                                     boolean targetControllerChooses,
                                                     PermanentSubject subject,
                                                     PermanentPredicate filter) {
        this(includeArtifacts, targetControllerChooses, subject, filter, false, null);
    }

    /**
     * Chosen by the ability's controller.
     */
    public GrantProtectionChoiceUntilEndOfTurnEffect(boolean includeArtifacts) {
        this(includeArtifacts, false, Subjects.target(), null);
    }

    public GrantProtectionChoiceUntilEndOfTurnEffect(boolean includeArtifacts, boolean targetControllerChooses) {
        this(includeArtifacts, targetControllerChooses, Subjects.target(), null);
    }

    /**
     * Self-scoped variant: the source permanent gains the protection, no target is chosen.
     */
    public GrantProtectionChoiceUntilEndOfTurnEffect(PermanentSubject subject) {
        this(false, false, subject, null);
    }

    /**
     * Mass variant: every creature the controller controls matching {@code filter} gains the
     * protection. Untargeted — pass {@code null} for "each creature you control".
     */
    public GrantProtectionChoiceUntilEndOfTurnEffect(PermanentSubject subject, PermanentPredicate filter) {
        this(false, false, subject, filter);
    }

    /**
     * Targeted variant that offers the five colors and colorless.
     */
    public static GrantProtectionChoiceUntilEndOfTurnEffect colorOrColorless() {
        return new GrantProtectionChoiceUntilEndOfTurnEffect(false, false, Subjects.target(), null, true, null);
    }

    /** "You gain protection from the color of your choice until end of turn." (Seht's Tiger) */
    public static GrantProtectionChoiceUntilEndOfTurnEffect toYou() {
        return new GrantProtectionChoiceUntilEndOfTurnEffect(false, false, null, null, false, Subjects.you());
    }

    /**
     * "You and each permanent you control gain protection from the color of your choice until end of turn."
     * (Faith's Shield's fateful hour)
     */
    public static GrantProtectionChoiceUntilEndOfTurnEffect toYouAndPermanentsYouControl() {
        return new GrantProtectionChoiceUntilEndOfTurnEffect(false, false, Subjects.permanentsYouControl(), null,
                false, Subjects.you());
    }

    @Override
    public TargetSpec targetSpec() {
        if (subject == null) {
            return TargetSpec.NONE;
        }
        return switch (subject) {
            case PermanentSubject.Target ignored -> TargetSpec.benign(TargetPredicates.permanent());
            case PermanentSubject.WithCreaturesSharingAColor ignored -> TargetSpec.benign(TargetPredicates.creature());
            case PermanentSubject.Source ignored -> new TargetSpec(null, false, null, true, 1);
            default -> TargetSpec.NONE;
        };
    }
}
