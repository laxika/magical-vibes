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
 *       instead).</li>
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
 * of it", "each opponent who accepted creates one"): each of them creates the copies, owns them and controls them (CR
 * 111.2), in the order the subject names them. {@code null} is the effect's controller.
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
        PlayerSubject tokenController
) implements CardEffect {

    public CreateTokenCopyOfTargetPermanentEffect {
        if (subject == null) {
            subject = Subjects.target();
        }
        if (tokenController instanceof PlayerSubject.You) {
            tokenController = null;
        }
        if (tokenController != null && (createForTargetController || chooseAttackTarget || tappedAndAttacking)) {
            throw new IllegalArgumentException("A token controller subject replaces createForTargetController and "
                    + "doesn't create attacking tokens");
        }
        if (!(subject instanceof PermanentSubject.Target && ((PermanentSubject.Target) subject).group() == null)
                && !(subject instanceof PermanentSubject.Triggering)
                && !(subject instanceof PermanentSubject.TriggeringAll)
                && !(subject instanceof PermanentSubject.Attached)
                && !(subject instanceof PermanentSubject.Named)
                && !(subject instanceof PermanentSubject.ThisWay)
                && !(subject instanceof PermanentSubject.DepartedThisWay)
                && !(subject instanceof PermanentSubject.ControlledBy)
                && !(subject instanceof PermanentSubject.Returned)
                && !(subject instanceof PermanentSubject.Except)) {
            throw new IllegalArgumentException("A token copy copies target(), triggering(), triggeringAll(), attached() "
                    + "named(id), thisWay(kind), departedThisWay(kind), controlledBy(players, filter), returned() or "
                    + "except(...): " + subject);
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
        return new CreateTokenCopyOfTargetPermanentEffect(additionalSubtypes, additionalTypes, powerOverride,
                toughnessOverride, initialCounters, grantHaste, exileAtEndStep, sacrificeAtEndStep,
                tappedAndAttacking, trackWithSource, createForTargetController, colorOverride, additionalKeywords,
                sacrificeAtNextUpkeep, additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary,
                amount, exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, additionalColors,
                nameOverride, true, hasteUntilEndOfTurn, animateIfNotCreature, subject, tokenController);
    }

    /**
     * Returns this copy effect with the granted haste lasting only until end of turn ("it gains haste
     * until end of turn") instead of for as long as the token exists.
     */
    public CreateTokenCopyOfTargetPermanentEffect withHasteUntilEndOfTurn() {
        return new CreateTokenCopyOfTargetPermanentEffect(additionalSubtypes, additionalTypes, powerOverride,
                toughnessOverride, initialCounters, grantHaste, exileAtEndStep, sacrificeAtEndStep,
                tappedAndAttacking, trackWithSource, createForTargetController, colorOverride, additionalKeywords,
                sacrificeAtNextUpkeep, additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary,
                amount, exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, additionalColors,
                nameOverride, replaceCardTypes, true, animateIfNotCreature, subject, tokenController);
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

    /** This copy effect, copying what {@code newSubject} names. */
    public CreateTokenCopyOfTargetPermanentEffect withSubject(PermanentSubject newSubject) {
        return new CreateTokenCopyOfTargetPermanentEffect(additionalSubtypes, additionalTypes, powerOverride,
                toughnessOverride, initialCounters, grantHaste, exileAtEndStep, sacrificeAtEndStep,
                tappedAndAttacking, trackWithSource, createForTargetController, colorOverride, additionalKeywords,
                sacrificeAtNextUpkeep, additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary,
                amount, exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, additionalColors,
                nameOverride, replaceCardTypes, hasteUntilEndOfTurn, animateIfNotCreature, newSubject, tokenController);
    }

    /**
     * This copy effect with the tokens created by each player {@code players} names, in that order ("each player
     * except that creature's controller creates a token that's a copy of it"); {@code you()} is the effect's
     * controller.
     */
    public CreateTokenCopyOfTargetPermanentEffect forController(PlayerSubject players) {
        return new CreateTokenCopyOfTargetPermanentEffect(additionalSubtypes, additionalTypes, powerOverride,
                toughnessOverride, initialCounters, grantHaste, exileAtEndStep, sacrificeAtEndStep,
                tappedAndAttacking, trackWithSource, createForTargetController, colorOverride, additionalKeywords,
                sacrificeAtNextUpkeep, additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary,
                amount, exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, additionalColors,
                nameOverride, replaceCardTypes, hasteUntilEndOfTurn, animateIfNotCreature, subject, players);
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
        return new CreateTokenCopyOfTargetPermanentEffect(additionalSubtypes, additionalTypes, powerOverride,
                toughnessOverride, initialCounters, grantHaste, exileAtEndStep, sacrificeAtEndStep,
                tappedAndAttacking, trackWithSource, createForTargetController, colorOverride, additionalKeywords,
                sacrificeAtNextUpkeep, additionalAbilities, creatureSubtypeOverride, tapped, removeLegendary,
                amount, exileAtEndOfCombat, additionalSupertypes, chooseAttackTarget, additionalColors,
                nameOverride, replaceCardTypes, hasteUntilEndOfTurn, animation, subject, tokenController);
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
                animateIfNotCreature, Subjects.target(), null);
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

    public static CreateTokenCopyOfTargetPermanentEffect tappedAndAttackingExiledAtEndOfCombat() {
        return tappedAndAttackingExiledAtEndOfCombat(false);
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

    @Override
    public TargetSpec targetSpec() {
        if (subject instanceof PermanentSubject.ControlledBy set && set.players().declaresTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        return subject.declaresTarget() ? TargetSpec.benign(TargetPredicates.permanent()) : TargetSpec.NONE;
    }
}
