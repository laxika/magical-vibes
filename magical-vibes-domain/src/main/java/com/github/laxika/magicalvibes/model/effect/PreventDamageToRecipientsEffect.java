package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Static prevention effect (CR 615): "prevent all [combat | noncombat] damage that would be dealt to [recipients] [by
 * sources]", "prevent all damage that would be dealt by [sources]", or "if a source would deal damage to [recipients],
 * prevent N of that damage". Built through the factories and the {@code with…} methods, e.g. Light of Sanction's
 * {@code to(Subjects.creaturesYouControl()).fromSourcesYouControl()}, Shield of the Realm's
 * {@code to(Subjects.attachedCreature()).preventing(2)} or Woolly Razorback's
 * {@code dealtBy(new PermanentIsSourcePermanentPredicate()).combatOnly()}.
 *
 * <p>Nothing is locked in: the recipients and the source are judged as each damage event would happen (CR 615.1), so
 * a permanent that enters, changes control or starts blocking later is covered once it matches. Read by
 * {@code StaticDamagePreventions} through the CR 616.1 damage pools: one option for every prevention of all the damage, and
 * one option per effect that prevents an amount, so the affected player orders each against the other replacement and
 * prevention effects. An amount is prevented from each source's damage separately (combat damage from several sources
 * is one event with a portion per source). The prevention of damage dealt by a source is an option of each
 * recipient's pool too, so it is the recipient's controller (or the player) who orders it (CR 616.1). A face-up
 * plane's static ability is read as the planar controller's. One another object grants a permanent as a quoted
 * ability (Caduceus, Staff of Hermes's {@code GrantEffectEffect(to(Subjects.source()), Subjects.attachedCreature())})
 * is that permanent's own: it is the holder, so {@code source()} names it, and an ability loss with a later timestamp
 * ends it. A permanent that loses its own ability of this kind
 * ({@code SuppressStaticEffectUntilEndOfTurnEffect(PreventDamageToRecipientsEffect.class)}, Glittering Lion) loses all of
 * them.
 *
 * @param damage which damage it prevents
 * @param amount how much of it, evaluated for the effect's permanent as the damage would be dealt
 */
public record PreventDamageToRecipientsEffect(DamageMatch damage, PreventedAmount amount) implements CardEffect {

    public PreventDamageToRecipientsEffect {
        if (damage.needsStackEntry()) {
            throw new IllegalArgumentException("A static prevention can't name the subjects of " + damage);
        }
    }

    private static PreventDamageToRecipientsEffect all(DamageMatch damage) {
        return new PreventDamageToRecipientsEffect(damage, new PreventedAmount.All());
    }

    private PreventDamageToRecipientsEffect of(DamageMatch narrowed) {
        return new PreventDamageToRecipientsEffect(narrowed, amount);
    }

    /** "Prevent all damage that would be dealt to {@code permanents}." */
    public static PreventDamageToRecipientsEffect to(PermanentSubject permanents) {
        return all(DamageMatch.to(permanents, null));
    }

    /**
     * "Prevent all damage that would be dealt to you." (Glacial Chasm); with {@code preventing(n)} "if a source would
     * deal damage to you, prevent n of that damage" (Urza's Armor).
     */
    public static PreventDamageToRecipientsEffect toYou() {
        return all(DamageMatch.to(null, Subjects.you()));
    }

    /** "Prevent all damage that would be dealt to you and {@code permanents}." */
    public static PreventDamageToRecipientsEffect toYouAnd(PermanentSubject permanents) {
        return all(DamageMatch.to(permanents, Subjects.you()));
    }

    /** "Prevent all damage that would be dealt" to every player and every permanent. */
    public static PreventDamageToRecipientsEffect toEveryone() {
        return all(DamageMatch.to(Subjects.allPermanents(), Subjects.eachPlayer()));
    }

    /**
     * "Prevent all damage that would be dealt by {@code dealers}", to every player and every permanent ("by enchanted
     * creature", "by non-Werewolf creatures"). When the text names the recipients too ("that this creature would deal to
     * snow creatures"), use {@code to(recipients).from(dealers)}.
     */
    public static PreventDamageToRecipientsEffect dealtBy(PermanentPredicate dealers) {
        return toEveryone().from(dealers);
    }

    /** Only damage from sources matching {@code filter} ("by Deserts", "by creatures it's blocking"). */
    public PreventDamageToRecipientsEffect from(PermanentPredicate filter) {
        return of(damage.from(filter));
    }

    /** Only damage from sources you control. */
    public PreventDamageToRecipientsEffect fromSourcesYouControl() {
        return of(damage.fromSourcesControlledBy(Subjects.you()));
    }

    /** Only damage from sources your opponents control, or sources you don't control. */
    public PreventDamageToRecipientsEffect fromSourcesOpponentsControl() {
        return of(damage.fromSourcesControlledBy(Subjects.eachOpponent()));
    }

    /** Only damage spells deal ("if a spell would deal damage"). */
    public PreventDamageToRecipientsEffect fromSpells() {
        return of(damage.fromKind(DamageMatch.SourceKind.SPELL));
    }

    /** Only damage instant and sorcery spells deal. */
    public PreventDamageToRecipientsEffect fromInstantAndSorcerySpells() {
        return of(damage.fromKind(DamageMatch.SourceKind.INSTANT_OR_SORCERY_SPELL));
    }

    /** Only damage from sources of the color this permanent chose ("sources of the chosen color"). */
    public PreventDamageToRecipientsEffect fromSourcesOfChosenColor() {
        return of(damage.fromSourcesOfChosenColor());
    }

    /** Only damage whose source and recipient relate this way ("by spells that target it"). */
    public PreventDamageToRecipientsEffect where(DamageMatch.Relation relation) {
        return of(damage.where(relation));
    }

    /** Only combat damage. */
    public PreventDamageToRecipientsEffect combatOnly() {
        return of(damage.only(DamageMatch.DamageKind.COMBAT));
    }

    /** Only noncombat damage. */
    public PreventDamageToRecipientsEffect noncombatOnly() {
        return of(damage.only(DamageMatch.DamageKind.NONCOMBAT));
    }

    /** This amount of each source's damage instead of all of it. */
    public PreventDamageToRecipientsEffect preventing(PreventedAmount prevented) {
        return new PreventDamageToRecipientsEffect(damage, prevented);
    }

    /** "Prevent {@code prevented} of that damage" from each source, instead of all of it. */
    public PreventDamageToRecipientsEffect preventing(DynamicAmount prevented) {
        return preventing(new PreventedAmount.Of(prevented));
    }

    /** "Prevent {@code prevented} of that damage" from each source. */
    public PreventDamageToRecipientsEffect preventing(int prevented) {
        if (prevented <= 0) {
            throw new IllegalArgumentException("A prevented amount is positive");
        }
        return preventing(new Fixed(prevented));
    }

    /** "Prevent all but {@code left} of that damage" from each source. */
    public PreventDamageToRecipientsEffect preventingAllBut(int left) {
        return preventing(new PreventedAmount.AllBut(left));
    }
}
