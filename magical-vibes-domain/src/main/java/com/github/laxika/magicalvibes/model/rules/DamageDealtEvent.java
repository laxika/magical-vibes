package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Damage was dealt (CR 120.1, 120.2), or damage to a player was prevented (CR 615.1): the events the damage abilities
 * trigger on (CR 603.2). The damage of a combat damage step is a {@link CombatDamageStepEvent} instead.
 */
public sealed interface DamageDealtEvent extends RulesEvent {

    /** Everything a damage event dealt outside combat, for the abilities that see all of it (CR 603.2c). */
    record DealtTogether(List<Hit> hits) implements DamageDealtEvent {

        public DealtTogether {
            hits = List.copyOf(hits);
        }
    }

    /** Damage that would have been dealt to {@code playerId} was prevented (CR 615.1). */
    record PreventedToPlayer(UUID playerId, int amount) implements DamageDealtEvent {}

    /** Damage one source dealt one recipient. */
    sealed interface Hit {

        Dealer dealer();

        int damage();

        /** The damaged permanent or player. */
        UUID recipientId();

        /** The source's card. */
        default Card sourceCard() {
            return dealer().card();
        }

        /** The source permanent's id, on the battlefield or not, or {@code null} when the source is no permanent. */
        default UUID sourceId() {
            return dealer().permanentId();
        }

        /** The source permanent as it dealt the damage, or {@code null} when the source is no permanent. */
        default Permanent sourcePermanent() {
            return dealer().permanent();
        }

        /** The source's controller as it dealt the damage. */
        default UUID sourceControllerId() {
            return dealer().controllerId();
        }
    }

    /**
     * The source of damage, as it dealt it.
     *
     * @param card         its card
     * @param permanentId  the permanent it is, on the battlefield or not, or {@code null} when it is no permanent
     * @param permanent    that permanent, its last-known information once it has left (CR 608.2h), or {@code null}
     * @param controllerId its controller
     * @param entry        the stack object whose instruction dealt the damage, or {@code null}
     */
    record Dealer(Card card, UUID permanentId, Permanent permanent, UUID controllerId, StackEntry entry) {

        /** Whether a spell dealt the damage itself as it resolved (CR 112.1), not an ability. */
        public boolean spell() {
            return permanentId == null && entry != null && !entry.getEntryType().isAbility();
        }
    }

    /**
     * Damage dealt to a permanent.
     *
     * @param target             the damaged permanent
     * @param targetControllerId its controller as it was dealt the damage
     * @param excessDamage       the damage beyond lethal (CR 120.10), or 0
     */
    record ToPermanent(Dealer dealer, Permanent target, UUID targetControllerId, int damage, int excessDamage)
            implements Hit {

        public ToPermanent {
            Objects.requireNonNull(dealer, "dealer");
            Objects.requireNonNull(target, "target");
        }

        @Override
        public UUID recipientId() {
            return target.getId();
        }
    }

    /** Damage dealt to the player {@code playerId}. */
    record ToPlayer(Dealer dealer, UUID playerId, int damage) implements Hit {

        public ToPlayer {
            Objects.requireNonNull(dealer, "dealer");
            Objects.requireNonNull(playerId, "playerId");
        }

        @Override
        public UUID recipientId() {
            return playerId;
        }
    }
}
