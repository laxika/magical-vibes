package com.github.laxika.magicalvibes.model.trigger;

import com.github.laxika.magicalvibes.model.effect.DamageMatch.DamageKind;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicate;

import java.util.List;
import java.util.Objects;

/**
 * Damage is dealt (CR 120.1): by a {@link Source}, to a {@link Recipient}, once for each {@link Per} of the damage
 * event (CR 603.2c). A damage event is everything dealt at the same time: a combat damage step's damage (CR 510.2), or
 * the damage of one instruction of a spell or ability, whatever deals it to whomever. Build it through
 * {@link Triggers}.
 *
 * <p>The damage of all the hits one trigger is about is the ability's event value ("that much"), with {@code excess}
 * only the excess damage among it (CR 120.10).
 *
 * @param source    which sources' damage counts
 * @param recipient which permanents and players the damage must be dealt to
 * @param kind      whether combat damage, noncombat damage or both count
 * @param per       how often the damage of one event triggers the ability
 * @param excess    whether only excess damage counts
 */
public record DamageDealtTrigger(Source source, Recipient recipient, DamageKind kind, Per per, boolean excess)
        implements Trigger {

    /** How often the damage of one event that matches triggers the ability (CR 603.2c). */
    public enum Per {
        /** Once for each source and each recipient: "whenever a source deals damage to this creature". */
        SOURCE_AND_RECIPIENT,
        /** Once for each recipient, however many sources deal it damage: "whenever this creature is dealt damage". */
        RECIPIENT,
        /** Once for the event: "whenever one or more opponents are dealt noncombat damage". */
        EVENT
    }

    /**
     * Which sources' damage counts: every source's without a filter; with one, only that of a source of a kind it has
     * a filter for, judged as it deals the damage (as it last existed once it has left the battlefield, CR 608.2h)
     * with the ability's source as the filter's source.
     *
     * @param permanent what a permanent that deals the damage must be, or {@code null}
     * @param spell     what a spell that deals the damage must be, or {@code null}. A spell (CR 112.1) is the source
     *                  only of the damage it deals itself as it resolves; the source of an activated or triggered
     *                  ability never is one, even a card outside the battlefield (CR 113.7)
     */
    public record Source(PermanentPredicate permanent, CardPredicate spell) {

        public static final Source ANY = new Source(null, null);

        public boolean filtered() {
            return permanent != null || spell != null;
        }
    }

    /** Which player is dealt the damage. */
    public enum DamagedPlayer { YOU, OPPONENT, ANY, ENCHANTED }

    /**
     * Which permanents and players the damage must be dealt to.
     *
     * @param relation  how a damaged permanent relates to the ability's source ({@link ObjectRelation#THIS},
     *                  {@link ObjectRelation#ENCHANTED} for the permanent it is attached to, or a relation about its
     *                  controller), or {@code null} when damage to a permanent doesn't count
     * @param permanent what a damaged permanent must be, or {@code null} for any
     * @param player    the player dealt the damage, or {@code null} when damage to a player doesn't count
     * @param playerFilter what a damaged player must be, or {@code null} for any
     */
    public record Recipient(ObjectRelation relation, PermanentPredicate permanent, DamagedPlayer player,
                            PlayerPredicate playerFilter) {

        public Recipient {
            if (relation == null && player == null) {
                throw new IllegalArgumentException("Damage is dealt to a permanent or a player");
            }
            if (relation == null && permanent != null || player == null && playerFilter != null) {
                throw new IllegalArgumentException("A filter narrows a recipient the trigger has");
            }
            if (relation != null) {
                switch (relation) {
                    case THIS, ENCHANTED, YOU_CONTROL, OPPONENT_CONTROLS, ANY -> {
                    }
                    default -> throw new IllegalArgumentException("Not a damaged permanent's relation: " + relation);
                }
            }
        }

        public static Recipient permanent(ObjectRelation relation, PermanentPredicate filter) {
            return new Recipient(relation, filter, null, null);
        }

        public static Recipient player(DamagedPlayer player) {
            return new Recipient(null, null, player, null);
        }
    }

    public DamageDealtTrigger {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(per, "per");
        if (excess && recipient.relation() == null) {
            throw new IllegalArgumentException("Only a permanent is dealt excess damage: " + recipient);
        }
        if (source.filtered() && per != Per.SOURCE_AND_RECIPIENT) {
            throw new IllegalArgumentException("A trigger on the source of the damage triggers once for each source: "
                    + source);
        }
    }

    /** This trigger once for each source of the damage: "whenever a source deals damage to this creature". */
    public DamageDealtTrigger forEachSource() {
        return new DamageDealtTrigger(source, recipient, kind, Per.SOURCE_AND_RECIPIENT, excess);
    }

    /** This trigger on a damaged permanent that also matches {@code filter}: "whenever a Dinosaur you control is dealt damage". */
    public DamageDealtTrigger withFilter(PermanentPredicate filter) {
        Objects.requireNonNull(filter, "filter");
        PermanentPredicate narrowed = recipient.permanent() == null ? filter
                : new PermanentAllOfPredicate(List.of(recipient.permanent(), filter));
        return new DamageDealtTrigger(source, new Recipient(recipient.relation(), narrowed, recipient.player(),
                recipient.playerFilter()), kind, per, excess);
    }

    /** This trigger on a damaged player who matches {@code filter}: "whenever damage is dealt to one of the chosen players". */
    public DamageDealtTrigger withDamagedPlayerFilter(PlayerPredicate filter) {
        Objects.requireNonNull(filter, "filter");
        if (recipient.playerFilter() != null) {
            throw new IllegalStateException("This damage trigger already has a damaged-player filter: " + this);
        }
        return new DamageDealtTrigger(source, new Recipient(recipient.relation(), recipient.permanent(),
                recipient.player(), filter), kind, per, excess);
    }

    /** This trigger once for each permanent matching {@code filter} that deals the damage: "whenever a creature deals damage to this creature". */
    public DamageDealtTrigger withDamageSourceFilter(PermanentPredicate filter) {
        Objects.requireNonNull(filter, "filter");
        if (source.permanent() != null) {
            throw new IllegalStateException("This damage trigger already has a damage-source filter: " + this);
        }
        return new DamageDealtTrigger(new Source(filter, source.spell()), recipient, kind, Per.SOURCE_AND_RECIPIENT,
                excess);
    }

    /** This trigger once for each spell matching {@code filter} that deals the damage: "whenever a spell deals damage to this creature". */
    public DamageDealtTrigger withDamageSourceSpellFilter(CardPredicate filter) {
        Objects.requireNonNull(filter, "filter");
        if (source.spell() != null) {
            throw new IllegalStateException("This damage trigger already has a damage-source spell filter: " + this);
        }
        return new DamageDealtTrigger(new Source(source.permanent(), filter), recipient, kind,
                Per.SOURCE_AND_RECIPIENT, excess);
    }
}
