package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Exiles the permanents {@code subject} names: by default the targeted permanent(s) (also multi-target via
 * targetIds), else "this permanent" ({@link Subjects#source()}), "enchanted creature" / "equipped creature"
 * ({@link Subjects#attached()}), "that creature" of a trigger ({@link Subjects#triggering()}). Optionally creates a
 * token for each exiled target's controller (e.g. Crib Swap creates a 1/1 Shapeshifter for the target's controller).
 *
 * @param tokenForController if non-null, creates this token for each exiled target's controller; target subject only
 * @param targetFilter       optional predicate narrowing the permanent target; target subject only
 * @param subject            which permanents are exiled; {@code null} means {@link Subjects#target()}. Only a target
 *                           subject declares a target, so "exile this creature" or "exile enchanted creature" is not
 *                           stopped by shroud or protection
 * @param outsideGame        the permanent is removed from the game instead of exiled ("tear this into pieces ...
 *                           remove the pieces from the game", Blacker Lotus); non-target subject only
 * @param sourceLink         how the exiled cards are linked to the source permanent for its abilities that read "the
 *                           exiled card" or cards "exiled with [this]" (CR 607.2a); {@code null} when they are not.
 *                           Never with {@code outsideGame}
 * @param exiledFaceDown     "exile it face down" ({@link #faceDown()}): the cards are exiled face down, so no player
 *                           may examine them unless an instruction allows it (CR 406.3); never with {@code outsideGame}
 *                           or {@code sourceLink}
 */
public record ExileTargetPermanentEffect(CreateTokenEffect tokenForController,
                                         PermanentPredicate targetFilter,
                                         PermanentSubject subject,
                                         boolean outsideGame,
                                         SourceLink sourceLink,
                                         boolean exiledFaceDown)
        implements RemovalEffect {

    /**
     * The link between the exiled cards and the source permanent (CR 607.2a). The cards are exiled with the source as
     * the permanent it is when the exile resolves; a source that already left the battlefield is a new object
     * (CR 400.7), so the cards are still exiled but nothing reads them. A token exiled this way ceases to exist and is
     * not linked.
     *
     * @param abilityLink the link recorded on each exiled card, so only the source's abilities reading that link read
     *                    it ({@code Subjects.exiledWithSourceBy}); {@code null} records none
     * @param imprint     the exiled card also becomes the source's imprinted card ("Imprint — When this enters, exile
     *                    target ...": the abilities reading "the exiled card" of Duplicant, Exclusion Ritual), while
     *                    the source is still on the battlefield; it records the
     *                    {@link CardSubject.ExiledWithSource#IMPRINT} link, as the other imprint exiles do
     */
    public record SourceLink(String abilityLink, boolean imprint) {
    }

    public ExileTargetPermanentEffect {
        if (subject == null) {
            subject = Subjects.target();
        }
        if (!(subject instanceof PermanentSubject.Target)) {
            if (tokenForController != null || targetFilter != null) {
                throw new IllegalArgumentException("A token for the target's controller and a target filter need a "
                        + "target subject: " + subject);
            }
            if (sourceLink != null && outsideGame) {
                throw new IllegalArgumentException("A card removed from the game is not exiled with the source");
            }
        } else if (outsideGame) {
            throw new IllegalArgumentException("Removing from the game needs a subject that is not a target");
        }
        if (exiledFaceDown && (outsideGame || sourceLink != null)) {
            throw new IllegalArgumentException("A face-down exile is neither removed from the game nor linked to the "
                    + "source");
        }
    }

    public ExileTargetPermanentEffect(CreateTokenEffect tokenForController, PermanentPredicate targetFilter,
                                      PermanentSubject subject, boolean outsideGame, SourceLink sourceLink) {
        this(tokenForController, targetFilter, subject, outsideGame, sourceLink, false);
    }

    public ExileTargetPermanentEffect(CreateTokenEffect tokenForController, PermanentPredicate targetFilter,
                                      PermanentSubject subject, boolean outsideGame) {
        this(tokenForController, targetFilter, subject, outsideGame, null);
    }

    /**
     * "Exile it face down": the cards are exiled face down (CR 406.3). "Whenever this creature deals damage, exile it
     * face down. It becomes foretold" is {@code new ExileTargetPermanentEffect(Subjects.source()).faceDown()} then
     * {@code BecomeForetoldEffect.withItsOwnForetellCost(Subjects.cardsThisWay(StepKind.EXILE))}.
     */
    public ExileTargetPermanentEffect faceDown() {
        return new ExileTargetPermanentEffect(tokenForController, targetFilter, subject, outsideGame, sourceLink,
                true);
    }

    /** "Exile target permanent. ... the exiled card" / "cards exiled with [this]": the exile linked to the source. */
    public ExileTargetPermanentEffect withSource() {
        return withSource(null);
    }

    /**
     * The exile linked to the source under {@code abilityLink}, so only the source's abilities of that link read the
     * exiled card (Dark Impostor's "creature cards exiled with it" reads only what its own ability exiled).
     */
    public ExileTargetPermanentEffect withSource(String abilityLink) {
        return new ExileTargetPermanentEffect(tokenForController, targetFilter, subject, outsideGame,
                new SourceLink(abilityLink, false));
    }

    /** "Imprint — ... exile target [permanent]": the exiled card is linked to the source and imprinted on it. */
    public ExileTargetPermanentEffect imprintedOnSource() {
        return new ExileTargetPermanentEffect(tokenForController, targetFilter, subject, outsideGame,
                new SourceLink(CardSubject.ExiledWithSource.IMPRINT, true));
    }

    public ExileTargetPermanentEffect() {
        this(null, null);
    }

    public ExileTargetPermanentEffect(CreateTokenEffect tokenForController, PermanentPredicate targetFilter) {
        this(tokenForController, targetFilter, null, false);
    }

    /** Exiles what {@code subject} names. */
    public ExileTargetPermanentEffect(PermanentSubject subject) {
        this(null, null, subject, false);
    }

    /**
     * "Exile that creature": the stack entry's triggering permanent (Pit Spawn, Sword of Kaldra), exiled only if it is
     * still on the battlefield.
     */
    public static ExileTargetPermanentEffect ofTriggeringPermanent() {
        return new ExileTargetPermanentEffect(Subjects.triggering());
    }

    /**
     * "Exile all [filter]": every matching permanent on every battlefield, found once as the effect applies and exiled
     * as one event; "creatures exiled this way" is {@code AmountThisWay(StepKind.EXILE)}.
     */
    public static ExileTargetPermanentEffect all(PermanentPredicate filter) {
        return new ExileTargetPermanentEffect(Subjects.controlledBy(Subjects.eachPlayer(), filter));
    }

    /** Removes the source permanent from the game instead of exiling it (Blacker Lotus). */
    public static ExileTargetPermanentEffect sourceOutsideGame() {
        return new ExileTargetPermanentEffect(null, null, Subjects.source(), true);
    }

    /**
     * "[player] exiles [what] they control" ("target opponent exiles a creature they control"): as it resolves
     * {@code player} chooses one permanent they control matching {@code filter} that the spell or ability can exile,
     * unasked when they control only one, and it is exiled. The permanent is no target; {@code player} is one if so
     * declared.
     *
     * @param what what is exiled, as the prompt says it to that player ("a creature you control")
     */
    public static SequenceEffect oneChosenBy(PlayerSubject player, PermanentPredicate filter, String what) {
        PlayerSubject theirs = player.declaresTarget() ? Subjects.targetPlayerDeclaredElsewhere() : player;
        return SequenceEffect.of(
                ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(theirs, filter), what + " to exile")
                        .chosenBy(player).toExile(),
                new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)));
    }

    public ExileTargetPermanentEffect(CreateTokenEffect tokenForController) {
        this(tokenForController, null);
    }

    public ExileTargetPermanentEffect(PermanentPredicate targetFilter) {
        this(null, targetFilter);
    }

    @Override
    public TargetSpec targetSpec() {
        if (!subject.declaresTarget()) {
            return TargetSpec.NONE;
        }
        return targetFilter == null
                ? TargetSpec.harmful(TargetPredicates.permanent())
                : TargetSpec.harmful(TargetPredicates.permanent(), targetFilter);
    }

    /**
     * Single-permanent exile removal for a target and for "exile that creature" of a trigger; "exile this" and
     * "exile enchanted creature" are not.
     */
    @Override
    public RemovalKind removalKind() {
        if (onlyYours(targetFilter)) {
            return null; // "Exile target creature you control" removes nothing of an opponent's.
        }
        return subject.declaresTarget() || subject instanceof PermanentSubject.Triggering ? RemovalKind.EXILE : null;
    }

    private static boolean onlyYours(PermanentPredicate filter) {
        return filter instanceof PermanentControlledBySourceControllerPredicate
                || filter instanceof PermanentAllOfPredicate all
                && all.predicates().stream().anyMatch(ExileTargetPermanentEffect::onlyYours);
    }

    /**
     * Binds the enchanted permanent as the entry's target when an Aura's activated ability exiles "enchanted
     * creature", so a sacrifice-the-Aura cost does not lose it.
     */
    @Override
    public boolean resolvesAgainstAttachedPermanent() {
        return subject instanceof PermanentSubject.Attached;
    }
}
