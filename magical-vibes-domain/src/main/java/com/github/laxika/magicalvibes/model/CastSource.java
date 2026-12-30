package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Where a spell is cast from, or a land played from (CR 601.2a). A cast from anywhere but its caster's own hand sets it
 * on {@link GameData#castSource} while it is made; {@link GameData#castSourceOf} answers with {@link #OWN_HAND}
 * otherwise. The cast pipeline reads its card through {@link GameData#castingSourceCards} and its zone through
 * {@link GameData#castingSourceZone}. Plain data, so a stopped cast keeps it in its {@link GameData.SpellCastReplay} and
 * a simulation copy shares it.
 */
public sealed interface CastSource {

    /** The one {@link OwnHand}. */
    OwnHand OWN_HAND = new OwnHand();

    /** The zone the spell is cast from. */
    Zone zone();

    /** How the cast is made while an effect resolves ({@link ResolutionCast}), or {@code null} for a player's own cast. */
    default ResolutionCast resolution() {
        return null;
    }

    /**
     * Whether it is a player's own cast from a hand or from their command zone, which no permission attached to the card
     * or to a zone is used up by.
     */
    default boolean fromHandOrCommandZone() {
        return false;
    }

    /**
     * Whether it is a hand other than {@code casterId}'s own: "from your hand" isn't true of a spell cast from there, as
     * a card in a hand is in its owner's (CR 400.3).
     */
    default boolean isAnotherPlayersHand(UUID casterId) {
        return false;
    }

    /** This source once the caster chose to cast the half {@code half} of a split card, whose price it then pays. */
    default CastSource withHalfChosen(int half) {
        return this;
    }

    /**
     * A cast an effect instructs or allows while it resolves (CR 608.2g): it is cast through the casting steps, with no
     * timing of its own to meet and no player getting priority after it, and the resolution goes on afterwards.
     * {@code copy} casts a copy of a card the effect made in exile, which ceases to exist if it isn't cast
     * (CR 707.10a); {@code putOnBottomOfOwnersLibrary} puts the spell on the bottom of its owner's library instead of
     * into a graveyard; {@code followUp} is what happens if it is cast or isn't ("if you do", "if you don't");
     * {@code faces} are the faces the effect lets the card be cast as, each judged by its own characteristics
     * (CR 716.3a, 712.8b), empty for any; {@code price} is the mana cost it is cast for instead of its mana cost:
     * {0} "without paying its mana cost", {N} "by paying {N} rather than paying its mana cost" (CR 118.9), or the
     * card's own alternative cost when {@code ownAlternativeCost} (Sunimret's reverse miracle {B}); {@code null} for
     * its mana cost. Its X is then 0 (CR 107.3b), and its cost increases and additional costs are still paid
     * (CR 601.2f). {@code exiledInsteadOfGraveyard}: "if that spell would be put into a graveyard, exile it instead".
     * {@code castForMadness}: the own alternative cost is its madness cost, so the spell is cast for it (CR 702.35a).
     * {@code paysLifeEqualToManaValue}: it is cast by paying life equal to its mana value rather than its mana cost, an
     * alternative cost the effect gives it (CR 118.9; Anrakyr the Traveller), with no mana {@code price}; its X is 0.
     * {@code priceLife}: the life its price includes besides its mana, paid with it (a madness cost of "{2}{B}, Pay 8
     * life", Shadowgrange Archfiend); 0 for none. {@code mustCast}: the effect makes its caster cast it if able (Word of
     * Command's "The player plays that card if able"), so its caster may not choose to leave it uncast while the
     * mana they could still make would pay for it. {@code priceMinimumX}: the least X its {@code price} may be announced
     * with (CR 107.3a), the price's own "X can't be 0" (a suspend X cost paid for The Face of Boe); 0 for none.
     * {@code anyManaType}: mana may be spent on it as though it were mana of any type (CR 609.4b).
     * {@code priceXReduction}: the generic mana its {@code price}'s {X} is reduced by once X is announced, as far as X
     * goes (a granted miracle cost "equal to its mana cost reduced by {4}" whose generic mana is less than that, Aminatou,
     * Veil Piercer; CR 601.2f); 0 for none. {@code halfPrices}: the price for each half of a split card, when it depends
     * on the half being cast (that same miracle cost of a Room); empty once the half is chosen, or for one price.
     */
    record ResolutionCast(boolean copy, boolean putOnBottomOfOwnersLibrary, GameData.ResolutionCastFollowUp followUp,
                          Set<SpellFace> faces, String price, boolean ownAlternativeCost,
                          boolean exiledInsteadOfGraveyard, boolean castForMadness,
                          boolean paysLifeEqualToManaValue, int priceLife, boolean mustCast,
                          int priceMinimumX, boolean anyManaType, int priceXReduction,
                          List<String> halfPrices) {
        public ResolutionCast {
            Objects.requireNonNull(followUp, "followUp");
            faces = faces == null ? Set.of() : Set.copyOf(faces);
            halfPrices = List.copyOf(halfPrices);
        }

        /** One for the card's mana cost, as any of {@code faces}. */
        public ResolutionCast(boolean copy, boolean putOnBottomOfOwnersLibrary,
                              GameData.ResolutionCastFollowUp followUp, Set<SpellFace> faces) {
            this(copy, putOnBottomOfOwnersLibrary, followUp, faces, null, false, false, false, false, 0, false, 0, false,
                    0, List.of());
        }

        /** One for the card's mana cost, as any face. */
        public ResolutionCast(boolean copy, boolean putOnBottomOfOwnersLibrary,
                              GameData.ResolutionCastFollowUp followUp) {
            this(copy, putOnBottomOfOwnersLibrary, followUp, Set.of());
        }

        /** This cast, made for {@code generic} mana instead of the card's mana cost; 0 for free. */
        public ResolutionCast forGeneric(int generic) {
            return forManaCost("{" + generic + "}");
        }

        /**
         * This cast, made for {@code manaCost} instead of the card's mana cost, an alternative cost the effect gives it
         * (CR 118.9): The Face of Boe's "by paying its suspend cost".
         */
        public ResolutionCast forManaCost(String manaCost) {
            return forManaCost(manaCost, 0);
        }

        /**
         * This cast, made for {@code manaCost} instead of the card's mana cost with its X announced as at least
         * {@code minimumX}: a suspend X cost's "X can't be 0" (Detritivore's {X}{3}{R}, paid for The Face of Boe).
         */
        public ResolutionCast forManaCost(String manaCost, int minimumX) {
            return new ResolutionCast(copy, putOnBottomOfOwnersLibrary, followUp, faces, manaCost, false,
                    exiledInsteadOfGraveyard, false, false, 0, mustCast, minimumX, anyManaType, priceXReduction,
                    halfPrices);
        }

        /** This cast, made for {@code manaCost}, the card's own alternative cost (CR 118.9). */
        public ResolutionCast forOwnAlternativeCost(String manaCost) {
            return new ResolutionCast(copy, putOnBottomOfOwnersLibrary, followUp, faces, manaCost, true,
                    exiledInsteadOfGraveyard, false, false, 0, mustCast, 0, anyManaType, priceXReduction,
                    halfPrices);
        }

        /**
         * This cast, made for the card's madness cost (CR 702.35a, 118.9): {@code manaCost} and {@code life}, 0 for a
         * madness cost with no life payment.
         */
        public ResolutionCast forMadnessCost(String manaCost, int life) {
            return new ResolutionCast(copy, putOnBottomOfOwnersLibrary, followUp, faces, manaCost, true,
                    exiledInsteadOfGraveyard, true, false, life, mustCast, 0, anyManaType, priceXReduction,
                    halfPrices);
        }

        /**
         * This cast, made by paying life equal to the spell's mana value rather than its mana cost (CR 118.9): "by
         * paying life equal to its mana value rather than paying its mana cost".
         */
        public ResolutionCast forLifeEqualToManaValue() {
            return new ResolutionCast(copy, putOnBottomOfOwnersLibrary, followUp, faces, null, false,
                    exiledInsteadOfGraveyard, false, true, 0, mustCast, 0, anyManaType, priceXReduction,
                    halfPrices);
        }

        /**
         * This cast, its price's {X} reduced by {@code reduction} generic mana once X is announced, as far as X goes
         * (CR 601.2f): a granted miracle cost "equal to its mana cost reduced by {4}" (Aminatou, Veil Piercer).
         */
        public ResolutionCast withPriceXReduction(int reduction) {
            return new ResolutionCast(copy, putOnBottomOfOwnersLibrary, followUp, faces, price, ownAlternativeCost,
                    exiledInsteadOfGraveyard, castForMadness, paysLifeEqualToManaValue, priceLife, mustCast,
                    priceMinimumX, anyManaType, reduction, halfPrices);
        }

        /**
         * This cast, its price for each half of a split card (CR 709.3a) {@code prices}, a Room's doors in order; empty
         * for one price whichever half is cast.
         */
        public ResolutionCast withHalfPrices(List<String> prices) {
            return new ResolutionCast(copy, putOnBottomOfOwnersLibrary, followUp, faces, price, ownAlternativeCost,
                    exiledInsteadOfGraveyard, castForMadness, paysLifeEqualToManaValue, priceLife, mustCast,
                    priceMinimumX, anyManaType, priceXReduction, prices);
        }

        /** This cast once its caster chose the half {@code half}, whose price it then pays. */
        public ResolutionCast withHalfChosen(int half) {
            if (halfPrices.isEmpty()) {
                return this;
            }
            return new ResolutionCast(copy, putOnBottomOfOwnersLibrary, followUp, faces, halfPrices.get(half),
                    ownAlternativeCost, exiledInsteadOfGraveyard, castForMadness, paysLifeEqualToManaValue, priceLife,
                    mustCast, priceMinimumX, anyManaType, priceXReduction, List.of());
        }

        /**
         * The generic mana the price's {X} is reduced by for {@code xValue} announced: {@code priceXReduction}, at most
         * X for each {X} of the price (CR 601.2f).
         */
        public int priceXReductionFor(int xValue) {
            if (priceXReduction <= 0 || price == null) {
                return 0;
            }
            return Math.min(priceXReduction, Math.max(0, xValue) * new ManaCost(price).getXSymbolCount());
        }

        /** This cast, its spell exiled instead of put into a graveyard when {@code exiled}. */
        public ResolutionCast exilingInsteadOfGraveyard(boolean exiled) {
            return new ResolutionCast(copy, putOnBottomOfOwnersLibrary, followUp, faces, price, ownAlternativeCost,
                    exiled, castForMadness, paysLifeEqualToManaValue, priceLife, mustCast, priceMinimumX,
                    anyManaType, priceXReduction, halfPrices);
        }

        /** This cast, which its caster must make if able ("plays that card if able", Word of Command). */
        public ResolutionCast castIfAble() {
            return new ResolutionCast(copy, putOnBottomOfOwnersLibrary, followUp, faces, price, ownAlternativeCost,
                    exiledInsteadOfGraveyard, castForMadness, paysLifeEqualToManaValue, priceLife, true,
                    priceMinimumX, anyManaType, priceXReduction,
                    halfPrices);
        }

        /**
         * This cast, with mana spent on it as though it were mana of any type (CR 609.4b; Tinybones, the Pickpocket's
         * "you may spend mana as though it were mana of any type to cast that spell").
         */
        public ResolutionCast spendingManaAsAnyType() {
            return new ResolutionCast(copy, putOnBottomOfOwnersLibrary, followUp, faces, price, ownAlternativeCost,
                    exiledInsteadOfGraveyard, castForMadness, paysLifeEqualToManaValue, priceLife, mustCast,
                    priceMinimumX, true, priceXReduction, halfPrices);
        }

        /** The mana cost it pays instead of the card's ({@code price}), or {@code null} when it pays the card's. */
        public String replacementManaCost() {
            return price;
        }

        /**
         * Whether the effect lets the card be cast as {@code face}: any face it may be cast as when it names none,
         * {@link SpellFace#TRANSFORMED} only when it names it.
         */
        public boolean allows(SpellFace face) {
            return faces.isEmpty() ? SpellFace.CASTABLE.contains(face) : faces.contains(face);
        }

        /** Whether the effect casts the card transformed, its back face up (CR 712.8a). */
        public boolean castsTransformed() {
            return faces.contains(SpellFace.TRANSFORMED);
        }
    }

    /** The caster's own hand, for a cast or land play of their own; the card stays there until the cast is complete. */
    record OwnHand() implements CastSource {
        @Override
        public Zone zone() {
            return Zone.HAND;
        }

        @Override
        public boolean fromHandOrCommandZone() {
            return true;
        }
    }

    /**
     * {@code ownerId}'s hand, from which another player may play lands and cast spells (Sen Triplets). The card stays
     * there until the cast is complete, and its spell stays its owner's.
     */
    record AnotherPlayersHand(UUID ownerId) implements CastSource {
        public AnotherPlayersHand {
            Objects.requireNonNull(ownerId, "ownerId");
        }

        @Override
        public Zone zone() {
            return Zone.HAND;
        }

        @Override
        public boolean fromHandOrCommandZone() {
            return true;
        }

        @Override
        public boolean isAnotherPlayersHand(UUID casterId) {
            return !ownerId.equals(casterId);
        }
    }

    /**
     * The top card of {@code libraryOwnerId}'s library, which another player's library may be when a permission opens
     * it (Windriddle Palaces, Xanathar, Guild Kingpin).
     *
     * @param permissionId the id of the one permission the cast uses, when several may let the card be cast (each is a
     *                     permission of its own, used up separately), or {@code null} for a cast that uses none of them
     *                     (a free play of that card) or hasn't said which
     */
    record LibraryTop(UUID libraryOwnerId, String permissionId) implements CastSource {
        public LibraryTop(UUID libraryOwnerId) {
            this(libraryOwnerId, null);
        }

        public LibraryTop {
            Objects.requireNonNull(libraryOwnerId, "libraryOwnerId");
        }

        @Override
        public Zone zone() {
            return Zone.LIBRARY;
        }
    }

    /**
     * The card {@code cardId} in {@code ownerId}'s library, which an effect lets its caster cast while it resolves
     * ({@code resolution}, CR 608.2g): one found by a search, or among cards looked at or revealed from it. The card
     * leaves the library as the cast begins (CR 601.2a) and the cast reads it through {@link GameData#castSourceSlot};
     * a cast that stops or fails puts it back where it was (CR 734.1).
     */
    record Library(UUID ownerId, UUID cardId, ResolutionCast resolution) implements CastSource {
        public Library {
            Objects.requireNonNull(ownerId, "ownerId");
            Objects.requireNonNull(cardId, "cardId");
            Objects.requireNonNull(resolution, "resolution");
        }

        @Override
        public Zone zone() {
            return Zone.LIBRARY;
        }
    }

    /**
     * The card {@code cardId} in {@code ownerId}'s hand, which an effect lets its caster cast while it resolves
     * ({@code resolution}, CR 608.2g): "you may cast a card from your hand without paying its mana cost", "cast it
     * without paying its mana cost if able". The card leaves the hand as the cast begins (CR 601.2a) and the cast reads
     * it through {@link GameData#castSourceSlot}; a cast that stops or fails puts it back where it was (CR 734.1).
     */
    record Hand(UUID ownerId, UUID cardId, ResolutionCast resolution) implements CastSource {
        public Hand {
            Objects.requireNonNull(ownerId, "ownerId");
            Objects.requireNonNull(cardId, "cardId");
            Objects.requireNonNull(resolution, "resolution");
        }

        @Override
        public Zone zone() {
            return Zone.HAND;
        }

        @Override
        public boolean isAnotherPlayersHand(UUID casterId) {
            return !ownerId.equals(casterId);
        }

        @Override
        public CastSource withHalfChosen(int half) {
            return resolution.halfPrices().isEmpty() ? this
                    : new Hand(ownerId, cardId, resolution.withHalfChosen(half));
        }
    }

    /**
     * The card {@code card}, revealed from {@code ownerId}'s library and held outside every zone while an effect lets its
     * caster cast it as the effect resolves ({@code resolution}, CR 608.2g): ripple's "cast spells with the same name as
     * this spell from among cards revealed this way", scrycast. It is cast from that library, its spell staying its
     * owner's, and the cast reads it through {@link GameData#castSourceSlot}; the source carries the card itself, as no
     * zone holds it.
     */
    record Revealed(UUID ownerId, Card card, ResolutionCast resolution) implements CastSource {
        public Revealed {
            Objects.requireNonNull(ownerId, "ownerId");
            Objects.requireNonNull(card, "card");
            Objects.requireNonNull(resolution, "resolution");
        }

        @Override
        public Zone zone() {
            return Zone.LIBRARY;
        }
    }

    /**
     * The commander {@code cardId} in its caster's command zone, which they cast (CR 903.8) or, with a
     * {@code resolution}, which an effect lets them cast while it resolves (CR 608.2g): "you may cast your commander from
     * the command zone without paying its mana cost" (Geode Golem). Either way the commander tax is added to its total
     * cost and counted, and the card stays in the command zone until the cast is made. The zone may hold other cards,
     * such as a second commander.
     */
    record Command(UUID cardId, ResolutionCast resolution) implements CastSource {
        public Command {
            Objects.requireNonNull(cardId, "cardId");
        }

        /** The caster's own cast of their commander {@code cardId}. */
        public Command(UUID cardId) {
            this(cardId, null);
        }

        @Override
        public Zone zone() {
            return Zone.COMMAND;
        }

        @Override
        public boolean fromHandOrCommandZone() {
            return resolution == null;
        }
    }

    /**
     * The card {@code cardId} in {@code ownerId}'s graveyard, which an effect lets its caster cast while it resolves
     * ({@code resolution}, CR 608.2g): "you may cast target instant card from your graveyard without paying its mana
     * cost". As a cast from a hand, the card leaves the graveyard as the cast begins (CR 601.2a) and a cast that stops or
     * fails puts it back where it was (CR 734.1). A cast through a permission (flashback, "you may cast it from your
     * graveyard this turn") is a {@link Graveyard}.
     */
    record GraveyardResolution(UUID ownerId, UUID cardId, ResolutionCast resolution) implements CastSource {
        public GraveyardResolution {
            Objects.requireNonNull(ownerId, "ownerId");
            Objects.requireNonNull(cardId, "cardId");
            Objects.requireNonNull(resolution, "resolution");
        }

        @Override
        public Zone zone() {
            return Zone.GRAVEYARD;
        }
    }

    /**
     * The card {@code cardId}, which a permission lets its caster cast from exile (CR 601.3): {@code zone} is the zone
     * it is cast from, exile or, for a copy of a card waiting in exile, the zone the copy was created in (CR 707.12).
     * The card stays in exile, its permissions with it, until the cast is complete, and the cast reads it through
     * {@link GameData#castSourceSlot}. {@code resolution} is set for a cast made while an effect resolves.
     */
    record Exile(UUID cardId, Zone zone, ResolutionCast resolution) implements CastSource {
        public Exile {
            Objects.requireNonNull(cardId, "cardId");
            Objects.requireNonNull(zone, "zone");
        }

        /** A player's own cast of {@code cardId} from {@code zone}. */
        public Exile(UUID cardId, Zone zone) {
            this(cardId, zone, null);
        }
    }

    /**
     * The card {@code cardId} outside the game, in its owner's sideboard (CR 400.11a), which a permission lets its
     * owner play this turn or an effect lets them cast while it resolves ({@code resolution}). The card stays outside
     * the game until the cast is complete, and the cast reads it through {@link GameData#castSourceSlot}.
     */
    record OutsideGame(UUID cardId, ResolutionCast resolution, UUID ownerId) implements CastSource {
        public OutsideGame {
            Objects.requireNonNull(cardId, "cardId");
        }

        /** A card in its caster's own sideboard. */
        public OutsideGame(UUID cardId, ResolutionCast resolution) {
            this(cardId, resolution, null);
        }

        /**
         * The player whose sideboard holds the card: {@code ownerId}, or {@code casterId} when it is the caster's own
         * (an effect may cast a card from another player's sideboard, which its caster then owns, CR 108.3).
         */
        public UUID sideboardOwner(UUID casterId) {
            return ownerId != null ? ownerId : casterId;
        }

        @Override
        public Zone zone() {
            return Zone.OUTSIDE_GAME;
        }
    }

    /**
     * The face-down permanent {@code permanentId}, a spellmorph card its controller casts from the battlefield for its
     * mana cost. The permanent stays on the battlefield until the cast is complete, and the cast reads its card through
     * {@link GameData#castSourceSlot}.
     */
    record Battlefield(UUID permanentId) implements CastSource {
        public Battlefield {
            Objects.requireNonNull(permanentId, "permanentId");
        }

        @Override
        public Zone zone() {
            return Zone.BATTLEFIELD;
        }
    }

    /**
     * The card {@code cardId} in {@code ownerId}'s graveyard, which its caster casts through the graveyard cast
     * permission {@code permissionId} ({@link GraveyardCastPermission#id()}, CR 601.3). The card leaves the graveyard as
     * the cast begins (CR 601.2a) and the cast reads it through {@link GameData#castSourceSlot}; a cast that stops or
     * fails puts it back where it was (CR 734.1). What gave that permission is found while the card is still in the
     * graveyard: {@code grantSourceId}, the permanent, plane or effect source that grants it ({@code null} when none or
     * not tracked), and {@code grant}, the grant itself with its riders ({@code null} when the permission has none).
     * {@code face} is what the card is cast as (its Adventure, CR 716.3a; a modal double-faced card's back face,
     * CR 712.8c; prototyped, CR 719.3a), whose characteristics alone the permission is checked with.
     * {@code permissionId} is {@code null} for a card whose player is choosing which of its faces to play as a land:
     * that isn't a cast (CR 116.2a).
     */
    record Graveyard(UUID ownerId, UUID cardId, String permissionId, UUID grantSourceId, CardEffect grant,
                     SpellFace face) implements CastSource {
        public Graveyard {
            Objects.requireNonNull(face, "face");
            Objects.requireNonNull(ownerId, "ownerId");
            Objects.requireNonNull(cardId, "cardId");
        }

        /** One cast as the card itself. */
        public Graveyard(UUID ownerId, UUID cardId, String permissionId, UUID grantSourceId, CardEffect grant) {
            this(ownerId, cardId, permissionId, grantSourceId, grant, SpellFace.CARD);
        }

        /** One through a permission that has no grant to remember. */
        public Graveyard(UUID ownerId, UUID cardId, String permissionId) {
            this(ownerId, cardId, permissionId, null, null);
        }

        /** The kind of the permission it is cast through, or {@code null} for an unknown id. */
        public GraveyardCastPermission.Kind permissionKind() {
            return permissionId == null ? null : GraveyardCastPermission.Kind.fromId(permissionId).orElse(null);
        }

        /** This source, the card cast as {@code castFace}. */
        public Graveyard as(SpellFace castFace) {
            return new Graveyard(ownerId, cardId, permissionId, grantSourceId, grant, castFace);
        }

        @Override
        public Zone zone() {
            return Zone.GRAVEYARD;
        }
    }
}
