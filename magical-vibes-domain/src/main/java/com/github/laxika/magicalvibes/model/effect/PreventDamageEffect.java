package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * "Prevent damage" (CR 615): which damage, how much of it, and what else it does. The same record is a static ability
 * ("prevent all damage that would be dealt to creatures you control"), a spell's or ability's effect ("prevent all
 * combat damage that would be dealt this turn", "prevent the next 3 damage that would be dealt to any target this
 * turn") and, as a floating effect, that effect in force. Built through the factories and narrowed by the other
 * methods, e.g. Light of Sanction's {@code to(Subjects.creaturesYouControl()).fromSourcesYouControl()}, Shield of the
 * Realm's {@code to(Subjects.attachedCreature()).preventing(2)}, Woolly Razorback's
 * {@code dealtBy(new PermanentIsSourcePermanentPredicate()).combatOnly()} or Foxfire's
 * {@code dealtBy(Subjects.target()).combatOnly()}.
 *
 * <p>A set of recipients or sources isn't locked in, for a static ability or for a resolved effect (CR 611.2c: it
 * doesn't change the characteristics or the controller of the objects): both are judged as each damage event would
 * happen (CR 615.1), so a permanent that enters, changes control or starts blocking later is covered once it matches.
 * Only what the spell or ability names as it resolves (a target, "this creature", "enchanted creature", X, a chosen
 * color) is fixed then, each such permanent in a floating effect of its own.
 *
 * <p>Read by {@code DamagePreventions} through the CR 616.1 damage pools: one option for every prevention of all the
 * damage, and one option per effect that prevents an amount or does something else too, so the affected player orders
 * each against the other replacement and prevention effects. An amount of "that damage" is prevented from each source's
 * damage separately (combat damage from several sources is one event with a portion per source). The prevention of
 * damage dealt by a source is an option of each recipient's pool too, so it is the recipient's controller (or the
 * player) who orders it (CR 616.1).
 *
 * <p>A face-up plane's static ability is read as the planar controller's. One another object grants a permanent as a
 * quoted ability (Caduceus, Staff of Hermes's
 * {@code GrantEffectEffect(to(Subjects.source()), Subjects.attachedCreature())}) is that permanent's own: it is the
 * holder, so {@code source()} names it, and an ability loss with a later timestamp ends it. A permanent that loses its
 * own ability of this kind ({@code SuppressStaticEffectUntilEndOfTurnEffect(PreventDamageEffect.class)}, Glittering
 * Lion) loses all of them.
 *
 * @param damage             which damage it prevents
 * @param amount             how much of it
 * @param rider              what else it does for the damage it prevents, or {@code null}
 * @param recipientsLockedIn "those permanents": the permanents that are recipients as it resolves are the only ones it
 *                           is ever about (Mutational Advantage)
 * @param duration           how long a resolved one lasts; a static ability's lasts as long as the ability
 * @param targetSpec         the target it declares
 */
public record PreventDamageEffect(DamageMatch damage, PreventedAmount amount, PreventionRider rider,
                                  boolean recipientsLockedIn, Duration duration,
                                  TargetSpec targetSpec) implements CardEffect {

    public PreventDamageEffect {
        Objects.requireNonNull(damage, "damage");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(duration, "duration");
        if (targetSpec == null) {
            targetSpec = declaredBy(damage, rider);
        }
    }

    private static TargetSpec declaredBy(DamageMatch damage, PreventionRider rider) {
        if (damage.dealers() instanceof PermanentSubject.TargetSpell) {
            return TargetSpec.benign(TargetPredicates.spellOnStack());
        }
        // The target of "deals that much damage to any target" is the one this effect's target group is about.
        if (rider != null && rider.targetSpec().declaredTarget() != null) {
            return rider.targetSpec();
        }
        boolean permanent = damage.permanents() != null && damage.permanents().declaresTarget()
                || damage.dealers() != null && damage.dealers().declaresTarget();
        boolean player = damage.players() != null && damage.players().declaresTarget()
                || damage.sourceControllers() != null && damage.sourceControllers().declaresTarget();
        if (permanent) {
            return TargetSpec.benign(player ? TargetPredicates.anyTarget() : TargetPredicates.creature());
        }
        return player ? TargetSpec.benign(TargetPredicates.player()) : TargetSpec.NONE;
    }

    private static PreventDamageEffect all(DamageMatch damage) {
        return new PreventDamageEffect(damage, new PreventedAmount.All(), null, false, Duration.UNTIL_END_OF_TURN, null);
    }

    /** "Prevent all damage that would be dealt to {@code permanents}." */
    public static PreventDamageEffect to(PermanentSubject permanents) {
        return all(DamageMatch.to(permanents, null));
    }

    /** "Prevent all damage that would be dealt to {@code players}." */
    public static PreventDamageEffect to(PlayerSubject players) {
        return all(DamageMatch.to(null, players));
    }

    /** "Prevent all damage that would be dealt to {@code permanents} and {@code players}." */
    public static PreventDamageEffect to(PermanentSubject permanents, PlayerSubject players) {
        return all(DamageMatch.to(permanents, players));
    }

    /**
     * "Prevent all damage that would be dealt to you." (Glacial Chasm); with {@code preventing(n)} "if a source would
     * deal damage to you, prevent n of that damage" (Urza's Armor).
     */
    public static PreventDamageEffect toYou() {
        return to(Subjects.you());
    }

    /** "Prevent all damage that would be dealt to you and {@code permanents}." */
    public static PreventDamageEffect toYouAnd(PermanentSubject permanents) {
        return all(DamageMatch.to(permanents, Subjects.you()));
    }

    /** "Prevent all damage that would be dealt" to every player and every permanent. */
    public static PreventDamageEffect toEveryone() {
        return all(DamageMatch.to(Subjects.allPermanents(), Subjects.eachPlayer()));
    }

    /**
     * "Prevent all damage that would be dealt by {@code dealers}", to every player and every permanent ("by enchanted
     * creature", "by non-Werewolf creatures"). When the text names the recipients too ("that this creature would deal to
     * snow creatures"), use {@code to(recipients).from(dealers)}.
     */
    public static PreventDamageEffect dealtBy(PermanentPredicate dealers) {
        return toEveryone().from(dealers);
    }

    /** "Prevent all damage that {@code dealers} would deal", permanents found as the spell or ability resolves. */
    public static PreventDamageEffect dealtBy(PermanentSubject dealers) {
        return all(DamageMatch.to(Subjects.allPermanents(), Subjects.eachPlayer()).dealtBy(dealers));
    }

    /** "Prevent all combat damage that would be dealt this turn." (Fog) */
    public static PreventDamageEffect allCombat() {
        return toEveryone().combatOnly();
    }

    /** "Prevent all combat damage that would be dealt this turn by creatures other than [exempt] creatures." */
    public static PreventDamageEffect allCombatExcept(PermanentPredicate exempt) {
        return dealtBy(new PermanentNotPredicate(exempt)).combatOnly();
    }

    /** "Prevent all damage that would be dealt to target creature this turn." */
    public static PreventDamageEffect allToTargetCreatures() {
        return to(Subjects.target());
    }

    /** "Prevent all combat damage that would be dealt to target creature this turn." */
    public static PreventDamageEffect allCombatToTargetCreatures() {
        return allToTargetCreatures().combatOnly();
    }

    /** "Prevent all damage target creature would deal this turn." */
    public static PreventDamageEffect allByTargetCreatures() {
        return dealtBy(Subjects.target());
    }

    /** "Prevent all damage target spell would deal this turn." */
    public static PreventDamageEffect allByTargetSpell() {
        return dealtBy(Subjects.targetSpell());
    }

    /** "Prevent all combat damage that would be dealt by target creature this turn." */
    public static PreventDamageEffect allCombatByTargetCreatures() {
        return allByTargetCreatures().combatOnly();
    }

    /** "Prevent the next {@code amount} damage that would be dealt to any target this turn." */
    public static PreventDamageEffect nextToTarget(int amount) {
        return nextToTarget(new Fixed(amount));
    }

    /** As {@link #nextToTarget(int)}, the amount evaluated as the spell or ability resolves. */
    public static PreventDamageEffect nextToTarget(DynamicAmount amount) {
        return to(Subjects.target(), Subjects.targetPlayer()).preventingNext(amount);
    }

    /** "Prevent the next {@code amount} damage that would be dealt to target creature this turn." */
    public static PreventDamageEffect nextToTargetCreature(int amount) {
        return to(Subjects.target()).preventingNext(amount);
    }

    /** "Prevent the next {@code amount} damage that would be dealt to target [filter] creature this turn." */
    public static PreventDamageEffect nextToTargetCreature(int amount, PermanentPredicate filter) {
        return nextToTargetCreature(amount)
                .targeting(TargetPredicates.narrowPermanents(TargetPredicates.creature(), filter));
    }

    private PreventDamageEffect of(DamageMatch narrowed) {
        TargetSpec stated = targetSpec.equals(declaredBy(damage, rider)) ? null : targetSpec;
        return new PreventDamageEffect(narrowed, amount, rider, recipientsLockedIn, duration, stated);
    }

    /** Only damage from sources matching {@code filter} ("by Deserts", "by creatures it's blocking"). */
    public PreventDamageEffect from(PermanentPredicate filter) {
        return of(damage.from(filter));
    }

    /** Only damage from sources {@code controllers} control. */
    public PreventDamageEffect fromSourcesControlledBy(PlayerSubject controllers) {
        return of(damage.fromSourcesControlledBy(controllers));
    }

    /** Only damage from sources you control. */
    public PreventDamageEffect fromSourcesYouControl() {
        return fromSourcesControlledBy(Subjects.you());
    }

    /** Only damage from sources your opponents control, or sources you don't control. */
    public PreventDamageEffect fromSourcesOpponentsControl() {
        return fromSourcesControlledBy(Subjects.eachOpponent());
    }

    /** Only damage spells deal ("if a spell would deal damage"). */
    public PreventDamageEffect fromSpells() {
        return of(damage.fromKind(DamageMatch.SourceKind.SPELL));
    }

    /** Only damage instant and sorcery spells deal. */
    public PreventDamageEffect fromInstantAndSorcerySpells() {
        return of(damage.fromKind(DamageMatch.SourceKind.INSTANT_OR_SORCERY_SPELL));
    }

    /**
     * Only damage from sources of the chosen color: the one this permanent chose, or for a spell the color its
     * controller chooses as it resolves ("sources of the color of your choice").
     */
    public PreventDamageEffect fromSourcesOfChosenColor() {
        return of(damage.fromSourcesOfChosenColor());
    }

    /** Only damage whose source and recipient relate this way ("by spells that target it"). */
    public PreventDamageEffect where(DamageMatch.Relation relation) {
        return of(damage.where(relation));
    }

    /** Only combat damage. */
    public PreventDamageEffect combatOnly() {
        return of(damage.only(DamageMatch.DamageKind.COMBAT));
    }

    /** Only noncombat damage. */
    public PreventDamageEffect noncombatOnly() {
        return of(damage.only(DamageMatch.DamageKind.NONCOMBAT));
    }

    /** This amount of each source's damage instead of all of it. */
    public PreventDamageEffect preventing(PreventedAmount prevented) {
        return new PreventDamageEffect(damage, prevented, rider, recipientsLockedIn, duration, targetSpec);
    }

    /** "Prevent {@code prevented} of that damage" from each source, instead of all of it. */
    public PreventDamageEffect preventing(DynamicAmount prevented) {
        return preventing(new PreventedAmount.Of(prevented));
    }

    /** "Prevent {@code prevented} of that damage" from each source. */
    public PreventDamageEffect preventing(int prevented) {
        return preventing(positive(prevented));
    }

    /** "Prevent all but {@code left} of that damage" from each source. */
    public PreventDamageEffect preventingAllBut(int left) {
        return preventing(new PreventedAmount.AllBut(left));
    }

    /** "Prevent the next {@code next} damage" (CR 615.7), to each recipient apart when it names several. */
    public PreventDamageEffect preventingNext(DynamicAmount next) {
        return preventing(new PreventedAmount.Next(next, false));
    }

    /**
     * "Prevent the next {@code next} damage" (CR 615.7) shared by everything it names ("to you and/or permanents you
     * control", "that would be dealt by this artifact").
     */
    public PreventDamageEffect preventingNextInTotal(DynamicAmount next) {
        return preventing(new PreventedAmount.Next(next, true));
    }

    /** "Prevent the next {@code next} damage" (CR 615.7), to each recipient apart when it names several. */
    public PreventDamageEffect preventingNext(int next) {
        return preventingNext(positive(next));
    }

    /** "The next time a source would deal damage ..., prevent that damage", or the part of it this says (CR 615.8). */
    public PreventDamageEffect onlyNextTime() {
        return preventing(new PreventedAmount.NextTime(amount));
    }

    /** "That {@code dealers} would deal", objects found as the spell or ability resolves. */
    public PreventDamageEffect by(PermanentSubject dealers) {
        return of(damage.dealtBy(dealers));
    }

    /** "That a source of your choice would deal", after a {@link ChooseDamageSourceEffect}. */
    public PreventDamageEffect byChosenSource() {
        return by(Subjects.thisWay(StepKind.CHOOSE));
    }

    private static Fixed positive(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("A prevented amount is positive");
        }
        return new Fixed(amount);
    }

    /** This, also doing {@code what} for the damage it prevents. */
    public PreventDamageEffect andThen(PreventionRider what) {
        TargetSpec stated = targetSpec.equals(declaredBy(damage, rider)) ? null : targetSpec;
        return new PreventDamageEffect(damage, amount, what, recipientsLockedIn, duration, stated);
    }

    /** This, also doing {@code effects} for the damage it prevents ("you gain that much life"). */
    public PreventDamageEffect andThen(CardEffect... effects) {
        return andThen(PreventionRider.of(effects));
    }

    /** This about "those permanents": the recipients there are as it resolves, whatever they or others become later. */
    public PreventDamageEffect lockingInRecipients() {
        return new PreventDamageEffect(damage, amount, rider, true, duration, targetSpec);
    }

    /** This lasting {@code newDuration} instead of until end of turn. */
    public PreventDamageEffect lasting(Duration newDuration) {
        return new PreventDamageEffect(damage, amount, rider, recipientsLockedIn, newDuration, targetSpec);
    }

    /** This declaring {@code target} instead of the default its subjects declare (a creature, a player, any target). */
    public PreventDamageEffect targeting(TargetPredicate target) {
        return new PreventDamageEffect(damage, amount, rider, recipientsLockedIn, duration, TargetSpec.benign(target));
    }

    /** This about {@code newDamage}, as it is in force once resolved, when it no longer has a target. */
    public PreventDamageEffect inForceAs(DamageMatch newDamage) {
        return new PreventDamageEffect(newDamage, amount, rider, recipientsLockedIn, duration, TargetSpec.NONE);
    }

    /** Whether it is used up: it prevents the next so much damage (CR 615.7), or damage the next time (CR 615.8). */
    public boolean isUsedUp() {
        return amount instanceof PreventedAmount.Next || amount instanceof PreventedAmount.NextTime;
    }

    /** What is left of "prevent the next N damage" once it prevented {@code prevented} of it; at least 1. */
    public PreventDamageEffect reducedBy(int prevented) {
        return new PreventDamageEffect(damage, new PreventedAmount.Next(
                new Fixed(left() - prevented), ((PreventedAmount.Next) amount).inTotal()), rider,
                recipientsLockedIn, duration, targetSpec);
    }

    /** The damage "prevent the next N damage" can still prevent once it is in force. */
    public int left() {
        return ((Fixed) ((PreventedAmount.Next) amount).amount()).value();
    }
}
