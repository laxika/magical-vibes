package com.github.laxika.magicalvibes.service.cast;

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
 * which riders fire for a spell or an ability (the pool spends mana whose rider fires first and mana whose riders
 * can't fire last), and what the riders of the units a spell's payment spent do to that spell, one effect per unit
 * (CR 106.6a).
 */
@Service
@RequiredArgsConstructor
public class ManaSpendRules {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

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
     * Opens on {@code pool} a payment for {@code paidFor}, so every payment made from it until it is closed may spend
     * the mana units whose restriction that payment meets, and returns the previous acceptance for the caller to
     * restore with {@link ManaPool#setPaymentAcceptance}.
     */
    public Set<ManaRestriction> openPayment(GameData gameData, UUID playerId, ManaPool pool, ManaPaidFor paidFor) {
        return pool.setPaymentAcceptance(acceptedFor(gameData, playerId, pool, paidFor));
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

    /** A payment of {@code paidFor}'s kind that may spend the mana units of {@code playerId}'s pool it meets. */
    public ManaSpendContext contextFor(GameData gameData, UUID playerId, ManaPaidFor paidFor) {
        return ManaSpendContext.of(paidFor.purpose())
                .acceptingRestrictions(acceptedFor(gameData, playerId, paidFor));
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
            case ManaPaymentPredicate.CreatureSourceAbilities ignored -> paidFor instanceof ManaPaidFor.Ability ability
                    && (ability.sourcePermanent() != null ? gameQueryService.isCreature(gameData, ability.sourcePermanent())
                    : ability.source() != null && isCreature(gameData, playerId, ability.source()));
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
        ManaPool pool = gameData.playerManaPools.get(playerId);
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
     * Makes the riders that fire for casting {@code spell} the ones {@code playerId}'s pool spends first, and returns
     * the riders it spent first before, for the caller to restore.
     */
    public Set<ManaRider> spendFiringRidersFirst(GameData gameData, UUID playerId, Card spell) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        return pool == null ? Set.of() : pool.setFiringRiders(firingForSpell(gameData, playerId, spell));
    }

    /**
     * Applies to {@code spell} the riders of the units {@code spent} paid for it: each firing unit is its own effect
     * (CR 106.6a). Copy riders are delayed triggers the cast itself claims from the pool, so they are left out.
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
        int counters = additionalCounters + commanderCounterUnits * commandZoneCasts(gameData, playerId, spell);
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

    /** How many times {@code spell}, a commander, has been cast from the command zone, this cast included. */
    private static int commandZoneCasts(GameData gameData, UUID playerId, Card spell) {
        int previousCommandZoneCasts = gameData.commanderTaxByCardId.getOrDefault(spell.getId(), 0) / 2;
        boolean castFromCommandZone = playerId.equals(gameData.commandCastPlayerId)
                && spell.getId().equals(gameData.commandCastCardId);
        return previousCommandZoneCasts + (castFromCommandZone ? 1 : 0);
    }
}
