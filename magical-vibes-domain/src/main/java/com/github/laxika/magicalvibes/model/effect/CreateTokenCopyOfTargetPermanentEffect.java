package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Creates a token that's a copy of a permanent, named by {@link #subject()}:
 * <ul>
 *   <li>{@code target()} (the default): the permanent the stack entry targets (or references by its targetId);</li>
 *   <li>{@code triggering()} ({@link #ofTriggeringPermanent()}): the permanent the trigger event was about ("a copy of
 *       that creature"); with several ("one or more … enter"), one of them chosen as the ability resolves ("a copy of
 *       one of them");</li>
 *   <li>{@code triggeringAll()} ({@link #ofEachTriggeringPermanent()}): each permanent the trigger event was about ("for
 *       each of them, create a token that's a copy of it");</li>
 *   <li>{@code attached()} ({@link #ofAttached()}): what the source Aura or Equipment is attached to ("a copy of
 *       enchanted creature", "equipped creature"), read as the ability resolves, else as the source last existed;</li>
 *   <li>{@code named(id)} ({@link #ofNamed}): one given permanent (the creature a token-creation replacement copies
 *       instead);</li>
 *   <li>{@code source()} ({@link #ofSource()}): the effect's own source ("create a token that's a copy of this
 *       creature", embalm, eternalize, offspring): the permanent while it is on the battlefield, else as it last
 *       existed there (CR 608.2h, 113.7a), else the source card itself (a graveyard ability, a "when you cast"
 *       trigger).</li>
 * </ul>
 * <li>{@code departedThisWay(kind)}: "for each artifact destroyed this way, create a token that's a copy of it" (Red
 *       Sun's Twilight), each copied as it last existed on the battlefield.</li>
 * Only {@code target()} targets. A non-target permanent that has left the battlefield is copied as it last existed
 * there (CR 608.2h, 111.12). The token copies all copiable characteristics per CR 707.2.
 *
 * <p>Optional overrides support "except it's X/Y", "except it's also a [type]",
 * additional subtypes, colors or supertypes, removing legendary, and counters placed after the token enters
 * (CR 707.9).
 *
 * <p>The effect's controller creates the tokens, unless {@code tokenController} names other players
 * ({@link #forController(PlayerSubject)}: "each player except that creature's controller creates a token that's a copy
 * of it", "each opponent who accepted creates one", "target opponent creates a token that's a copy of it"): each of
 * them creates the copies, owns them and controls them (CR 111.2), in the order the subject names them;
 * {@code itsChooser()} over {@code thisWay(CHOOSE)} has each permanent copied by the player who chose it ("each player
 * creates a token that's a copy of the creature they chose"), and over {@code nthChosenByEach(n)} each player's
 * {@code n}th choice ("a copy of the first creature they chose"). {@code null} is the effect's controller.
 *
 * <p>{@code exceptions} holds the copy exceptions the flat components don't spell (CR 707.9b; {@link CopyExceptions}),
 * and {@code dynamicInitialCounters} the counters each token enters with whose number is measured as the effect
 * resolves (Ochre Jelly's "half that many"), added to {@code initialCounters}.
 */
public record CreateTokenCopyOfTargetPermanentEffect(
        List<CardSubtype> additionalSubtypes,
        Set<CardType> additionalTypes,
        Integer powerOverride,
        Integer toughnessOverride,
        Map<CounterType, Integer> initialCounters,
        boolean grantHaste,
        boolean exileAtEndStep,
        boolean sacrificeAtEndStep,
        boolean tappedAndAttacking,
        boolean trackWithSource,
        boolean createForTargetController,
        CardColor colorOverride,
        Set<Keyword> additionalKeywords,
        boolean sacrificeAtNextUpkeep,
        List<Ability> additionalAbilities,
        List<CardSubtype> creatureSubtypeOverride,
        boolean tapped,
        boolean removeLegendary,
        DynamicAmount amount,
        boolean exileAtEndOfCombat,
        Set<CardSupertype> additionalSupertypes,
        boolean chooseAttackTarget,
        List<CardColor> additionalColors,
        String nameOverride,
        boolean replaceCardTypes,
        boolean hasteUntilEndOfTurn,
        AnimatePermanentsEffect animateIfNotCreature,
        PermanentSubject subject,
        PlayerSubject tokenController,
        CopyExceptions exceptions,
        Map<CounterType, DynamicAmount> dynamicInitialCounters
) implements CardEffect {

    /**
     * The copy exceptions (CR 707.9b) the flat components don't spell: "with no mana cost" (embalm, eternalize), "it
     * has starting loyalty N" (Jace, Mirror Mage) and "except it doesn't have this ability" or "loses soulbond"
     * (Inchblade Companion, reflect, Mirage Phalanx), as the copied effect classes and keywords left off the copy.
     *
     * @param noManaCost      the copy has no mana cost
     * @param startingLoyalty the copy's loyalty, or {@code null} for the copied one
     * @param withoutEffects  the copied effects of these classes the copy doesn't have
     * @param withoutKeywords the copied keywords the copy doesn't have
     * @param basePower       the copy's power measured as the effect resolves ("except their power is half that
     *                        creature's power", Saw in Half), or {@code null}; set with {@code baseToughness}
     * @param baseToughness   the copy's toughness measured as the effect resolves, or {@code null}
     * @param colorless       "it's colorless": the copy has no color, and doesn't copy devoid or another ability that
     *                        defines its color (CR 707.9d; Benthic Anomaly)
     */
    public record CopyExceptions(boolean noManaCost, Integer startingLoyalty,
                                 Set<Class<? extends CardEffect>> withoutEffects, Set<Keyword> withoutKeywords,
                                 DynamicAmount basePower, DynamicAmount baseToughness, boolean colorless) {

        /** No exception beyond the flat components. */
        public static final CopyExceptions NONE = new CopyExceptions(false, null, Set.of(), Set.of());

        public CopyExceptions {
            withoutEffects = withoutEffects == null ? Set.of() : Set.copyOf(withoutEffects);
            withoutKeywords = withoutKeywords == null ? Set.of() : Set.copyOf(withoutKeywords);
            if ((basePower == null) != (baseToughness == null)) {
                throw new IllegalArgumentException("A measured power and toughness are set together");
            }
        }

        /** Exceptions with no power and toughness measured as the effect resolves. */
        public CopyExceptions(boolean noManaCost, Integer startingLoyalty,
                              Set<Class<? extends CardEffect>> withoutEffects, Set<Keyword> withoutKeywords) {
            this(noManaCost, startingLoyalty, withoutEffects, withoutKeywords, null, null, false);
        }

        /** Exceptions that keep the copied color. */
        public CopyExceptions(boolean noManaCost, Integer startingLoyalty,
                              Set<Class<? extends CardEffect>> withoutEffects, Set<Keyword> withoutKeywords,
                              DynamicAmount basePower, DynamicAmount baseToughness) {
            this(noManaCost, startingLoyalty, withoutEffects, withoutKeywords, basePower, baseToughness, false);
        }

        /** Whether these change nothing. */
        public boolean isNone() {
            return !noManaCost && startingLoyalty == null && withoutEffects.isEmpty() && withoutKeywords.isEmpty()
                    && basePower == null && !colorless;
        }

        /** Whether the copy's power and toughness are measured as the effect resolves. */
        public boolean measuresPowerToughness() {
            return basePower != null;
        }
    }

    public CreateTokenCopyOfTargetPermanentEffect {
        if (subject == null) {
            subject = Subjects.target();
        }
        if (exceptions == null) {
            exceptions = CopyExceptions.NONE;
        }
        dynamicInitialCounters = dynamicInitialCounters == null ? Map.of() : Map.copyOf(dynamicInitialCounters);
        if (tokenController instanceof PlayerSubject.You) {
            tokenController = null;
        }
        if (tokenController instanceof PlayerSubject.ItsChooser && !(subject instanceof PermanentSubject.ThisWay)
                && !(subject instanceof PermanentSubject.NthChosenByEach)) {
            throw new IllegalArgumentException("Each chooser copies what they chose this way: " + subject);
        }
        if (tokenController != null && (createForTargetController || chooseAttackTarget || tappedAndAttacking)) {
            throw new IllegalArgumentException("A token controller subject replaces createForTargetController and "
                    + "doesn't create attacking tokens");
        }
        if (!(subject instanceof PermanentSubject.Target && ((PermanentSubject.Target) subject).group() == null)
                && !(subject instanceof PermanentSubject.Source)
                && !(subject instanceof PermanentSubject.Triggering)
                && !(subject instanceof PermanentSubject.TriggeringAll)
                && !(subject instanceof PermanentSubject.Attached)
                && !(subject instanceof PermanentSubject.Named)
                && !(subject instanceof PermanentSubject.ThisWay)
                && !(subject instanceof PermanentSubject.NthChosenByEach)
                && !(subject instanceof PermanentSubject.DepartedThisWay)
                && !(subject instanceof PermanentSubject.ControlledBy)
                && !(subject instanceof PermanentSubject.Returned)
                && !(subject instanceof PermanentSubject.Except)) {
            throw new IllegalArgumentException("A token copy copies target(), source(), triggering(), triggeringAll(), "
                    + "attached(), named(id), thisWay(kind), nthChosenByEach(n), departedThisWay(kind), "
                    + "controlledBy(players, filter), returned() or except(...): " + subject);
        }
        if (animateIfNotCreature != null
                && (!(animateIfNotCreature.power() instanceof Fixed)
                || !(animateIfNotCreature.toughness() instanceof Fixed)
                || !(animateIfNotCreature.subject() instanceof PermanentSubject.Target)
                || !Duration.PERMANENT.equals(animateIfNotCreature.duration()))) {
            throw new IllegalArgumentException(
                    "Post-entry animation must be a permanent TARGET animation with fixed power and toughness");
        }
    }

    /** A token copy with no copy exception beyond the flat components and no counters measured as it resolves. */
    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes,
            Set<CardType> additionalTypes,
            Integer powerOverride,
            Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters,
            boolean grantHaste,
            boolean exileAtEndStep,
            boolean sacrificeAtEndStep,
            boolean tappedAndAttacking,
            boolean trackWithSource,
            boolean createForTargetController,
            CardColor colorOverride,
            Set<Keyword> additionalKeywords,
            boolean sacrificeAtNextUpkeep,
            List<Ability> additionalAbilities,
            List<CardSubtype> creatureSubtypeOverride,
            boolean tapped,
            boolean removeLegendary,
            DynamicAmount amount,
            boolean exileAtEndOfCombat,
            Set<CardSupertype> additionalSupertypes,
            boolean chooseAttackTarget,
            List<CardColor> additionalColors,
            String nameOverride,
            boolean replaceCardTypes,
            boolean hasteUntilEndOfTurn,
            AnimatePermanentsEffect animateIfNotCreature,
            PermanentSubject subject,
            PlayerSubject tokenController) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking, trackWithSource,
                createForTargetController, colorOverride, additionalKeywords, sacrificeAtNextUpkeep,
                additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary, amount,
                exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, additionalColors, nameOverride,
                replaceCardTypes, hasteUntilEndOfTurn, animateIfNotCreature, subject, tokenController,
                CopyExceptions.NONE, Map.of());
    }

    /** A token copy the effect's controller creates. */
    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes,
            Set<CardType> additionalTypes,
            Integer powerOverride,
            Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters,
            boolean grantHaste,
            boolean exileAtEndStep,
            boolean sacrificeAtEndStep,
            boolean tappedAndAttacking,
            boolean trackWithSource,
            boolean createForTargetController,
            CardColor colorOverride,
            Set<Keyword> additionalKeywords,
            boolean sacrificeAtNextUpkeep,
            List<Ability> additionalAbilities,
            List<CardSubtype> creatureSubtypeOverride,
            boolean tapped,
            boolean removeLegendary,
            DynamicAmount amount,
            boolean exileAtEndOfCombat,
            Set<CardSupertype> additionalSupertypes,
            boolean chooseAttackTarget,
            List<CardColor> additionalColors,
            String nameOverride,
            boolean replaceCardTypes,
            boolean hasteUntilEndOfTurn,
            AnimatePermanentsEffect animateIfNotCreature,
            PermanentSubject subject) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking, trackWithSource,
                createForTargetController, colorOverride, additionalKeywords, sacrificeAtNextUpkeep,
                additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary, amount,
                exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, additionalColors, nameOverride,
                replaceCardTypes, hasteUntilEndOfTurn, animateIfNotCreature, subject, null);
    }

    /** Backward-compatible constructor for copies of the entry's target. */
    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes,
            Set<CardType> additionalTypes,
            Integer powerOverride,
            Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters,
            boolean grantHaste,
            boolean exileAtEndStep,
            boolean sacrificeAtEndStep,
            boolean tappedAndAttacking,
            boolean trackWithSource,
            boolean createForTargetController,
            CardColor colorOverride,
            Set<Keyword> additionalKeywords,
            boolean sacrificeAtNextUpkeep,
            List<Ability> additionalAbilities,
            List<CardSubtype> creatureSubtypeOverride,
            boolean tapped,
            boolean removeLegendary,
            DynamicAmount amount,
            boolean exileAtEndOfCombat,
            Set<CardSupertype> additionalSupertypes,
            boolean chooseAttackTarget,
            List<CardColor> additionalColors,
            String nameOverride,
            boolean replaceCardTypes,
            boolean hasteUntilEndOfTurn,
            AnimatePermanentsEffect animateIfNotCreature) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking, trackWithSource,
                createForTargetController, colorOverride, additionalKeywords, sacrificeAtNextUpkeep,
                additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary, amount,
                exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, additionalColors, nameOverride,
                replaceCardTypes, hasteUntilEndOfTurn, animateIfNotCreature, null);
    }

    /** Backward-compatible constructor for copies without a post-entry animation. */
    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes,
            Set<CardType> additionalTypes,
            Integer powerOverride,
            Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters,
            boolean grantHaste,
            boolean exileAtEndStep,
            boolean sacrificeAtEndStep,
            boolean tappedAndAttacking,
            boolean trackWithSource,
            boolean createForTargetController,
            CardColor colorOverride,
            Set<Keyword> additionalKeywords,
            boolean sacrificeAtNextUpkeep,
            List<Ability> additionalAbilities,
            List<CardSubtype> creatureSubtypeOverride,
            boolean tapped,
            boolean removeLegendary,
            DynamicAmount amount,
            boolean exileAtEndOfCombat,
            Set<CardSupertype> additionalSupertypes,
            boolean chooseAttackTarget,
            List<CardColor> additionalColors,
            String nameOverride,
            boolean replaceCardTypes,
            boolean hasteUntilEndOfTurn) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking, trackWithSource,
                createForTargetController, colorOverride, additionalKeywords, sacrificeAtNextUpkeep,
                additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary, amount,
                exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, additionalColors, nameOverride,
                replaceCardTypes, hasteUntilEndOfTurn, null);
    }

    /** Backward-compatible constructor for copies whose granted haste lasts for the token's whole life. */
    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes,
            Set<CardType> additionalTypes,
            Integer powerOverride,
            Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters,
            boolean grantHaste,
            boolean exileAtEndStep,
            boolean sacrificeAtEndStep,
            boolean tappedAndAttacking,
            boolean trackWithSource,
            boolean createForTargetController,
            CardColor colorOverride,
            Set<Keyword> additionalKeywords,
            boolean sacrificeAtNextUpkeep,
            List<Ability> additionalAbilities,
            List<CardSubtype> creatureSubtypeOverride,
            boolean tapped,
            boolean removeLegendary,
            DynamicAmount amount,
            boolean exileAtEndOfCombat,
            Set<CardSupertype> additionalSupertypes,
            boolean chooseAttackTarget,
            List<CardColor> additionalColors,
            String nameOverride,
            boolean replaceCardTypes) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking, trackWithSource,
                createForTargetController, colorOverride, additionalKeywords, sacrificeAtNextUpkeep,
                additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary, amount,
                exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, additionalColors, nameOverride,
                replaceCardTypes, false);
    }

    /** Backward-compatible constructor for copies whose card types are added to, not replaced. */
    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes,
            Set<CardType> additionalTypes,
            Integer powerOverride,
            Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters,
            boolean grantHaste,
            boolean exileAtEndStep,
            boolean sacrificeAtEndStep,
            boolean tappedAndAttacking,
            boolean trackWithSource,
            boolean createForTargetController,
            CardColor colorOverride,
            Set<Keyword> additionalKeywords,
            boolean sacrificeAtNextUpkeep,
            List<Ability> additionalAbilities,
            List<CardSubtype> creatureSubtypeOverride,
            boolean tapped,
            boolean removeLegendary,
            DynamicAmount amount,
            boolean exileAtEndOfCombat,
            Set<CardSupertype> additionalSupertypes,
            boolean chooseAttackTarget,
            List<CardColor> additionalColors,
            String nameOverride) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking, trackWithSource,
                createForTargetController, colorOverride, additionalKeywords, sacrificeAtNextUpkeep,
                additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary, amount,
                exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, additionalColors, nameOverride,
                false, false);
    }

    /**
     * Returns this copy effect with its card types replaced by {@code additionalTypes} instead of added to
     * the copied types, for "except it's a [type]" wording (CR 707.9b).
     */
    public CreateTokenCopyOfTargetPermanentEffect withReplacedCardTypes() {
        return rebuilt(parts -> parts.replaceCardTypes = true);
    }

    /**
     * Returns this copy effect with the granted haste lasting only until end of turn ("it gains haste
     * until end of turn") instead of for as long as the token exists.
     */
    public CreateTokenCopyOfTargetPermanentEffect withHasteUntilEndOfTurn() {
        return rebuilt(parts -> parts.hasteUntilEndOfTurn = true);
    }

    /**
     * This copy effect, copying the permanent the trigger event was about instead of a target ("create a token that's a
     * copy of that creature"); with several ("whenever one or more … enter"), one of them chosen as it resolves.
     */
    public CreateTokenCopyOfTargetPermanentEffect ofTriggeringPermanent() {
        return withSubject(Subjects.triggering());
    }

    /** This copy effect, copying each permanent the trigger event was about ("for each of them, … a copy of it"). */
    public CreateTokenCopyOfTargetPermanentEffect ofEachTriggeringPermanent() {
        return withSubject(Subjects.triggeringAll());
    }

    /**
     * This copy effect, copying what the source Aura or Equipment is attached to ("a token that's a copy of enchanted
     * creature", "equipped creature"); with the source gone, what it was attached to as it last existed (CR 608.2h).
     */
    public CreateTokenCopyOfTargetPermanentEffect ofAttached() {
        return withSubject(Subjects.attached());
    }

    /** This copy effect, copying the permanent {@code permanentId} (as it last existed once it has left). */
    public CreateTokenCopyOfTargetPermanentEffect ofNamed(UUID permanentId) {
        return withSubject(Subjects.named(permanentId));
    }

    /**
     * This copy effect, copying its own source ("create a token that's a copy of this creature", "a copy of it" of an
     * embalm or eternalize ability): the source permanent, as it last existed on the battlefield once it has left
     * (CR 608.2h, 113.7a), else the source card.
     */
    public CreateTokenCopyOfTargetPermanentEffect ofSource() {
        return withSubject(Subjects.source());
    }

    /** This copy effect, copying what {@code newSubject} names. */
    public CreateTokenCopyOfTargetPermanentEffect withSubject(PermanentSubject newSubject) {
        return rebuilt(parts -> parts.subject = newSubject);
    }

    /**
     * This copy effect with the tokens created by each player {@code players} names, in that order ("each player
     * except that creature's controller creates a token that's a copy of it", "target opponent creates a token that's
     * a copy of it"); {@code you()} is the effect's controller.
     */
    public CreateTokenCopyOfTargetPermanentEffect forController(PlayerSubject players) {
        return rebuilt(parts -> parts.tokenController = players);
    }

    /**
     * Returns this copy effect with a permanent animation applied to each created token that is not a
     * creature once it has entered, for "if the token isn't a creature, it becomes a 2/2 Robot Villain
     * creature in addition to its other types". Unlike a copy exception (CR 707.9b), the animation is
     * a separate effect applied after the token entered, so it is not part of the token's copiable
     * values and entry triggers see the plain copy. The animation must be a permanent {@code TARGET}
     * animation with fixed power and toughness.
     */
    public CreateTokenCopyOfTargetPermanentEffect withAnimationIfNotCreature(AnimatePermanentsEffect animation) {
        return rebuilt(parts -> parts.animateIfNotCreature = animation);
    }

    /** This copy effect creating {@code count} copies of each permanent it copies. */
    public CreateTokenCopyOfTargetPermanentEffect withAmount(DynamicAmount count) {
        return rebuilt(parts -> parts.amount = count);
    }

    /** This copy effect creating {@code count} copies of each permanent it copies. */
    public CreateTokenCopyOfTargetPermanentEffect withAmount(int count) {
        return withAmount(new Fixed(count));
    }

    /** This copy effect, "except it isn't legendary". */
    public CreateTokenCopyOfTargetPermanentEffect notLegendary() {
        return rebuilt(parts -> parts.removeLegendary = true);
    }

    /** This copy effect, "except it's {@code power}/{@code toughness}" (offspring's 1/1). */
    public CreateTokenCopyOfTargetPermanentEffect withPowerToughness(int power, int toughness) {
        return rebuilt(parts -> {
            parts.powerOverride = power;
            parts.toughnessOverride = toughness;
        });
    }

    /** This copy effect, "except it has {@code keywords}" (CR 707.9a): the keywords are part of the copy. */
    public CreateTokenCopyOfTargetPermanentEffect withAddedKeywords(Keyword... keywords) {
        Set<Keyword> added = new java.util.HashSet<>(additionalKeywords == null ? Set.of() : additionalKeywords);
        added.addAll(List.of(keywords));
        return rebuilt(parts -> parts.additionalKeywords = Set.copyOf(added));
    }

    /** This copy effect with its tokens exiled at the beginning of the next end step. */
    public CreateTokenCopyOfTargetPermanentEffect exiledAtNextEndStep() {
        return rebuilt(parts -> parts.exileAtEndStep = true);
    }

    /** This copy effect, "except it has no mana cost" (embalm, eternalize). */
    public CreateTokenCopyOfTargetPermanentEffect withoutManaCost() {
        return withExceptions(new CopyExceptions(true, exceptions.startingLoyalty(), exceptions.withoutEffects(),
                exceptions.withoutKeywords(), exceptions.basePower(), exceptions.baseToughness(),
                exceptions.colorless()));
    }

    /** This copy effect, "except it has starting loyalty {@code loyalty}". */
    public CreateTokenCopyOfTargetPermanentEffect withStartingLoyalty(int loyalty) {
        return withExceptions(new CopyExceptions(exceptions.noManaCost(), loyalty, exceptions.withoutEffects(),
                exceptions.withoutKeywords(), exceptions.basePower(), exceptions.baseToughness(),
                exceptions.colorless()));
    }

    /**
     * This copy effect, "except their power is half that creature's power and their toughness is half its toughness"
     * (Saw in Half): the copy's power and toughness, part of its copiable values (CR 707.9b), measured as the effect
     * resolves, so an amount reading the copied permanent reads it as it last existed (CR 608.2h).
     */
    public CreateTokenCopyOfTargetPermanentEffect withPowerToughness(DynamicAmount power, DynamicAmount toughness) {
        return withExceptions(new CopyExceptions(exceptions.noManaCost(), exceptions.startingLoyalty(),
                exceptions.withoutEffects(), exceptions.withoutKeywords(), power, toughness, exceptions.colorless()));
    }

    /** This copy effect with its power and toughness measured as it resolves replaced by {@code power}/{@code toughness}. */
    public CreateTokenCopyOfTargetPermanentEffect withMeasuredPowerToughness(int power, int toughness) {
        return withExceptions(new CopyExceptions(exceptions.noManaCost(), exceptions.startingLoyalty(),
                exceptions.withoutEffects(), exceptions.withoutKeywords(), null, null, exceptions.colorless()))
                .withPowerToughness(power, toughness);
    }

    /**
     * This copy effect, "except it doesn't have this ability" or "loses soulbond": the copied effects of the classes
     * {@code effects} names and the copied {@code keywords} are left off the copy.
     */
    public CreateTokenCopyOfTargetPermanentEffect without(Set<Class<? extends CardEffect>> effects,
                                                          Set<Keyword> keywords) {
        return withExceptions(new CopyExceptions(exceptions.noManaCost(), exceptions.startingLoyalty(), effects,
                keywords, exceptions.basePower(), exceptions.baseToughness(), exceptions.colorless()));
    }

    /**
     * This copy effect, "except ... it's a colorless Eldrazi creature" (Benthic Anomaly): with {@link #ofTypes} the
     * copy's color as well as its types; it has no color, and no devoid or other ability that defines its color
     * (CR 707.9d).
     */
    public CreateTokenCopyOfTargetPermanentEffect colorless() {
        return withExceptions(new CopyExceptions(exceptions.noManaCost(), exceptions.startingLoyalty(),
                exceptions.withoutEffects(), exceptions.withoutKeywords(), exceptions.basePower(),
                exceptions.baseToughness(), true));
    }

    /**
     * This copy effect, "except it's a [creature types] creature" instead of its other types and subtypes: its card
     * type is creature alone (CR 205.1a: with no other type left, a land, artifact or enchantment subtype goes too) and
     * its creature types are {@code creatureTypes}, so changeling and other abilities that define its creature types
     * aren't copied (CR 707.9d). Benthic Anomaly's "colorless Eldrazi creature" is {@code ofTypes(ELDRAZI).colorless()}.
     */
    public CreateTokenCopyOfTargetPermanentEffect ofTypes(CardSubtype... creatureTypes) {
        if (creatureTypes.length == 0) {
            throw new IllegalArgumentException("A creature with no creature type is no override");
        }
        return rebuilt(parts -> {
            parts.additionalTypes = Set.of(CardType.CREATURE);
            parts.replaceCardTypes = true;
            parts.creatureSubtypeOverride = List.of(creatureTypes);
        });
    }

    /** This copy effect with {@code newExceptions} as its copy exceptions beyond the flat components. */
    public CreateTokenCopyOfTargetPermanentEffect withExceptions(CopyExceptions newExceptions) {
        return rebuilt(parts -> parts.exceptions = newExceptions);
    }

    /**
     * This copy effect with each token entering with {@code count} more {@code counterType} counters, the number
     * measured as the effect resolves ("the token enters with half that many +1/+1 counters on it").
     */
    public CreateTokenCopyOfTargetPermanentEffect enteringWithCounters(CounterType counterType, DynamicAmount count) {
        Map<CounterType, DynamicAmount> counters = new java.util.EnumMap<>(CounterType.class);
        counters.putAll(dynamicInitialCounters);
        counters.put(counterType, count);
        return rebuilt(parts -> parts.dynamicInitialCounters = counters);
    }

    /**
     * This copy effect with its counters measured as it resolves replaced by {@code measured}, added to the fixed
     * {@code initialCounters}: what the creation hands on once the numbers are known.
     */
    public CreateTokenCopyOfTargetPermanentEffect withMeasuredCounters(Map<CounterType, Integer> measured) {
        Map<CounterType, Integer> counters = new java.util.EnumMap<>(CounterType.class);
        if (initialCounters != null) {
            counters.putAll(initialCounters);
        }
        measured.forEach((counterType, count) -> counters.merge(counterType, count, Integer::sum));
        return rebuilt(parts -> {
            parts.initialCounters = Map.copyOf(counters);
            parts.dynamicInitialCounters = Map.of();
        });
    }

    /**
     * This copy effect's instructions without its copy exceptions: how its tokens enter (tapped, tapped and attacking,
     * with counters) and what then happens to them (they gain haste, get a granted "when this dies" ability, are
     * exiled or sacrificed later, are linked to the source). A "create ... instead" replacement (Esix, Fractal Bloom,
     * Mirrormind Crown, Moonlit Meditation) creates its substitutes with these, since they still apply to the tokens
     * created instead; the exceptions (CR 707.9) describe the replaced copy, not the substitutes.
     */
    public CreateTokenCopyOfTargetPermanentEffect instructionsOnly() {
        List<Ability> grantedAbilities = additionalAbilities == null ? List.of() : additionalAbilities.stream()
                .filter(ability -> ability instanceof TriggeredAbility triggered
                        && triggered.hasTrigger(Triggers.dies(ObjectRelation.THIS)))
                .toList();
        return new CreateTokenCopyOfTargetPermanentEffect(List.of(), Set.of(), null, null, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking, trackWithSource, false, null,
                Set.of(), sacrificeAtNextUpkeep, grantedAbilities, List.of(), tapped, false, amount,
                exileAtEndOfCombat, Set.of(), chooseAttackTarget, List.of(), null, false, hasteUntilEndOfTurn,
                animateIfNotCreature, Subjects.target(), null, CopyExceptions.NONE, dynamicInitialCounters);
    }

    /** This copy effect with the changes {@code change} makes to its components. */
    private CreateTokenCopyOfTargetPermanentEffect rebuilt(java.util.function.Consumer<Parts> change) {
        Parts parts = new Parts(this);
        change.accept(parts);
        return parts.build();
    }

    /** The components of a copy effect, changed one at a time by {@link #rebuilt}. */
    private static final class Parts {
        private final CreateTokenCopyOfTargetPermanentEffect from;
        private Set<CardType> additionalTypes;
        private List<CardSubtype> creatureSubtypeOverride;
        private Integer powerOverride;
        private Integer toughnessOverride;
        private Map<CounterType, Integer> initialCounters;
        private boolean exileAtEndStep;
        private Set<Keyword> additionalKeywords;
        private boolean removeLegendary;
        private DynamicAmount amount;
        private boolean replaceCardTypes;
        private boolean hasteUntilEndOfTurn;
        private AnimatePermanentsEffect animateIfNotCreature;
        private PermanentSubject subject;
        private PlayerSubject tokenController;
        private CopyExceptions exceptions;
        private Map<CounterType, DynamicAmount> dynamicInitialCounters;

        private Parts(CreateTokenCopyOfTargetPermanentEffect from) {
            this.from = from;
            additionalTypes = from.additionalTypes;
            creatureSubtypeOverride = from.creatureSubtypeOverride;
            powerOverride = from.powerOverride;
            toughnessOverride = from.toughnessOverride;
            initialCounters = from.initialCounters;
            exileAtEndStep = from.exileAtEndStep;
            additionalKeywords = from.additionalKeywords;
            removeLegendary = from.removeLegendary;
            amount = from.amount;
            replaceCardTypes = from.replaceCardTypes;
            hasteUntilEndOfTurn = from.hasteUntilEndOfTurn;
            animateIfNotCreature = from.animateIfNotCreature;
            subject = from.subject;
            tokenController = from.tokenController;
            exceptions = from.exceptions;
            dynamicInitialCounters = from.dynamicInitialCounters;
        }

        private CreateTokenCopyOfTargetPermanentEffect build() {
            return new CreateTokenCopyOfTargetPermanentEffect(from.additionalSubtypes, additionalTypes,
                    powerOverride, toughnessOverride, initialCounters, from.grantHaste, exileAtEndStep,
                    from.sacrificeAtEndStep, from.tappedAndAttacking, from.trackWithSource,
                    from.createForTargetController, from.colorOverride, additionalKeywords,
                    from.sacrificeAtNextUpkeep, from.additionalAbilities, creatureSubtypeOverride, from.tapped,
                    removeLegendary, amount, from.exileAtEndOfCombat, from.additionalSupertypes,
                    from.chooseAttackTarget, from.additionalColors, from.nameOverride, replaceCardTypes,
                    hasteUntilEndOfTurn, animateIfNotCreature, subject, tokenController, exceptions,
                    dynamicInitialCounters);
        }
    }

    /** Backward-compatible full constructor without a name override. */
    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes,
            Set<CardType> additionalTypes,
            Integer powerOverride,
            Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters,
            boolean grantHaste,
            boolean exileAtEndStep,
            boolean sacrificeAtEndStep,
            boolean tappedAndAttacking,
            boolean trackWithSource,
            boolean createForTargetController,
            CardColor colorOverride,
            Set<Keyword> additionalKeywords,
            boolean sacrificeAtNextUpkeep,
            List<Ability> additionalAbilities,
            List<CardSubtype> creatureSubtypeOverride,
            boolean tapped,
            boolean removeLegendary,
            DynamicAmount amount,
            boolean exileAtEndOfCombat,
            Set<CardSupertype> additionalSupertypes,
            boolean chooseAttackTarget,
            List<CardColor> additionalColors) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking, trackWithSource,
                createForTargetController, colorOverride, additionalKeywords, sacrificeAtNextUpkeep,
                additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary, amount,
                exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, additionalColors, null);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
        List<CardSubtype> additionalSubtypes,
        Set<CardType> additionalTypes,
        Integer powerOverride,
        Integer toughnessOverride,
        Map<CounterType, Integer> initialCounters,
        boolean grantHaste,
        boolean exileAtEndStep,
        boolean sacrificeAtEndStep,
        boolean tappedAndAttacking,
        boolean trackWithSource,
        boolean createForTargetController,
        CardColor colorOverride,
        Set<Keyword> additionalKeywords,
        boolean sacrificeAtNextUpkeep,
        List<Ability> additionalAbilities,
        List<CardSubtype> creatureSubtypeOverride,
        boolean tapped,
        boolean removeLegendary,
        DynamicAmount amount,
        boolean exileAtEndOfCombat,
        Set<CardSupertype> additionalSupertypes,
        boolean chooseAttackTarget) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters, grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking, trackWithSource, createForTargetController, colorOverride, additionalKeywords, sacrificeAtNextUpkeep, additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary, amount, exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, List.of(), null);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
        List<CardSubtype> additionalSubtypes,
        Set<CardType> additionalTypes,
        Integer powerOverride,
        Integer toughnessOverride,
        Map<CounterType, Integer> initialCounters,
        boolean grantHaste,
        boolean exileAtEndStep,
        boolean sacrificeAtEndStep,
        boolean tappedAndAttacking,
        boolean trackWithSource,
        boolean createForTargetController,
        CardColor colorOverride,
        Set<Keyword> additionalKeywords,
        boolean sacrificeAtNextUpkeep,
        List<Ability> additionalAbilities,
        List<CardSubtype> creatureSubtypeOverride,
        boolean tapped,
        boolean removeLegendary,
        DynamicAmount amount,
        boolean exileAtEndOfCombat,
        Set<CardSupertype> additionalSupertypes) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters, grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking, trackWithSource, createForTargetController, colorOverride, additionalKeywords, sacrificeAtNextUpkeep, additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary, amount, exileAtEndOfCombat, additionalSupertypes, false);
    }

    /** Creates a copy with additional subtypes and supertypes and an explicit name. */
    public CreateTokenCopyOfTargetPermanentEffect(
            String nameOverride, List<CardSubtype> additionalSubtypes,
            Set<CardSupertype> additionalSupertypes) {
        this(additionalSubtypes, Set.of(), null, null, Map.of(), false, false, false, false,
                false, false, null, Set.of(), false, List.of(), List.of(), false, false,
                new Fixed(1), false, additionalSupertypes, false, List.of(), nameOverride);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes, Set<CardType> additionalTypes,
            Integer powerOverride, Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters, boolean grantHaste,
            boolean exileAtEndStep, boolean sacrificeAtEndStep, boolean tappedAndAttacking,
            boolean trackWithSource, boolean createForTargetController,
            CardColor colorOverride, Set<Keyword> additionalKeywords) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking,
                trackWithSource, createForTargetController, colorOverride, additionalKeywords,
                false, List.of(), List.of(), false, false, new Fixed(1), false, Set.of(), false);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes, Set<CardType> additionalTypes,
            Integer powerOverride, Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters, boolean grantHaste,
            boolean exileAtEndStep, boolean sacrificeAtEndStep, boolean tappedAndAttacking,
            boolean trackWithSource, boolean createForTargetController,
            CardColor colorOverride, Set<Keyword> additionalKeywords,
            List<CardSubtype> creatureSubtypeOverride) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking,
                trackWithSource, createForTargetController, colorOverride, additionalKeywords,
                false, List.of(), creatureSubtypeOverride, false, false, new Fixed(1), false, Set.of(), false);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes, Set<CardType> additionalTypes,
            Integer powerOverride, Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters, boolean grantHaste,
            boolean exileAtEndStep, boolean sacrificeAtEndStep, boolean tappedAndAttacking,
            boolean trackWithSource, boolean createForTargetController,
            CardColor colorOverride, Set<Keyword> additionalKeywords,
            boolean removeLegendary) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking,
                trackWithSource, createForTargetController, colorOverride, additionalKeywords,
                false, List.of(), List.of(), false, removeLegendary, new Fixed(1), false, Set.of(), false);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes, Set<CardType> additionalTypes,
            Integer powerOverride, Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters, boolean grantHaste,
            boolean exileAtEndStep, boolean sacrificeAtEndStep, boolean tappedAndAttacking,
            boolean trackWithSource, boolean createForTargetController,
            CardColor colorOverride, Set<Keyword> additionalKeywords,
            boolean sacrificeAtNextUpkeep,
            List<Ability> additionalAbilities) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking,
                trackWithSource, createForTargetController, colorOverride, additionalKeywords,
                sacrificeAtNextUpkeep, additionalAbilities, List.of(), false, false,
                new Fixed(1), false, Set.of(), false);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes, Set<CardType> additionalTypes,
            Integer powerOverride, Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters, boolean grantHaste,
            boolean exileAtEndStep, boolean sacrificeAtEndStep, boolean tappedAndAttacking,
            boolean trackWithSource, boolean createForTargetController,
            CardColor colorOverride, Set<Keyword> additionalKeywords,
            boolean sacrificeAtNextUpkeep,
            List<Ability> additionalAbilities,
            List<CardSubtype> creatureSubtypeOverride,
            boolean tapped,
            DynamicAmount amount) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking,
                trackWithSource, createForTargetController, colorOverride, additionalKeywords,
                sacrificeAtNextUpkeep, additionalAbilities, creatureSubtypeOverride, tapped,
                false, amount, false, Set.of(), false);
    }

    public CreateTokenCopyOfTargetPermanentEffect() {
        this(List.of(), Set.of(), null, null, Map.of(), false, false, false, false,
                false, false, null, Set.of(), false, List.of(), List.of(), false, false,
                new Fixed(1), false, Set.of(), false);
    }

    /** Creates {@code amount} copies of each targeted permanent. */
    public CreateTokenCopyOfTargetPermanentEffect(DynamicAmount amount) {
        this(List.of(), Set.of(), null, null, Map.of(), false, false, false, false,
                false, false, null, Set.of(), false, List.of(), List.of(), false, false,
                amount, false, Set.of(), false);
    }

    public CreateTokenCopyOfTargetPermanentEffect(boolean grantHaste, boolean exileAtEndStep) {
        this(List.of(), Set.of(), null, null, Map.of(), grantHaste, exileAtEndStep, false, false,
                false, false, null, Set.of(), false, List.of(), List.of(), false, false,
                new Fixed(1), false, Set.of(), false);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
            boolean grantHaste, boolean exileAtEndStep, boolean sacrificeAtEndStep) {
        this(List.of(), Set.of(), null, null, Map.of(), grantHaste, exileAtEndStep,
                sacrificeAtEndStep, false, false, false, null, Set.of(),
                false, List.of(), List.of(), false, false, new Fixed(1), false, Set.of(), false);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
            boolean grantHaste, boolean exileAtEndStep,
            boolean sacrificeAtEndStep, boolean tappedAndAttacking) {
        this(List.of(), Set.of(), null, null, Map.of(), grantHaste, exileAtEndStep,
                sacrificeAtEndStep, tappedAndAttacking, false, false, null, Set.of(),
                false, List.of(), List.of(), false, false, new Fixed(1), false, Set.of(), false);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes, Set<CardType> additionalTypes,
            Integer powerOverride, Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                false, false, false, false, false, false, null, Set.of(),
                false, List.of(), List.of(), false, false, new Fixed(1), false, Set.of(), false);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes, Set<CardType> additionalTypes,
            Integer powerOverride, Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters, CardColor colorOverride,
            Set<Keyword> additionalKeywords) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                false, false, false, false, false, false, colorOverride, additionalKeywords,
                false, List.of(), List.of(), false, false, new Fixed(1), false, Set.of(), false);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
            int amount, List<CardSubtype> additionalSubtypes, Set<CardType> additionalTypes,
            Integer powerOverride, Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters, CardColor colorOverride,
            Set<Keyword> additionalKeywords) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                false, false, false, false, false, false, colorOverride, additionalKeywords,
                false, List.of(), List.of(), false, false, new Fixed(amount), false, Set.of(), false);
    }

    public CreateTokenCopyOfTargetPermanentEffect(
            List<CardSubtype> additionalSubtypes, Set<CardType> additionalTypes,
            Integer powerOverride, Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters, boolean grantHaste,
            boolean exileAtEndStep, boolean sacrificeAtEndStep, boolean tappedAndAttacking) {
        this(additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking,
                false, false, null, Set.of(), false, List.of(), List.of(), false, false,
                new Fixed(1), false, Set.of(), false);
    }

    /** "Create a token that's a copy of this creature": one plain copy of the effect's own source. */
    public static CreateTokenCopyOfTargetPermanentEffect sourceCopy() {
        return new CreateTokenCopyOfTargetPermanentEffect().ofSource();
    }

    /**
     * Offspring's "create a 1/1 token copy of it" (CR 702.175a): a copy of the effect's own source, except it's 1/1.
     */
    public static CreateTokenCopyOfTargetPermanentEffect offspringCopy() {
        return sourceCopy().withPowerToughness(1, 1);
    }

    public static CreateTokenCopyOfTargetPermanentEffect withAdditionalColors(
            List<CardSubtype> additionalSubtypes, Set<CardType> additionalTypes,
            Integer powerOverride, Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters, boolean grantHaste,
            boolean exileAtEndStep, boolean sacrificeAtEndStep, boolean tappedAndAttacking,
            boolean trackWithSource, boolean createForTargetController,
            CardColor colorOverride, Set<Keyword> additionalKeywords,
            List<CardColor> additionalColors) {
        return new CreateTokenCopyOfTargetPermanentEffect(
                additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                grantHaste, exileAtEndStep, sacrificeAtEndStep, tappedAndAttacking,
                trackWithSource, createForTargetController, colorOverride, additionalKeywords,
                false, List.of(), List.of(), false, false, new Fixed(1), false, Set.of(), false, additionalColors,
                null);
    }

    public static CreateTokenCopyOfTargetPermanentEffect withAdditionalEffects(
            boolean sacrificeAtNextUpkeep, List<Ability> additionalAbilities) {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), null, null, Map.of(), false, false, false, false,
                false, false, null, Set.of(), sacrificeAtNextUpkeep, additionalAbilities,
                List.of(), false, false, new Fixed(1), false, Set.of(), false);
    }

    public static CreateTokenCopyOfTargetPermanentEffect withCreatureSubtypeOverride(
            List<CardSubtype> creatureSubtypes, CardColor colorOverride, int power, int toughness) {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), power, toughness, Map.of(), false, false, false, false,
                false, false, colorOverride, Set.of(), false, List.of(),
                creatureSubtypes, false, false, new Fixed(1), false, Set.of(), false);
    }

    /**
     * Creates a copy that is named {@code nameOverride}, has its creature subtypes replaced by
     * {@code creatureSubtypes} (not added to), and gains {@code additionalSupertypes}, keeping the
     * copied power, toughness and color (The Eleventh Hour: "except it's a legendary Alien named
     * Prisoner Zero").
     */
    public static CreateTokenCopyOfTargetPermanentEffect withNameAndCreatureSubtypeOverride(
            String nameOverride, List<CardSubtype> creatureSubtypes, Set<CardSupertype> additionalSupertypes) {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), null, null, Map.of(), false, false, false, false,
                false, false, null, Set.of(), false, List.of(),
                creatureSubtypes, false, false, new Fixed(1), false, additionalSupertypes, false,
                List.of(), nameOverride);
    }

    public static CreateTokenCopyOfTargetPermanentEffect trackedForTargetController() {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), null, null, Map.of(), false, false, false, false,
                true, true, null, Set.of(), false, List.of(), List.of(), false, false,
                new Fixed(1), false, Set.of(), false);
    }

    public static CreateTokenCopyOfTargetPermanentEffect tappedTokenCopy() {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), null, null, Map.of(), false, false, false, false,
                false, false, null, Set.of(), false, List.of(), List.of(), true, false,
                new Fixed(1), false, Set.of(), false);
    }

    public static CreateTokenCopyOfTargetPermanentEffect tappedAndAttackingWithTargetChoice() {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), null, null, Map.of(), false, false, false, true,
                false, false, null, Set.of(), false, List.of(), List.of(), false, false,
                new Fixed(1), false, Set.of(), true);
    }

    /** Creates a tapped and attacking copy the controller sends at a chosen defender, exiled at end of combat. */
    public static CreateTokenCopyOfTargetPermanentEffect tappedAndAttackingWithTargetChoiceExiledAtEndOfCombat() {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), null, null, Map.of(), false, false, false, true,
                false, false, null, Set.of(), false, List.of(), List.of(), false, false,
                new Fixed(1), true, Set.of(), true);
    }

    /** Creates a tapped and attacking copy with optional legendary removal and end-step exile. */
    public static CreateTokenCopyOfTargetPermanentEffect tappedAndAttackingCopy(
            boolean removeLegendary, boolean exileAtEndStep) {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), null, null, Map.of(), false, exileAtEndStep, false, true,
                false, false, null, Set.of(), false, List.of(), List.of(), false, removeLegendary,
                new Fixed(1), false, Set.of(), false);
    }

    public static CreateTokenCopyOfTargetPermanentEffect exiledAtEndOfCombat() {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), null, null, Map.of(), false, false, false, false,
                false, false, null, Set.of(), false, List.of(), List.of(), false,
                false, new Fixed(1), true, Set.of(), false);
    }

    /** Creates a tapped and attacking copy exiled at end of combat, optionally nonlegendary. */
    public static CreateTokenCopyOfTargetPermanentEffect tappedAndAttackingExiledAtEndOfCombat(
            boolean removeLegendary) {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), null, null, Map.of(), false, false, false, true,
                false, false, null, Set.of(), false, List.of(), List.of(), false,
                removeLegendary, new Fixed(1), true, Set.of(), false);
    }

    /** Creates a copy with the supplied overrides that is not legendary. */
    public static CreateTokenCopyOfTargetPermanentEffect nonLegendary(
            List<CardSubtype> additionalSubtypes, Set<CardType> additionalTypes,
            Integer powerOverride, Integer toughnessOverride,
            Map<CounterType, Integer> initialCounters) {
        return new CreateTokenCopyOfTargetPermanentEffect(
                additionalSubtypes, additionalTypes, powerOverride, toughnessOverride, initialCounters,
                false, false, false, false, false, false, null, Set.of(), false, List.of(),
                List.of(), false, true, new Fixed(1), false, Set.of(), false);
    }

    public static CreateTokenCopyOfTargetPermanentEffect withAdditionalSupertypes(
            Set<CardSupertype> additionalSupertypes) {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), null, null, Map.of(), false, false, false, false,
                false, false, null, Set.of(), false, List.of(), List.of(), false, false,
                new Fixed(1), false, additionalSupertypes, false);
    }

    /** Creates a copy that enters tapped and attacking after its attack target is chosen. */
    public static CreateTokenCopyOfTargetPermanentEffect tappedAttackingWithAttackTargetChoice(
            boolean nonlegendary, boolean exileAtEndOfCombat) {
        return new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), null, null, Map.of(), true, false, false, true,
                false, false, null, Set.of(), false, List.of(), List.of(), false, nonlegendary,
                new Fixed(1), exileAtEndOfCombat, Set.of(), true);
    }

    /**
     * A copy of the effect's own source is made by its own ability (offspring's separate "when this creature enters"
     * trigger), so it still happens when a target of another effect sharing its stack entry has become illegal; one
     * whose creating player is a target is not.
     */
    @Override
    public boolean resolvesWhenTargetIllegal() {
        return subject instanceof PermanentSubject.Source
                && (tokenController == null || !tokenController.declaresTarget());
    }

    @Override
    public TargetSpec targetSpec() {
        if (subject instanceof PermanentSubject.Source && tokenController != null && tokenController.declaresTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        if (subject instanceof PermanentSubject.ControlledBy set && set.players().declaresTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        return subject.declaresTarget() ? TargetSpec.benign(TargetPredicates.permanent()) : TargetSpec.NONE;
    }
}
