package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.ForetellCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaCopyRider;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPaymentPredicate;
import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaSpendPermissions;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Decides what the restrictions and riders of the mana units in a player's pool mean for what that mana pays for
 * (CR 106.6): which restricted units a payment may spend, judged against what it pays for ({@link ManaPaidFor}),
 * which riders fire for a spell or an ability (a payment spends mana whose rider fires first and mana whose riders
 * can't fire last), and what the riders of the units a spell's payment spent do to that spell, one effect per unit.
 * It works out the permissions to spend mana as though it were mana of another color or type that apply to a
 * payment (CR 609.4b), which are the payer's and the payment's, not the mana's, and builds each payment's
 * {@link ManaSpendContext} ({@link #contextFor}).
 */
@Service
@RequiredArgsConstructor
public class ManaSpendRules {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final CastingPermissionService castingPermissionService;

    /**
     * The restrictions among the mana units in {@code playerId}'s pool that casting {@code spell} meets, so its
     * payment may spend those units.
     */
    public Set<ManaRestriction> acceptedForSpell(GameData gameData, UUID playerId, Card spell) {
        return acceptedForSpell(gameData, playerId, spell, false);
    }

    /**
     * The restrictions among the mana units in {@code playerId}'s pool that casting {@code spell}, kicked when
     * {@code kicked}, meets, so its payment may spend those units.
     */
    public Set<ManaRestriction> acceptedForSpell(GameData gameData, UUID playerId, Card spell, boolean kicked) {
        return acceptedFor(gameData, playerId, ManaPaidFor.Spell.kicked(spell, kicked));
    }

    /** The restrictions among the mana units in {@code playerId}'s pool that a payment for {@code paidFor} meets. */
    public Set<ManaRestriction> acceptedFor(GameData gameData, UUID playerId, ManaPaidFor paidFor) {
        return acceptedFor(gameData, playerId, gameData.playerManaPools.get(playerId), paidFor);
    }

    /**
     * The restrictions among the mana units in {@code pool}, {@code playerId}'s pool or a copy of it, that a payment
     * for {@code paidFor} meets. A spell that doesn't say where it is cast from is judged as the cast in progress
     * ({@link #castFacts}).
     */
    public Set<ManaRestriction> acceptedFor(GameData gameData, UUID playerId, ManaPool pool, ManaPaidFor paidFor) {
        if (pool == null) {
            return Set.of();
        }
        ManaPaidFor judged = withCastInProgress(gameData, playerId, paidFor);
        Set<ManaRestriction> accepted = new HashSet<>();
        for (ManaRestriction restriction : pool.getUnitRestrictions()) {
            if (accepts(gameData, playerId, restriction, judged)) {
                accepted.add(restriction);
            }
        }
        return accepted;
    }

    /**
     * {@code paidFor}, or, for a spell said to be cast from hand in the ordinary way, the spell as {@link #castFacts}
     * finds it is being cast: a payment made while a cast from another zone is in progress pays for that cast.
     */
    private static ManaPaidFor withCastInProgress(GameData gameData, UUID playerId, ManaPaidFor paidFor) {
        return paidFor instanceof ManaPaidFor.Spell spell && spell.cast().equals(ManaPaidFor.CastFacts.HAND)
                ? spell.withCast(castFacts(gameData, playerId, null)) : paidFor;
    }

    /**
     * {@code playerId}'s payment for {@code paidFor} from {@code pool}, their pool or a copy of it: it may spend the
     * mana units of the pool whose restriction it meets ({@link #acceptedFor}), spend mana as the permissions that
     * apply to it let it be ({@link #permissionsFor}), and spends first the mana whose riders fire for it.
     */
    public ManaSpendContext contextFor(GameData gameData, UUID playerId, ManaPool pool, ManaPaidFor paidFor) {
        return contextFor(gameData, playerId, pool, paidFor, ManaSpendPermissions.NONE);
    }

    /** As {@link #contextFor(GameData, UUID, ManaPool, ManaPaidFor)}, with the permissions {@code extra} too. */
    public ManaSpendContext contextFor(GameData gameData, UUID playerId, ManaPool pool, ManaPaidFor paidFor,
                                       ManaSpendPermissions extra) {
        return ManaSpendContext.of(paidFor.purpose())
                .withPurpose(paidFor.purpose(), sourceOf(paidFor))
                .acceptingRestrictions(acceptedFor(gameData, playerId, pool, paidFor))
                .withPermissions(permissionsFor(gameData, playerId, paidFor).or(extra))
                .withFiringRiders(firingRiders(gameData, playerId, pool, paidFor));
    }

    /** As {@link #contextFor(GameData, UUID, ManaPool, ManaPaidFor)}, from {@code playerId}'s own pool. */
    public ManaSpendContext contextFor(GameData gameData, UUID playerId, ManaPaidFor paidFor) {
        return contextFor(gameData, playerId, gameData.playerManaPools.get(playerId), paidFor);
    }

    /**
     * {@link #contextFor(GameData, UUID, ManaPool, ManaPaidFor)} by {@code rules}, for a service that may have been
     * built without them (a unit test's): with no {@code rules}, a payment of {@code paidFor}'s kind with no
     * permission.
     */
    public static ManaSpendContext contextFor(ManaSpendRules rules, GameData gameData, UUID playerId, ManaPool pool,
                                              ManaPaidFor paidFor) {
        return rules == null ? ManaSpendContext.of(paidFor.purpose()).withPurpose(paidFor.purpose(), sourceOf(paidFor))
                : rules.contextFor(gameData, playerId, pool, paidFor);
    }

    /** As {@link #contextFor(ManaSpendRules, GameData, UUID, ManaPool, ManaPaidFor)}, from the payer's own pool. */
    public static ManaSpendContext contextFor(ManaSpendRules rules, GameData gameData, UUID playerId,
                                              ManaPaidFor paidFor) {
        return contextFor(rules, gameData, playerId, gameData.playerManaPools.get(playerId), paidFor);
    }

    /** The card a payment for {@code paidFor} pays for: the spell's, or the ability's source's. */
    private static Card sourceOf(ManaPaidFor paidFor) {
        return switch (paidFor) {
            case ManaPaidFor.Spell spell -> spell.card();
            case ManaPaidFor.Ability ability -> ability.source();
            default -> null;
        };
    }

    /** The riders on the mana in {@code pool} that fire for a payment for {@code paidFor}. */
    private Set<ManaRider> firingRiders(GameData gameData, UUID playerId, ManaPool pool, ManaPaidFor paidFor) {
        if (pool == null) {
            return Set.of();
        }
        return switch (paidFor) {
            case ManaPaidFor.Spell spell -> firingForSpell(gameData, playerId, pool, spell.card());
            case ManaPaidFor.Ability ability -> firingForAbility(pool,
                    ability.ability() != null && ability.ability().isManaAbility());
            default -> Set.of();
        };
    }

    /**
     * The permissions to spend mana as though it were mana of another color or type that apply to {@code playerId}'s
     * payment for {@code paidFor} (CR 609.4b): the player's own (Sunglasses of Urza, Celestial Dawn, False Dawn,
     * Mycosynth Lattice); for a spell, the ones that let mana be spent on it (its perpetual permission, a permanent's
     * for spells like it, Xanathar's for the top of a library) and those of the cast in progress
     * ({@link #allowForCast}); for an activated ability of a permanent, the ones its source gives its abilities
     * (Quicksilver Elemental, Manascape Refractor).
     */
    public ManaSpendPermissions permissionsFor(GameData gameData, UUID playerId, ManaPaidFor paidFor) {
        ManaSpendPermissions permissions = new ManaSpendPermissions(
                gameQueryService.canSpendWhiteManaAsRed(gameData, playerId),
                gameQueryService.canSpendWhiteManaAsAnyColor(gameData, playerId),
                gameQueryService.canSpendWhiteManaAsAnyColorWithoutRestriction(gameData, playerId),
                asThoughAnyColorIf(gameQueryService.canSpendManaAsAnyColor(gameData, playerId)), false, false);
        return switch (paidFor) {
            case ManaPaidFor.Spell spell -> permissions.or(spellPermissions(gameData, playerId, spell.card()));
            case ManaPaidFor.Ability ability when ability.sourcePermanent() != null -> permissions.or(
                    new ManaSpendPermissions(false, false, false,
                            asThoughAnyColorIf(gameQueryService.canSpendManaAsAnyColorForActivatedAbilities(gameData,
                                    ability.sourcePermanent(), ability.ability())),
                            false, gameQueryService.canSpendBlueManaAsAnyColorForActivatedAbilities(gameData,
                            ability.sourcePermanent())));
            default -> permissions;
        };
    }

    private ManaSpendPermissions spellPermissions(GameData gameData, UUID playerId, Card card) {
        ManaSpendPermissions permissions = ManaSpendPermissions.of(asThoughAnyColorIf(card != null
                && (gameData.perpetualAnyColorManaForCastCardIds.contains(card.getId())
                || castingPermissionService.canSpendManaAsAnyColorToCastFromBattlefield(gameData, playerId, card)
                || castingPermissionService.spendsManaAsThoughAnyColorFromLibraryTop(gameData, playerId, card))));
        return permissions.or(gameData.castSpendPermissions.get(playerId));
    }

    private static AnyManaSpending asThoughAnyColorIf(boolean condition) {
        return condition ? AnyManaSpending.AS_THOUGH_ANY_COLOR : AnyManaSpending.NONE;
    }

    /**
     * Lets the spell {@code playerId} is casting be paid for with mana spent as {@code permissions} let it be as well
     * (CR 609.4b), as the permission it is cast with says (an exiled card's, a graveyard grant's, the top of a
     * library's), until {@link #restoreCastPermissions} is called with the permissions this returns.
     */
    public ManaSpendPermissions allowForCast(GameData gameData, UUID playerId, ManaSpendPermissions permissions) {
        ManaSpendPermissions previous = gameData.castSpendPermissions.get(playerId);
        gameData.castSpendPermissions.put(playerId, permissions.or(previous));
        return previous;
    }

    /** Puts back the permissions of the cast in progress {@link #allowForCast} returned. */
    public static void restoreCastPermissions(GameData gameData, UUID playerId, ManaSpendPermissions previous) {
        if (previous == null) {
            gameData.castSpendPermissions.remove(playerId);
        } else {
            gameData.castSpendPermissions.put(playerId, previous);
        }
    }

    /**
     * Casting {@code card} face down: restrictions see only the face-down spell's characteristics (CR 708.4), which
     * have no mana cost (CR 708.2a), so no kicker and no X.
     */
    public static ManaPaidFor.Spell faceDownSpell(Card card) {
        return new ManaPaidFor.Spell(CastingPermissionService.faceDownSpellCharacteristics(card), true, false, 0);
    }

    /**
     * Where {@code playerId} is casting a spell from and how, for its payment: the source of a cast in progress from
     * outside the hand (with flashback or disturb when that cost is being paid), otherwise {@code zone}, the command
     * zone for a commander cast from there, or the hand.
     */
    public static ManaPaidFor.CastFacts castFacts(GameData gameData, UUID playerId, Zone zone) {
        CastSource source = gameData.castSourceOf(playerId);
        if (source != null) {
            ManaPaidFor.CastMethod method = ManaPaidFor.CastMethod.NORMAL;
            if (gameData.castPaysFlashbackCost(playerId)) {
                method = ManaPaidFor.CastMethod.FLASHBACK;
            } else if (source instanceof CastSource.Graveyard
                    && HandAlternativeCost.Source.DISTURB.id().equals(gameData.announcedAlternativeCostId)) {
                method = ManaPaidFor.CastMethod.DISTURB;
            }
            return new ManaPaidFor.CastFacts(source.zone(), method);
        }
        if (zone != null) {
            return ManaPaidFor.CastFacts.from(zone);
        }
        return ManaPaidFor.CastFacts.from(playerId.equals(gameData.commandCastPlayerId) ? Zone.COMMAND : Zone.HAND);
    }

    /**
     * Whether mana carrying {@code restriction} may be spent on a payment by {@code playerId} for {@code paidFor}
     * (CR 106.6). Spells, abilities and special actions are judged in full; any other payment only by its kind
     * ({@link ManaPaymentPredicate#acceptsEvery}). The shape of the cost being paid (it contains {X}, it is a
     * cumulative upkeep cost) isn't known here: the pool judges it as the cost is paid
     * ({@link ManaPaymentPredicate#acceptsCost}).
     */
    public boolean accepts(GameData gameData, UUID playerId, ManaRestriction restriction, ManaPaidFor paidFor) {
        if (!(restriction instanceof ManaRestriction.UnitRestriction unit)) {
            return false;
        }
        return switch (paidFor) {
            case ManaPaidFor.Spell ignored -> matches(gameData, playerId, unit.payments(), paidFor);
            case ManaPaidFor.Ability ignored -> matches(gameData, playerId, unit.payments(), paidFor);
            case ManaPaidFor.SpecialAction ignored -> matches(gameData, playerId, unit.payments(), paidFor);
            default -> unit.payments().acceptsEvery(paidFor.purpose());
        };
    }

    private boolean matches(GameData gameData, UUID playerId, ManaPaymentPredicate predicate, ManaPaidFor paidFor) {
        return switch (predicate) {
            case ManaPaymentPredicate.Spells spells -> paidFor instanceof ManaPaidFor.Spell spell
                    && (spells.spell() == null || predicateEvaluationService.matchesCardPredicate(spell.card(),
                    spells.spell(), null, gameData, playerId, null, null, spell.xValue()));
            case ManaPaymentPredicate.FaceDownSpells ignored -> paidFor instanceof ManaPaidFor.Spell spell
                    && spell.faceDown();
            case ManaPaymentPredicate.CommanderSpells ignored -> paidFor instanceof ManaPaidFor.Spell spell
                    && isOwnCommander(gameData, playerId, spell.card());
            case ManaPaymentPredicate.Abilities abilities -> paidFor instanceof ManaPaidFor.Ability ability
                    && (abilities.kind() == null || abilities.kind() == ability.kind())
                    && (abilities.source() == null || ability.sourcePermanent() != null
                    && predicateEvaluationService.matchesPermanentPredicate(gameData, ability.sourcePermanent(),
                    abilities.source()));
            case ManaPaymentPredicate.SourceAbilities sources -> paidFor instanceof ManaPaidFor.Ability ability
                    && (ability.sourcePermanent() != null
                    ? predicateEvaluationService.matchesPermanentPredicate(gameData, ability.sourcePermanent(),
                    sources.permanent())
                    : ability.source() != null && predicateEvaluationService.matchesCardPredicate(ability.source(),
                    sources.card(), null, gameData, playerId));
            case ManaPaymentPredicate.SpecialActions ignored -> paidFor instanceof ManaPaidFor.SpecialAction;
            case ManaPaymentPredicate.TurnFaceUp turnFaceUp -> paidFor instanceof ManaPaidFor.SpecialAction action
                    && action.kind() == ManaPaidFor.SpecialActionKind.TURN_FACE_UP
                    && (turnFaceUp.costs() == null || turnFaceUp.costs().contains(action.faceUpCost()))
                    && (turnFaceUp.permanent() == null || action.permanent() != null
                    && predicateEvaluationService.matchesPermanentPredicate(gameData, action.permanent(),
                    turnFaceUp.permanent()));
            case ManaPaymentPredicate.UnlockDoors ignored -> paidFor instanceof ManaPaidFor.SpecialAction action
                    && action.kind() == ManaPaidFor.SpecialActionKind.UNLOCK_DOOR;
            case ManaPaymentPredicate.ResolutionCosts ignored -> paidFor instanceof ManaPaidFor.ResolutionCost;
            case ManaPaymentPredicate.KickedSpells ignored -> paidFor instanceof ManaPaidFor.Spell spell
                    && spell.kicked();
            case ManaPaymentPredicate.AllPayments ignored -> true;
            case ManaPaymentPredicate.CostsWithX ignored -> false;
            case ManaPaymentPredicate.CumulativeUpkeepCosts ignored -> false;
            case ManaPaymentPredicate.SpellsCastFrom castFrom -> paidFor instanceof ManaPaidFor.Spell spell
                    && spell.cast().zone() == castFrom.zone()
                    && (!castFrom.yours() || owns(playerId, spell.card()));
            case ManaPaymentPredicate.FlashbackSpells ignored -> paidFor instanceof ManaPaidFor.Spell spell
                    && (spell.cast().method() == ManaPaidFor.CastMethod.FLASHBACK
                    || spell.card().effectiveFlashbackCast().isPresent());
            case ManaPaymentPredicate.DisturbSpells ignored -> paidFor instanceof ManaPaidFor.Spell spell
                    && spell.cast().method() == ManaPaidFor.CastMethod.DISTURB;
            case ManaPaymentPredicate.ForetellSpells ignored -> paidFor instanceof ManaPaidFor.Spell spell
                    && spell.card().getCastingOption(ForetellCast.class).isPresent();
            case ManaPaymentPredicate.Foretelling ignored -> paidFor instanceof ManaPaidFor.SpecialAction action
                    && action.kind() == ManaPaidFor.SpecialActionKind.FORETELL;
            case ManaPaymentPredicate.OwnedSpells ignored -> paidFor instanceof ManaPaidFor.Spell spell
                    && owns(playerId, spell.card());
            case ManaPaymentPredicate.StartingDeckSpells ignored -> paidFor instanceof ManaPaidFor.Spell spell
                    && gameData.startingDeckCardIds.getOrDefault(playerId, Set.of()).contains(spell.card().getId());
            case ManaPaymentPredicate.CardSpell cardSpell -> paidFor instanceof ManaPaidFor.Spell spell
                    && spell.card().getId().equals(cardSpell.cardId());
            case ManaPaymentPredicate.AnyOf anyOf -> anyOf.options().stream()
                    .anyMatch(option -> matches(gameData, playerId, option, paidFor));
            case ManaPaymentPredicate.AllOf allOf -> allOf.options().stream()
                    .allMatch(option -> matches(gameData, playerId, option, paidFor));
            case ManaPaymentPredicate.Not not -> !matches(gameData, playerId, not.negated(), paidFor);
        };
    }

    /** The riders on the mana in {@code playerId}'s pool that fire when that mana is spent to cast {@code spell}. */
    public Set<ManaRider> firingForSpell(GameData gameData, UUID playerId, Card spell) {
        return firingForSpell(gameData, playerId, gameData.playerManaPools.get(playerId), spell);
    }

    /** The riders on the mana in {@code pool} that fire when that mana is spent to cast {@code spell}. */
    public Set<ManaRider> firingForSpell(GameData gameData, UUID playerId, ManaPool pool, Card spell) {
        if (pool == null) {
            return Set.of();
        }
        Set<ManaRider> firing = new HashSet<>();
        for (ManaRider rider : pool.getRiders()) {
            if (firesForSpell(gameData, playerId, spell, rider)) {
                firing.add(rider);
            }
        }
        return firing;
    }

    /**
     * The riders on the mana in {@code pool} that fire when that mana is spent to activate an ability: only a copy
     * rider for spells or abilities, and never for a mana ability, which can't be copied.
     */
    public static Set<ManaRider> firingForAbility(ManaPool pool, boolean manaAbility) {
        ManaRider copy = new ManaRider.Copy(ManaCopyRider.SPELL_OR_ABILITY);
        return !manaAbility && pool.getRiders().contains(copy) ? Set.of(copy) : Set.of();
    }

    /**
     * Applies to {@code spell} the riders of the units {@code spent} paid for it: each firing unit is its own effect
     * (CR 106.6). Copy riders are delayed triggers the cast itself claims from the pool, so they are left out.
     */
    public void applySpellRiders(GameData gameData, UUID playerId, Card spell, ManaPayment spent) {
        int additionalCounters = 0;
        int commanderCounterUnits = 0;
        boolean haste = false;
        boolean permanentHaste = false;
        boolean uncounterable = false;
        boolean riot = false;
        for (Map.Entry<ManaUnit, Integer> entry : spent.units().entrySet()) {
            int amount = entry.getValue();
            for (ManaRider rider : entry.getKey().riders()) {
                if (!firesForSpell(gameData, playerId, spell, rider)) {
                    continue;
                }
                switch (rider) {
                    case ManaRider.Haste hasteRider -> {
                        haste = true;
                        permanentHaste |= !hasteRider.untilEndOfTurn();
                    }
                    case ManaRider.CantBeCountered ignored -> uncounterable = true;
                    case ManaRider.AdditionalCounter ignored -> additionalCounters += amount;
                    case ManaRider.CommanderCounters ignored -> commanderCounterUnits += amount;
                    case ManaRider.Riot ignored -> riot = true;
                    case ManaRider.Copy ignored -> {
                    }
                }
            }
        }
        UUID spellId = spell.getId();
        if (uncounterable) {
            gameData.spellsMadeUncounterable.add(spellId);
        }
        if (haste) {
            gameData.spellsGrantedHasteOnEntry.add(spellId);
            if (permanentHaste) {
                gameData.spellsGrantedPermanentHasteOnEntry.add(spellId);
            } else {
                gameData.spellsGrantedPermanentHasteOnEntry.remove(spellId);
            }
        }
        if (riot) {
            gameData.spellsGrantedRiotOnEntry.add(spellId);
        }
        int counters = additionalCounters + commanderCounterUnits * commandZoneCasts(gameData, spell);
        if (counters > 0) {
            gameData.spellAdditionalEnterCounters.merge(spellId, counters, Integer::sum);
        }
    }

    /** Whether {@code rider} fires when its mana is spent to cast {@code spell}. */
    boolean firesForSpell(GameData gameData, UUID playerId, Card spell, ManaRider rider) {
        return switch (rider) {
            case ManaRider.Haste haste -> isCreature(gameData, playerId, spell)
                    && (haste.creatureSubtype() == null
                    || gameQueryService.cardHasSubtype(spell, haste.creatureSubtype(), gameData, playerId));
            case ManaRider.CantBeCountered cantBeCountered -> !cantBeCountered.instantOrSorceryOnly()
                    || isInstantOrSorcery(gameData, playerId, spell);
            case ManaRider.AdditionalCounter counter -> isCreature(gameData, playerId, spell)
                    && switch (counter.spells()) {
                case CREATURE -> true;
                case NON_HUMAN_CREATURE -> !gameQueryService.cardHasSubtype(spell, CardSubtype.HUMAN, gameData,
                        playerId);
                case MULTICOLORED_CREATURE -> gameQueryService.getEffectiveCardColors(gameData, spell).size() >= 2;
            };
            case ManaRider.CommanderCounters ignored -> isOwnCommander(gameData, playerId, spell);
            case ManaRider.Riot ignored -> isCreature(gameData, playerId, spell);
            case ManaRider.Copy copy -> switch (copy.kind()) {
                case SPELL_OR_ABILITY -> true;
                case INSTANT_OR_SORCERY_SPELL -> isInstantOrSorcery(gameData, playerId, spell);
                case RED_INSTANT_OR_SORCERY_SPELL -> isInstantOrSorcery(gameData, playerId, spell)
                        && gameQueryService.getEffectiveCardColors(gameData, spell).contains(CardColor.RED);
            };
        };
    }

    private boolean isCreature(GameData gameData, UUID playerId, Card spell) {
        return gameQueryService.cardHasType(spell, CardType.CREATURE, gameData, playerId);
    }

    private boolean isInstantOrSorcery(GameData gameData, UUID playerId, Card spell) {
        return gameQueryService.cardHasType(spell, CardType.INSTANT, gameData, playerId)
                || gameQueryService.cardHasType(spell, CardType.SORCERY, gameData, playerId);
    }

    /** Whether {@code playerId} owns {@code card}; a card with no owner recorded counts as theirs. */
    private static boolean owns(UUID playerId, Card card) {
        return card.getOwnerId() == null || playerId.equals(card.getOwnerId());
    }

    private static boolean isOwnCommander(GameData gameData, UUID playerId, Card spell) {
        return gameData.playerCommanders.getOrDefault(playerId, List.of()).stream()
                .anyMatch(commander -> commander.getId().equals(spell.getId()));
    }

    /**
     * How many times {@code spell}, a commander, has been cast from the command zone, this cast included: the riders
     * apply as it becomes cast, when the cast has already added its {2} to the commander tax.
     */
    private static int commandZoneCasts(GameData gameData, Card spell) {
        return gameData.commanderTaxByCardId.getOrDefault(spell.getId(), 0) / 2;
    }
}
