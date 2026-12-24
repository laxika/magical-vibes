package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingSourceDamage;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Damage was dealt (CR 120.1, 120.2), or damage to a player was prevented (CR 615.1): the events the damage abilities
 * trigger on (CR 603.2). Each is emitted as an occurrence of its own where the damage is dealt, except that a
 * combat damage step's damage is one {@link CombatDamageStepEvent}, which holds these.
 */
public sealed interface DamageDealtEvent extends RulesEvent {

    /** Damage one source dealt one recipient. */
    sealed interface Hit extends DamageDealtEvent {

        int damage();

        StackEntry entry();

        /** The source's card. */
        Card sourceCard();

        /** The source permanent's id, on the battlefield or not, or {@code null} when the source is no permanent. */
        UUID sourceId();

        /** The source's controller as it dealt the damage. */
        UUID sourceControllerId();

        /** The source permanent as it dealt the damage, or {@code null} when the source is no permanent. */
        Permanent sourcePermanent();

        /** The damaged permanent or player. */
        UUID recipientId();

        /** Whether a spell dealt the damage itself as it resolved (CR 112.1), not an ability. */
        default boolean dealtBySpell() {
            return sourceId() == null && entry() != null && !entry().getEntryType().isAbility();
        }
    }

    /** Everything a damage event dealt outside combat, for the abilities that see all of it (CR 603.2c). */
    record DealtTogether(List<Hit> hits) implements DamageDealtEvent {

        public DealtTogether {
            hits = List.copyOf(hits);
        }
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
     */
    record ToPermanent(Permanent target, int damage, StackEntry entry, UUID sourceControllerId, Card sourceCard,
                       UUID sourceId, Permanent dealer, Permanent reflectionSource, UUID damagedCreatureControllerId,
                       UUID targetControllerId, int excessDamage, boolean noncombat)
            implements Hit {

        public ToPermanent {
            Objects.requireNonNull(target, "target");
        }

        @Override
        public UUID recipientId() {
            return target.getId();
        }

        @Override
        public Permanent sourcePermanent() {
            return sourceId == null ? null : reflectionSource;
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
     */
    record ToPlayer(UUID playerId, int damage, StackEntry entry, Card source, UUID sourceControllerId,
                    UUID sourceId, Permanent creatureSource, Permanent opponentDealer, Permanent dealingPermanent,
                    UUID dealingControllerId)
            implements Hit {

        public ToPlayer {
            Objects.requireNonNull(playerId, "playerId");
            Objects.requireNonNull(entry, "entry");
        }

        @Override
        public UUID recipientId() {
            return playerId;
        }

        @Override
        public Card sourceCard() {
            return source;
        }

        @Override
        public Permanent sourcePermanent() {
            return sourceId == null ? null : opponentDealer;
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
    }

    /**
     * All the noncombat damage a permanent dealt in one damage event, to whatever it dealt it, for the "whenever
     * enchanted creature deals damage" abilities of the Auras attached to it (CR 603.2c).
     */
    record DealtByCreature(Permanent creature, int damage) implements DamageDealtEvent {}

    /** Damage that would have been dealt to {@code playerId} was prevented (CR 615.1). */
    record PreventedToPlayer(UUID playerId, int amount) implements DamageDealtEvent {}
}
