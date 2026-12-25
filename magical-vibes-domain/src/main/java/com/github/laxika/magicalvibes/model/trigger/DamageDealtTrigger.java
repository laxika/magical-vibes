package com.github.laxika.magicalvibes.model.trigger;

import com.github.laxika.magicalvibes.model.effect.DamageMatch.DamageKind;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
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
        /** Once for each source, for all it deals to whatever it deals it: "whenever this creature deals damage". */
        SOURCE,
        /** Once for each recipient, however many sources deal it damage: "whenever this creature is dealt damage". */
        RECIPIENT,
        /** Once for the event: "whenever one or more opponents are dealt noncombat damage". */
        EVENT
    }

    /**
     * Which sources' damage counts, judged as the source deals the damage (as it last existed once it has left the
     * battlefield, CR 608.2h) with the ability's source as the filters' source. Without a filter every source the
     * relation allows counts; with one, only a source of a kind it has a filter for.
     *
     * @param relation     how the source relates to the ability's source: {@link ObjectRelation#THIS} (for a delayed
     *                     ability the permanent it is about, CR 603.7c), {@link ObjectRelation#ENCHANTED} and
     *                     {@link ObjectRelation#EQUIPPED} for the permanent it is attached to, or a relation about the
     *                     source's controller as it deals the damage
     * @param permanent    what a permanent that deals the damage must be, or {@code null}
     * @param spell        what a spell that deals the damage must be, or {@code null}. A spell (CR 112.1) is the source
     *                     only of the damage it deals itself as it resolves; the source of an activated or triggered
     *                     ability never is one, even a card outside the battlefield (CR 113.7)
     * @param nonPermanent what a source that isn't a permanent must be, a spell or a card that deals damage from
     *                     another zone through its ability, or {@code null}; never together with {@code spell}
     */
    public record Source(ObjectRelation relation, PermanentPredicate permanent, CardPredicate spell,
                         CardPredicate nonPermanent) {

        public static final Source ANY = of(ObjectRelation.ANY, null);

        public Source {
            Objects.requireNonNull(relation, "relation");
            switch (relation) {
                case ANY, THIS, ENCHANTED, EQUIPPED, YOU_CONTROL, ANOTHER_YOU_CONTROL, OPPONENT_CONTROLS -> {
                }
                default -> throw new IllegalArgumentException("Not a damage source's relation: " + relation);
            }
            if (spell != null && nonPermanent != null) {
                throw new IllegalArgumentException("A nonpermanent-source filter covers spells too: " + spell);
            }
        }

        /** The sources that relate to the ability's source as {@code relation} says, or its permanents among them. */
        public static Source of(ObjectRelation relation, PermanentPredicate permanent) {
            return new Source(relation, permanent, null, null);
        }

        public boolean filtered() {
            return permanent != null || spell != null || nonPermanent != null;
        }

        /** Whether the trigger names the source ("a source you control deals damage"), not only the recipient. */
        public boolean named() {
            return relation != ObjectRelation.ANY || filtered();
        }
    }

    /** Which player is dealt the damage. */
    public enum DamagedPlayer {
        YOU, OPPONENT, ANY, ENCHANTED,
        /** The owner of the source: "whenever a creature deals combat damage to its owner". */
        SOURCE_OWNER,
        /** The player a delayed ability is about (CR 603.7c): "deals combat damage to that player this turn". */
        THAT_PLAYER
    }

    /**
     * Which permanents and players the damage must be dealt to.
     *
     * @param relation  how a damaged permanent relates to the ability's source ({@link ObjectRelation#THIS},
     *                  {@link ObjectRelation#ENCHANTED} for the permanent it is attached to, or a relation about its
     *                  controller), or {@code null} when damage to a permanent doesn't count
     * @param permanent what a damaged permanent must be, or {@code null} for any
     * @param player    the player dealt the damage, or {@code null} when damage to a player doesn't count
     * @param playerFilter what a damaged player must be, or {@code null} for any
     * @param onlyTarget whether the damaged permanent must be the only target of the spell that deals the damage
     */
    public record Recipient(ObjectRelation relation, PermanentPredicate permanent, DamagedPlayer player,
                            PlayerPredicate playerFilter, boolean onlyTarget) {

        /** Whatever is dealt the damage. */
        public static final Recipient ANYTHING = new Recipient(ObjectRelation.ANY, null, DamagedPlayer.ANY, null);

        /** You or a permanent you control. */
        public static final Recipient YOU_OR_YOUR_PERMANENT =
                new Recipient(ObjectRelation.YOU_CONTROL, null, DamagedPlayer.YOU, null);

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

        public Recipient(ObjectRelation relation, PermanentPredicate permanent, DamagedPlayer player,
                         PlayerPredicate playerFilter) {
            this(relation, permanent, player, playerFilter, false);
        }

        public static Recipient permanent(ObjectRelation relation, PermanentPredicate filter) {
            return new Recipient(relation, filter, null, null);
        }

        public static Recipient player(DamagedPlayer player) {
            return new Recipient(null, null, player, null);
        }

        /** A player or a permanent matching {@code filter}, whoever controls it: "a player or battle". */
        public static Recipient playerOr(DamagedPlayer player, PermanentPredicate filter) {
            return new Recipient(ObjectRelation.ANY, filter, player, null);
        }

        private Recipient withPermanent(PermanentPredicate filter) {
            return new Recipient(relation, and(permanent, filter), player, playerFilter, onlyTarget);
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
    }

    /**
     * This trigger on damage dealt to {@code recipient}, once for each source and each such permanent and player:
     * "whenever a source you control deals damage" with "to a player or battle". Only for a trigger that names no
     * recipient yet; {@link #withDamagedFilter} narrows one it has.
     */
    public DamageDealtTrigger to(Recipient recipient) {
        if (!this.recipient.equals(Recipient.ANYTHING)) {
            throw new IllegalStateException("This damage trigger already says what is dealt the damage: " + this);
        }
        return new DamageDealtTrigger(source, recipient, kind, Per.SOURCE_AND_RECIPIENT, excess);
    }

    /**
     * This trigger once for each permanent and player dealt damage, however many sources deal it: "whenever one or more
     * creatures you control deal combat damage to a player", "whenever an opponent is dealt damage". The sources are
     * the stack entry's triggering permanents when the trigger names them.
     */
    public DamageDealtTrigger byOneOrMore() {
        return new DamageDealtTrigger(source, recipient, kind, Per.RECIPIENT, excess);
    }

    /**
     * This trigger once for a damage event, however many sources and recipients: "whenever one or more creatures you
     * control deal combat damage to one or more players".
     */
    public DamageDealtTrigger onceEachEvent() {
        return new DamageDealtTrigger(source, recipient, kind, Per.EVENT, excess);
    }

    /** This trigger once for each source of the damage: "whenever a source deals damage to this creature". */
    public DamageDealtTrigger forEachSource() {
        return new DamageDealtTrigger(source, recipient, kind, Per.SOURCE_AND_RECIPIENT, excess);
    }

    /** This trigger once for all a source deals: "whenever this creature deals damage to one or more creatures". */
    public DamageDealtTrigger toOneOrMore() {
        return new DamageDealtTrigger(source, recipient, kind, Per.SOURCE, excess);
    }

    /** This trigger for combat damage only: "whenever this creature deals combat damage to a creature". */
    public DamageDealtTrigger withCombatDamageOnly() {
        return new DamageDealtTrigger(source, recipient, DamageKind.COMBAT, per, excess);
    }

    /** This trigger for noncombat damage only: "whenever this creature is dealt noncombat damage". */
    public DamageDealtTrigger withNoncombatDamageOnly() {
        return new DamageDealtTrigger(source, recipient, DamageKind.NONCOMBAT, per, excess);
    }

    /** This trigger for excess damage only (CR 120.10), which only a permanent is dealt. */
    public DamageDealtTrigger withExcessDamageOnly() {
        return new DamageDealtTrigger(source, recipient, kind, per, true);
    }

    /**
     * This trigger on the permanent it is about that also matches {@code filter}: the one that deals the damage when
     * the trigger names it or only a player is dealt it ("whenever a Sliver you control deals damage"), else the damaged
     * one ("whenever a Dinosaur you control is dealt damage").
     */
    public DamageDealtTrigger withFilter(PermanentPredicate filter) {
        return source.named() || recipient.relation() == null || per == Per.SOURCE ? withDamageSourceFilter(filter)
                : withDamagedFilter(filter);
    }

    /** This trigger on a damaged permanent that also matches {@code filter}: "whenever this deals damage to a Vampire". */
    public DamageDealtTrigger withDamagedFilter(PermanentPredicate filter) {
        Objects.requireNonNull(filter, "filter");
        if (recipient.relation() == null) {
            throw new IllegalStateException("This damage trigger is on no damaged permanent: " + this);
        }
        return new DamageDealtTrigger(source, recipient.withPermanent(filter), kind, per, excess);
    }

    /** This trigger on a damaged player who matches {@code filter}: "whenever damage is dealt to one of the chosen players". */
    public DamageDealtTrigger withDamagedPlayerFilter(PlayerPredicate filter) {
        Objects.requireNonNull(filter, "filter");
        if (recipient.playerFilter() != null) {
            throw new IllegalStateException("This damage trigger already has a damaged-player filter: " + this);
        }
        return new DamageDealtTrigger(source, new Recipient(recipient.relation(), recipient.permanent(),
                recipient.player(), filter, recipient.onlyTarget()), kind, per, excess);
    }

    /** This trigger on a permanent matching {@code filter} that deals the damage: "whenever a creature deals damage to this creature". */
    public DamageDealtTrigger withDamageSourceFilter(PermanentPredicate filter) {
        Objects.requireNonNull(filter, "filter");
        return onSource(new Source(source.relation(), and(source.permanent(), filter), source.spell(),
                source.nonPermanent()));
    }

    /** This trigger on a spell matching {@code filter} that deals the damage: "whenever a spell deals damage to this creature". */
    public DamageDealtTrigger withDamageSourceSpellFilter(CardPredicate filter) {
        Objects.requireNonNull(filter, "filter");
        if (source.spell() != null) {
            throw new IllegalStateException("This damage trigger already has a damage-source spell filter: " + this);
        }
        return onSource(new Source(source.relation(), source.permanent(), filter, source.nonPermanent()));
    }

    /**
     * This trigger on a source that isn't a permanent and matches {@code filter}: "whenever a red source you control
     * deals damage", beside {@link #withDamageSourceFilter} for a permanent.
     */
    public DamageDealtTrigger withNonPermanentSourceFilter(CardPredicate filter) {
        Objects.requireNonNull(filter, "filter");
        if (source.nonPermanent() != null) {
            throw new IllegalStateException("This damage trigger already has a nonpermanent-source filter: " + this);
        }
        return onSource(new Source(source.relation(), source.permanent(), source.spell(), filter));
    }

    /** This trigger with {@code narrowed} as its source; one that named no source now triggers once for each. */
    private DamageDealtTrigger onSource(Source narrowed) {
        Per narrowedPer = !source.named() && per != Per.SOURCE ? Per.SOURCE_AND_RECIPIENT : per;
        return new DamageDealtTrigger(narrowed, recipient, kind, narrowedPer, excess);
    }

    private static PermanentPredicate and(PermanentPredicate first, PermanentPredicate second) {
        return first == null || first instanceof PermanentTruePredicate ? second
                : new PermanentAllOfPredicate(List.of(first, second));
    }
}
