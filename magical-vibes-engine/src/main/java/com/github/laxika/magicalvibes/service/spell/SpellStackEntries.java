package com.github.laxika.magicalvibes.service.spell;

import java.util.Collections;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalCosts;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Builds the stack entry a cast puts its spell on the stack with, once its costs are paid, and stamps on it what the
 * cast chose and paid for the spell to read as it resolves.
 */
@Service
@RequiredArgsConstructor
public class SpellStackEntries {

    private final CastSources castSources;
    private final CastCostPayment castCostPayment;
    private final CastTotalCost castTotalCost;
    private final CastDivision castDivision;
    private final CastTargetChoice castTargetChoice;
    private final GameQueryService gameQueryService;
    private final CastingPermissionService castingPermissionService;

    record BeholdPowerSnapshot(UUID permanentId, UUID cardId, int power) {}

    /**
     * Stamps the card discarded to pay a kicker's discard cost onto the spell's stack entry, so an
     * "enters with counters equal to the discarded card's mana value" effect reads that card at
     * resolution rather than whichever card was discarded last. Always clears the pending record.
     */
    private void stampKickerDiscardedCard(GameData gameData, StackEntry entry, boolean kicked) {
        Card discarded = gameData.pendingDiscardedCostCards.remove(entry.getCard().getId());
        KickerEffect kickerEffect = CastCostPayment.findKickerEffect(gameData, entry.getCard());
        if (kicked && discarded != null && kickerEffect != null && kickerEffect.hasDiscardCost()) {
            entry.setDiscardedCardSnapshot(discarded.createCardCopy());
        }
    }

    StackEntryType cardTypeToStackEntryType(CardType type) {
        return switch (type) {
            case CREATURE -> StackEntryType.CREATURE_SPELL;
            case ENCHANTMENT -> StackEntryType.ENCHANTMENT_SPELL;
            case ARTIFACT -> StackEntryType.ARTIFACT_SPELL;
            case PLANESWALKER -> StackEntryType.PLANESWALKER_SPELL;
            case BATTLE -> StackEntryType.BATTLE_SPELL;
            case SORCERY -> StackEntryType.SORCERY_SPELL;
            case INSTANT -> StackEntryType.INSTANT_SPELL;
            case EMBLEM -> StackEntryType.SORCERY_SPELL;
            default -> throw new IllegalStateException("Unsupported card type: " + type);
        };
    }

    StackEntryType cardTypeToStackEntryType(Card card) {
        if (!card.getType().isPermanentType()) {
            return card.getAdditionalTypes().stream()
                    .filter(CardType::isPermanentType)
                    .findFirst()
                    .map(this::cardTypeToStackEntryType)
                    .orElseGet(() -> cardTypeToStackEntryType(card.getType()));
        }
        return cardTypeToStackEntryType(card.getType());
    }

    static void stampOpponentChosenTargetPlayer(GameData gameData, Card card, UUID chosenOpponentId) {
        gameData.stack.stream()
                .filter(entry -> entry.isIdentifiedBy(card.getId()))
                .findFirst()
                .ifPresent(entry -> entry.setOpponentChosenTargetPlayerId(chosenOpponentId));
    }

    /**
     * "The next time you cast an instant or sorcery spell from your hand this turn" binds to the
     * first such cast, so the spell is marked here and returns to hand as it resolves.
     */
    private void bindPendingInstantSorceryReturnToHand(GameData gameData, UUID playerId, StackEntry entry) {
        // Every activation made so far applies to this same spell; none of them carries over.
        if (gameData.bindNextInstantSorceryCastFromHandToHand(playerId)) {
            entry.setReturnToHandAfterResolving(true);
        }
    }

    /**
     * The stack entry of a permanent spell, once its total cost is paid (CR 601.2h): an Aura enchanting a card in a
     * hand or a graveyard carries that zone, an Aura with targets for its enters ability carries them past the one it
     * enchants, a permanent spell with several targets carries them all, and any other carries its lone target.
     * {@code permanentEntryType} and {@code stackTarget} were read before its costs were paid; {@code stackX} is the X
     * the payment left for it. A permanent spell has effects to follow as it resolves only when cards were spliced onto
     * it ({@code StackResolutionService.followsSplicedText}).
     */
    StackEntry permanentStackEntry(CastContext ctx, PreparedSpell prepared, Prepayment prepayment,
                                           SpellChoices choices, CastTargets targets,
                                           StackEntryType permanentEntryType, UUID stackTarget, int stackX) {
        UUID playerId = ctx.player().getId();
        Card card = prepared.card();
        Card castCharacteristics = prepayment.castCharacteristics();
        Card stackCard = castCharacteristics;
        List<CardEffect> spellEffects = choices.pendingSpliceCosts().isEmpty()
                ? List.of() : choices.filteredSpellEffects();
        UUID targetId = targets.targetId;
        List<UUID> targetIds = targets.targetIds;
        boolean needsHandTargeting = targets.needsHandTargeting;
        boolean needsGraveyardEffectTargeting = targets.needsGraveyardEffectTargeting;
        if (card.isAura() && needsHandTargeting) {
            return new StackEntry(
                    permanentEntryType, stackCard, playerId, castCharacteristics.getName(),
                    spellEffects, stackX, targetId, null, Map.of(), Zone.HAND, List.of(), List.of()
            );
        } else if (card.isAura() && needsGraveyardEffectTargeting) {
            // Reanimation Aura (e.g. Animate Dead): the target is a creature card in a graveyard.
            // Mark the stack entry's target zone as GRAVEYARD so resolution reanimates the enchanted
            // card and attaches the Aura to it (StackResolutionService.resolveEnchantmentSpell), and
            // so on-resolution fizzle checks look in the graveyard rather than on the battlefield.
            return new StackEntry(
                    permanentEntryType, stackCard, playerId, castCharacteristics.getName(),
                    spellEffects, stackX, targetId, null, Map.of(), Zone.GRAVEYARD, List.of(), List.of()
            );
        } else if (!targetIds.isEmpty() && card.isAura()) {
            // Aura with ETB targeting (e.g. New Horizons): first target is the aura attachment,
            // remaining targets are for ETB effects
            UUID auraTarget = targetIds.getFirst();
            List<UUID> etbTargets = targetIds.size() > 1
                    ? new ArrayList<>(targetIds.subList(1, targetIds.size())) : List.of();
            return new StackEntry(
                    permanentEntryType, stackCard, playerId, castCharacteristics.getName(),
                    spellEffects, stackX, auraTarget, null, Map.of(), null, List.of(), etbTargets
            );
        } else if (!targetIds.isEmpty()) {
            // Multi-target creature (e.g. Burning Sun's Avatar ETB with multiple targets)
            return new StackEntry(
                    permanentEntryType, stackCard, playerId, castCharacteristics.getName(),
                    spellEffects, stackX, targetIds
            );
        } else {
            return new StackEntry(
                    permanentEntryType, stackCard, playerId, castCharacteristics.getName(),
                    spellEffects, stackX, stackTarget, null
            );
        }
    }

    /**
     * The stack entry of an instant or sorcery, once its total cost is paid (CR 601.2h), shaped by what it targets:
     * graveyard cards chosen through the server's graveyard target choice, divided damage or counters, spells on the
     * stack, kicked targets, cards in graveyards or exile, or permanents and players. Its divided damage and counter
     * assignments were checked before its costs were paid ({@link CastDivision#checkDivision}).
     *
     * @throws IllegalStateException when its graveyard targets aren't legal
     */
    StackEntry instantOrSorceryStackEntry(CastContext ctx, CastOrigin origin, CastFaceChoice face,
                                                  PreparedSpell prepared, SpellChoices choices, CastTargets targets,
                                                  CastPayment payment, StackEntryType entryType) {
        GameData gameData = ctx.gameData();
        UUID playerId = ctx.player().getId();
        boolean kicked = ctx.kicked();
        Map<UUID, Integer> damageAssignments = ctx.damageAssignments() == null ? Map.of() : ctx.damageAssignments();
        boolean giftPromised = ctx.giftPromised();
        CardSubtype chosenCreatureType = ctx.chosenCreatureType();
        boolean adventure = ctx.adventure();
        Card physicalSourceCard = origin.physicalSourceCard();
        Card card = prepared.card();
        int effectiveXValue = choices.effectiveXValue();
        List<CardEffect> filteredSpellEffects = choices.filteredSpellEffects();
        AdditionalCosts additionalCosts = choices.additionalCosts();
        List<String> repeatedAdditionalCosts = choices.repeatedAdditionalCosts();
        UUID targetId = targets.targetId;
        List<UUID> targetIds = targets.targetIds;
        List<Integer> variableMixedTargetGroupSizes = targets.variableMixedTargetGroupSizes;
        List<CardEffect> targetingSpellEffects = targets.targetingSpellEffects;
        boolean unwrappedNeedsSpellTarget = targets.unwrappedNeedsSpellTarget;
        boolean unwrappedNeedsTarget = targets.unwrappedNeedsTarget;
        boolean allSpellTargetsAlsoAllowPermanents = targets.allSpellTargetsAlsoAllowPermanents;
        boolean multipleSpellTargets = targets.multipleSpellTargets;
        boolean firstDeclaredGroupTargetsSpell = targets.firstDeclaredGroupTargetsSpell;
        boolean variableMixedTargetGroups = targets.variableMixedTargetGroups;
        boolean targetingSpellOnStack = targets.targetingSpellOnStack;
        boolean hasBoundGraveyardTargetGroup = targets.hasBoundGraveyardTargetGroup;
        boolean needsGraveyardEffectTargeting = targets.needsGraveyardEffectTargeting;
        boolean needsGraveyardOrExileTargeting = targets.needsGraveyardOrExileTargeting;
        Zone graveyardOrExileTargetZone = targets.graveyardOrExileTargetZone;
        boolean needsExileTargeting = targets.needsExileTargeting;
        boolean targetIsExiledCard = targets.targetIsExiledCard;
        boolean hasGraveyardTargetInTargetIds = targets.hasGraveyardTargetInTargetIds;
        boolean targetIsGraveyardCard = targets.targetIsGraveyardCard;
        List<Integer> modalTargetGroupSizes = targets.modalTargetGroupSizes;
        int resolvedXValue = payment.xOnStack();
        if (targets.graveyardSpell != null && !targets.graveyardSpell.groups().isEmpty()) {
            return castTargetChoice.spellTargetingGraveyardCards(gameData, targets, entryType, filteredSpellEffects,
                    resolvedXValue);
        } else if (kicked && !damageAssignments.isEmpty()
                && castDivision.findKickedDividedDamageEffect(filteredSpellEffects) != null) {
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, null, damageAssignments
            );
        } else if (castDivision.findChosenCounterDistribution(filteredSpellEffects) != null) {
            boolean hasGraveyardTarget = targetIsGraveyardCard || hasGraveyardTargetInTargetIds;
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId,
                    null, damageAssignments,
                    hasGraveyardTarget ? Zone.GRAVEYARD : null,
                    hasGraveyardTarget ? castTargetChoice.graveyardTargetIds(gameData, targetId, targetIds) : List.of(),
                    targetIds
            );
        } else if (EffectResolution.needsDamageDistribution(targetingSpellEffects)) {
            if (choices.dividedDamageTargetGroupSizes().isEmpty()) {
                return new StackEntry(
                        entryType, card, playerId, card.getName(),
                        filteredSpellEffects, resolvedXValue, targetId, damageAssignments
                );
            } else {
                StackEntry dividedEntry = new StackEntry(
                        entryType, card, playerId, card.getName(), filteredSpellEffects,
                        resolvedXValue, targetId, null, damageAssignments, null, List.of(), targetIds);
                dividedEntry.setTargetGroupSizes(choices.dividedDamageTargetGroupSizes());
                return dividedEntry;
            }
        } else if (unwrappedNeedsSpellTarget && targetingSpellOnStack) {
            if (variableMixedTargetGroups) {
                StackEntry entry = new StackEntry(
                        entryType, card, playerId, card.getName(),
                        filteredSpellEffects, resolvedXValue, null,
                        null, Map.of(), Zone.STACK, List.of(), targetIds
                );
                entry.setTargetGroupSizes(variableMixedTargetGroupSizes);
                return entry;
            } else if (multipleSpellTargets) {
                // Spell targets multiple distinct spells on the stack (e.g. Choreographed Sparks'
                // "both" mode). Each spell target is resolved by its mapped effect via targetIds.
                return new StackEntry(
                        entryType, card, playerId, card.getName(),
                        filteredSpellEffects, resolvedXValue, null,
                        null, Map.of(), Zone.STACK, List.of(), targetIds
                );
            } else if (unwrappedNeedsTarget && !targetIds.isEmpty()) {
                // Spell targets both a spell on the stack and permanent(s) (e.g. Lost in the Mist)
                StackEntry entry = new StackEntry(
                        entryType, card, playerId, card.getName(),
                        filteredSpellEffects, resolvedXValue, targetId,
                        null, Map.of(), Zone.STACK,
                        List.of(), targetIds
                );
                entry.setPrimaryTargetStoredSeparately(
                        firstDeclaredGroupTargetsSpell || allSpellTargetsAlsoAllowPermanents);
                return entry;
            } else {
                return new StackEntry(
                        entryType, card, playerId, card.getName(),
                        filteredSpellEffects, resolvedXValue, targetId,
                        null, Map.of(), Zone.STACK, List.of(), List.of()
                );
            }
        } else if (kicked && targetId != null && !targetIds.isEmpty()) {
            // Kicked spell with primary target + additional kicked target(s)
            // (e.g. Goblin Barrage: primary = creature, kicked = player)
            List<UUID> kickedTargetIds = targetIds;
            // The primary target belongs in the flat list only when the first declared group
            // actually consumes it. A zero-sized first group is an indexing placeholder for a
            // primary target stored on the entry itself (for example, Orim's Thunder).
            if (card.getTargetGroups().size() > 1
                    && card.getTargetGroups().getFirst().getKickedMaxTargets() > 0) {
                kickedTargetIds = new ArrayList<>();
                kickedTargetIds.add(targetId);
                kickedTargetIds.addAll(targetIds);
            }
            StackEntry kickedEntry = new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId,
                    null, Map.of(), null, List.of(), kickedTargetIds
            );
            kickedEntry.setPrimaryTargetStoredSeparately(false);
            return kickedEntry;
        } else if (!targetIds.isEmpty()
                && card.getMultiTargetConstraint() == MultiTargetConstraint.AT_MOST_ONE_PER_COLOR
                && needsGraveyardEffectTargeting && targetId == null) {
            // Each target was assigned the color it was chosen for before anything was paid.
            StackEntry entry = new StackEntry(
                    entryType, card, playerId, card.getName(), filteredSpellEffects, resolvedXValue,
                    null, null, Map.of(), Zone.GRAVEYARD,
                    targetIds, targetIds);
            entry.setTargetGroupSizes(modalTargetGroupSizes);
            return entry;
        } else if (!targetIds.isEmpty()
                && (needsGraveyardEffectTargeting || hasBoundGraveyardTargetGroup)
                && targetId != null) {
            // Combined graveyard + permanent targeting (e.g. Yawgmoth's Vile Offering)
            List<UUID> graveyardTargetIds = castTargetChoice.graveyardTargetIds(gameData, targetId, targetIds);
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId,
                    null, Map.of(), Zone.GRAVEYARD, graveyardTargetIds, targetIds
            );
        } else if (targetId != null && !targetIds.isEmpty() && !additionalCosts.sacrificesAll()) {
            // Preserve a separately transported target alongside modal target groups (e.g.
            // Grab the Reins entwined: targetIds contains group 0's control target, while
            // targetId contains group 1's damage target).
            StackEntry entry = new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId,
                    null, Map.of(), targetingSpellOnStack ? Zone.STACK : null,
                    List.of(), targetIds
            );
            entry.setPrimaryTargetStoredSeparately(
                    firstDeclaredGroupTargetsSpell || allSpellTargetsAlsoAllowPermanents);
            return entry;
        } else if (!targetIds.isEmpty()
                && (needsGraveyardEffectTargeting || hasBoundGraveyardTargetGroup)
                && !additionalCosts.sacrificesAll()) {
            List<UUID> graveyardTargetIds = castTargetChoice.graveyardTargetIds(gameData, null, targetIds);
            // A spell's lone target, a graveyard card, is its target as a single-target spell's is, so a copy of it
            // may choose a new one (CR 707.10c).
            boolean loneGraveyardTarget = targetIds.size() == 1 && modalTargetGroupSizes.isEmpty()
                    && card.getMaxTargets() <= 1 && graveyardTargetIds.equals(targetIds);
            StackEntry graveyardEntry = new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, loneGraveyardTarget ? targetIds.getFirst() : null,
                    null, Map.of(), Zone.GRAVEYARD, graveyardTargetIds,
                    loneGraveyardTarget ? List.of() : targetIds
            );
            if (!modalTargetGroupSizes.isEmpty()) {
                graveyardEntry.setTargetGroupSizes(modalTargetGroupSizes);
            }
            return graveyardEntry;
        } else if (!targetIds.isEmpty() && !additionalCosts.sacrificesAll()) {
            // Multi-target spell (e.g. "one or two target creatures each get +2/+1")
            StackEntry multiTargetEntry = new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetIds
            );
            if (!modalTargetGroupSizes.isEmpty()) {
                multiTargetEntry.setTargetGroupSizes(modalTargetGroupSizes);
            }
            return multiTargetEntry;
        } else if (needsGraveyardOrExileTargeting) {
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId, null,
                    Map.of(), graveyardOrExileTargetZone, List.of(), List.of()
            );
        } else if (needsExileTargeting && targetIsExiledCard) {
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId, null,
                    Map.of(), Zone.EXILE, List.of(), List.of()
            );
        } else if (needsGraveyardEffectTargeting) {
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId, null,
                    Map.of(), targetIsGraveyardCard ? Zone.GRAVEYARD : null, List.of(), List.of()
            );
        } else {
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId, null
            );
        }
    }

    /** The power, as the spell is announced, of the first object {@code beheld} names; {@code null} when none is. */
    BeholdPowerSnapshot snapshotBeholdPower(GameData gameData, CostObjects beheld) {
        Permanent permanent = beheld.permanentIds().isEmpty() ? null
                : gameQueryService.findPermanentById(gameData, beheld.permanentIds().getFirst());
        if (permanent != null) {
            return new BeholdPowerSnapshot(permanent.getId(), null,
                    Math.max(0, gameQueryService.getEffectivePower(gameData, permanent)));
        }
        if (beheld.handCards().isEmpty()) {
            return null;
        }
        Card card = beheld.handCards().getFirst();
        return new BeholdPowerSnapshot(null, card.getId(),
                card.getPower() == null ? 0 : Math.max(0, card.getPower()));
    }

    private void stampRevealedPowerCostCard(GameData gameData, StackEntry entry) {
        Card revealed = gameData.pendingRevealedPowerCostCards.remove(entry.getCard().getId());
        if (revealed == null) return;
        entry.setRevealedPowerCostCard(revealed);
        Integer power = gameQueryService.getEffectiveCardPower(gameData, revealed);
        entry.setRevealedPowerCostCardLastKnownPower(power == null ? 0 : Math.max(0, power));
    }

    /**
     * Records each convoking creature's card on the spell so that effects resolving after a
     * convoker has left the battlefield can still read its creature types (last-known information).
     */
    private void rememberConvokeCreatureCards(GameData gameData, StackEntry entry, List<UUID> convokeCreatureIds) {
        if (convokeCreatureIds == null) {
            return;
        }
        for (UUID convokerId : convokeCreatureIds) {
            Permanent convoker = gameQueryService.findPermanentById(gameData, convokerId);
            if (convoker != null) {
                entry.rememberLastKnownPermanentCard(convokerId, convoker.getCard());
            }
        }
    }

    /**
     * Stamps on {@code entry}, the spell a cast made, what that cast chose and paid ({@code cast}): its convoking
     * creatures, physical card, alternative cost, costs paid, overload, chosen objects and modes, the zone and source
     * it was cast from, and the "next instant or sorcery you cast from your hand" rider it takes. A permanent spell is
     * stamped before it goes on the stack, an instant or sorcery once it is there.
     *
     * <p>The stamps say how the spell was cast, whatever kind of spell it is. Only what a rule gives the permanent a
     * spell becomes is limited to permanent spells: entering tapped and attacking for sneak (CR 702.190b) and evoke's
     * "when this permanent enters" (CR 702.74a).
     */
    void stampCast(GameData gameData, StackEntry entry, CastStamps cast) {
        Card card = cast.card();
        UUID playerId = cast.playerId();
        boolean permanentSpell = entry.getEntryType().isPermanentSpell();
        AlternateHandCast alternateHandCast = cast.alternateHandCast();
        entry.setConvokeCreatureIds(cast.convokeCreatureIds());
        rememberConvokeCreatureCards(gameData, entry, cast.convokeCreatureIds());
        // The physical card is the printed card in hand: a card cast as a static-effect copy is the printed one again
        // when it leaves the stack or the battlefield.
        entry.setPhysicalCard(cast.printedHandCard() != null
                ? cast.printedHandCard() : cast.physicalSourceCard());
        entry.setPhyrexianManaPaidWithLife(cast.phyrexianManaPaidWithLife());
        entry.setAlternateCost(cast.alternateCostPaid());
        if (cast.alternativeCostKind() != null) {
            entry.setAlternativeCost(cast.alternativeCostKind());
        }
        entry.setGrantedAlternativeCost(cast.grantedAlternativeCostPaid());
        entry.setCastWithMutate(cast.usingAlternateCost() && alternateHandCast != null && alternateHandCast.mutate());
        entry.setSacrificedToughness(cast.alternateCostSacrificedToughness());
        entry.setAdditionalEnterCounters(cast.paidEnterCounters());
        entry.setConspireCopies(cast.conspireCopies());
        entry.setCasualtyCopies(cast.casualtyCopies());
        entry.setCastWithWarp(cast.usingWarpAlternativeCost()
                || (cast.usingAlternateCost() && !cast.payingUnprintedAlternativeCost()
                && card.getKeywords().contains(Keyword.WARP)));
        entry.setWebSlingingReturnedCreatureManaValue(cast.webSlingingReturnedCreatureManaValue());
        if (cast.sneakAttackTargetId() != null) {
            entry.setSneak(true);
        }
        // A permanent spell whose sneak cost was paid enters tapped and attacking (CR 702.190b).
        if (permanentSpell && (cast.sneakAttackTargetId() != null || cast.usingAlternateCost()
                && !cast.payingUnprintedAlternativeCost() && castTotalCost.isSneakAlternateCost(card))) {
            entry.setEntersTapped(true);
            entry.setAttackedTargetId(cast.sneakAttackTargetId());
        }
        entry.tieTargetsToPlayers(targetId -> gameQueryService.findPermanentController(gameData, targetId));
        if (cast.adventure()) {
            entry.setCastWithInsetSpellOf(cast.physicalSourceCard());
        }
        entry.setCastTransformed(cast.castModalBackFace());
        if (cast.kickerAnnounced()) {
            entry.setKicked(true);
        }
        if (cast.buybackAnnounced()) {
            entry.setBuyback(true);
        }
        if (cast.castingFaceDown()) {
            entry.setCastFaceDown(true);
            entry.setCastWithDisguise(cast.physicalHandCard().hasKeyword(Keyword.DISGUISE));
        }
        // Evoke (CR 702.74a): a permanent cast for its alternate (evoke) cost is flagged so its
        // "when it enters, sacrifice it" ETB trigger fires. Harmless for non-evoke alternate
        // casts (e.g. Demon of Death's Gate), which have no evoke sacrifice ETB effect.
        if (permanentSpell && cast.usingAlternateCost() && !cast.usingBestowCost()
                && !cast.usingGrantedBlitz()
                && (!cast.payingUnprintedAlternativeCost() || cast.chosenAlternativeCost().evoke())
                && !cast.usingCollectEvidenceAlternativeCost() && !cast.castingFaceDown()) {
            entry.setEvoked(true);
        }
        // Prowl (CR 702.76a) and spectacle: flag the entry so the spell's effects and a permanent's enters abilities can
        // gate on "if its prowl cost was paid". Only the cost printed on the card counts, not a granted one.
        if (cast.usingAlternateCost() && !cast.payingUnprintedAlternativeCost() && !cast.castingFaceDown()
                && alternateHandCast != null) {
            entry.setProwl(!alternateHandCast.prowlDamageSubtypes().isEmpty());
            entry.setSpectacle(alternateHandCast.spectacle());
        }
        if (cast.usingBestowCost()) {
            entry.setBestowOriginalCard(cast.bestowOriginalCard());
        }
        CastCostPayment.AdditionalCostPayment additionalCostPayment = cast.additionalCostPayment();
        if (!additionalCostPayment.tappedPermanentIds.isEmpty()) {
            entry.setChosenPermanentId(additionalCostPayment.tappedPermanentIds.getFirst());
            // "The creature tapped to pay this spell's additional cost" is Subjects.paidAsCost().
            entry.setChosenCostPermanentIds(additionalCostPayment.tappedPermanentIds);
        }
        entry.setDelvedCards(castCostPayment.delvedCardsOf(gameData, additionalCostPayment.delvedCardIds));
        CastCostPayment.stampSacrificedCostSnapshot(entry, additionalCostPayment);
        if (cast.additionalCosts().find(ChooseCreatureOrRevealCreatureCardCost.class).isPresent()) {
            UUID chosenPermanentId = cast.additionalCosts().objectsOf(ChooseCreatureOrRevealCreatureCardCost.class)
                    .permanentIds().stream().findFirst().orElse(null);
            entry.setChosenPermanentId(chosenPermanentId);
            if (chosenPermanentId != null) {
                entry.setTriggeringPermanentPowerAtTrigger(additionalCostPayment.resolvedXValue);
            }
        }
        Card exiledCard = additionalCostPayment.exiledCard;
        if (exiledCard != null) {
            entry.setExiledCostCardId(exiledCard.getId());
            entry.setExiledCostCardSnapshot(exiledCard);
            entry.recordCardExileVersion(exiledCard.getId(),
                    gameData.exileEntryVersions.getOrDefault(exiledCard.getId(), 0L));
        }
        entry.setPutCounterCostPaid(
                cast.additionalCosts().paidWithObjects(PutCounterOnControlledCreatureCost.class));
        entry.setCollectEvidenceCostPaid(cast.additionalCosts().paidWithObjects(CollectEvidenceCost.class));
        entry.setBeholdCostPaid(cast.additionalCosts().paidWithObjects(BeholdCost.class));
        if (cast.beholdPowerSnapshot() != null) {
            entry.setBeholdPower(cast.beholdPowerSnapshot().power());
            entry.setBeholdPermanentId(cast.beholdPowerSnapshot().permanentId());
            entry.setBeholdCardId(cast.beholdPowerSnapshot().cardId());
            if (cast.beholdPowerSnapshot().cardId() != null) {
                entry.setBeholdCardHandEntryVersion(
                        gameData.handEntryVersions.getOrDefault(cast.beholdPowerSnapshot().cardId(), 0L));
            }
        }
        entry.setRevealCardFromHandCostPaid(cast.additionalCosts().paidWithObjects(RevealCardFromHandCost.class));
        stampRevealedPowerCostCard(gameData, entry);
        stampKickerDiscardedCard(gameData, entry, cast.kicked());
        entry.setCasualtyCostPaid(additionalCostPayment.casualtyCostPaid);
        entry.setWaterbendCostPaid(cast.waterbendCostPaid());
        entry.setTeamworkCostPaid(cast.additionalCosts().paidWithObjects(TeamworkCost.class));
        if (!cast.repeatedAdditionalCosts().isEmpty()) {
            entry.setRepeatedAdditionalCosts(List.copyOf(cast.repeatedAdditionalCosts()));
        } else if (cast.extraTargetCount() > 0 && card.getAdditionalCostPerExtraTarget() > 0
                && cast.additionalCosts().repeatable() != null
                && cast.additionalCosts().repeatable().multikicker()) {
            entry.setRepeatedAdditionalCosts(java.util.Collections.nCopies(
                    cast.extraTargetCount(), cast.additionalCosts().repeatable().manaCosts().getFirst()));
        }
        // Overload (CR 702.96a): flag the entry so the "target"→"each" text change is applied
        // again when the spell resolves.
        if (cast.overloaded()) {
            entry.setOverloaded(true);
        }
        entry.setBeholdChosenSubtype(cast.beholdChosenSubtype());
        entry.setChosenSubtype(cast.chosenCreatureType());
        stampChosenObject(entry, cast.chosenObject());
        entry.setSourceZone(cast.castSourceZone());
        if (cast.castSourceZone() == Zone.HAND && !gameData.castSourceOf(playerId).isAnotherPlayersHand(playerId)
                && !entry.isReturnToHandAfterResolving()
                && (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY))) {
            bindPendingInstantSorceryReturnToHand(gameData, playerId, entry);
        }
        castSources.stamp(gameData, playerId, entry, card, gameData.castSourceOf(playerId), cast.sourceUse());
        // Mirage flash clause: the permanent this becomes is sacrificed at the next cleanup step
        // if the spell was cast any time a sorcery couldn't have been cast.
        entry.setCastWhenSorceryCouldNotBeCast(
                castingPermissionService.isUsingCleanupSacrificeFlashPermission(gameData, playerId, card));
        ExiledCardEntry beheld = additionalCostPayment.beheld;
        if (beheld != null) {
            entry.setBeheldCard(beheld.card());
            entry.setBeheldCardOwnerId(beheld.ownerId());
            entry.setBeheldCardExileEntryVersion(
                    gameData.exileEntryVersions.getOrDefault(beheld.card().getId(), 0L));
        }
        entry.setModalModeCount(cast.modalModeCount());
        entry.setGiftPromised(cast.giftPromised());
    }

    private void stampChosenObject(StackEntry entry,
                                   AdditionalSpellCostService.ChosenCreatureOrWarpedCard chosenObject) {
        if (chosenObject == null) {
            return;
        }
        entry.setChosenPermanentId(chosenObject.permanentId());
        entry.setChosenPermanentPowerAtLastKnown(chosenObject.power());
        entry.setChosenObjectCard(chosenObject.card());
    }
}
