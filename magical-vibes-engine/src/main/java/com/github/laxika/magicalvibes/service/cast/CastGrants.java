package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.BestowCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GrantedAlternateCast;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.MiracleCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.Freerunning;
import com.github.laxika.magicalvibes.model.effect.AlternativeCostForSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.AlternativeSpellCost;
import com.github.laxika.magicalvibes.model.effect.BlitzGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.EvokeGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.FreerunningGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.GrantFlashToCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.MadnessGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.MiracleGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost;
import com.github.laxika.magicalvibes.model.effect.ProwlGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SpellCastingAbilityGrantingEffect;
import com.github.laxika.magicalvibes.model.filter.CardSharesColorWithSpellPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Which static abilities and effects let a player cast a card for another cost or with another ability: the alternative
 * costs it can be cast for (CR 118.9), and the madness, miracle, flash, convoke and other casting abilities that
 * permanents, emblems, planes and perpetual effects give it. A grant is one of {@link StaticAbilitiesInForce}'s, so it
 * ends with its source's abilities.
 */
@Component
@RequiredArgsConstructor
public class CastGrants {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;

    private StaticAbilitiesInForce staticAbilities() {
        return gameQueryService.staticAbilitiesInForce();
    }

    /** Whether a static ability in force gives {@code card}, which {@code ownerId} owns, flash where it is. */
    public boolean isGrantedFlashKeyword(GameData gameData, Card card, UUID ownerId) {
        return staticAbilities().all(gameData, GrantFlashToCardTypeEffect.class).stream()
                .anyMatch(active -> active.effect().grantsKeyword()
                        && (active.effect().appliesToAllPlayers() || active.controllerId().equals(ownerId))
                        && (active.effect().filter() == null || predicateEvaluationService.matchesCardPredicate(
                        card, active.effect().filter(), active.card() == null ? null : active.card().getId(),
                        gameData, ownerId)));
    }

    /**
     * Returns the madness cost granted to {@code card} by a permanent the owner controls
     * (e.g. Falkenrath Gorger), or empty if no grant applies. The cost equals the card's mana cost.
     * Native {@link com.github.laxika.magicalvibes.model.MadnessCast} is not consulted here.
     */
    public Optional<String> findGrantedMadnessCost(GameData gameData, UUID ownerId, Card card) {
        if (card == null || card.isToken()) {
            return Optional.empty();
        }
        for (var active : staticAbilities().controlledBy(gameData, ownerId, MadnessGrantingEffect.class)) {
            if (predicateEvaluationService.matchesCardPredicate(
                    card, active.effect().madnessGrantFilter(), null, gameData, ownerId)) {
                return Optional.ofNullable(gameData.baseManaCostOf(card));
            }
        }
        return Optional.empty();
    }

    /** Returns the prowl alternate cast granted to a matching spell by a permanent its controller controls. */
    private Optional<AlternateHandCast> findGrantedProwlAlternateCast(GameData gameData, UUID playerId, Card card) {
        if (card == null || card.isToken()) {
            return Optional.empty();
        }
        for (var active : staticAbilities().controlledBy(gameData, playerId, ProwlGrantingEffect.class)) {
            ProwlGrantingEffect grant = active.effect();
            if (predicateEvaluationService.matchesCardPredicate(
                    card, grant.prowlGrantFilter(), null, gameData, playerId)) {
                Set<CardSubtype> creatureTypes = gameQueryService.getCardSubtypes(card, gameData, playerId).stream()
                        .filter(CardSubtype::isCreatureType)
                        .collect(Collectors.toSet());
                if (!creatureTypes.isEmpty()) {
                    return Optional.of(new AlternateHandCast(grant.prowlCost(), creatureTypes));
                }
            }
        }
        return Optional.empty();
    }

    /** Returns the freerunning alternate cast granted to a matching spell by a permanent its controller controls. */
    private Optional<AlternateHandCast> findGrantedFreerunningAlternateCast(
            GameData gameData, UUID playerId, Card card) {
        if (card == null || card.isToken()) {
            return Optional.empty();
        }
        for (var active : staticAbilities().controlledBy(gameData, playerId, FreerunningGrantingEffect.class)) {
            FreerunningGrantingEffect grant = active.effect();
            if (predicateEvaluationService.matchesCardPredicate(
                    card, grant.freerunningGrantFilter(), null, gameData, playerId)) {
                return Optional.of(new AlternateHandCast(grant.freerunningCost(), new Freerunning(), false));
            }
        }
        return Optional.empty();
    }

    /**
     * The blitz a permanent of {@code playerId}'s, or a plane they control, grants {@code card} cast from
     * {@code sourceZone}, evaluating the grant's filter with the X value chosen for the spell (CR 202.3e: X counts
     * toward mana value on the stack).
     */
    private Optional<AlternateHandCast> findGrantedBlitzAlternateCast(
            GameData gameData, UUID playerId, Card card, Integer xValue, Zone sourceZone) {
        if (card == null || card.isToken()) {
            return Optional.empty();
        }
        for (var active : staticAbilities().controlledBy(gameData, playerId, BlitzGrantingEffect.class)) {
            BlitzGrantingEffect grant = active.effect();
            if ((!grant.fromHandOnly() || castsFromOwnHand(gameData, playerId, card, sourceZone))
                    && predicateEvaluationService.matchesCardPredicate(
                    card, grant.blitzGrantFilter(), null, gameData, playerId, null, null, xValue)
                    && (grant.blitzCost() != null || gameData.baseManaCostOf(card) != null)) {
                return Optional.of(AlternateHandCast.blitz(
                        grant.blitzCost() != null ? grant.blitzCost() : gameData.baseManaCostOf(card)));
            }
        }
        return Optional.empty();
    }

    /**
     * Every alternative cost {@code card} can be cast from {@code playerId}'s hand for (CR 118.9), each under the id a
     * cast request names it by (CR 601.2b, 118.9a): the printed one, then the prowl and blitz its caster's permanents
     * grant it, then its perpetual ones in grant order ({@code GameData.perpetualAlternateCasts}), then the evoke and
     * freerunning its caster's permanents grant it, then the discard a permanent lets its caster make
     * ({@link #findGrantedDiscardAlternateCast}), then the web-slinging its caster's permanents give it
     * ({@link #findGrantedWebSlingingAlternateCast}), then its bestow cost, then the warp an effect gave it, then the
     * collect evidence a permanent offers, then the life a "next spell" permission lets its caster pay, then each
     * permanent's "rather than pay the mana cost" ({@link #permanentAlternativeCosts}). A cast pays only the one it
     * names; a forced cast that names none pays the only one there is.
     * {@code xValue} is the X chosen for the spell, read by a blitz grant's filter (CR 202.3e), or {@code null}.
     */
    public List<HandAlternativeCost> handAlternativeCosts(GameData gameData, UUID playerId, Card card,
                                                          Integer xValue) {
        return handAlternativeCosts(gameData, playerId, card, xValue, gameData.castingSourceZone(playerId));
    }

    /**
     * {@link #handAlternativeCosts(GameData, UUID, Card, Integer)} for a cast through the hand's cast pipeline from
     * {@code sourceZone} (the top of a library): a permanent's "rather than pay the mana cost" only when it reaches
     * that zone.
     */
    public List<HandAlternativeCost> handAlternativeCosts(GameData gameData, UUID playerId, Card card,
                                                          Integer xValue, Zone sourceZone) {
        return card == null ? List.of() : gameQueryService.withQueryScope(gameData,
                () -> handAlternativeCostsInScope(gameData, playerId, card, xValue, sourceZone));
    }

    private List<HandAlternativeCost> handAlternativeCostsInScope(GameData gameData, UUID playerId, Card card,
                                                                  Integer xValue, Zone sourceZone) {
        List<HandAlternativeCost> costs = new ArrayList<>();
        // Plotting a card is a special action, so its plot cost is no cost to cast it for (CR 116.2k).
        // Warp casts a card only from its caster's hand (CR 702.185a).
        if (!card.getKeywords().contains(Keyword.PLOT) && (!card.getKeywords().contains(Keyword.WARP)
                || castsFromOwnHand(gameData, playerId, card, sourceZone))) {
            card.getCastingOption(AlternateHandCast.class).map(HandAlternativeCost::printed).ifPresent(costs::add);
        }
        findGrantedProwlAlternateCast(gameData, playerId, card)
                .map(cast -> HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_PROWL, cast))
                .ifPresent(costs::add);
        findGrantedBlitzAlternateCast(gameData, playerId, card, xValue, sourceZone)
                .map(cast -> HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_BLITZ, cast))
                .ifPresent(costs::add);
        List<GrantedAlternateCast> perpetual = gameData.perpetualAlternateCasts.getOrDefault(card.getId(), List.of());
        for (int i = 0; i < perpetual.size(); i++) {
            costs.add(HandAlternativeCost.perpetual(i, perpetual.get(i)));
        }
        findGrantedEvokeAlternateCast(gameData, playerId, card, sourceZone)
                .map(cast -> HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_EVOKE, cast))
                .ifPresent(costs::add);
        findGrantedFreerunningAlternateCast(gameData, playerId, card)
                .map(cast -> HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_FREERUNNING, cast))
                .ifPresent(costs::add);
        findGrantedDiscardAlternateCast(gameData, playerId, card)
                .map(cast -> HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_DISCARD, cast))
                .ifPresent(costs::add);
        findGrantedWebSlingingAlternateCast(gameData, playerId, card)
                .map(cast -> HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_WEB_SLINGING, cast))
                .ifPresent(costs::add);
        card.getCastingOption(BestowCast.class)
                .map(BestowCast::manaCostString).map(HandAlternativeCost::bestow)
                .ifPresent(costs::add);
        if (gameData.hasGrantedCardAbility(card.getId(), GrantedCardAbilityEffect.Ability.WARP)
                && castsFromOwnHand(gameData, playerId, card, sourceZone)) {
            costs.add(HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_WARP,
                    new AlternateHandCast("{0}")));
        }
        findCollectEvidenceAlternativeCost(gameData, playerId, card)
                .map(evidence -> HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_COLLECT_EVIDENCE,
                        new AlternateHandCast(List.of()), evidence))
                .ifPresent(costs::add);
        costs.addAll(manaPaymentAlternativeCosts(gameData, playerId, card, sourceZone));
        return List.copyOf(costs);
    }

    /**
     * The {@link #handAlternativeCosts} {@code card} can be cast for from a graveyard through a permission that has its
     * mana cost paid (CR 118.9): not warp, which casts the card only from a hand (CR 702.185a), nor the {3} of a
     * face-down cast, which is a cast of its own, its permission judged by other characteristics (CR 702.37c).
     */
    public List<HandAlternativeCost> graveyardAlternativeCosts(GameData gameData, UUID playerId, Card card,
                                                               Integer xValue) {
        return handAlternativeCosts(gameData, playerId, card, xValue, Zone.GRAVEYARD).stream()
                .filter(cost -> !cost.castsWithWarp())
                .filter(cost -> !cost.isPrinted() || card.getMorphCost() == null)
                .toList();
    }

    /**
     * The alternative costs {@code playerId} may pay rather than {@code card}'s mana cost through the spell's mana
     * payment as they cast it from {@code sourceZone} (CR 118.9): the life a "next spell" permission of theirs lets them
     * pay, then each permanent's "rather than pay the mana cost" ({@link #permanentAlternativeCosts}). A cast an effect
     * makes while it resolves, paying its mana cost, offers these. Whether one can be paid is the caster's to check.
     */
    public List<HandAlternativeCost> manaPaymentAlternativeCosts(GameData gameData, UUID playerId, Card card,
                                                                 Zone sourceZone) {
        List<HandAlternativeCost> costs = new ArrayList<>();
        if (gameData.hasNextSpellPayLifeEqualToManaValue(playerId)) {
            costs.add(HandAlternativeCost.nextSpellLife(
                    new AlternateHandCast(List.of(new PayLifeCost(gameData.manaValueOf(card)))),
                    new PayLifeEqualToSpellManaValueCost()));
        }
        costs.addAll(permanentAlternativeCosts(gameData, playerId, card, sourceZone));
        return List.copyOf(costs);
    }

    /**
     * The collect evidence a permanent {@code playerId} controls lets them do rather than pay {@code card}'s mana cost
     * ({@link AlternativeCostForSpellsEffect#collectEvidence}, CR 118.9).
     */
    public Optional<CollectEvidenceCost> findCollectEvidenceAlternativeCost(GameData gameData, UUID playerId,
                                                                            Card card) {
        if (card == null) {
            return Optional.empty();
        }
        for (var active : staticAbilities().controlledBy(gameData, playerId, AlternativeCostForSpellsEffect.class)) {
            if (active.effect().nonManaCost() instanceof CollectEvidenceCost collectEvidence
                    && predicateEvaluationService.matchesCardPredicate(card, active.effect().filter(), null, gameData,
                            playerId)) {
                return Optional.of(collectEvidence);
            }
        }
        return Optional.empty();
    }

    /**
     * The "rather than pay the mana cost" each permanent {@code playerId} controls offers {@code card} cast from
     * {@code sourceZone}, one per permanent (CR 118.9): a nonzero mana cost (Jodah, Fist of Suns, Kentaro's {X}, a
     * warp cost such as Tannuk's), life equal to its mana value (Demon of Fate's Design) or energy (Nissa, Worldsoul Speaker), while the
     * permanent's restrictions (its controller's turn, once each turn, a mana value cap) allow it. A zero cost isn't
     * one: it is a free cast, which applies by itself. Whether it can be paid is the caster's to check.
     */
    private List<HandAlternativeCost> permanentAlternativeCosts(GameData gameData, UUID playerId, Card card,
                                                                Zone sourceZone) {
        List<HandAlternativeCost> costs = new ArrayList<>();
        int manaValue = gameData.manaValueOf(card);
        for (var active : staticAbilities().controlledBy(gameData, playerId, AlternativeCostForSpellsEffect.class)) {
            AlternativeCostForSpellsEffect grant = active.effect();
            Permanent source = active.permanent();
            if (source == null
                    || !alternativeCostReaches(gameData, playerId, card, sourceZone, grant)
                    || (grant.controllerTurnOnly() && !playerId.equals(gameData.activePlayerId))
                    || (grant.oncePerTurn() && gameData.turnRecords.freeCastPermissionsUsed.contains(source.getId()))
                    || !permanentAlternativeCostCapAllows(gameData, playerId, source, card, grant)
                    || !predicateEvaluationService.matchesCardPredicate(card, grant.filter(), null, gameData,
                            playerId)) {
                continue;
            }
            if (grant.nonManaCost() instanceof AlternativeSpellCost spellCost) {
                AlternateHandCast cast = spellCost.kind() == AlternativeSpellCost.Kind.PAY_LIFE_EQUAL_TO_SPELL_MANA_VALUE
                        ? new AlternateHandCast(List.of(new PayLifeCost(manaValue)))
                        : new AlternateHandCast(List.of());
                costs.add(HandAlternativeCost.byPermanent(source.getId(), cast, spellCost, grant.castsWithWarp()));
            } else if (grant.nonManaCost() == null
                    && new ManaCost(grant.manaCostFor(manaValue)).getManaValue() > 0) {
                costs.add(HandAlternativeCost.byPermanent(source.getId(),
                        new AlternateHandCast(grant.manaCostFor(manaValue)), null,
                        grant.castsWithWarp()));
            }
        }
        return costs;
    }

    /**
     * Whether {@code grant} offers its alternative cost to {@code card} cast by {@code playerId} from
     * {@code sourceZone}: "from your hand" and "from [zones]" mean the caster's own (CR 400.3), not an opponent's hand
     * (Sen Triplets) or library (Xanathar) they may cast from.
     */
    public boolean alternativeCostReaches(GameData gameData, UUID playerId, Card card, Zone sourceZone,
                                          AlternativeCostForSpellsEffect grant) {
        if (!grant.fromHandOnly() && grant.allowedZones() == null) {
            return true;
        }
        return (!grant.fromHandOnly() || sourceZone == Zone.HAND)
                && (grant.allowedZones() == null || grant.allowedZones().contains(sourceZone))
                && castsFromOwnZone(gameData, playerId, card, sourceZone);
    }

    /** Whether {@code playerId} casts {@code card} from {@code sourceZone}, their own hand ("from your hand"). */
    private boolean castsFromOwnHand(GameData gameData, UUID playerId, Card card, Zone sourceZone) {
        return sourceZone == Zone.HAND && castsFromOwnZone(gameData, playerId, card, sourceZone);
    }

    /**
     * Whether {@code card}, cast by {@code playerId} from {@code sourceZone}, comes from that player's own hand,
     * library or graveyard: the player whose zone holds it, or, once the cast has taken it from there, the one its
     * source names. A card in another zone counts as the player's own.
     */
    private boolean castsFromOwnZone(GameData gameData, UUID playerId, Card card, Zone sourceZone) {
        UUID ownerId = gameQueryService.zoneOwnerOf(gameData, card, sourceZone);
        if (ownerId == null) {
            ownerId = switch (gameData.castSourceOf(playerId)) {
                case CastSource.AnotherPlayersHand hand -> hand.ownerId();
                case CastSource.Hand hand -> hand.ownerId();
                case CastSource.LibraryTop top -> top.libraryOwnerId();
                case CastSource.Library library -> library.ownerId();
                default -> null;
            };
        }
        return ownerId == null || ownerId.equals(playerId);
    }

    /** Whether {@code card}'s mana value is within {@code grant}'s cap, set by {@code source}'s counters or an amount. */
    private boolean permanentAlternativeCostCapAllows(GameData gameData, UUID playerId, Permanent source, Card card,
                                                      AlternativeCostForSpellsEffect grant) {
        if (grant.manaValueCapAmount() != null) {
            return gameData.manaValueOf(card) <= amountEvaluationService.evaluate(gameData,
                    grant.manaValueCapAmount(), new AmountContext(playerId, source, null, 0, 0));
        }
        return grant.manaValueCapCounter() == null
                || gameData.manaValueOf(card) <= source.getCounterCount(grant.manaValueCapCounter());
    }

    /**
     * The web-slinging a permanent {@code playerId} controls gives {@code card}
     * ({@link AlternativeCostForSpellsEffect#webSlinging}), as the alternative cost it is (CR 702.188a): the grant's
     * mana and the return of a permanent its caster controls that the grant's return cost accepts.
     */
    public Optional<AlternateHandCast> findGrantedWebSlingingAlternateCast(GameData gameData, UUID playerId,
                                                                           Card card) {
        if (card == null) {
            return Optional.empty();
        }
        for (var active : staticAbilities().controlledBy(gameData, playerId, AlternativeCostForSpellsEffect.class)) {
            AlternativeCostForSpellsEffect grant = active.effect();
            if (grant.grantsWebSlinging()
                    && grant.nonManaCost() instanceof ReturnPermanentToHandCost returnCost
                    && predicateEvaluationService.matchesCardPredicate(card, grant.filter(), null, gameData,
                            playerId)) {
                return Optional.of(new AlternateHandCast(grant.manaCost(), List.of(returnCost)));
            }
        }
        return Optional.empty();
    }

    /**
     * The discard a permanent lets {@code playerId} make rather than pay {@code card}'s mana cost
     * ({@link AlternativeCostForSpellsEffect#discardCard}; an opponent's only when it applies to every player), as the
     * alternative cost it is (CR 118.9): one card from hand, judged against the colors {@code card} has now when it
     * must share a color with the spell. None for a colorless spell then, which shares a color with no card
     * (CR 105.2c).
     */
    public Optional<AlternateHandCast> findGrantedDiscardAlternateCast(GameData gameData, UUID playerId, Card card) {
        if (card == null) {
            return Optional.empty();
        }
        for (var active : staticAbilities().all(gameData, AlternativeCostForSpellsEffect.class)) {
            AlternativeCostForSpellsEffect grant = active.effect();
            if (!(grant.nonManaCost() instanceof DiscardCardTypeCost discard)
                    || !(grant.appliesToAllPlayers() || playerId.equals(active.controllerId()))
                    || !predicateEvaluationService.matchesCardPredicate(card, grant.filter(), null, gameData,
                            playerId)) {
                continue;
            }
            Set<CardColor> spellColors = gameQueryService.getEffectiveCardColors(gameData, card);
            if (discard.predicate() instanceof CardSharesColorWithSpellPredicate && spellColors.isEmpty()) {
                continue;
            }
            return Optional.of(new AlternateHandCast(List.of(new DiscardCardTypeCost(
                    PredicateEvaluationService.bindSpellColors(discard.predicate(), spellColors),
                    discard.label(), discard.count()))));
        }
        return Optional.empty();
    }

    /** The evoke a permanent of {@code playerId}'s grants {@code card} cast from {@code sourceZone}. */
    private Optional<AlternateHandCast> findGrantedEvokeAlternateCast(GameData gameData, UUID playerId, Card card,
                                                                      Zone sourceZone) {
        if (card.isToken()) {
            return Optional.empty();
        }
        for (var active : staticAbilities().controlledBy(gameData, playerId, EvokeGrantingEffect.class)) {
            EvokeGrantingEffect grant = active.effect();
            if ((!grant.fromHandOnly() || castsFromOwnHand(gameData, playerId, card, sourceZone))
                    && predicateEvaluationService.matchesCardPredicate(
                    card, grant.evokeGrantFilter(), null, gameData, playerId)) {
                return Optional.of(new AlternateHandCast(grant.evokeCost()));
            }
        }
        return Optional.empty();
    }

    /**
     * The costs of the miracle abilities that permanents {@code playerId} controls give {@code card}, each distinct one
     * once: every instance of an ability functions on its own (CR 113.2c). The card's own miracle isn't among them.
     */
    public List<MiracleCost> grantedMiracleCosts(GameData gameData, UUID playerId, Card card) {
        if (card == null || card.isToken()) {
            return List.of();
        }
        return staticAbilities().controlledBy(gameData, playerId, MiracleGrantingEffect.class).stream()
                .map(StaticAbilitiesInForce.InForce::effect)
                .filter(grant -> predicateEvaluationService.matchesCardPredicate(
                        card, grant.miracleGrantFilter(), null, gameData, playerId))
                .map(grant -> grant.miracleCostFor(gameData, card))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    public boolean hasSpellCastingAbilityGrant(GameData gameData, UUID playerId, Card card, Keyword ability) {
        return hasSpellCastingAbilityGrant(gameData, playerId, card, ability, Zone.HAND);
    }

    public boolean hasSpellCastingAbilityGrant(GameData gameData, UUID playerId, Card card,
                                                Keyword ability, Zone sourceZone) {
        if (card != null && gameData.perpetualCardSpellCastingAbilityGrants
                .getOrDefault(card.getId(), List.of()).stream()
                .anyMatch(grant -> grant.grantedAbility() == ability
                        && grant.appliesToSourceZone(sourceZone)
                        && predicateEvaluationService.matchesCardPredicate(card, grant.filter(), null,
                        gameData, playerId))) {
            return true;
        }
        if (ability == Keyword.CONVOKE && gameData.hasNextSpellConvokeGrant(playerId)) {
            return true;
        }
        return spellCastingAbilityGrants(gameData, playerId, card, ability, sourceZone).findAny().isPresent();
    }

    public List<Integer> getSpellCastingAbilityGrantValues(GameData gameData, UUID playerId,
                                                            Card card, Keyword ability) {
        return getSpellCastingAbilityGrantValues(gameData, playerId, card, ability, Zone.HAND);
    }

    public List<Integer> getSpellCastingAbilityGrantValues(GameData gameData, UUID playerId,
                                                            Card card, Keyword ability,
                                                            Zone sourceZone) {
        List<Integer> values = new ArrayList<>();
        if (card != null) {
            gameData.perpetualCardSpellCastingAbilityGrants
                    .getOrDefault(card.getId(), List.of()).stream()
                    .filter(grant -> grant.grantedAbility() == ability
                            && grant.appliesToSourceZone(sourceZone)
                            && predicateEvaluationService.matchesCardPredicate(card, grant.filter(), null,
                            gameData, playerId))
                    .map(SpellCastingAbilityGrantingEffect::abilityValue)
                    .forEach(values::add);
        }
        spellCastingAbilityGrants(gameData, playerId, card, ability, sourceZone)
                .map(SpellCastingAbilityGrantingEffect::abilityValue)
                .forEach(values::add);
        return values;
    }

    /**
     * The grants of {@code ability} static abilities in force make to {@code card} cast by {@code playerId} from
     * {@code sourceZone}.
     */
    private Stream<SpellCastingAbilityGrantingEffect> spellCastingAbilityGrants(
            GameData gameData, UUID playerId, Card card, Keyword ability, Zone sourceZone) {
        return staticAbilities().all(gameData, SpellCastingAbilityGrantingEffect.class).stream()
                .filter(active -> {
                    SpellCastingAbilityGrantingEffect grant = active.effect();
                    return (grant.appliesToAllPlayers() || Objects.equals(active.controllerId(), playerId))
                            && grant.grantedAbility() == ability
                            && grant.appliesToSourceZone(sourceZone)
                            && predicateEvaluationService.matchesCardPredicate(card, grant.filter(), null, gameData,
                            playerId)
                            && (!grant.appliesOnlyToFirstMatchingSpellEachTurn()
                            || gameData.getCastsThisTurn(playerId).stream().noneMatch(previousCast ->
                            predicateEvaluationService.matchesCast(previousCast, grant.filter(),
                                    active.card() == null ? null : active.card().getId(), gameData)));
                })
                .map(StaticAbilitiesInForce.InForce::effect);
    }
}
