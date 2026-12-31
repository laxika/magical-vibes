package com.github.laxika.magicalvibes.service.aura;

import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.effect.BecomeAuraReanimateFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ReanimateEnchantedCreatureCardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.ProtectionRules;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService.StaticBonus;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromCardTypesEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.effect.normalfx.UnattachTriggerSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.springframework.beans.factory.ObjectProvider;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;

/**
 * Handles aura and attachment lifecycle: removing orphaned or unattached auras and detaching
 * equipment whose host leaves the battlefield. After each cleanup the CR 613.1b control state is
 * reconciled ({@link CreatureControlService#reconcileControl}) so permanents whose controlling
 * effect ended fall back to the next most recent still-active control effect (or their owner).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuraAttachmentService {

    /** Why an Aura that is also a creature is put into its owner's graveyard (CR 303.4d). */
    private static final GameText AURA_IS_A_CREATURE = GameText.plain("it is a creature");

    private final GameQueryService gameQueryService;
    private final DurationClock durationClock;
    private final GameLogService gameLogService;
    private final CreatureControlService creatureControlService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetLegalityService targetLegalityService;
    private final UnattachTriggerSupport unattachTriggerSupport;
    private final ObjectProvider<PermanentRemovalService> permanentRemovalServiceProvider;

    /**
     * A card that was put into the graveyard as an orphaned aura, along with the controller
     * who owned it at the time. Callers use this to fire graveyard triggers after cleanup.
     */
    public record OrphanedAuraRemoval(UUID controllerId, Permanent permanent) {}

    /**
     * Puts the Auras attached to nothing they can enchant into their owners' graveyards, except that an Aura matching {@code leftForDepartureBatch} stays on
     * the battlefield: the state-based check puts it into the graveyard in its departure batch instead, which asks
     * its CR 616.1 question before it leaves.
     */
    public AttachmentSweepResult removeOrphanedAuras(GameData gameData, Predicate<Permanent> leftForDepartureBatch) {
        // One state-based check puts these Auras into graveyards at the same time: one rules event batch.
        gameData.rulesEvents.beginBatch();
        try {
            List<OrphanedAuraRemoval> removals = new ArrayList<>();
            boolean anyUnattached = false;
            Map<UUID, AuraAsItWas> asTheyWere = null;
            for (UUID playerId : gameData.orderedPlayerIds) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
                if (battlefield == null) continue;
                Iterator<Permanent> it = battlefield.iterator();
                AttachmentFinding finding;
                while ((finding = gameQueryService.withQueryScope(gameData,
                        () -> nextOrphanedAttachment(gameData, it, leftForDepartureBatch))) != null) {
                    Permanent p = finding.permanent();
                    if (asTheyWere == null) {
                        asTheyWere = aurasAsTheyWere(gameData);
                    }
                    if (finding.action() == AttachmentAction.BECOME_CREATURE) {
                        p.setCard(p.getOriginalCard());
                        p.setBestow(false);
                        p.setAttachedTo(null);
                        durationClock.sourceUnattached(gameData, p.getId());
                        anyUnattached = true;
                        gameLogService.append(gameData, GameLog.cardThen(p.getCard(), " becomes an enchantment creature (bestow attachment ended)."));
                        log.info("Game {} - {} becomes a creature after bestow attachment ended", gameData.id, p.getCard().getName());
                    } else if (finding.action() == AttachmentAction.UNATTACH) {
                        // Equipment and Fortification stay on the battlefield unattached when their host leaves
                        unattachTriggerSupport.triggerDestroyOnUnattachIfNeeded(gameData, p, p.getAttachedTo());
                        p.setAttachedTo(null);
                        durationClock.sourceUnattached(gameData, p.getId());
                        anyUnattached = true;

                        gameLogService.append(gameData, GameLog.cardThen(p.getCard(), " becomes unattached (attached permanent left the battlefield)."));
                        log.info("Game {} - {} unattached (attached permanent left)", gameData.id, p.getCard().getName());
                    } else {
                        boolean attachmentIsMissing = finding.attachmentIsMissing();
                        // An Aura enchanting a card in a graveyard whose card left was enchanting nothing when it
                        // fell off (Spellweaver Volute's triggered ability finds no enchanted card).
                        // An Aura whose enchanted object already left in an earlier pass was enchanting nothing
                        // when it last existed on the battlefield (CR 608.2h, CR 400.7).
                        GameText reason = GameText.plain(p.isAttached()
                                ? "enchanted permanent left the battlefield"
                                : "Aura is not attached");
                        AuraAsItWas asItWas = asTheyWere.computeIfAbsent(p.getId(),
                                id -> auraAsItIs(gameData, p));
                        OrphanedAuraRemoval removal = removeSweptAura(gameData, it, p, asItWas, playerId,
                                attachmentIsMissing, reason);
                        if (removal != null) {
                            removals.add(removal);
                        }
                    }
                }
            }
            creatureControlService.reconcileControl(gameData);
            return new AttachmentSweepResult(removals, anyUnattached);
        } finally {
            gameData.rulesEvents.endBatch();
        }
    }

    /** What an Aura was as a sweep began; {@code power} and {@code toughness} are {@code null} unless it was a creature. */
    private record AuraAsItWas(StaticBonus bonus, boolean lostPrintedAbilities, Card card, Integer power,
                               Integer toughness) {
    }

    /**
     * Every Aura on the battlefield as it is now. State-based actions are performed simultaneously (CR 704.3), so
     * what a sweep takes away first changes nothing about how the Auras it takes after that last existed.
     */
    private Map<UUID, AuraAsItWas> aurasAsTheyWere(GameData gameData) {
        return gameQueryService.withQueryScope(gameData, () -> {
            Map<UUID, AuraAsItWas> auras = new HashMap<>();
            gameData.forEachPermanent((controllerId, permanent) -> {
                if (gameQueryService.hasEffectiveSubtype(gameData, permanent, CardSubtype.AURA)) {
                    auras.put(permanent.getId(), auraAsItIs(gameData, permanent));
                }
            });
            return auras;
        });
    }

    private AuraAsItWas auraAsItIs(GameData gameData, Permanent aura) {
        boolean creature = gameQueryService.isCreature(gameData, aura);
        return new AuraAsItWas(gameQueryService.computeStaticBonus(gameData, aura),
                gameQueryService.hasLostPrintedAbilities(gameData, aura),
                permanentRemovalServiceProvider.getObject().snapshotEffectivePermanentCard(gameData, aura),
                creature ? gameQueryService.getEffectivePower(gameData, aura) : null,
                creature ? gameQueryService.getEffectiveToughness(gameData, aura) : null);
    }

    /**
     * Takes an Aura that {@link #removeOrphanedAuras} or {@link #enforceAttachmentLegality} found off the
     * battlefield (CR 704.5m) and puts it into its owner's graveyard: an Aura controlled by someone else goes to its
     * owner's graveyard, not its controller's (CR 400.3), unless a replacement exiles it instead.
     * {@code it} is positioned on {@code aura}.
     *
     * @param asItWas           the Aura before the sweep changed anything
     * @param enchantingNothing whether the Aura enchanted nothing as it left
     * @param reason            why it is put into the graveyard, for the game log
     * @return the removal for the caller to fire graveyard triggers for, or {@code null} if the card didn't reach a
     *         graveyard
     */
    private OrphanedAuraRemoval removeSweptAura(GameData gameData, Iterator<Permanent> it, Permanent aura,
                                                AuraAsItWas asItWas, UUID controllerId,
                                                boolean enchantingNothing, GameText reason) {
        gameData.recordLastKnownBonus(aura, asItWas.bonus());
        snapshotDepartingSource(gameData, aura, enchantingNothing);
        UUID ownerId = auraOwner(gameData, aura, controllerId);
        // Judged while the Aura is still on the battlefield; one whose controller has a choice is left there for the
        // departure batch.
        PermanentRemovalService permanentRemovalService = permanentRemovalServiceProvider.getObject();
        MoveOutcome outcome = permanentRemovalService.moveOutcomes(gameData, aura, Destination.graveyard()).getFirst();
        emitSweptDeparture(gameData, aura, asItWas, controllerId, ownerId, enchantingNothing);
        it.remove();
        durationClock.sourceLeft(gameData, aura.getId());
        durationClock.affectedLeft(gameData, aura.getId());
        if (!permanentRemovalService.placeDeparted(gameData, aura, ownerId, controllerId, Destination.graveyard(),
                outcome, false)) {
            return null;
        }
        gameLogService.append(gameData, GameLog.builder().card(aura.getCard()).text(" is put into the graveyard (")
                .text(reason).text(").").build());
        log.info("Game {} - {} put into the graveyard ({})", gameData.id, aura.getCard().getName(), reason);
        gameData.markUnattachedAuraPutIntoGraveyard(aura);
        return new OrphanedAuraRemoval(controllerId, aura);
    }

    /**
     * The owner of a swept Aura: the player it was taken from, else its card's owner, else its controller.
     */
    private UUID auraOwner(GameData gameData, Permanent aura, UUID controllerId) {
        UUID trackedOwnerId = gameData.stolenCreatures.get(aura.getId());
        if (trackedOwnerId != null) {
            return trackedOwnerId;
        }
        UUID cardOwnerId = gameData.ownerOf(aura.getOriginalCard());
        return cardOwnerId != null ? cardOwnerId : controllerId;
    }

    /** What an attachment sweep does to one permanent it finds. */
    private enum AttachmentAction {
        /** A bestowed Aura stops being attached and becomes an enchantment creature. */
        BECOME_CREATURE,
        /** The permanent stays on the battlefield, unattached. */
        UNATTACH,
        /** The Aura is put into its owner's graveyard (CR 704.5m). */
        PUT_INTO_GRAVEYARD
    }

    /**
     * A permanent an attachment sweep acts on, as it judged it: {@code attachmentIsMissing} for the orphan sweep,
     * {@code reason} (why the attachment is illegal) for the legality sweep.
     */
    private record AttachmentFinding(Permanent permanent, AttachmentAction action, boolean attachmentIsMissing,
                                     GameText reason) {}

    /**
     * Advances {@code it} to the next permanent {@link #removeOrphanedAuras} acts on and says what it does, or
     * returns {@code null} at the end of the battlefield. Changes nothing, so the sweep judges permanents in one
     * query scope until it finds one, and closes it before acting: each later permanent is judged against the state
     * that action left, as when every permanent was judged on its own.
     */
    private AttachmentFinding nextOrphanedAttachment(GameData gameData, Iterator<Permanent> it,
                                                     Predicate<Permanent> leftForDepartureBatch) {
        while (it.hasNext()) {
            Permanent p = it.next();
            boolean isAura = gameQueryService.hasEffectiveSubtype(gameData, p, CardSubtype.AURA)
                    && !p.getCard().isEnchantZone();
            if (isAura && !p.isAttached() && isAwaitingDayNightAttachment(gameData, p.getId())) {
                continue;
            }
            boolean attachmentIsMissing = attachmentIsMissing(gameData, p, isAura);
            if (!(isAura && !p.isAttached()) && !attachmentIsMissing) {
                continue;
            }
            if (p.isBestow()) {
                return new AttachmentFinding(p, AttachmentAction.BECOME_CREATURE, attachmentIsMissing, null);
            }
            // An Aura goes to the graveyard even if it is also an Equipment (CR 704.5m); anything else only comes off.
            if (!gameQueryService.hasEffectiveSubtype(gameData, p, CardSubtype.AURA)) {
                return new AttachmentFinding(p, AttachmentAction.UNATTACH, attachmentIsMissing, null);
            }
            if (!leftForDepartureBatch.test(p)) {
                return new AttachmentFinding(p, AttachmentAction.PUT_INTO_GRAVEYARD, attachmentIsMissing, null);
            }
        }
        return null;
    }

    private boolean attachmentIsMissing(GameData gameData, Permanent p, boolean isAura) {
        return p.isAttached()
                && !gameData.playerIds.contains(p.getAttachedTo())
                && gameQueryService.findPermanentById(gameData, p.getAttachedTo()) == null
                && !(gameQueryService.findCardInGraveyardById(gameData, p.getAttachedTo()) != null
                        && (!isAura || enchantsCardInZone(p, TargetPredicate.Kind.GRAVEYARD_CARD)))
                && !(isCardInHand(gameData, p.getAttachedTo())
                        && (!isAura || enchantsCardInZone(p, TargetPredicate.Kind.HAND_CARD)));
    }

    /**
     * The Auras that {@link #removeOrphanedAuras} or {@link #enforceAttachmentLegality} would now put into a
     * graveyard (CR 704.5m): unattached ones, ones whose object or player no longer exists, and ones attached to an
     * illegal object or player. A bestowed Aura (it becomes a creature instead) and one still waiting for its
     * day/night attachment choice are left out. Changes nothing.
     */
    public List<Permanent> aurasPutIntoGraveyardByAttachmentSweeps(GameData gameData) {
        return gameQueryService.withQueryScope(gameData, () -> collectAurasPutIntoGraveyardByAttachmentSweeps(gameData));
    }

    private List<Permanent> collectAurasPutIntoGraveyardByAttachmentSweeps(GameData gameData) {
        List<Permanent> auras = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent p : battlefield) {
                if (p.isBestow()
                        || !gameQueryService.hasEffectiveSubtype(gameData, p, CardSubtype.AURA)) {
                    continue;
                }
                boolean orphaned = !p.getCard().isEnchantZone()
                        && (p.isAttached()
                                ? attachmentIsMissing(gameData, p, true)
                                : !isAwaitingDayNightAttachment(gameData, p.getId()));
                if (orphaned || p.isAttached() && illegalAttachmentReason(gameData, p, playerId, true, false) != null) {
                    auras.add(p);
                }
            }
        }
        return auras;
    }

    /**
     * Emits the zone change of an Aura a state-based sweep takes off the battlefield, which these sweeps do without
     * {@code PermanentRemovalService}: its last-known snapshot, meant for its owner's graveyard. Its card's arrival
     * rewrites the destination if a replacement sends it elsewhere.
     */
    private void emitSweptDeparture(GameData gameData, Permanent aura, AuraAsItWas asItWas, UUID controllerId,
                                    UUID ownerId, boolean enchantingNothing) {
        Permanent lastKnown = new Permanent(aura);
        if (enchantingNothing) {
            lastKnown.setAttachedTo(null);
        }
        lastKnown.setLastKnownLostPrintedAbilities(asItWas.lostPrintedAbilities());
        // It leaves as it last existed (CR 603.10a): with the card types it had, and as a creature (an animated Aura)
        // with the power and toughness it had.
        lastKnown.setCard(asItWas.card());
        if (asItWas.power() != null) {
            lastKnown.setLastKnownPower(asItWas.power());
            lastKnown.setLastKnownToughness(asItWas.toughness());
        }
        Set<UUID> cardIds = new LinkedHashSet<>();
        cardIds.add(aura.getOriginalCard().getId());
        cardIds.add(aura.getCard().getId());
        gameData.rulesEvents.departed(lastKnown, aura.getOriginalCard(), cardIds, ownerId, controllerId,
                Zone.GRAVEYARD);
    }

    private void snapshotDepartingSource(GameData gameData, Permanent permanent, boolean enchantingNothing) {
        for (var entry : gameData.stack) {
            entry.getLastKnownPermanentCounters().put(permanent.getId(), new EnumMap<>(permanent.getCounters()));
            if (permanent.getId().equals(entry.getSourcePermanentId())) {
                Permanent snapshot = new Permanent(permanent);
                if (enchantingNothing) {
                    snapshot.setAttachedTo(null);
                }
                entry.setSourcePermanentSnapshot(snapshot);
            }
        }
    }

    private boolean isCardInHand(GameData gameData, UUID cardId) {
        return gameData.playerHands.values().stream()
                .anyMatch(hand -> hand.stream().anyMatch(card -> card.getId().equals(cardId)));
    }

    private boolean enchantsCardInZone(Permanent aura, TargetPredicate.Kind kind) {
        return aura.getLinkedChoice(LinkedChoice.PUT_ONTO_BATTLEFIELD) == null && aura.getCard().getCastingCostsAndSpellEffects().stream()
                .anyMatch(effect -> effect.targetSpec().admits(kind));
    }

    private boolean isAwaitingDayNightAttachment(GameData gameData, UUID permanentId) {
        PendingInteraction.PermanentChoice active =
                gameData.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        if (active != null
                && active.context() instanceof PermanentChoiceContext.DayNightTransformAttachment context
                && context.permanentId().equals(permanentId)) {
            return true;
        }
        return gameData.pendingInteractions.stream()
                .filter(PermanentChoiceContext.DayNightTransformAttachment.class::isInstance)
                .map(PermanentChoiceContext.DayNightTransformAttachment.class::cast)
                .anyMatch(context -> context.permanentId().equals(permanentId));
    }

    /**
     * Outcome of one attachment sweep — {@link #removeOrphanedAuras} or
     * {@link #enforceAttachmentLegality}: auras put into the graveyard (for the caller to fire
     * graveyard triggers) and whether any equipment became unattached.
     */
    public record AttachmentSweepResult(List<OrphanedAuraRemoval> removals, boolean anyUnattached) {
        public boolean anyChange() {
            return anyUnattached || !removals.isEmpty();
        }
    }

    /**
     * Ends the attachments that are no longer legal, except that an Aura matching {@code leftForDepartureBatch} stays
     * on the battlefield: the state-based check puts it into the graveyard in its departure batch instead, which asks
     * its CR 616.1 question before it leaves.
     */
    public AttachmentSweepResult enforceAttachmentLegality(GameData gameData,
                                                           Predicate<Permanent> leftForDepartureBatch) {
        // One state-based check puts these Auras into graveyards at the same time: one rules event batch.
        gameData.rulesEvents.beginBatch();
        try {
            List<OrphanedAuraRemoval> removals = new ArrayList<>();
            boolean anyUnattached = false;
            Map<UUID, AuraAsItWas> asTheyWere = null;
            for (UUID playerId : gameData.orderedPlayerIds) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
                if (battlefield == null) continue;
                Iterator<Permanent> it = battlefield.iterator();
                AttachmentFinding finding;
                while ((finding = gameQueryService.withQueryScope(gameData,
                        () -> nextIllegalAttachment(gameData, it, playerId, leftForDepartureBatch))) != null) {
                    Permanent p = finding.permanent();
                    if (asTheyWere == null) {
                        asTheyWere = aurasAsTheyWere(gameData);
                    }
                    GameText reason = finding.reason();
                    if (reason == null) {
                        // CR 704.5p — neither Aura, Equipment, nor Fortification may stay attached
                        unattachTriggerSupport.triggerDestroyOnUnattachIfNeeded(gameData, p, p.getAttachedTo());
                        p.setAttachedTo(null);
                        durationClock.sourceUnattached(gameData, p.getId());
                        anyUnattached = true;
                        gameLogService.append(gameData, GameLog.builder().card(p.getCard())
                                .text(" becomes unattached (it is no longer an Aura, Equipment, or Fortification).").build());
                        log.info("Game {} - {} unattached (no longer Aura/Equipment/Fortification)", gameData.id, p.getCard().getName());
                    } else if (finding.action() == AttachmentAction.UNATTACH) {
                        // CR 704.5n — illegally attached equipment becomes unattached but stays
                        unattachTriggerSupport.triggerDestroyOnUnattachIfNeeded(gameData, p, p.getAttachedTo());
                        p.setAttachedTo(null);
                        durationClock.sourceUnattached(gameData, p.getId());
                        anyUnattached = true;

                        gameLogService.append(gameData, GameLog.builder().card(p.getCard())
                                .text(" becomes unattached (")
                                .text(reason).text(").").build());
                        log.info("Game {} - {} unattached ({})", gameData.id, p.getCard().getName(), reason);
                    } else if (finding.action() == AttachmentAction.BECOME_CREATURE) {
                        p.setCard(p.getOriginalCard());
                        p.setBestow(false);
                        p.setAttachedTo(null);
                        durationClock.sourceUnattached(gameData, p.getId());
                        anyUnattached = true;
                        gameLogService.append(gameData, GameLog.cardThen(p.getCard(), " becomes an enchantment creature (bestow attachment became illegal)."));
                        log.info("Game {} - {} becomes a creature after illegal bestow attachment", gameData.id, p.getCard().getName());
                    } else {
                        // CR 704.5m — an illegally attached aura is put into its owner's graveyard. One that is
                        // also a creature becomes unattached first, so it enchanted nothing as it left (CR 303.4d).
                        AuraAsItWas asItWas = asTheyWere.computeIfAbsent(p.getId(),
                                id -> auraAsItIs(gameData, p));
                        OrphanedAuraRemoval removal = removeSweptAura(gameData, it, p, asItWas, playerId,
                                AURA_IS_A_CREATURE.equals(reason), reason);
                        if (removal != null) {
                            removals.add(removal);
                        }
                    }
                }
            }
            if (anyUnattached || !removals.isEmpty()) {
                creatureControlService.reconcileControl(gameData);
            }
            return new AttachmentSweepResult(removals, anyUnattached);
        } finally {
            gameData.rulesEvents.endBatch();
        }
    }

    /**
     * Advances {@code it} to the next attached permanent {@link #enforceAttachmentLegality} acts on, or returns
     * {@code null} at the end of the battlefield. A finding without a reason is attached while being neither an
     * Aura, an Equipment nor a Fortification (CR 704.5p). Changes nothing, so the sweep judges permanents in one
     * query scope until it finds one, as {@link #nextOrphanedAttachment} does.
     */
    private AttachmentFinding nextIllegalAttachment(GameData gameData, Iterator<Permanent> it, UUID controllerId,
                                                    Predicate<Permanent> leftForDepartureBatch) {
        while (it.hasNext()) {
            Permanent p = it.next();
            if (!p.isAttached()) continue;
            boolean isAura = gameQueryService.hasEffectiveSubtype(gameData, p, CardSubtype.AURA);
            boolean isEquipment = gameQueryService.hasEffectiveSubtype(gameData, p, CardSubtype.EQUIPMENT);
            boolean isFortification = gameQueryService.hasEffectiveSubtype(gameData, p, CardSubtype.FORTIFICATION);
            if (!isAura && !isEquipment && !isFortification) {
                return new AttachmentFinding(p, AttachmentAction.UNATTACH, false, null);
            }
            GameText reason = illegalAttachmentReason(gameData, p, controllerId, isAura, isFortification);
            if (reason == null) continue;
            // An Aura goes to the graveyard even if it is also an Equipment (CR 704.5m).
            if (!isAura) {
                return new AttachmentFinding(p, AttachmentAction.UNATTACH, false, reason);
            }
            if (p.isBestow()) {
                return new AttachmentFinding(p, AttachmentAction.BECOME_CREATURE, false, reason);
            }
            if (!leftForDepartureBatch.test(p)) {
                return new AttachmentFinding(p, AttachmentAction.PUT_INTO_GRAVEYARD, false, reason);
            }
        }
        return null;
    }

    /**
     * Whether {@code auraCard} could enchant {@code host} (CR 701.3a — an Aura can't be attached to
     * an object it couldn't enchant). The card's declared target filter is its enchant restriction;
     * an Aura without one enchants creatures. Used by effects that move or put Auras onto a chosen
     * permanent, where the restriction has to be checked before the Aura is offered as a choice.
     *
     * @param auraControllerId the controller of the Aura, for controller-relative enchant filters
     */
    public boolean canEnchant(GameData gameData, Card auraCard, UUID auraControllerId, Permanent host) {
        Permanent sourceAura = gameData.playerBattlefields.values().stream().flatMap(List::stream)
                .filter(permanent -> permanent.getCard().getId().equals(auraCard.getId()))
                .findFirst().orElse(null);
        UUID returnedCreatureId = sourceAura == null ? null
                : sourceAura.getLinkedChoice(LinkedChoice.PUT_ONTO_BATTLEFIELD);
        if (returnedCreatureId != null
                && auraCard.getOwnEntryEffects().stream()
                .anyMatch(effect -> effect instanceof ReanimateEnchantedCreatureCardEffect
                        || effect instanceof BecomeAuraReanimateFromGraveyardEffect)
                && !returnedCreatureId.equals(host.getId())) {
            return false;
        }
        // "Enchant creature card in a graveyard" (Animate Dead) enchants no permanent until its enters ability changed
        // what it enchants to the creature it put onto the battlefield.
        if (returnedCreatureId == null && enchantsGraveyardCard(auraCard)) {
            return false;
        }
        if (!auraCard.isAura()
                || gameQueryService.protectionRules()
                        .hasProtectionFromSource(gameData, host, auraCard, auraControllerId)) {
            return false;
        }
        if (gameQueryService.cantBeEnchantedByAura(gameData, host, auraCard.getId())) {
            return false;
        }
        TargetFilter filter = auraCard.getDeclaredTargetFilter();
        if (filter == null) {
            return gameQueryService.isCreature(gameData, host);
        }
        FilterContext context = FilterContext.of(gameData)
                .withSourceCardId(auraCard.getId())
                .withSourceControllerId(auraControllerId);
        return predicateEvaluationService.checkTargetFilter(filter, host, context).isEmpty();
    }

    /** Whether {@code auraCard}'s enchant ability enchants a card in a graveyard ("enchant creature card in a graveyard"). */
    public boolean enchantsGraveyardCard(Card auraCard) {
        return auraCard.isAura() && auraCard.getCastingCostsAndSpellEffects().stream()
                .anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
    }

    /**
     * What an Aura could enchant as it enters without its spell resolving (CR 303.4f): permanents, players or cards in
     * graveyards, whichever its enchant ability names. With none of them it stays in the zone it is in (CR 303.4g).
     */
    public record EnchantableObjects(List<UUID> permanentIds, List<UUID> playerIds, List<Card> graveyardCards) {

        public boolean isEmpty() {
            return permanentIds.isEmpty() && playerIds.isEmpty() && graveyardCards.isEmpty();
        }
    }

    /** What {@code auraCard}, not on the battlefield, could enchant as it enters under {@code auraControllerId}'s control. */
    public EnchantableObjects enchantableObjects(GameData gameData, Card auraCard, UUID auraControllerId) {
        List<UUID> permanentIds = new ArrayList<>();
        gameData.forEachPermanent((ownerId, permanent) -> {
            if (canEnchant(gameData, auraCard, auraControllerId, permanent)) {
                permanentIds.add(permanent.getId());
            }
        });
        List<UUID> playerIds = gameData.orderedPlayerIds.stream()
                .filter(playerId -> canEnchantPlayer(gameData, auraCard, auraControllerId, playerId))
                .toList();
        List<Card> graveyardCards = new ArrayList<>();
        if (auraCard.isAura()) {
            for (CardEffect effect : auraCard.getCastingCostsAndSpellEffects()) {
                TargetSpec spec = effect.targetSpec();
                if (!spec.admits(TargetPredicate.Kind.GRAVEYARD_CARD)) {
                    continue;
                }
                List<UUID> graveyardOwners = spec.graveyardScope().orElse(GraveyardSearchScope.ALL_GRAVEYARDS)
                        .graveyardOwners(gameData.orderedPlayerIds, auraControllerId);
                for (UUID graveyardOwnerId : graveyardOwners) {
                    for (Card card : gameData.playerGraveyards.getOrDefault(graveyardOwnerId, List.of())) {
                        if (!card.getId().equals(auraCard.getId())
                                && spec.graveyardCardPredicate().stream().allMatch(filter ->
                                predicateEvaluationService.matchesCardPredicate(
                                        card, filter, auraCard.getId(), gameData, graveyardOwnerId))) {
                            graveyardCards.add(card);
                        }
                    }
                }
            }
        }
        return new EnchantableObjects(permanentIds, playerIds, graveyardCards);
    }

    /**
     * Whether an Aura put onto the battlefield under {@code controllerId}'s control would stay in its zone because it
     * could enchant nothing (CR 303.4g). An Aura that enchants a zone has nothing to be attached to and always enters.
     */
    public boolean hasNothingToEnchant(GameData gameData, Card card, UUID controllerId) {
        return card.isAura() && !card.isEnchantZone() && enchantableObjects(gameData, card, controllerId).isEmpty();
    }

    /**
     * Whether {@code auraCard} could legally enchant {@code playerId}. This is the player
     * counterpart to {@link #canEnchant(GameData, Card, UUID, Permanent)} for Curse-style Auras
     * and other Auras whose enchant ability refers to a player.
     */
    public boolean canEnchantPlayer(GameData gameData, Card auraCard, UUID auraControllerId, UUID playerId) {
        if (!auraCard.isEnchantPlayer()) {
            return false;
        }
        TargetFilter filter = auraCard.getDeclaredTargetFilter();
        if (filter != null && (!(filter instanceof PlayerPredicateTargetFilter playerFilter)
                || !targetLegalityService.matchesPlayerPredicate(
                gameData, auraControllerId, playerId, playerFilter.predicate()))) {
            return false;
        }
        // CR 702.16c: a player with protection can't be enchanted by an Aura with the quality.
        return gameQueryService.protectionRules()
                .playerProtectionFrom(gameData, playerId, new ProtectionRules.ProtectionSource(
                auraCard, null, auraControllerId, gameQueryService.getEffectiveCardColors(gameData, auraCard))) == null;
    }

    /**
     * Why the attachment is illegal on its current host, or {@code null} while it is legal.
     * Hexproof and shroud are deliberately not checked — they restrict targeting, not staying
     * attached. Equipment ignores the equip ability's "creature you control" restriction:
     * attachment only requires the host to be a creature (CR 301.5c) and, when the card declares
     * one, to satisfy its {@code attachRestriction} ("can be attached only to a legendary
     * creature").
     */
    private GameText illegalAttachmentReason(GameData gameData, Permanent attachment, UUID controllerId,
                                             boolean isAura, boolean isFortification) {
        // CR 303.4d: an Aura that's also a creature can't enchant anything, whatever it is attached to.
        if (isAura && gameQueryService.isCreature(gameData, attachment)) {
            return AURA_IS_A_CREATURE;
        }
        UUID attachedTo = attachment.getAttachedTo();
        if (gameData.playerIds.contains(attachedTo)) {
            TargetFilter filter = attachment.getCard().getDeclaredTargetFilter();
            if (isAura && filter instanceof PlayerPredicateTargetFilter playerFilter
                    && !targetLegalityService.matchesPlayerPredicate(
                    gameData, controllerId, attachedTo, playerFilter.predicate())) {
                return GameText.plain("it can no longer enchant that player");
            }
            // CR 702.16c: an Aura enchanting a player with protection from one of its qualities is illegal.
            if (isAura) {
                String protection = gameQueryService.protectionRules().playerProtectionFrom(gameData, attachedTo,
                        new ProtectionRules.ProtectionSource(attachment.getCard(), attachment, controllerId,
                                gameQueryService.getEffectiveColors(gameData, attachment)));
                if (protection != null) {
                    return GameText.plain("enchanted player has protection from " + protection);
                }
            }
            if (isFortification) {
                return GameText.plain("it can only fortify a land");
            }
            return null;
        }
        if (gameQueryService.findCardInGraveyardById(gameData, attachedTo) != null) {
            if (isFortification) {
                return GameText.plain("it can only fortify a land");
            }
            return null;
        }
        if (isCardInHand(gameData, attachedTo)) {
            if (isFortification) {
                return GameText.plain("it can only fortify a land");
            }
            return null;
        }
        Permanent host = gameQueryService.findPermanentById(gameData, attachedTo);
        if (host == null) {
            // Departed host: removeOrphanedAuras owns that cleanup
            return null;
        }

        if (gameQueryService.protectionRules().hasProtectionFromSource(gameData, host, attachment)
                && !(isAura && onlyExemptProtection(gameData, host, attachment))) {
            String relation = isAura ? "enchanted" : isFortification ? "fortified" : "equipped";
            return GameText.plain(relation + " permanent has protection from it");
        }

        if (isFortification) {
            // CR 301.6 — a Fortification that's also a creature (not a land) can't fortify a land
            if (gameQueryService.isCreature(gameData, attachment) && !gameQueryService.isLand(gameData, attachment)) {
                return GameText.plain("it is a creature");
            }
            if (!gameQueryService.isLand(gameData, host)) {
                return GameText.plain("fortified permanent is no longer a land");
            }
            return null;
        }

        if (!isAura) {
            if (gameQueryService.cantBeEquipped(gameData, host)) {
                return GameText.plain("equipped permanent can't be equipped");
            }
            // CR 704.5p: a creature can't stay attached. An Equipment with reconfigure stops being a creature as it
            // becomes attached (CR 702.151b); one that another effect still makes a creature becomes unattached too.
            if (gameQueryService.isCreature(gameData, attachment)) {
                return GameText.plain("it is a creature");
            }
            if (!gameQueryService.isCreature(gameData, host)) {
                return GameText.plain("equipped permanent is no longer a creature");
            }
            PermanentPredicate attachRestriction = attachment.getCard().getAttachRestriction();
            if (attachRestriction != null
                    && !predicateEvaluationService.matchesPermanentPredicate(gameData, host, attachRestriction)) {
                return GameText.plain("it can be attached only to a legal permanent");
            }
            return null;
        }

        // An Aura that lost all abilities has lost its enchant ability, so it can't legally enchant
        // anything (Immovable Rod ruling, 2021-07-23): it is put into its owner's graveyard.
        if (gameQueryService.hasLostAllAbilities(gameData, attachment)) {
            return GameText.plain("it lost its enchant ability");
        }
        // The card's declared target filter is its enchant restriction (e.g. "Enchant creature");
        // player-shaped filters never apply to a permanent host.
        if (gameQueryService.cantBeEnchantedByOtherAurasRemovingExisting(gameData, host, attachment.getCard().getId())) {
            return GameText.plain("enchanted permanent can't be enchanted by other Auras");
        }
        // "Enchant creature put onto the battlefield with this Aura" (Animate Dead, Necromancy).
        UUID returnedCreatureId = attachment.getLinkedChoice(LinkedChoice.PUT_ONTO_BATTLEFIELD);
        if (returnedCreatureId != null
                && (!returnedCreatureId.equals(host.getId()) || !gameQueryService.isCreature(gameData, host))) {
            return GameText.builder().text("it can no longer enchant ").ref(FaceDownVisibility.ref(gameData, host))
                    .build();
        }
        TargetFilter filter = attachment.getCard().getDeclaredTargetFilter();
        if (filter instanceof PermanentPredicateTargetFilter
                || filter instanceof ControlledPermanentPredicateTargetFilter
                || filter instanceof OwnedPermanentPredicateTargetFilter) {
            FilterContext context = new FilterContext(gameData, attachment.getCard().getId(), controllerId, null, null);
            if (predicateEvaluationService.checkTargetFilter(filter, host, context).isPresent()) {
                return GameText.builder().text("it can no longer enchant ").ref(FaceDownVisibility.ref(gameData, host))
                        .build();
            }
        }
        return null;
    }

    /**
     * Whether the host has protection from the Aura only through abilities that don't remove it: the Aura's own "This
     * effect doesn't remove this Aura", and the "This effect doesn't remove Auras" of any permanent attached to the
     * host (Spectra Ward). Protection the host has from elsewhere affects the Aura as normal (CR 702.16n).
     */
    private boolean onlyExemptProtection(GameData gameData, Permanent host, Permanent aura) {
        Set<UUID> exemptGrantorIds = new HashSet<>();
        if (grantsSelfExemptProtection(gameData, aura)) {
            exemptGrantorIds.add(aura.getId());
        }
        gameQueryService.staticAbilitiesInForce().attachedTo(gameData, host, ProtectionFromColorsEffect.class).stream()
                .filter(active -> active.effect().auraRemoval() == ProtectionFromColorsEffect.AuraRemoval.KEEPS_AURAS)
                .forEach(active -> exemptGrantorIds.add(active.sourceId()));
        return !exemptGrantorIds.isEmpty()
                && !gameQueryService.protectionRules()
                        .hasProtectionFromAuraIgnoringGrantsOf(gameData, host, aura, exemptGrantorIds);
    }

    /**
     * Whether an Aura gives its creature protection that doesn't remove that Aura ("This effect doesn't remove this
     * Aura": the colour Wards, Ward of Lights, Pledge of Loyalty; "doesn't remove Auras": Spectra Ward; Tattoo Ward's
     * card-type form). Only an Aura's text says so: one without it (Mask of Law and Grace made to grant protection
     * from white) is put into its owner's graveyard (CR 702.16c), and an Equipment with the quality its creature has
     * protection from becomes unattached (CR 702.16d).
     */
    private boolean grantsSelfExemptProtection(GameData gameData, Permanent attachment) {
        var inForce = gameQueryService.staticAbilitiesInForce();
        return inForce.of(gameData, attachment, ProtectionFromColorsEffect.class).stream()
                .anyMatch(protection -> protection.subject() instanceof PermanentSubject.Attached
                        && protection.auraRemoval() != ProtectionFromColorsEffect.AuraRemoval.REMOVES)
                || inForce.of(gameData, attachment, GrantEffectEffect.class).stream()
                .anyMatch(grant -> grant.subject() instanceof PermanentSubject.Attached
                        && grant.effect() instanceof ProtectionFromCardTypesEffect protection
                        && protection.cardTypes().contains(CardType.ENCHANTMENT));
    }
}
