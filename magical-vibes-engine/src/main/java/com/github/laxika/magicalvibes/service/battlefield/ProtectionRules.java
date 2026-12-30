package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantProtectionFromChosenCardTypeToControllerAndOwnCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerHasProtectionEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromChosenPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromPermanentsMatchingEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromPlayersEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionGrantingEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * What a permanent or player has protection from (CR 702.16a), and whether that covers a given source.
 */
@Component
@RequiredArgsConstructor
public class ProtectionRules {

    private final GameQueryService gameQueryService;
    private final LayerSystemService layerSystemService;
    private final PredicateEvaluationService predicateEvaluationService;

    private StaticAbilitiesInForce staticAbilities() {
        return gameQueryService.staticAbilitiesInForce();
    }

    /**
     * Returns {@code true} if the target permanent has protection from the source's controller: a granted
     * "protection from [player]" ability that survives the layered pass (CR 613.7), or its own "protection from the
     * chosen player" ability.
     */
    public boolean hasProtectionFromOpponents(GameData gameData, Permanent target, UUID sourceControllerId) {
        if (target == null || sourceControllerId == null) return false;
        if (protections(gameData, target).stream()
                .anyMatch(protection -> protection.protectionFromPlayers().contains(sourceControllerId))) {
            return true;
        }
        return target.getChosenPlayerIds().contains(sourceControllerId)
                && staticAbilities().has(gameData, target, ProtectionFromChosenPlayerEffect.class)
                && !hasLostPrintedProtection(gameData, target);
    }

    /**
     * Whether the target has protection from colorless: its own printed protection while it keeps it, or one granted
     * to it that the layers left it.
     */
    private boolean hasProtectionFromColorless(GameData gameData, Permanent target) {
        return protections(gameData, target).stream().anyMatch(ProtectionGrantingEffect::protectionFromColorless);
    }

    /**
     * Returns {@code true} if the target permanent has protection from the given color.
     * Checks the permanent's own {@link ProtectionGrantingEffect}, static bonuses from
     * other permanents, and temporary protection grants.
     */
    public boolean hasProtectionFrom(GameData gameData, Permanent target, CardColor sourceColor) {
        if (target == null) {
            return false;
        }
        GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, target);
        if (sourceColor == null) {
            return hasProtectionFromColorless(gameData, target);
        }
        if (bonus == GameQueryService.StaticBonus.NONE && !target.isFaceDown()) {
            // No continuous effect touched the permanent: its own printed protection stands (a face-down one has
            // none, CR 708.2a).
            for (ProtectionGrantingEffect protection : ownProtections(gameData, target)) {
                if (protectionColors(gameData, protection, target).contains(sourceColor)) {
                    return true;
                }
            }
        }
        // Layered layer-6 protection state: own printed protection (removable by a
        // later-timestamp "loses all abilities") plus protection grants.
        if (!bonus.removedProtectionColors().contains(sourceColor)
                && bonus.protectionColors().contains(sourceColor)) {
            return true;
        }
        // Protection granted by another permanent's static effect (e.g. Favor of the Mighty
        // via GrantEffectEffect(ProtectionFromColorsEffect, ...)).
        if (!bonus.removedProtectionColors().contains(sourceColor)) {
            for (ProtectionGrantingEffect protection : grantedProtections(gameData, target)) {
                if (protectionColors(gameData, protection, target).contains(sourceColor)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The colours a "protection from [colours]" ability protects from (CR 702.16a), judged for {@code holder}, the
     * permanent whose ability it is (the creature itself, or the Aura or Equipment that gives it): the fixed colours,
     * the colour chosen for the holder, each colour among the permanents its controller controls as they are now
     * (layer 5, CR 613.1e), or each colour outside its controller's commanders' colour identity (CR 903.4). Every rules
     * reader of colour protection asks this, never {@link ProtectionGrantingEffect#protectionFromColors()} alone.
     */
    public Set<CardColor> protectionColors(GameData gameData, ProtectionGrantingEffect protection, Permanent holder) {
        UUID controllerId = gameData == null || holder == null ? null : gameQueryService.findPermanentController(gameData, holder.getId());
        return protectionColors(gameData, protection, holder, controllerId,
                permanent -> LayerSystemService.activeStateFor(permanent.getId()) != null
                        ? gameQueryService.colorsForStaticEvaluation(gameData, permanent)
                        : gameQueryService.getEffectiveColors(gameData, permanent));
    }

    /**
     * {@link #protectionColors(GameData, ProtectionGrantingEffect, Permanent)} for a static handler or a
     * recursion-safe read: the colours of other permanents are read without re-entering the static-bonus assembly
     * ({@link GameQueryService#colorsForStaticEvaluation}), and {@code controllerId} is the ability's controller as the caller knows it.
     * With no game, a set that reads the board names no colour.
     */
    public Set<CardColor> protectionColorsForStaticEvaluation(GameData gameData, ProtectionGrantingEffect protection,
                                                              Permanent holder, UUID controllerId) {
        return protectionColors(gameData, protection, holder, controllerId, p -> gameQueryService.colorsForStaticEvaluation(gameData, p));
    }

    private Set<CardColor> protectionColors(GameData gameData, ProtectionGrantingEffect protection, Permanent holder,
                                            UUID controllerId, Function<Permanent, Set<CardColor>> colorsOf) {
        if (!(protection instanceof ProtectionFromColorsEffect colors)) {
            return protection.protectionFromColors();
        }
        return switch (colors.colorSet()) {
            case FIXED -> colors.colors();
            case CHOSEN -> holder == null || holder.getChosenColor() == null
                    ? Set.of() : Set.of(holder.getChosenColor());
            case AMONG_PERMANENTS_YOU_CONTROL -> {
                Set<CardColor> among = EnumSet.noneOf(CardColor.class);
                List<Permanent> battlefield = gameData == null || controllerId == null
                        ? null : gameData.playerBattlefields.get(controllerId);
                if (battlefield != null) {
                    for (Permanent permanent : battlefield) {
                        among.addAll(colorsOf.apply(permanent));
                    }
                }
                yield among;
            }
            case OUTSIDE_COMMANDER_IDENTITY -> colorsOutsideCommanderIdentity(gameData, controllerId);
            case OF_TARGET -> Set.of();
        };
    }

    /**
     * Each colour not in the colour identity of {@code playerId}'s commanders, combined (CR 903.4): the designated
     * commanders, the cards in the command zone and the commanders on the battlefield they own. None when the player
     * has no commander (Commander's Plate ruling, 2020-11-10).
     */
    private static Set<CardColor> colorsOutsideCommanderIdentity(GameData gameData, UUID playerId) {
        if (gameData == null || playerId == null) {
            return Set.of();
        }
        List<Card> designatedCommanders = gameData.playerCommanders.getOrDefault(playerId, List.of());
        if (designatedCommanders.isEmpty()) {
            return Set.of();
        }
        Set<CardColor> identity = EnumSet.noneOf(CardColor.class);
        designatedCommanders.forEach(card -> identity.addAll(gameData.colorIdentityOf(card)));
        for (Card card : gameData.playerCommandZones.getOrDefault(playerId, List.of())) {
            identity.addAll(gameData.colorIdentityOf(card));
        }
        gameData.playerBattlefields.forEach((controllerId, battlefield) -> {
            for (Permanent permanent : battlefield) {
                if (!permanent.isCommander()) continue;
                UUID ownerId = permanent.getOriginalCard().getOwnerId();
                if (playerId.equals(ownerId) || (ownerId == null && playerId.equals(controllerId))) {
                    identity.addAll(gameData.colorIdentityOf(permanent.getOriginalCard()));
                }
            }
        });
        Set<CardColor> outside = EnumSet.allOf(CardColor.class);
        outside.removeAll(identity);
        return outside;
    }

    /**
     * Returns {@code true} if the target permanent has protection from any of the source
     * permanent's card types as it is now (CR 702.16a): with those effects gave it, without those it lost.
     */
    public boolean hasProtectionFromSourceCardTypes(GameData gameData, Permanent target, Permanent source) {
        if (target == null) {
            return false;
        }
        Set<CardColor> sourceColors = gameQueryService.getEffectiveColors(gameData, source);
        if (hasProtectionFromEnemyColoredMulticolored(gameData, target, sourceColors)
                || hasProtectionFromMulticolored(gameData, target, sourceColors)
                || hasProtectionFromMonocolored(gameData, target, sourceColors)) {
            return true;
        }
        Set<CardType> protectedTypes = EnumSet.noneOf(CardType.class);
        for (ProtectionGrantingEffect protection : protections(gameData, target)) {
            // Protection from everything (Progenitus): every source has a card type, so this is
            // the shared gate that stops all damage/combat/targeting/enchant from any source.
            if (protection.protectsFromEverything()) return true;
            protectedTypes.addAll(protection.protectionFromCardTypes());
        }
        if (protectedTypes.isEmpty()) return false;
        if (protectedTypes.contains(CardType.ARTIFACT) && gameQueryService.isArtifact(gameData, source)) return true;
        if (protectedTypes.contains(CardType.CREATURE) && gameQueryService.isCreature(gameData, source)) return true;
        return protectedTypes.stream().anyMatch(type -> gameQueryService.hasEffectiveCardType(gameData, source, type));
    }

    /**
     * Card-source overload: the target's printed protection and the protection the layered state grants it. A card that
     * is a permanent now (the source of an ability) is judged as that permanent.
     */
    public boolean hasProtectionFromSourceCardTypes(GameData gameData, Permanent target, Card sourceCard) {
        return hasProtectionFromSourceCardTypes(gameData, target, sourceCard,
                sourceCard == null ? null : sourceCard.getOwnerId());
    }

    private boolean hasProtectionFromSourceCardTypes(GameData gameData, Permanent target, Card sourceCard,
                                                     UUID sourceControllerId) {
        if (target == null) {
            return false;
        }
        Permanent sourcePermanent = sourceCard == null ? null : gameQueryService.findPermanentByCardId(gameData, sourceCard.getId());
        if (sourcePermanent != null) {
            return hasProtectionFromSourceCardTypes(gameData, target, sourcePermanent)
                    || hasProtectionFromMatchingPermanent(gameData, target, sourcePermanent,
                    gameQueryService.findPermanentController(gameData, sourcePermanent.getId()));
        }
        if (hasProtectionFromEnemyColoredMulticolored(gameData, target, sourceCard)
                || hasProtectionFromMulticolored(gameData, target, sourceCard)
                || hasProtectionFromMonocolored(gameData, target, sourceCard)) {
            return true;
        }
        if (hasProtectionFromMatchingSource(gameData, target, sourceCard, sourceControllerId)) {
            return true;
        }
        Set<CardType> sourceTypes = gameQueryService.cardTypesOfSource(gameData, sourceCard);
        return protections(gameData, target).stream()
                .anyMatch(protection -> protection.protectsFromEverything()
                        || protection.protectionFromCardTypes().stream().anyMatch(sourceTypes::contains));
    }

    public boolean hasProtectionFromMulticolored(GameData gameData, Permanent target, Card sourceCard) {
        if (target == null) {
            return false;
        }
        if (sourceCard == null || gameQueryService.getEffectiveCardColors(gameData, sourceCard).size() < 2) {
            return false;
        }
        return protections(gameData, target).stream()
                .anyMatch(ProtectionGrantingEffect::protectionFromMulticolored);
    }

    public boolean hasProtectionFromEnemyColoredMulticolored(GameData gameData, Permanent target,
                                                              Card sourceCard) {
        if (target == null) {
            return false;
        }
        if (sourceCard == null
                || !isEnemyColoredMulticolored(gameQueryService.getEffectiveCardColors(gameData, sourceCard))) {
            return false;
        }
        return protections(gameData, target).stream()
                .anyMatch(ProtectionGrantingEffect::protectionFromEnemyColoredMulticolored);
    }

    public boolean hasProtectionFromMonocolored(GameData gameData, Permanent target, Card sourceCard) {
        if (target == null) {
            return false;
        }
        if (sourceCard == null || gameQueryService.getEffectiveCardColors(gameData, sourceCard).size() != 1) {
            return false;
        }
        return protections(gameData, target).stream()
                .anyMatch(ProtectionGrantingEffect::protectionFromMonocolored);
    }

    private boolean hasProtectionFromMulticolored(GameData gameData, Permanent target,
                                                   Set<CardColor> sourceColors) {
        return sourceColors.size() >= 2
                && (protections(gameData, target).stream()
                .anyMatch(ProtectionGrantingEffect::protectionFromMulticolored));
    }

    private boolean hasProtectionFromEnemyColoredMulticolored(GameData gameData, Permanent target,
                                                               Set<CardColor> sourceColors) {
        return isEnemyColoredMulticolored(sourceColors)
                && (protections(gameData, target).stream()
                .anyMatch(ProtectionGrantingEffect::protectionFromEnemyColoredMulticolored));
    }

    private boolean hasProtectionFromMonocolored(GameData gameData, Permanent target,
                                                  Set<CardColor> sourceColors) {
        return sourceColors.size() == 1
                && (protections(gameData, target).stream()
                .anyMatch(ProtectionGrantingEffect::protectionFromMonocolored));
    }

    /**
     * The protection abilities {@code target} has: its own, which stop applying while it has lost its printed abilities
     * (Turn to Frog on Enemy of the Guildpact) or its protection (Shay Cormac), and those granted to it.
     */
    private List<ProtectionGrantingEffect> protections(GameData gameData, Permanent target) {
        return Stream.concat(ownProtections(gameData, target).stream(), grantedProtections(gameData, target).stream())
                .toList();
    }

    private List<ProtectionGrantingEffect> grantedProtections(GameData gameData, Permanent target) {
        return staticAbilities().grantedTo(gameData, target, ProtectionGrantingEffect.class);
    }

    private List<ProtectionGrantingEffect> ownProtections(GameData gameData, Permanent target) {
        if (hasLostPrintedProtection(gameData, target)) {
            return List.of();
        }
        // Protection an Aura or Equipment gives its host ("enchanted creature has protection from multicolored") is
        // the host's, read from the computed bonus; the attachment itself doesn't have it.
        return staticAbilities().ownOf(gameData, target, gameQueryService.findPermanentController(gameData, target.getId()),
                        ProtectionGrantingEffect.class).stream()
                .filter(protection -> protection.protectionSubject() == null
                        || protection.protectionSubject() instanceof PermanentSubject.Source)
                .toList();
    }

    private boolean isEnemyColoredMulticolored(Set<CardColor> colors) {
        if (colors == null || colors.size() != 2) {
            return false;
        }
        return (colors.contains(CardColor.WHITE) && colors.contains(CardColor.BLACK))
                || (colors.contains(CardColor.BLUE) && colors.contains(CardColor.RED))
                || (colors.contains(CardColor.BLACK) && colors.contains(CardColor.GREEN))
                || (colors.contains(CardColor.RED) && colors.contains(CardColor.WHITE))
                || (colors.contains(CardColor.GREEN) && colors.contains(CardColor.BLUE));
    }

    /**
     * Returns {@code true} if the target permanent has protection from any of the source
     * permanent's subtypes as the layers leave them, every creature type for a changeling whose types nothing
     * replaced or removed.
     */
    public boolean hasProtectionFromSourceSubtypes(GameData gameData, Permanent target, Permanent source) {
        if (target == null) {
            return false;
        }
        Set<CardSubtype> protectedSubtypes = EnumSet.noneOf(CardSubtype.class);
        Set<CardSubtype> creatureOnlySubtypes = EnumSet.noneOf(CardSubtype.class);
        for (ProtectionGrantingEffect effect : protections(gameData, target)) {
            collectProtectedSubtypes(effect, protectedSubtypes, creatureOnlySubtypes);
        }
        if (!creatureOnlySubtypes.isEmpty() && gameQueryService.isCreature(gameData, source)) {
            protectedSubtypes.addAll(creatureOnlySubtypes);
        }
        if (protectedSubtypes.isEmpty()) return false;
        // CR 708.2a: a face-down permanent has no printed subtypes, only those its face-down effect lists and those
        // effects give it, which the layered subtypes are.
        for (CardSubtype subtype : gameQueryService.getEffectiveSubtypes(gameData, source)) {
            if (protectedSubtypes.contains(subtype)) return true;
        }
        return false;
    }

    /**
     * Returns {@code true} if the target permanent has protection from any of the source card's
     * subtypes. Used for sources with no battlefield permanent (a dead Zombie's death trigger, a spell
     * on the stack). Unlike the card-only overload, this also sees subtype protection granted by
     * another permanent's static effect (e.g. Diregraf Escort's pair grant). A card that is a permanent now is judged
     * as that permanent.
     */
    public boolean hasProtectionFromSourceSubtypes(GameData gameData, Permanent target, Card sourceCard) {
        if (target == null) {
            return false;
        }
        Permanent sourcePermanent = sourceCard == null ? null : gameQueryService.findPermanentByCardId(gameData, sourceCard.getId());
        if (sourcePermanent != null) {
            return hasProtectionFromSourceSubtypes(gameData, target, sourcePermanent);
        }
        Set<CardSubtype> protectedSubtypes = EnumSet.noneOf(CardSubtype.class);
        Set<CardSubtype> creatureOnlySubtypes = EnumSet.noneOf(CardSubtype.class);
        for (ProtectionGrantingEffect effect : protections(gameData, target)) {
            collectProtectedSubtypes(effect, protectedSubtypes, creatureOnlySubtypes);
        }
        if (!creatureOnlySubtypes.isEmpty()
                && gameQueryService.cardTypesOfSource(gameData, sourceCard).contains(CardType.CREATURE)) {
            protectedSubtypes.addAll(creatureOnlySubtypes);
        }
        if (protectedSubtypes.isEmpty()) return false;
        return !Collections.disjoint(protectedSubtypes, gameQueryService.getCardSubtypes(sourceCard, gameData, sourceCard.getOwnerId()));
    }

    /**
     * Splits one effect's subtype protection into the unconditional set and the
     * "…creatures only" set, so a "protection from [type] creatures" grant (Riders of Gavony)
     * does not also stop a noncreature source that merely carries the type.
     */
    private void collectProtectedSubtypes(ProtectionGrantingEffect protection, Set<CardSubtype> unconditional,
                                          Set<CardSubtype> creatureSourcesOnly) {
        if (protection.subtypeProtectionRequiresCreatureSource()) {
            creatureSourcesOnly.addAll(protection.protectionFromSubtypes());
        } else {
            unconditional.addAll(protection.protectionFromSubtypes());
        }
    }

    /**
     * Returns {@code true} if the target permanent has protection from a mana-value threshold
     * and the source's mana value meets it (e.g. Mistmeadow Skulk or Reaver Titan).
     */
    private boolean hasProtectionFromSourceManaValue(GameData gameData, Permanent target, Card sourceCard) {
        if (target == null || sourceCard == null) {
            return false;
        }
        int sourceManaValue = gameQueryService.spellAwareManaValue(gameData, sourceCard);
        Integer chosenNumber = target.getChosenNumber();
        var chosenParity = target.getChosenManaValueParity();
        return hasProtectionFromSourceManaValue(
                protections(gameData, target), sourceManaValue, chosenNumber, chosenParity);
    }

    private boolean hasProtectionFromSourceManaValue(List<ProtectionGrantingEffect> effects, int sourceManaValue,
                                                      Integer chosenNumber, ManaValueParity chosenParity) {
        for (CardEffect effect : effects) {
            if (effect instanceof ProtectionGrantingEffect protection) {
                ManaValueParity parity = protection.protectionFromFixedManaValueParity() != null
                        ? protection.protectionFromFixedManaValueParity() : chosenParity;
                if (protection.protectionFromManaValueParity()
                        && parity != null
                        && parity.matches(sourceManaValue)) {
                    return true;
                }
                if (protection.protectionFromManaValueAtLeast().isPresent()
                        && sourceManaValue >= protection.protectionFromManaValueAtLeast().getAsInt()) {
                    return true;
                }
                if (protection.protectionFromManaValueAtMost().isPresent()
                        && sourceManaValue <= protection.protectionFromManaValueAtMost().getAsInt()) {
                    return true;
                }
                Integer number = protection.protectionFromManaValuesOtherThanFixed() != null
                        ? protection.protectionFromManaValuesOtherThanFixed() : chosenNumber;
                if (number != null && protection.protectionFromManaValuesOtherThanChosen().contains(number)
                        && sourceManaValue != number) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns {@code true} if the target permanent has protection from the source permanent,
     * checking color-based, card-type-based, subtype-based, and matching-permanent protection.
     */
    public boolean hasProtectionFromSource(GameData gameData, Permanent target, Permanent source) {
        return hasProtectionFromSource(gameData, target, source, gameQueryService.getEffectiveColors(gameData, source));
    }

    /**
     * Whether {@code target} has protection from {@code aura} apart from the protection the permanents
     * {@code exemptGrantorIds} give it, whose text says it doesn't remove the Aura (CR 702.16n).
     */
    public boolean hasProtectionFromAuraIgnoringGrantsOf(GameData gameData, Permanent target, Permanent aura,
                                                         Set<UUID> exemptGrantorIds) {
        Set<CardColor> sourceColors = gameQueryService.getEffectiveColors(gameData, aura);
        LayerSystemService.Pass pass = layerSystemService.beginPassWithoutProtectionFrom(gameData, exemptGrantorIds);
        try {
            return hasProtectionFromSource(gameData, target, aura, sourceColors);
        } finally {
            layerSystemService.endPass(pass);
        }
    }

    /**
     * Variant taking the source's precomputed effective colors, for sweeps that already
     * snapshotted them (see {@code BlockLegalityContext} in {@code service.combat.block}).
     */
    public boolean hasProtectionFromSource(GameData gameData, Permanent target, Permanent source,
                                           Set<CardColor> sourceColors) {
        return hasProtectionFromSource(gameData, target, source, sourceColors, null);
    }

    /**
     * As {@link #hasProtectionFromSource(GameData, Permanent, Permanent, Set)}, for a source that may have left the
     * battlefield, judged as it last existed there: its controller is {@code lastControllerId} then.
     */
    public boolean hasProtectionFromSource(GameData gameData, Permanent target, Permanent source,
                                           Set<CardColor> sourceColors, UUID lastControllerId) {
        return target != null && gameQueryService.withQueryScope(gameData, () -> hasProtectionFromSourceInScope(
                gameData, target, source, sourceColors, lastControllerId));
    }

    private boolean hasProtectionFromSourceInScope(GameData gameData, Permanent target, Permanent source,
                                                   Set<CardColor> sourceColors, UUID lastControllerId) {
        UUID currentControllerId = gameQueryService.findPermanentController(gameData, source.getId());
        UUID sourceControllerId = currentControllerId != null ? currentControllerId : lastControllerId;
        if (hasProtectionFromOpponents(gameData, target, sourceControllerId)) {
            return true;
        }
        // Layer-5 aware: protection applies if the source has ANY protected color.
        for (CardColor sourceColor : sourceColors) {
            if (hasProtectionFrom(gameData, target, sourceColor)) {
                return true;
            }
        }
        return (sourceColors.isEmpty() && hasProtectionFromColorless(gameData, target))
                || hasProtectionFromEnemyColoredMulticolored(gameData, target, sourceColors)
                || hasProtectionFromMonocolored(gameData, target, sourceColors)
                || hasProtectionFromSourceCardTypes(gameData, target, source)
                || hasProtectionFromSourceSubtypes(gameData, target, source)
                || hasProtectionFromModifiedCreatures(gameData, target, source)
                || hasProtectionFromSourceManaValue(gameData, target, source.getCard())
                || hasProtectionFromMatchingPermanent(gameData, target, source, sourceControllerId);
    }

    /**
     * Protection from permanents matching a predicate (Ronom Hulk, Tsabo Tavoc, Harbinger of Spring) against a source
     * on the battlefield, judged as it is now, or one that left it, with the controller it had.
     */
    private boolean hasProtectionFromMatchingPermanent(GameData gameData, Permanent target, Permanent source,
                                                       UUID sourceControllerId) {
        if (source == null) {
            return false;
        }
        FilterContext context = FilterContext.of(gameData)
                .withSourceControllerId(gameQueryService.findPermanentController(gameData, target.getId()));
        return matchingPermanentProtections(gameData, target, sourceControllerId).stream().anyMatch(protection ->
                predicateEvaluationService.matchesPermanentPredicate(source, protection.predicate(), context));
    }

    /**
     * Protection from permanents matching a predicate against a source given as its card: the permanent it is, when it
     * is on the battlefield; otherwise (a spell, the card an ability comes from in a hand or graveyard) the card as it
     * is now, for a quality of card types, subtypes and supertypes only (CR 702.16a,
     * {@link ProtectionFromPermanentsMatchingEffect#offBattlefieldQuality()}).
     */
    private boolean hasProtectionFromMatchingSource(GameData gameData, Permanent target, Card sourceCard,
                                                    UUID sourceControllerId) {
        if (target == null || sourceCard == null) {
            return false;
        }
        Permanent onBattlefield = gameQueryService.findPermanentByCardId(gameData, sourceCard.getId());
        if (onBattlefield != null) {
            return hasProtectionFromMatchingPermanent(gameData, target, onBattlefield,
                    gameQueryService.findPermanentController(gameData, onBattlefield.getId()));
        }
        for (ProtectionFromPermanentsMatchingEffect protection
                : matchingPermanentProtections(gameData, target, sourceControllerId)) {
            CardPredicate quality = protection.offBattlefieldQuality();
            if (quality != null && predicateEvaluationService.matchesCardPredicate(
                    sourceCard, quality, null, gameData, sourceCard.getOwnerId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * The target's protections from permanents matching a predicate: its own, unless it lost them, and those an effect
     * granted it that the layers left it (Spare from Evil, Concerted Effort). One from what its controller's opponents
     * control is left out for a source {@code sourceControllerId} controls when that is nobody or no opponent.
     */
    private List<ProtectionFromPermanentsMatchingEffect> matchingPermanentProtections(GameData gameData,
                                                                                     Permanent target,
                                                                                     UUID sourceControllerId) {
        List<ProtectionFromPermanentsMatchingEffect> protections = hasLostPrintedProtection(gameData, target)
                ? staticAbilities().grantedTo(gameData, target, ProtectionFromPermanentsMatchingEffect.class)
                : staticAbilities().of(gameData, target, ProtectionFromPermanentsMatchingEffect.class);
        return protections.stream()
                .filter(protection -> !protection.opponentsOnly() || sourceControllerId != null
                        && !sourceControllerId.equals(gameQueryService.findPermanentController(gameData, target.getId())))
                .toList();
    }

    private boolean hasProtectionFromModifiedCreatures(GameData gameData, Permanent target, Permanent source) {
        if (!gameQueryService.isCreature(gameData, source) || !hasPowerToughnessOrAbilitiesDifferentFromPrinted(gameData, source)) {
            return false;
        }
        return protections(gameData, target).stream()
                .anyMatch(ProtectionGrantingEffect::protectionFromModifiedCreatures);
    }

    /**
     * Louvaq's definition of a modified creature: its power, toughness, or abilities differ from
     * the printed ones. Counters that change none of those do not count.
     */
    private boolean hasPowerToughnessOrAbilitiesDifferentFromPrinted(GameData gameData, Permanent permanent) {
        Card card = permanent.getCard();
        if (card.getPower() != null && gameQueryService.getEffectivePower(gameData, permanent) != card.getPower()) {
            return true;
        }
        if (card.getToughness() != null && gameQueryService.getEffectiveToughness(gameData, permanent) != card.getToughness()) {
            return true;
        }
        GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
        if (bonus.losesAllAbilities() || gameData.losesAllAbilitiesByEffect(permanent)
                || !bonus.removedKeywords().isEmpty()
                || !bonus.grantedEffects().isEmpty() || !bonus.grantedActivatedAbilities().isEmpty()) {
            return true;
        }
        return !card.getKeywords().containsAll(bonus.keywords());
    }

    /**
     * Damage-path variant of {@link #hasProtectionFromSource(GameData, Permanent, Permanent)}: the
     * source's colours are first passed through {@link GameQueryService#getDamageSourceColors} so a Ghostly Flame
     * effect can make it a colourless source of damage. Non-colour protection is unaffected.
     */
    public boolean hasProtectionFromDamageSource(GameData gameData, Permanent target, Permanent source) {
        return hasProtectionFromSource(gameData, target, source,
                gameQueryService.getDamageSourceColors(gameData, gameQueryService.getEffectiveColors(gameData, source)));
    }

    public boolean hasProtectionFromDamageSource(GameData gameData, Permanent target, Card sourceCard,
                                                 UUID sourceControllerId) {
        if (target == null) {
            return false;
        }
        UUID protectionSourcePlayerId = sourceControllerId != null
                ? sourceControllerId
                : sourceCard.getOwnerId();
        Set<CardColor> sourceColors = gameQueryService.getDamageSourceColors(
                gameData, gameQueryService.getEffectiveCardColors(gameData, sourceCard));
        return hasProtectionFromOpponents(gameData, target, protectionSourcePlayerId)
                || sourceColors.stream().anyMatch(color -> hasProtectionFrom(gameData, target, color))
                || (sourceColors.isEmpty() && hasProtectionFromColorless(gameData, target))
                || hasProtectionFromEnemyColoredMulticolored(gameData, target, sourceColors)
                || hasProtectionFromMonocolored(gameData, target, sourceColors)
                // A spell Ghostly Flame makes a colorless damage source isn't a colored spell for damage.
                || (!sourceColors.isEmpty() && gameQueryService.isSpellOnStack(gameData, sourceCard)
                && hasProtectionFromColoredSpells(gameData, target))
                || hasProtectionFromSourceCardTypes(gameData, target, sourceCard, protectionSourcePlayerId)
                || hasProtectionFromSourceSubtypes(gameData, target, sourceCard)
                || hasProtectionFromSourceManaValue(gameData, target, sourceCard);
    }

    public boolean hasProtectionFromSource(GameData gameData, Permanent target, Card sourceCard,
                                           UUID sourceControllerId) {
        return target != null && gameQueryService.withQueryScope(gameData,
                () -> hasProtectionFromSourceInScope(gameData, target, sourceCard, sourceControllerId));
    }

    private boolean hasProtectionFromSourceInScope(GameData gameData, Permanent target, Card sourceCard,
                                                   UUID sourceControllerId) {
        UUID protectionSourcePlayerId = sourceControllerId != null
                ? sourceControllerId
                : sourceCard.getOwnerId();
        Set<CardColor> sourceColors = gameQueryService.getEffectiveCardColors(gameData, sourceCard);
        return hasProtectionFromOpponents(gameData, target, protectionSourcePlayerId)
                || sourceColors.stream().anyMatch(color -> hasProtectionFrom(gameData, target, color))
                || (sourceColors.isEmpty() && hasProtectionFromColorless(gameData, target))
                || hasProtectionFromEnemyColoredMulticolored(gameData, target, sourceColors)
                || hasProtectionFromMonocolored(gameData, target, sourceColors)
                || hasProtectionFromColoredSpellSource(gameData, target, sourceCard)
                || hasProtectionFromSourceCardTypes(gameData, target, sourceCard, protectionSourcePlayerId)
                || hasProtectionFromSourceSubtypes(gameData, target, sourceCard)
                || hasProtectionFromSourceManaValue(gameData, target, sourceCard);
    }

    public boolean hasProtectionFromColoredSpellSource(GameData gameData, Permanent target, Card sourceCard) {
        if (target == null) {
            return false;
        }
        if (sourceCard == null || !gameQueryService.isSpellOnStack(gameData, sourceCard)
                || gameQueryService.getEffectiveCardColors(gameData, sourceCard).isEmpty()) {
            return false;
        }
        return hasProtectionFromColoredSpells(gameData, target);
    }

    public boolean hasProtectionFromColoredSpells(GameData gameData, Permanent target) {
        if (target == null) {
            return false;
        }
        return protections(gameData, target).stream()
                .anyMatch(ProtectionGrantingEffect::protectionFromColoredSpells);
    }

    /**
     * What a player's protection is judged against (CR 702.16b, 702.16c, 702.16e): a spell, the source of an ability,
     * an Aura, or a source of damage.
     *
     * @param card         the object's card: its name, and its card types when it isn't a permanent
     * @param permanent    the object while it is a permanent (its layered card types; face down it has no name), else
     *                     {@code null}
     * @param controllerId the object's controller, or {@code null} when it has none (a card in a graveyard)
     * @param colors       the object's colors as the caller judges them: a spell's, an Aura's, or a damage source's
     *                     after Ghostly Flame
     */
    public record ProtectionSource(Card card, Permanent permanent, UUID controllerId, Set<CardColor> colors) {

        public ProtectionSource {
            colors = colors == null ? Set.of() : Set.copyOf(colors);
        }
    }

    /**
     * The quality {@code playerId} has protection from that {@code source} has, as text ("everything", "red", the
     * name), or {@code null} when no protection of the player covers it. The one reader of a player's protection, asked
     * by targeting, Aura attachment and damage prevention (CR 702.16b, 702.16c, 702.16e). It reads protection from
     * everything ({@link #playerHasProtectionFromEverything}), from players ({@link #playerHasProtectionFromOpponents}:
     * the source's controller, or its owner when no player controls it, CR 702.16k), from colors
     * ({@link #playerHasProtectionFromColor}), from the chosen card type (Serra's Emissary) and from the chosen card
     * name ({@link PlayerHasProtectionEffect}, Runed Halo); printed statics, granted ones and copies floated on the
     * player alike.
     */
    public String playerProtectionFrom(GameData gameData, UUID playerId, ProtectionSource source) {
        if (gameData == null || playerId == null || source == null) {
            return null;
        }
        if (playerHasProtectionFromEverything(gameData, playerId)) {
            return "everything";
        }
        UUID sourcePlayerId = source.controllerId() != null ? source.controllerId()
                : source.card() != null ? gameData.ownerOf(source.card()) : null;
        if (playerHasProtectionFromOpponents(gameData, playerId, sourcePlayerId)) {
            return source.controllerId() != null ? "the source's controller" : "the source's owner";
        }
        for (CardColor color : source.colors()) {
            if (playerHasProtectionFromColor(gameData, playerId, color)) {
                return color.name().toLowerCase();
            }
        }
        if (playerHasProtectionFromChosenCardType(gameData, playerId, source.card(), source.permanent())) {
            return "the source's card type";
        }
        if (playerHasProtectionFromChosenName(gameData, playerId, source)) {
            return source.card().getName();
        }
        return null;
    }

    /**
     * Returns {@code true} if the player has protection from the given color until end of turn
     * (e.g. Faith's Shield fateful hour, Seht's Tiger). One facet of {@link #playerProtectionFrom}, which the rules
     * paths ask.
     */
    public boolean playerHasProtectionFromColor(GameData gameData, UUID playerId, CardColor color) {
        if (color == null) {
            return false;
        }
        for (CardEffect effect : gameData.floatingPlayerEffects(playerId, ProtectionFromColorsEffect.class)) {
            if (((ProtectionFromColorsEffect) effect).colors().contains(color)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns whether the player has protection from every source until their next turn (CR 702.16j). One facet of
     * {@link #playerProtectionFrom}, which the rules paths ask.
     */
    public boolean playerHasProtectionFromEverything(GameData gameData, UUID playerId) {
        return hasFloatedPlayerProtection(gameData, playerId, PlayerHasProtectionEffect.Quality.EVERYTHING);
    }

    /**
     * Returns whether the player has protection from {@code sourcePlayerId} (the source's controller, or its owner when
     * no player controls it, CR 702.16k): a {@link ProtectionFromPlayersEffect} floated on them
     * ({@code GrantProtectionFromPlayerEffect}) naming that player, or, for an opponent, a
     * {@link PlayerHasProtectionEffect} from each opponent: an active static ability of a permanent they control (none
     * of a face-down or ability-less one's, nor one an effect removed, CR 613.1f), one granted to it, or one floated on
     * them. One facet of {@link #playerProtectionFrom}, which the rules paths ask.
     */
    public boolean playerHasProtectionFromOpponents(GameData gameData, UUID playerId, UUID sourcePlayerId) {
        if (playerId == null || sourcePlayerId == null) {
            return false;
        }
        for (CardEffect effect : gameData.floatingPlayerEffects(playerId, ProtectionFromPlayersEffect.class)) {
            if (((ProtectionFromPlayersEffect) effect).playerIds().contains(sourcePlayerId)) {
                return true;
            }
        }
        return !playerId.equals(sourcePlayerId)
                && (hasFloatedPlayerProtection(gameData, playerId, PlayerHasProtectionEffect.Quality.EACH_OPPONENT)
                || !playerProtectionPermanents(gameData, playerId, PlayerHasProtectionEffect.Quality.EACH_OPPONENT)
                .isEmpty());
    }

    /**
     * Whether the player has protection from the source's name: a {@link PlayerHasProtectionEffect} from the chosen
     * name of a permanent they control whose chosen name is one of the source's names, either half of a split card
     * included (CR 709.4a). A face-down source has no name (CR 708.2).
     */
    private boolean playerHasProtectionFromChosenName(GameData gameData, UUID playerId, ProtectionSource source) {
        if (source.card() == null || source.permanent() != null && source.permanent().isFaceDown()) {
            return false;
        }
        for (Permanent halo : playerProtectionPermanents(gameData, playerId,
                PlayerHasProtectionEffect.Quality.CHOSEN_NAME)) {
            if (gameQueryService.cardHasChosenName(gameData, source.card(), halo.getChosenName())) {
                return true;
            }
        }
        return false;
    }

    /** Whether a {@link PlayerHasProtectionEffect} of {@code quality} is floated on the player. */
    private boolean hasFloatedPlayerProtection(GameData gameData, UUID playerId,
                                               PlayerHasProtectionEffect.Quality quality) {
        for (CardEffect effect : gameData.floatingPlayerEffects(playerId, PlayerHasProtectionEffect.class)) {
            if (((PlayerHasProtectionEffect) effect).from() == quality) {
                return true;
            }
        }
        return false;
    }

    /**
     * The permanents {@code playerId} controls that give them a {@link PlayerHasProtectionEffect} of {@code quality}:
     * an active static ability (none of a face-down or ability-less permanent's, CR 708.2a) that no effect removed
     * (CR 613.1f), or one an effect granted it that the layers left it.
     */
    private List<Permanent> playerProtectionPermanents(GameData gameData, UUID playerId,
                                                       PlayerHasProtectionEffect.Quality quality) {
        return staticAbilities().controlledBy(gameData, playerId, PlayerHasProtectionEffect.class).stream()
                .filter(active -> active.effect().from() == quality && active.permanent() != null)
                .map(StaticAbilitiesInForce.InForce::permanent)
                .distinct()
                .toList();
    }

    /**
     * Whether the player controls a permanent granting protection from the source's card type, based on that
     * permanent's chosen card type (Serra's Emissary). The permanent's card types include those granted by the layer
     * system, such as a creature's temporary animation.
     */
    private boolean playerHasProtectionFromChosenCardType(GameData gameData, UUID playerId,
                                                          Card sourceCard, Permanent sourcePermanent) {
        if (gameData == null || playerId == null || (sourceCard == null && sourcePermanent == null)) {
            return false;
        }
        Set<CardType> sourceTypes = sourcePermanent != null
                ? gameQueryService.getEffectiveCardTypes(gameData, sourcePermanent)
                : gameQueryService.cardTypesOfSource(gameData, sourceCard);
        if (sourceTypes.isEmpty()) {
            return false;
        }
        return staticAbilities().controlledBy(gameData, playerId,
                        GrantProtectionFromChosenCardTypeToControllerAndOwnCreaturesEffect.class).stream()
                .anyMatch(active -> active.permanent() != null
                        && sourceTypes.contains(active.permanent().getChosenCardType()));
    }

    /**
     * Whether {@code target}'s own (printed) protection abilities are gone: it lost its printed abilities, or a
     * "loses all protection" effect removed them (CR 613.1f). Nothing gives them back; protection a later effect
     * grants (CR 613.7) is a new ability, read from the computed static bonus.
     */
    public boolean hasLostPrintedProtection(GameData gameData, Permanent target) {
        return gameQueryService.hasLostPrintedAbilities(gameData, target)
                || gameQueryService.computeStaticBonus(gameData, target).printedProtectionRemoved();
    }
}
