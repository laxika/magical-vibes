package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingSourceDamage;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Damage was dealt (CR 120.1, 120.2), or damage to a player was prevented (CR 615.1): the events the damage abilities
 * trigger on (CR 603.2). Each is emitted as an occurrence of its own where the damage is dealt, except that a
 * combat damage step's damage is one {@link CombatDamageStepEvent}, which holds these.
 */
public sealed interface DamageDealtEvent extends RulesEvent {

    /**
     * Which abilities a {@link ToPermanent} or {@link ToPlayer} triggers. Damage one recipient is dealt by several
     * sources at once is one event for the recipient (CR 603.2c: "whenever this is dealt damage" triggers once, with
     * the total; the Boros Reckoner ruling) and one for each source ("whenever a source you control deals damage").
     */
    enum Part {
        /** The damage one source dealt the recipient, alone in its event: every ability it triggers. */
        WHOLE,
        /** All the damage the recipient was dealt at once: the abilities that see the recipient dealt damage. */
        RECIPIENT,
        /** One source's share of damage dealt at once: the abilities that see that source deal it. */
        SOURCE
    }

    /** This event with {@code map} applied to the permanents it names, for a copy of the game. */
    default DamageDealtEvent mapPermanents(UnaryOperator<Permanent> map) {
        return this;
    }

    /**
     * Damage dealt to a permanent: by a spell or ability, by a fight, or combat damage of a step.
     *
     * @param target                      the damaged permanent
     * @param damage                      the damage dealt
     * @param entry                       the stack object that dealt it
     * @param sourceControllerId          the source's controller as it dealt the damage
     * @param sourceCard                  the source's card
     * @param sourceId                    the source permanent, or {@code null} for a spell
     * @param dealer                      the source permanent that dealt it, or {@code null}
     * @param reflectionSource            the source as it dealt it, its last-known information once it left (CR 608.2h)
     * @param damagedCreatureControllerId the damaged permanent's controller as it was dealt the damage
     * @param targetControllerId          the damaged permanent's controller the damage was assigned against
     * @param excessDamage                the damage beyond lethal (CR 120.10), or 0
     * @param noncombat                   whether it is noncombat damage
     * @param part                        which abilities it triggers; a {@link Part#RECIPIENT} event names a source
     *                                    (card, permanent, controller) only when every source of its damage shares it
     */
    record ToPermanent(Permanent target, int damage, StackEntry entry, UUID sourceControllerId, Card sourceCard,
                       UUID sourceId, Permanent dealer, Permanent reflectionSource, UUID damagedCreatureControllerId,
                       UUID targetControllerId, int excessDamage, boolean noncombat, Part part)
            implements DamageDealtEvent {

        public ToPermanent {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(part, "part");
        }

        @Override
        public ToPermanent mapPermanents(UnaryOperator<Permanent> map) {
            return new ToPermanent(map.apply(target), damage, entry, sourceControllerId, sourceCard, sourceId,
                    dealer == null ? null : map.apply(dealer),
                    reflectionSource == null ? null : map.apply(reflectionSource), damagedCreatureControllerId,
                    targetControllerId, excessDamage, noncombat, part);
        }

        /** This damage as {@code newPart} of damage dealt at once. */
        public ToPermanent withPart(Part newPart) {
            return new ToPermanent(target, damage, entry, sourceControllerId, sourceCard, sourceId, dealer,
                    reflectionSource, damagedCreatureControllerId, targetControllerId, excessDamage, noncombat, newPart);
        }

        @Override
        public ToPermanent deepCopy() {
            return this;
        }
    }

    /**
     * Damage dealt to a player: by a spell or ability, or combat damage of a step.
     *
     * @param playerId           the damaged player
     * @param damage             the damage dealt
     * @param entry              the stack object that dealt it
     * @param source             the source's card
     * @param sourceControllerId the source's controller as it dealt the damage
     * @param sourceId           the source permanent, on the battlefield or not, or {@code null} for a spell
     * @param creatureSource     the source permanent if it is a creature, as it dealt the damage, or {@code null}
     * @param opponentDealer     the permanent or spell as it dealt the damage, for "creatures deal damage to an
     *                           opponent", or {@code null}
     * @param dealingPermanent   the source permanent still on the battlefield, or {@code null}
     * @param dealingControllerId the controller of {@code dealingPermanent} as it dealt the damage
     * @param part               which abilities it triggers; a {@link Part#RECIPIENT} event names the source's
     *                           controller only when every source of its damage shares it
     */
    record ToPlayer(UUID playerId, int damage, StackEntry entry, Card source, UUID sourceControllerId,
                    UUID sourceId, Permanent creatureSource, Permanent opponentDealer, Permanent dealingPermanent,
                    UUID dealingControllerId, Part part)
            implements DamageDealtEvent {

        public ToPlayer {
            Objects.requireNonNull(playerId, "playerId");
            Objects.requireNonNull(entry, "entry");
            Objects.requireNonNull(part, "part");
        }

        @Override
        public ToPlayer mapPermanents(UnaryOperator<Permanent> map) {
            return new ToPlayer(playerId, damage, entry, source, sourceControllerId, sourceId,
                    creatureSource == null ? null : map.apply(creatureSource),
                    opponentDealer == null ? null : map.apply(opponentDealer),
                    dealingPermanent == null ? null : map.apply(dealingPermanent), dealingControllerId, part);
        }

        /** This damage as {@code newPart} of damage dealt at once. */
        public ToPlayer withPart(Part newPart) {
            return new ToPlayer(playerId, damage, entry, source, sourceControllerId, sourceId, creatureSource,
                    opponentDealer, dealingPermanent, dealingControllerId, newPart);
        }

        @Override
        public ToPlayer deepCopy() {
            return this;
        }
    }

    /**
     * A resolution finished dealing its noncombat damage: each source that dealt any, keyed as the damage was
     * accumulated (by the source object, or by the stack object for a spell's own damage), with what it dealt to whom,
     * for the abilities that add up a source's damage of one event (CR 603.2c).
     */
    record SourcesDealtDamage(Map<UUID, PendingSourceDamage> sources) implements DamageDealtEvent {

        public SourcesDealtDamage {
            sources = new LinkedHashMap<>(sources);
        }

        @Override
        public SourcesDealtDamage deepCopy() {
            return this;
        }
    }

    /**
     * All the noncombat damage a permanent dealt in one damage event, to whatever it dealt it, for the "whenever
     * enchanted creature deals damage" abilities of the Auras attached to it (CR 603.2c).
     */
    record DealtByCreature(Permanent creature, int damage) implements DamageDealtEvent {

        @Override
        public DealtByCreature deepCopy() {
            return this;
        }
    }

    /** Damage that would have been dealt to {@code playerId} was prevented (CR 615.1). */
    record PreventedToPlayer(UUID playerId, int amount) implements DamageDealtEvent {

        @Override
        public PreventedToPlayer deepCopy() {
            return this;
        }
    }
}
