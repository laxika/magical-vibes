package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Something happened to a spell or an ability, or a land was played: the events "whenever [a player] casts a spell",
 * "copies a spell", "counters a spell", "a spell you control is countered", "when this spell is countered or doesn't
 * resolve", "a spell you control causes you to gain card advantage", "plays a land", "activates an ability" and
 * "whenever a mana ability of this creature resolves" trigger on. Each is an occurrence of its own (CR 603.2c), emitted
 * where the action is complete: a spell becomes cast (CR 601.2i), an ability is activated (CR 602.2b), a land is
 * played (CR 305.1).
 *
 * <p>The events name the live objects (the spell on the stack, the activated ability's stack entry, the permanent whose
 * mana ability resolved), which the abilities that trigger record; a simulation copy of a pending event copies them.
 */
public sealed interface SpellEvent extends RulesEvent {

    /**
     * A spell became cast (CR 601.2i).
     *
     * @param spellCard               the spell's card
     * @param castingPlayerId         the player who cast it
     * @param castZone                the zone it was cast from
     * @param exiledSourcePermanentId for a card cast from exile, the permanent it was exiled with, or {@code null}
     * @param castFaceDown            whether it was cast face down
     * @param firstSpellOfGame        whether it is the first spell its caster cast this game, which the delayed abilities
     *                                of cards revealed from an opening hand wait for ("when each opponent casts their
     *                                first spell of the game")
     * @param conspireCopies          how many conspire costs were paid for it, each instance of conspire triggering on
     *                                its own (CR 702.78a)
     * @param casualtyCopies          how many casualty costs were paid for it (CR 702.153a)
     * @param instantOrSorceryManaCopies how much mana with "when that mana is spent to cast an instant or sorcery spell,
     *                                copy that spell" was spent to cast it (Primal Wellspring, Pyromancer's Goggles)
     * @param spellOrAbilityManaCopies how much mana with "when that mana is spent to cast a spell or activate an
     *                                ability, copy that spell or ability" was spent to cast it (Sunken Palace)
     * @param exiledCopyScopeId       for a card cast from exile, the copy effect whose ability exiled it with
     *                                {@code exiledSourcePermanentId} ({@code ExiledCardEntry.copyScopeId}), so only that
     *                                copy effect's "a card exiled with this" abilities trigger (CR 607.1, 707.7)
     * @param fromAnotherPlayersHand  whether it was cast from a hand that isn't its caster's (Sen Triplets): a card in
     *                                a hand is in its owner's (CR 400.3), so that hand is another player's
     * @param asCast                  what the spell was and how it was cast as it became cast ({@link AsCast#UNKNOWN}
     *                                when that wasn't recorded)
     */
    record Cast(Card spellCard, UUID castingPlayerId, Zone castZone, UUID exiledSourcePermanentId,
                boolean castFaceDown, boolean firstSpellOfGame, int conspireCopies, int casualtyCopies,
                int instantOrSorceryManaCopies, int spellOrAbilityManaCopies, UUID exiledCopyScopeId,
                boolean fromAnotherPlayersHand, AsCast asCast)
            implements SpellEvent {

        public Cast {
            Objects.requireNonNull(spellCard, "spellCard");
            Objects.requireNonNull(castingPlayerId, "castingPlayerId");
            Objects.requireNonNull(asCast, "asCast");
        }

        /** A spell whose characteristics and payment as it became cast weren't recorded. */
        public Cast(Card spellCard, UUID castingPlayerId, Zone castZone, UUID exiledSourcePermanentId,
                    boolean castFaceDown, boolean firstSpellOfGame, int conspireCopies, int casualtyCopies,
                    int instantOrSorceryManaCopies, int spellOrAbilityManaCopies, UUID exiledCopyScopeId,
                    boolean fromAnotherPlayersHand) {
            this(spellCard, castingPlayerId, castZone, exiledSourcePermanentId, castFaceDown, firstSpellOfGame,
                    conspireCopies, casualtyCopies, instantOrSorceryManaCopies, spellOrAbilityManaCopies,
                    exiledCopyScopeId, fromAnotherPlayersHand, AsCast.UNKNOWN);
        }

        /** A spell cast from no copy effect's exile and not from another player's hand. */
        public Cast(Card spellCard, UUID castingPlayerId, Zone castZone, UUID exiledSourcePermanentId,
                    boolean castFaceDown, boolean firstSpellOfGame, int conspireCopies, int casualtyCopies,
                    int instantOrSorceryManaCopies, int spellOrAbilityManaCopies) {
            this(spellCard, castingPlayerId, castZone, exiledSourcePermanentId, castFaceDown, firstSpellOfGame,
                    conspireCopies, casualtyCopies, instantOrSorceryManaCopies, spellOrAbilityManaCopies, null, false);
        }

        /** A spell cast face up, of no first spell of the game, with no copy cost paid and no copying mana spent. */
        public Cast(Card spellCard, UUID castingPlayerId, Zone castZone, UUID exiledSourcePermanentId) {
            this(spellCard, castingPlayerId, castZone, exiledSourcePermanentId, false, false, 0, 0, 0, 0);
        }

        /**
         * Whether it was cast from {@code zone} as "from your [zone]" and "from their [zone]" read it, a hand being its
         * caster's own: a spell cast from another player's hand wasn't cast from its caster's hand, and was cast from
         * "anywhere other than your hand".
         */
        public boolean wasCastFrom(Zone zone) {
            return castZone == zone && !(zone == Zone.HAND && fromAnotherPlayersHand);
        }

        /** Whether it was a spell of {@code type} as it became cast; by its card's own types when none were recorded. */
        public boolean wasOfType(CardType type) {
            return asCast.cardTypes() != null ? asCast.cardTypes().contains(type) : spellCard.hasType(type);
        }

        @Override
        public Cast deepCopy() {
            return this;
        }
    }

    /**
     * A spell as it became cast (CR 601.2i), once its costs were paid (CR 601.2h): its characteristics then, which no
     * later effect changes, and what was chosen and spent to cast it.
     *
     * @param colors            its colors (none for a spell cast face down, CR 708.2a), or {@code null} when not recorded
     * @param manaValue         its mana value on the stack (CR 202.3e: X counted with the value chosen; 0 face down,
     *                          CR 708.4), or {@code null} when not recorded
     * @param stackManaValue    its card's mana value with each {X} of its mana cost counted as the X chosen, never less
     *                          than none, or {@code null} when not recorded
     * @param cardTypes         its card types, its own and those effects gave it (Encroaching Mycosynth), or {@code null}
     *                          when not recorded
     * @param subtypes          its subtypes, likewise, or {@code null} when not recorded
     * @param kicked            whether it was kicked (CR 702.33d)
     * @param warped            whether its warp cost was paid (CR 702.185a)
     * @param manaSpent         the mana spent to cast it
     * @param treasureManaSpent whether mana a Treasure produced was spent to cast it
     * @param convokeGranted    whether its caster held a "the next spell you cast this turn has convoke" grant
     * @param targetsCreature   whether it targeted a permanent that was a creature as it became cast
     */
    record AsCast(Set<CardColor> colors, Integer manaValue, Integer stackManaValue, Set<CardType> cardTypes,
                  Set<CardSubtype> subtypes, boolean kicked, boolean warped, int manaSpent,
                  boolean treasureManaSpent, boolean convokeGranted, boolean targetsCreature) {

        /** Nothing recorded: the readers fall back to the spell's card. */
        public static final AsCast UNKNOWN =
                new AsCast(null, null, null, null, null, false, false, 0, false, false, false);

        public AsCast {
            colors = colors == null ? null : Set.copyOf(colors);
            cardTypes = cardTypes == null ? null : Set.copyOf(cardTypes);
            subtypes = subtypes == null ? null : Set.copyOf(subtypes);
        }
    }

    /** A player copied a spell (CR 707.10): {@code copy} is the copy on the stack. */
    record Copied(StackEntry copy, UUID copyingPlayerId) implements SpellEvent {

        @Override
        public Copied deepCopy() {
            return new Copied(new StackEntry(copy), copyingPlayerId);
        }
    }

    /** A spell or ability {@code counteringPlayerId} controls countered a spell (CR 701.6a). */
    record Countered(UUID counteringPlayerId) implements SpellEvent {

        @Override
        public Countered deepCopy() {
            return this;
        }
    }

    /**
     * A spell {@code spellControllerId} controls was countered (CR 701.6a).
     *
     * @param spellControllerId  the countered spell's controller
     * @param counteringPlayerId the controller of the spell or ability that countered it, or {@code null}
     * @param creatureSpell      whether it was a creature spell as effects saw it
     */
    record SpellCountered(UUID spellControllerId, UUID counteringPlayerId, boolean creatureSpell)
            implements SpellEvent {

        /** A countered noncreature spell, by no known player. */
        public SpellCountered(UUID spellControllerId) {
            this(spellControllerId, null, false);
        }

        @Override
        public SpellCountered deepCopy() {
            return this;
        }
    }

    /**
     * An instant or sorcery spell was countered or left the stack without resolving (CR 608.2b): {@code spell} as it last
     * existed on the stack.
     */
    record CounteredOrFizzled(StackEntry spell) implements SpellEvent {

        @Override
        public CounteredOrFizzled deepCopy() {
            return new CounteredOrFizzled(new StackEntry(spell));
        }
    }

    /** {@code spell} finished resolving and gave its controller card advantage. */
    record CardAdvantage(StackEntry spell) implements SpellEvent {

        @Override
        public CardAdvantage deepCopy() {
            return new CardAdvantage(new StackEntry(spell));
        }
    }

    /**
     * A player played a land (CR 305.1), not one an effect put onto the battlefield.
     *
     * @param playingPlayerId         the player who played it
     * @param landCard                the land's card
     * @param playZone                the zone it was played from
     * @param exiledSourcePermanentId for a land played from exile, the permanent it was exiled with, or {@code null}
     * @param exiledCopyScopeId       for a land played from exile, the copy effect whose ability exiled it with
     *                                {@code exiledSourcePermanentId} (CR 607.1, 707.7)
     * @param fromAnotherPlayersHand  whether it was played from a hand that isn't its player's (Sen Triplets)
     */
    record LandPlayed(UUID playingPlayerId, Card landCard, Zone playZone, UUID exiledSourcePermanentId,
                      UUID exiledCopyScopeId, boolean fromAnotherPlayersHand) implements SpellEvent {

        /** A land played from no other player's hand. */
        public LandPlayed(UUID playingPlayerId, Card landCard, Zone playZone, UUID exiledSourcePermanentId,
                          UUID exiledCopyScopeId) {
            this(playingPlayerId, landCard, playZone, exiledSourcePermanentId, exiledCopyScopeId, false);
        }

        public LandPlayed(UUID playingPlayerId, Card landCard, Zone playZone, UUID exiledSourcePermanentId) {
            this(playingPlayerId, landCard, playZone, exiledSourcePermanentId, null);
        }

        /** Whether it was played from {@code zone} as "from your [zone]" reads it, a hand being its player's own. */
        public boolean wasPlayedFrom(Zone zone) {
            return playZone == zone && !(zone == Zone.HAND && fromAnotherPlayersHand);
        }

        @Override
        public LandPlayed deepCopy() {
            return this;
        }
    }

    /**
     * An activated ability was activated: it is on the stack and its costs are paid (CR 602.2b, 601.2i).
     *
     * @param activatingPlayerId             the player who activated it
     * @param abilityEntry                   the ability on the stack; for a mana ability, which doesn't use the stack,
     *                                       the entry it would have been
     * @param ability                        the activated ability
     * @param activatedPermanent             the permanent whose ability it is, as it last existed when a cost removed
     *                                       it, or {@code null} for an ability of a card that isn't a permanent
     * @param activatedPermanentControllerId that permanent's controller as the activation began
     * @param manaAbility                    whether it is a mana ability (CR 605.1a)
     * @param lifePaid                       the life paid to activate it
     * @param treasureManaSpent              whether mana from a Treasure was spent to activate it
     * @param manaLinkedCopies               how much mana with "when that mana is spent to cast a spell or activate an
     *                                       ability, copy that spell or ability" was spent to activate it (Sunken Palace;
     *                                       none for a mana ability, which can't be copied)
     * @param artifactSource                 whether it is an ability of an artifact: the activated permanent was an
     *                                       artifact as the activation began (an ability of a card that isn't a
     *                                       permanent is not one, CR 109.2)
     */
    record Activated(UUID activatingPlayerId, StackEntry abilityEntry, ActivatedAbility ability,
                     Permanent activatedPermanent, UUID activatedPermanentControllerId, boolean manaAbility,
                     int lifePaid, boolean treasureManaSpent, int manaLinkedCopies, boolean artifactSource)
            implements SpellEvent {

        /** An activation of an ability that isn't an artifact's. */
        public Activated(UUID activatingPlayerId, StackEntry abilityEntry, ActivatedAbility ability,
                         Permanent activatedPermanent, UUID activatedPermanentControllerId, boolean manaAbility,
                         int lifePaid, boolean treasureManaSpent, int manaLinkedCopies) {
            this(activatingPlayerId, abilityEntry, ability, activatedPermanent, activatedPermanentControllerId,
                    manaAbility, lifePaid, treasureManaSpent, manaLinkedCopies, false);
        }

        /** An activation that spent no mana that copies it, of an ability that isn't an artifact's. */
        public Activated(UUID activatingPlayerId, StackEntry abilityEntry, ActivatedAbility ability,
                         Permanent activatedPermanent, UUID activatedPermanentControllerId, boolean manaAbility,
                         int lifePaid, boolean treasureManaSpent) {
            this(activatingPlayerId, abilityEntry, ability, activatedPermanent, activatedPermanentControllerId,
                    manaAbility, lifePaid, treasureManaSpent, 0);
        }

        @Override
        public Activated deepCopy() {
            return new Activated(activatingPlayerId, abilityEntry == null ? null : new StackEntry(abilityEntry),
                    ability, activatedPermanent == null ? null : new Permanent(activatedPermanent),
                    activatedPermanentControllerId, manaAbility, lifePaid, treasureManaSpent, manaLinkedCopies,
                    artifactSource);
        }
    }

    /**
     * A mana ability of {@code source} resolved, activated by {@code activatingPlayerId}, producing {@code manaProduced}
     * mana.
     */
    record ManaAbilityResolved(Permanent source, UUID activatingPlayerId, int manaProduced) implements SpellEvent {

        @Override
        public ManaAbilityResolved deepCopy() {
            return new ManaAbilityResolved(new Permanent(source), activatingPlayerId, manaProduced);
        }
    }

    /**
     * An activated or triggered ability resolved: emitted as its resolution begins, once it was found to have a legal
     * target (CR 608.2b), so its own effects count it ("if this is the third time this ability has resolved this turn").
     *
     * @param sourcePermanentId the permanent whose ability it is, or {@code null} for an ability of no permanent
     * @param controllerId      the ability's controller
     * @param effects           the ability's effects as it began to resolve
     * @param abilityKey        which of the source's abilities it is, for one that counts its own resolutions
     *                          ({@code StackEntry.getResolutionCountKey()}); {@code null} for any other
     */
    record AbilityResolved(UUID sourcePermanentId, UUID controllerId, List<CardEffect> effects, String abilityKey)
            implements SpellEvent {

        public AbilityResolved {
            effects = effects == null ? List.of() : List.copyOf(effects);
        }

        @Override
        public AbilityResolved deepCopy() {
            return this;
        }
    }
}
