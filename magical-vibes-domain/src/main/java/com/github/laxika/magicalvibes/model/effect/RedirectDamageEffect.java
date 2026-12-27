package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerIdPredicate;

import java.util.Objects;
import java.util.UUID;

/**
 * "... is dealt to [another object] instead": a redirection effect (CR 614.9), which replaces damage with the same
 * damage, from the same source, dealt to another permanent or player. The same record is a spell's or ability's effect
 * ("all damage that would be dealt this turn to you is dealt to target creature instead"), a static ability ("if an
 * instant or sorcery spell of the chosen color would deal damage to you, it deals that damage to its controller
 * instead") and, as a floating effect, that effect in force. Text that prevents damage and has something deal that much
 * is a {@link PreventDamageEffect} with a rider instead, since that damage has another source.
 *
 * <p>Built from the destination and narrowed by the other methods, e.g. Zealous Inquisitor's
 * {@code to(Subjects.target()).dealtTo(Subjects.source()).next(1)}, Reflect Damage's
 * {@code toItsController().byChosenSource().onlyNextTime()} or Turn the Tables's
 * {@code to(Subjects.target()).dealtTo(Subjects.you()).combatOnly()}. Which damage it is about is judged as each damage
 * would be dealt, and what the spell or ability names is fixed as it resolves, as for a {@link PreventDamageEffect}.
 *
 * <p>It does nothing while its destination isn't a battle, creature or planeswalker on the battlefield, or a player in
 * the game (CR 614.9), and what it could still redirect stays.
 *
 * @param damage      which damage it redirects
 * @param amount      how much of it: all of it, the next so much, or all of it the next time
 * @param toPermanent the permanent that is dealt the damage instead, or {@code null}
 * @param toPlayer    the player who is dealt the damage instead, or {@code null}; with {@code toPermanent} too, "any
 *                    target", and with neither the controller of the damage's source
 * @param duration    how long a resolved one lasts; a static ability's lasts as long as the ability
 */
public record RedirectDamageEffect(DamageMatch damage, PreventedAmount amount, PermanentSubject toPermanent,
                                   PlayerSubject toPlayer, Duration duration) implements DamageModification {

    public RedirectDamageEffect {
        Objects.requireNonNull(damage, "damage");
        Objects.requireNonNull(duration, "duration");
        if (!(amount instanceof PreventedAmount.All || amount instanceof PreventedAmount.Next
                || amount instanceof PreventedAmount.NextTime(PreventedAmount.All ignored))) {
            throw new IllegalArgumentException("No redirection moves " + amount);
        }
    }

    private static RedirectDamageEffect all(PermanentSubject toPermanent, PlayerSubject toPlayer) {
        return new RedirectDamageEffect(DamageMatch.to(Subjects.allPermanents(), Subjects.eachPlayer()),
                new PreventedAmount.All(), toPermanent, toPlayer, Duration.UNTIL_END_OF_TURN);
    }

    /** "All damage that would be dealt this turn is dealt to {@code permanent} instead." */
    public static RedirectDamageEffect to(PermanentSubject permanent) {
        return all(Objects.requireNonNull(permanent, "permanent"), null);
    }

    /** "All damage that would be dealt this turn is dealt to {@code player} instead." */
    public static RedirectDamageEffect to(PlayerSubject player) {
        return all(null, Objects.requireNonNull(player, "player"));
    }

    /** "All damage that would be dealt this turn is dealt to {@code permanent} or {@code player} instead": any target. */
    public static RedirectDamageEffect to(PermanentSubject permanent, PlayerSubject player) {
        return all(permanent, player);
    }

    /** "All damage that would be dealt this turn is dealt to any target instead." */
    public static RedirectDamageEffect toAnyTarget() {
        return to(Subjects.target(), Subjects.targetPlayer());
    }

    /** "If a source would deal damage, it deals that damage to its controller instead." */
    public static RedirectDamageEffect toItsController() {
        return all(null, null);
    }

    private RedirectDamageEffect of(DamageMatch narrowed) {
        return new RedirectDamageEffect(narrowed, amount, toPermanent, toPlayer, duration);
    }

    /** Only damage that would be dealt to {@code permanents}. */
    public RedirectDamageEffect dealtTo(PermanentSubject permanents) {
        return dealtTo(permanents, null);
    }

    /** Only damage that would be dealt to {@code players}. */
    public RedirectDamageEffect dealtTo(PlayerSubject players) {
        return dealtTo(null, players);
    }

    /** Only damage that would be dealt to {@code permanents} and {@code players}. */
    public RedirectDamageEffect dealtTo(PermanentSubject permanents, PlayerSubject players) {
        return of(damage.withRecipients(permanents, players));
    }

    /** Only damage {@code dealers} would deal, objects found as the spell or ability resolves. */
    public RedirectDamageEffect by(PermanentSubject dealers) {
        return of(damage.dealtBy(dealers));
    }

    /** Only damage "a source of your choice" would deal, after a {@link ChooseDamageSourceEffect}. */
    public RedirectDamageEffect byChosenSource() {
        return by(Subjects.thisWay(StepKind.CHOOSE));
    }

    /** Only damage instant and sorcery spells deal. */
    public RedirectDamageEffect fromInstantAndSorcerySpells() {
        return of(damage.fromKind(DamageMatch.SourceKind.INSTANT_OR_SORCERY_SPELL));
    }

    /** Only damage spells matching {@code spell} deal. */
    public RedirectDamageEffect fromSpells(CardPredicate spell) {
        return of(damage.fromSpells(spell));
    }

    /** Only combat damage. */
    public RedirectDamageEffect combatOnly() {
        return of(damage.only(DamageMatch.DamageKind.COMBAT));
    }

    private RedirectDamageEffect moving(PreventedAmount moved) {
        return new RedirectDamageEffect(damage, moved, toPermanent, toPlayer, duration);
    }

    /** "The next {@code next} damage", in total for everything it would be dealt to. */
    public RedirectDamageEffect next(DynamicAmount next) {
        return moving(new PreventedAmount.Next(next, true));
    }

    /** "The next {@code next} damage", in total for everything it would be dealt to. */
    public RedirectDamageEffect next(int next) {
        return next(new Fixed(next));
    }

    /**
     * "The next time damage would be dealt", all of it that is dealt at once: from every source, or with a source named
     * all that source deals.
     */
    public RedirectDamageEffect onlyNextTime() {
        return moving(new PreventedAmount.NextTime(new PreventedAmount.All()));
    }

    /** This lasting {@code newDuration} instead of until end of turn. */
    public RedirectDamageEffect lasting(Duration newDuration) {
        return new RedirectDamageEffect(damage, amount, toPermanent, toPlayer, newDuration);
    }

    @Override
    public RedirectDamageEffect inForceAs(DamageMatch newDamage) {
        return of(newDamage);
    }

    /** This with its destination found: the permanent {@code id}. */
    public RedirectDamageEffect withPermanentNamed(UUID id) {
        return new RedirectDamageEffect(damage, amount, Subjects.named(id), null, duration);
    }

    /** This with its destination found: the player {@code id}. */
    public RedirectDamageEffect withPlayerNamed(UUID id) {
        return new RedirectDamageEffect(damage, amount, null, Subjects.player(id), duration);
    }

    /** The permanent or player it redirects to once in force, or {@code null} for the source's controller. */
    public UUID destinationId() {
        if (toPermanent instanceof PermanentSubject.Named(UUID permanentId)) {
            return permanentId;
        }
        return toPlayer instanceof PlayerSubject.Matching(PlayerSubject ignored, PlayerIdPredicate(UUID playerId))
                ? playerId : null;
    }

    /** Whether the damage goes to its source's controller, whoever that is as it would be dealt. */
    public boolean isToItsController() {
        return toPermanent == null && toPlayer == null;
    }

    /** Whether the destination is a target. */
    public boolean targetsDestination() {
        return toPermanent != null && toPermanent.declaresTarget() || toPlayer != null && toPlayer.declaresTarget();
    }

    @Override
    public RedirectDamageEffect reducedBy(int redirected) {
        return next(left() - redirected);
    }

    /**
     * Whether it gathers all the damage a player's permanents would be dealt, whatever deals it, on one permanent
     * ("all damage that would be dealt this turn to you and permanents you control is dealt to that creature instead").
     */
    public boolean gathersDamage() {
        return amount instanceof PreventedAmount.All && damage.coversAnySource()
                && damage.permanents() != null && damage.permanents().isSet();
    }

    /**
     * A targeted destination is dealt the damage, so it is a harmful target, unless it takes all your permanents' damage:
     * that one is your own (Heroic Sacrifice). What is spared the damage and what would deal it are benign targets.
     */
    @Override
    public TargetSpec targetSpec() {
        if (targetsDestination()) {
            TargetPredicate target = toPlayer != null ? TargetPredicates.anyTarget() : TargetPredicates.creature();
            return gathersDamage() ? TargetSpec.benign(target) : TargetSpec.harmful(target);
        }
        if (damage.dealers() instanceof PermanentSubject.TargetSpell) {
            return TargetSpec.benign(TargetPredicates.spellOnStack());
        }
        if (damage.permanents() != null && damage.permanents().declaresTarget()) {
            return TargetSpec.benign(damage.players() != null ? TargetPredicates.anyTarget() : TargetPredicates.creature());
        }
        return damage.dealers() != null && damage.dealers().declaresTarget()
                ? TargetSpec.benign(TargetPredicates.creature()) : TargetSpec.NONE;
    }
}
