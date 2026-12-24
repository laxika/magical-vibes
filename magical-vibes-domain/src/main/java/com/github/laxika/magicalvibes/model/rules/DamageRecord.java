package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StackEntryType;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Damage one source dealt one player or permanent (CR 120.1), recorded where it is dealt, after every replacement and
 * prevention effect applied to it: damage prevented was never dealt (CR 615.1), and damage redirected is dealt to its
 * new recipient (CR 614.9). Infect, wither and lifelink change what the damage does, not who was dealt how much. The
 * history of the turn's damage ({@link DamageHistory}) reads these; no ability triggers on one.
 *
 * <p>Each damage dealt is recorded once: combat damage once for each source and recipient of the step's damage
 * (CR 510.2), noncombat damage once as it is dealt, however many {@link DamageDealtEvent} parts it triggers on.
 *
 * @param source    the source as it dealt the damage
 * @param recipient the player or permanent dealt it, as it was dealt it
 * @param amount    the damage dealt, more than 0
 * @param combat    whether it is combat damage
 * @param excess    the part of it beyond lethal damage to a creature, or beyond a planeswalker's loyalty (CR 120.10),
 *                  counting the damage dealt to it before this one in the same event; 0 for a player
 */
public record DamageRecord(Source source, Recipient recipient, int amount, boolean combat, int excess)
        implements RulesEvent {

    public DamageRecord {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(recipient, "recipient");
    }

    /**
     * The source of damage as it dealt it.
     *
     * @param id           the source object: its permanent's id, or the spell's or ability's card id when no permanent
     *                     dealt it; {@code null} for combat damage no source is known for
     * @param permanentId  the permanent that dealt it, or {@code null} for a spell
     * @param card         the source's characteristics as it dealt the damage (its effective types, supertypes and
     *                     subtypes; every creature type for a changeling, CR 702.73a), or {@code null}
     * @param name         its name as it dealt the damage, compared through {@code CardNames}, or {@code null} for one with
     *                     no name (face down, CR 708.2)
     * @param colors       its colors as a damage source
     * @param controllerId its controller as it dealt the damage
     * @param entryType    the kind of stack object whose resolution dealt it, or {@code null} for combat damage
     * @param spellCopy    whether that stack object is a copy of a spell that wasn't cast (CR 707.10); a copy of a card that
     *                     was cast is a spell like any other (CR 707.12)
     * @param spell        whether a spell dealt it: an instant or sorcery spell, or the damage that spell goes on dealing
     * @param commander    whether the source is a commander
     */
    public record Source(UUID id, UUID permanentId, Card card, String name, Set<CardColor> colors, UUID controllerId,
                         StackEntryType entryType, boolean spellCopy, boolean spell, boolean commander) {

        public Source {
            colors = colors == null ? Set.of() : Set.copyOf(colors);
        }

        /** Whether the source was a creature as it dealt the damage. */
        public boolean creature() {
            return card != null && card.hasType(CardType.CREATURE);
        }
    }

    /**
     * The player or permanent dealt damage, as it was dealt it.
     *
     * @param playerId     the player, or {@code null} for a permanent
     * @param permanentId  the permanent, or {@code null} for a player
     * @param cardId       the id of the permanent's card, or {@code null} for a player
     * @param controllerId the permanent's controller, or {@code null} for a player
     * @param creature     whether the permanent was a creature
     * @param planeswalker whether the permanent was a planeswalker
     */
    public record Recipient(UUID playerId, UUID permanentId, UUID cardId, UUID controllerId, boolean creature,
                            boolean planeswalker) {

        /** A player dealt damage. */
        public static Recipient player(UUID playerId) {
            return new Recipient(Objects.requireNonNull(playerId, "playerId"), null, null, null, false, false);
        }

        /** Whether the recipient is a player. */
        public boolean isPlayer() {
            return playerId != null;
        }
    }

    /** Whether {@code playerId} was dealt this damage. */
    public boolean toPlayer(UUID playerId) {
        return playerId != null && playerId.equals(recipient.playerId());
    }

    /** Whether the permanent {@code permanentId} was dealt this damage. */
    public boolean toPermanent(UUID permanentId) {
        return permanentId != null && permanentId.equals(recipient.permanentId());
    }

    /** Whether the source {@code sourceId} dealt this damage. */
    public boolean dealtBy(UUID sourceId) {
        return sourceId != null && sourceId.equals(source.id());
    }

    /** This record itself: it is immutable, and the cards it holds are never changed. */
    @Override
    public DamageRecord deepCopy() {
        return this;
    }
}
