package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.FinishGraveyardReturnEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardIdSetPredicate;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.battlefield.LegendRuleService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.CardPileDisposition;
import com.github.laxika.magicalvibes.model.PendingPileSeparation;
import com.github.laxika.magicalvibes.model.PendingTruthOrTaleCardChoice;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.SetCardTypesEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.GraveyardReturnRiders;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;

/**
 * Shared graveyard return/exile helpers used by every normal Graveyard Return effect handler
 * and by input handlers (graveyard choice, may ability pile separation).
 *
 * <p>Extracted verbatim from {@code GraveyardReturnResolutionService}; behavior is identical.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GraveyardReturnSupport {

    private final BattlefieldEntryService battlefieldEntryService;
    private final PermanentRemovalService permanentRemovalService;
    private final LegendRuleService legendRuleService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final LifeSupport lifeSupport;
    private final ExileService exileService;
    private final GraveyardService graveyardService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final CreateTokenEffectHandler createTokenEffectHandler;
    private final com.github.laxika.magicalvibes.service.effect.AmountEvaluationService amountEvaluationService;
    private final AuraAttachmentService auraAttachmentService;
    private final EquipSupport equipSupport;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private List<GraveyardReturnRidersHandler> ridersHandlers;
    private final SubjectResolutionService subjectResolutionService;

    /** Appends {@code cards} to {@code builder} as comma-separated card segments. */
    private static void appendCardList(GameLog.Builder builder, List<Card> cards) {
        for (int i = 0; i < cards.size(); i++) {
            if (i > 0) {
                builder.text(", ");
            }
            builder.card(cards.get(i));
        }
    }

    /**
     * Whether {@code auraCard} could legally enchant {@code host} (CR 303.4a — an Aura's enchant
     * ability restricts what it can be attached to). Auras without an explicit target filter
     * default to "enchant creature".
     */
    private boolean canEnchant(GameData gameData, Card auraCard, UUID auraControllerId, Permanent host) {
        return auraAttachmentService.canEnchant(gameData, auraCard, auraControllerId, host);
    }

    public void resolvePreTargetedById(GameData gameData, StackEntry entry, ReturnCardFromGraveyardEffect effect,
                                        UUID controllerId, UUID sourceCardId, UUID targetCardId) {
        Card targetCard = gameQueryService.findCardInGraveyardById(gameData, targetCardId);
        String filterLabel = CardPredicateUtils.describeFilter(effect.filter());
        UUID targetOwnerId = gameQueryService.findGraveyardOwnerById(gameData, targetCardId);

        if (!matchesReturnCardFilter(gameData, entry, effect, targetCard, sourceCardId)) {
            String fizzleLog = entry.getDescription() + " fizzles (target " + filterLabel + " is no longer in a graveyard).";
            gameLogService.append(gameData, GameLog.text(fizzleLog));
            return;
        }

        // Grafdigger's Cage etc.: a card that can't enter the battlefield from a graveyard is never removed
        // from it, so the target stays in the graveyard it is in.
        if (effect.destination() == GraveyardChoiceDestination.BATTLEFIELD
                && isCardBlockedFromEnteringFromZone(gameData, targetCard, Zone.GRAVEYARD)) {
            gameLogService.append(gameData, GameLog.cardThen(targetCard,
                    " can't enter the battlefield from a graveyard; it stays in the graveyard."));
            return;
        }

        // The Aura is put onto the battlefield attached to the permanent the effect names (Hakim, Loreweaver), so
        // there is no host to choose, and stays in the graveyard when it can't enchant that permanent.
        if (effect.attachTo() != null && effect.destination() == GraveyardChoiceDestination.BATTLEFIELD) {
            Permanent host = subjectResolutionService.permanent(gameData, entry, effect, effect.attachTo());
            boolean isEquipment = targetCard.getSubtypes().contains(CardSubtype.EQUIPMENT);
            if (isEquipment) {
                permanentRemovalService.removeCardFromGraveyardById(gameData, targetCard.getId());
                Permanent equipment = putCardOntoBattlefield(gameData, controllerId, targetCard,
                        null, null, effect.enterTapped(), false, null);
                boolean attachable = host != null
                        && equipSupport.canAttachEquipment(gameData, equipment, host);
                if (attachable) {
                    equipSupport.attachEquipment(gameData, equipment, host);
                }
                return;
            }
            if (host == null
                    || !canEnchant(gameData, targetCard, controllerId, host)) {
                gameLogService.append(gameData, GameLog.textCardText(entry.getDescription()
                        + " fizzles (", targetCard, " can't be attached)."));
                return;
            }

            permanentRemovalService.removeCardFromGraveyardById(gameData, targetCard.getId());
            Permanent attachedPermanent = new Permanent(targetCard, Zone.GRAVEYARD);
            attachedPermanent.setAttachedTo(host.getId());
            battlefieldEntryService.enterBattlefield(gameData, controllerId, attachedPermanent);
            gameLogService.append(gameData, GameLog.builder().card(targetCard)
                    .text(" enters the battlefield attached to ").card(host.getCard()).text(".").build());
            log.info("Game {} - {} enters the battlefield attached to {}", gameData.id,
                    targetCard.getName(), host.getCard().getName());
            return;
        }

        // What an Aura enchants as it enters is its controller's choice by a game rule, whatever the return says,
        // unless the return names what it is attached to (CR 303.4f).
        if (effect.attachmentTarget() == null && effect.destination() == GraveyardChoiceDestination.BATTLEFIELD
                && targetCard.isAura() && !targetCard.isEnchantZone()) {
            if (beginGraveyardCardAuraAttachment(gameData, entry, effect, targetCard, targetOwnerId, controllerId)) {
                return;
            }
            UUID auraControllerId = effect.underOwnersControl() && targetOwnerId != null
                    ? targetOwnerId : controllerId;
            AuraAttachmentService.EnchantableObjects enchantable =
                    auraAttachmentService.enchantableObjects(gameData, targetCard, auraControllerId);
            List<UUID> attachTargetIds = enchantable.permanentIds();
            List<UUID> attachPlayerIds = enchantable.playerIds();

            if (attachTargetIds.isEmpty() && attachPlayerIds.isEmpty()) {
                gameLogService.append(gameData, GameLog.textCardText(entry.getDescription() + " leaves ",
                        targetCard, " in the graveyard because it cannot legally enchant anything."));
                return;
            }

            permanentRemovalService.removeCardFromGraveyardById(gameData, targetCard.getId());
            gameData.interaction.setPendingAuraCard(targetCard);
            gameData.interaction.setPendingAuraOwnerId(auraControllerId);
            gameData.interaction.setPendingAuraGraveyardReturn(effect);
            // What an Aura put onto the battlefield this way enchants is a game rule's choice (CR 303.4f), so a
            // permanent that can't be chosen is still offered.
            if (attachPlayerIds.isEmpty()) {
                playerInputService.beginRulePermanentChoice(gameData, auraControllerId, attachTargetIds,
                        new PermanentChoiceContext.PendingAuraPlacement(),
                        "Choose a permanent or player for " + targetCard.getName() + " to enchant.");
            } else {
                playerInputService.beginRuleAnyTargetChoice(gameData, auraControllerId, attachTargetIds, attachPlayerIds,
                        new PermanentChoiceContext.PendingAuraPlacement(),
                        "Choose a permanent or player for " + targetCard.getName() + " to enchant.");
            }
            return;
        }

        // Aura or Equipment attachment path
        if (effect.attachmentTarget() != null) {
            Permanent equipment = targetCard.getSubtypes().contains(CardSubtype.EQUIPMENT)
                    ? new Permanent(targetCard) : null;
            List<Permanent> controllerBf = gameData.playerBattlefields.get(controllerId);
            List<UUID> attachTargetIds = new ArrayList<>();
            if (controllerBf != null) {
                for (Permanent p : controllerBf) {
                    if (predicateEvaluationService.matchesPermanentPredicate(gameData, p, effect.attachmentTarget())
                            && !gameQueryService.cantBeChosen(gameData, p)
                            && (equipment != null
                                    ? equipSupport.canAttachEquipment(gameData, equipment, p)
                                    : auraAttachmentService.canEnchant(gameData, targetCard, controllerId, p))) {
                        attachTargetIds.add(p.getId());
                    }
                }
            }

            if (attachTargetIds.isEmpty() && equipment == null) {
                String fizzleLog = entry.getDescription() + " fizzles (no legal creatures to attach to).";
                gameLogService.append(gameData, GameLog.text(fizzleLog));
                return;
            }

            if (!attachTargetIds.isEmpty()) {
                permanentRemovalService.removeCardFromGraveyardById(gameData, targetCard.getId());
                gameData.interaction.setPendingAuraCard(targetCard);

                playerInputService.beginPermanentChoice(gameData, controllerId, attachTargetIds,
                        new PermanentChoiceContext.PendingAuraPlacement(),
                        "Choose a creature you control to attach " + targetCard.getName() + " to.");
                return;
            }
            // An Equipment with no creature to attach to still returns, unattached (One Last Job ruling,
            // 2024-04-12); an Aura has nothing to enchant and stays in the graveyard.
        }

        if (effect.destination() == GraveyardChoiceDestination.EXILE) {
            exileCardFromAnyGraveyard(gameData, targetCard.getId(), targetCard);
            gameLogService.append(gameData, GameLog.textCardText(
                    gameData.playerIdToName.get(controllerId) + " exiles ", targetCard, " from a graveyard."));
            return;
        }

        // A card returned to HAND or to the top of a library always goes to its owner's zone
        // (only BATTLEFIELD returns can put a card under a non-owner's control). Battlefield
        // returns also use the owner when requested. Resolve the graveyard owner before removal.
        UUID destinationPlayerId = controllerId;
        if (effect.destination() == GraveyardChoiceDestination.TOP_OF_OWNERS_LIBRARY
                || effect.destination() == GraveyardChoiceDestination.BOTTOM_OF_OWNERS_LIBRARY
                || effect.destination() == GraveyardChoiceDestination.HAND
                || (effect.destination() == GraveyardChoiceDestination.BATTLEFIELD && effect.underOwnersControl())) {
            if (targetOwnerId != null) {
                destinationPlayerId = targetOwnerId;
            }
        }

        if (effect.destination() == GraveyardChoiceDestination.BATTLEFIELD && effect.enterAttacking()) {
            returnToBattlefieldTogether(gameData, effect, controllerId, Map.of(targetOwnerId, List.of(targetCard)));
            return;
        }

        // A card that returns to the battlefield leaves the graveyard as that move happens, so the
        // "leaves your graveyard" notifications wait until it has entered (it is then a new object that may be
        // judged against effects such as Hushbringer's).
        boolean returningToBattlefield = effect.destination() == GraveyardChoiceDestination.BATTLEFIELD;
        Permanent returnedPermanent = null;
        if (returningToBattlefield) {
            graveyardService.beginGraveyardLeaveBatch(gameData);
        }
        try {
            permanentRemovalService.removeCardFromGraveyardById(gameData, targetCard.getId());

            if (effect.destination() == GraveyardChoiceDestination.BATTLEFIELD) {
                UUID enteringControllerId = destinationPlayerId;
                if (effect.grantHaste() || effect.exileAtEndStep() || effect.exileAtYourNextEndStep()
                        || effect.sacrificeAtEndStep()) {
                    returnedPermanent = putCardOntoBattlefieldWithHasteAndExile(gameData, destinationPlayerId, targetCard,
                            effect.grantHaste(), effect.exileAtEndStep(), effect.sacrificeAtEndStep(),
                            effect.exileIfLeavesBattlefield(), effect.enterTapped(), effect.enterAttacking(),
                            effect.exileAtYourNextEndStep(), losesAllAbilitiesBeforeEntering(effect), entry.getCard(),
                            permanent -> {
                                if (effect.underOwnersControl()) {
                                    permanent.setPutOntoBattlefieldBy(entry.getControllerId());
                                }
                                applyGrantsAsEntering(gameData, entry, effect, enteringControllerId, permanent);
                                instructReturnCounters(gameData, permanent, effect, entry,
                                        enteringControllerId);
                            });
                    limitHasteToThisTurn(gameData, effect, returnedPermanent);
                } else {
                    returnedPermanent = putCardOntoBattlefield(gameData, destinationPlayerId, targetCard,
                            effect.grantColor(), effect.grantSubtype(), effect.enterTapped(), effect.enterAttacking(),
                            null, losesAllAbilitiesBeforeEntering(effect), 0,
                            permanent -> {
                                permanent.setEnteredFromGraveyardOwnerId(targetOwnerId);
                                if (effect.underOwnersControl()) {
                                    permanent.setPutOntoBattlefieldBy(entry.getControllerId());
                                }
                                applyGrantsAsEntering(gameData, entry, effect, enteringControllerId, permanent);
                                instructReturnCounters(gameData, permanent, effect, entry,
                                        enteringControllerId);
                            });
                }
            } else {
                moveCardToDestination(gameData, destinationPlayerId, targetCard, effect.destination(),
                        effect.grantColor(), effect.grantSubtype(), effect.enterTapped());
            }
        } finally {
            if (returningToBattlefield) {
                graveyardService.endGraveyardLeaveBatch(gameData);
            }
        }

        if (effect.destination() == GraveyardChoiceDestination.BATTLEFIELD) {
            FinishGraveyardReturnEffect rest = new FinishGraveyardReturnEffect(effect, destinationPlayerId, targetCard,
                    targetOwnerId);
            if (returnedPermanent != null && entry.getResolvingEffectIndex() >= 0
                    && gameQueryService.findPermanentById(gameData, returnedPermanent.getId()) == null
                    && gameData.interaction.isAwaitingInput()) {
                // A choice about how it enters is still open: it gets the rest once that is answered and it has entered.
                entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(rest));
            } else {
                finishReturn(gameData, entry, rest);
            }
        }

        if (effect.gainLifeEqualToManaValue()) {
            applyLifeGainEqualToManaValue(gameData, controllerId, targetCard);
        }

    }

    private boolean matchesReturnCardFilter(GameData gameData, StackEntry entry,
                                             ReturnCardFromGraveyardEffect effect, Card card,
                                             UUID sourceCardId) {
        if (card == null) {
            return false;
        }
        if ((card.isToken() || gameData.dynamicTokenCardIds.contains(card.getId())) && !card.isTokenCard()) {
            return false;
        }
        if (effect.requiresManaValueEqualsX()
                && gameData.manaValueOf(card) != entry.getXValue()) {
            return false;
        }
        if (effect.requiresManaValueAtMostX()
                && gameData.manaValueOf(card) > entry.getXValue()) {
            return false;
        }
        if (entry.getGraveyardTargetMaxManaValue() != null) {
            if (gameData.manaValueOf(card) > entry.getGraveyardTargetMaxManaValue()) {
                return false;
            }
        } else if (effect.dynamicMaxManaValue() != null) {
            Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
            int maximum = amountEvaluationService.evaluate(gameData, effect.dynamicMaxManaValue(),
                    com.github.laxika.magicalvibes.service.effect.AmountContext.forStackEntry(entry, source));
            if (gameData.manaValueOf(card) > maximum) {
                return false;
            }
        }
        UUID cardOwnerId = card.getOwnerId() != null
                ? card.getOwnerId()
                : gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        if (effect.filter() instanceof com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithImprintedCardPredicate
                && entry.getDiscardedCardSnapshot() != null) {
            // The card exiled by this activation, snapshotted at activation, so a later activation
            // that re-imprints the source does not change what this one shares a type with.
            Card exiledByActivation = entry.getDiscardedCardSnapshot();
            return java.util.Arrays.stream(CardType.values())
                    .anyMatch(type -> gameQueryService.cardHasType(card, type, gameData, cardOwnerId)
                            && gameQueryService.cardHasType(exiledByActivation, type, gameData,
                            exiledByActivation.getOwnerId()));
        }
        return effect.filter() == null
                || predicateEvaluationService.matchesCardPredicate(
                card, effect.filter(), sourceCardId, gameData, cardOwnerId,
                entry.getSourcePermanentId(), entry.getTriggeringPermanentPowerAtTrigger(),
                entry.getXValue(), entry.getSourcePermanentSnapshot(),
                entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY ? entry.getEventValue() : null,
                entry.getGainLink());
    }

    /** The permanent {@code card} entered as, whoever's control it entered under and whatever it copies, or {@code null}. */
    private static Permanent enteredFrom(GameData gameData, Card card) {
        return gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> permanent.getCard().getId().equals(card.getId())
                        || permanent.getOriginalCard().getId().equals(card.getId()))
                .findFirst()
                .orElse(null);
    }

    /** What a return does with its card once it is on the battlefield: {@code rest} of a return, right away or after a choice. */
    void finishReturn(GameData gameData, StackEntry entry, FinishGraveyardReturnEffect rest) {
        applyBattlefieldReturnRiders(gameData, rest.controllerId(), rest.card(), rest.returnEffect(), entry);
        Permanent entered = enteredFrom(gameData, rest.card());
        if (entered != null && rest.graveyardOwnerId() != null
                && !rest.graveyardOwnerId().equals(rest.controllerId())) {
            // It must go to its owner's graveyard when it dies.
            trackStolenCreature(gameData, entered.getId(), rest.controllerId(), rest.graveyardOwnerId());
        }
    }

    /**
     * What the return says the permanent "is" or "has" ("it's a 1/1 Spirit creature with flying"), in effect as it
     * enters (CR 611.2e), so its entry replacements and the abilities that watch it enter see it.
     */
    private void applyGrantsAsEntering(GameData gameData, StackEntry entry, ReturnCardFromGraveyardEffect effect,
                                       UUID controllerId, Permanent permanent) {
        if (effect.battlefieldEffectGrants() == null) {
            return;
        }
        for (CardEffect grant : effect.battlefieldEffectGrants()) {
            if (!appliesAsEntering(effect, grant)) {
                continue;
            }
            CardEffect applied = grant;
            if (grant instanceof GrantKeywordEffect keywordGrant) {
                Set<Keyword> keywords = GainableAbilities.keywordsAsEntering(gameQueryService, gameData, permanent,
                        controllerId, keywordGrant.keywords());
                if (keywords.isEmpty()) {
                    continue;
                }
                applied = new GrantKeywordEffect(keywords, keywordGrant.subject(), Duration.PERMANENT);
            }
            gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(),
                    entry == null ? permanent.getOriginalCard().getName() : entry.getCard().getName(),
                    entry == null ? null : entry.getSourcePermanentId(),
                    entry == null ? controllerId : entry.getControllerId(), applied, permanent.getId(), null, null,
                    effect.battlefieldEffectGrantDuration() == null
                            ? Duration.PERMANENT : effect.battlefieldEffectGrantDuration(), 0));
        }
    }

    /** Whether {@code grant} is what the permanent is or has as it enters, not what it becomes or gains afterwards. */
    private static boolean appliesAsEntering(ReturnCardFromGraveyardEffect effect, CardEffect grant) {
        return grant instanceof GrantColorEffect || grant instanceof SetCardTypesEffect
                || grant instanceof GrantCardTypeEffect || grant instanceof GrantSubtypeEffect
                || grant instanceof SetBasePowerToughnessEffect
                || grant instanceof GrantKeywordEffect keywordGrant
                && Duration.PERMANENT.equals(keywordGrant.duration())
                && (effect.battlefieldEffectGrantDuration() == null
                || Duration.PERMANENT.equals(effect.battlefieldEffectGrantDuration()));
    }

    /**
     * Applies the riders of a {@link ReturnCardFromGraveyardEffect} that act on the returned permanent once it is
     * on the battlefield (the exile-if-leaves replacement, the keywords and effects it is granted). The counters it
     * returns with are instructed before it enters ({@link #instructReturnCounters}).
     */
    private void applyBattlefieldReturnRiders(GameData gameData, UUID controllerId, Card card,
                                              ReturnCardFromGraveyardEffect effect, StackEntry entry) {
        Permanent p = enteredFrom(gameData, card);
        if (p == null) {
            return;
        }
        if (effect.exileIfLeavesBattlefield()) {
            p.setExileIfLeavesBattlefield(true);
        }
        Set<Keyword> gainedKeywords = effect.grantKeywords() == null ? Set.of()
                : GainableAbilities.keywords(gameQueryService, gameData, p, effect.grantKeywords());
        if (!gainedKeywords.isEmpty()) {
            gameData.addEffectOnPermanent(entry != null ? entry.getCard().getName() : card.getName(),
                    entry != null ? entry.getSourcePermanentId() : null,
                    entry != null ? entry.getControllerId() : controllerId,
                    new GrantKeywordEffect(gainedKeywords, Subjects.target()), p.getId(),
                    Duration.PERMANENT);
        }
        if (effect.battlefieldEffectGrants() != null) {
            String sourceCardName = entry == null ? card.getName() : entry.getCard().getName();
            UUID sourcePermanentId = entry == null ? null : entry.getSourcePermanentId();
            for (CardEffect grantedEffect : effect.battlefieldEffectGrants()) {
                if (appliesAsEntering(effect, grantedEffect)) {
                    continue;
                }
                if (grantedEffect instanceof LosesAllAbilitiesEffect
                        && gameData.losesAllAbilitiesByEffect(p.getId())) {
                    // It already had no abilities as it entered.
                    continue;
                }
                Duration grantDuration = effect.battlefieldEffectGrantDuration() == null
                        ? Duration.PERMANENT : effect.battlefieldEffectGrantDuration();
                if (Duration.PERMANENT.equals(grantDuration)
                        && grantedEffect instanceof GrantKeywordEffect keywordGrant) {
                    grantDuration = keywordGrant.duration();
                }
                gameData.addFloatingEffect(new FloatingContinuousEffect(
                        UUID.randomUUID(), sourceCardName, sourcePermanentId, controllerId,
                        grantedEffect, p.getId(), null, null, grantDuration, 0));
            }
        }
    }

    /**
     * Instructs {@code permanent}, before it enters, to enter with every counter {@code effect} returns it with: its
     * {@code enterWithCounter} and its +1/+1 counters. They join the other counters it enters
     * with as one event (CR 122.6), so each kind's counter replacements apply once.
     */
    private void instructReturnCounters(GameData gameData, Permanent permanent, ReturnCardFromGraveyardEffect effect,
                                        StackEntry entry, UUID controllerId) {
        if (effect.enterWithCounter() != null && effect.enterWithCounterCount() > 0) {
            permanent.enterWithCounters(effect.enterWithCounter(), effect.enterWithCounterCount());
        }
        if (effect.plusOneCounterCount() != null) {
            permanent.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE,
                    plusOneCounterCount(gameData, controllerId, effect, entry));
        }
    }

    /** {@code effect}'s number of +1/+1 counters, counted for the resolving {@code entry} (its X), if there is one. */
    private int plusOneCounterCount(GameData gameData, UUID controllerId, ReturnCardFromGraveyardEffect effect,
                                    StackEntry entry) {
        return Math.max(0, amountEvaluationService.evaluate(gameData, effect.plusOneCounterCount(), entry != null
                ? AmountContext.forStackEntry(entry, gameQueryService.findPermanentById(gameData,
                        entry.getSourcePermanentId()))
                : new AmountContext(controllerId, null, null, 0, 0)));
    }

    /**
     * An Aura that enchants a card in a graveyard (Animate Dead) returned to the battlefield enters
     * attached to a card of its controller's choice that it could have enchanted as a spell.
     *
     * @return {@code true} if {@code auraCard} enchants a graveyard card, so the usual permanent or
     *         player attachment doesn't apply (the Aura stays in the graveyard when no card qualifies)
     */
    private boolean beginGraveyardCardAuraAttachment(GameData gameData, StackEntry entry,
                                                     ReturnCardFromGraveyardEffect effect, Card auraCard,
                                                     UUID auraOwnerId, UUID controllerId) {
        if (!auraAttachmentService.enchantsGraveyardCard(auraCard)) {
            return false;
        }
        UUID auraControllerId = effect.underOwnersControl() && auraOwnerId != null ? auraOwnerId : controllerId;
        List<Card> candidates = auraAttachmentService.enchantableObjects(gameData, auraCard, auraControllerId)
                .graveyardCards();
        if (candidates.isEmpty()) {
            gameLogService.append(gameData, GameLog.textCardText(entry.getDescription() + " leaves ",
                    auraCard, " in the graveyard because it cannot legally enchant anything."));
            return true;
        }
        permanentRemovalService.removeCardFromGraveyardById(gameData, auraCard.getId());
        interactionHandlerRegistry.begin(gameData, PendingInteraction.GraveyardChoice
                .builder(auraControllerId, IntStream.range(0, candidates.size()).boxed().toList(),
                        GraveyardChoiceDestination.ENCHANT_GRAVEYARD_CARD,
                        "Choose a card in a graveyard for " + auraCard.getName() + " to enchant.")
                .cardPool(candidates)
                .mandatory(true)
                .mayAbilityContext(auraCard, auraControllerId, List.of(), null)
                .build());
        return true;
    }

    /** Puts an Aura onto the battlefield attached to the chosen graveyard card; its enter ability does the rest. */
    public void putAuraOntoBattlefieldEnchantingGraveyardCard(GameData gameData, UUID controllerId, Card auraCard,
                                                              Card enchantedCard) {
        Permanent auraPermanent = new Permanent(auraCard);
        auraPermanent.setAttachedTo(enchantedCard.getId());
        auraPermanent.setEnteredFromZone(Zone.GRAVEYARD);
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, auraPermanent);
        gameLogService.append(gameData, GameLog.builder().card(auraCard)
                .text(" enters the battlefield attached to ").card(enchantedCard)
                .text(" under " + gameData.playerIdToName.get(controllerId) + "'s control.").build());
        handleCreatureEtbAndLegendRule(gameData, controllerId, auraPermanent, auraCard);
    }

    private boolean losesAllAbilitiesBeforeEntering(ReturnCardFromGraveyardEffect effect) {
        return effect.battlefieldEffectGrants() != null
                && effect.battlefieldEffectGrants().stream()
                .anyMatch(LosesAllAbilitiesEffect.class::isInstance);
    }

    public void resolveReturnAll(GameData gameData, StackEntry entry, ReturnCardFromGraveyardEffect effect,
                                  UUID controllerId, UUID sourceCardId) {
        if (effect.destination() == GraveyardChoiceDestination.BATTLEFIELD
                && effect.attachmentTarget() != null) {
            // "Return each Aura card … Only creatures can be enchanted this way": the batch asks what each enchants
            // among the hosts the return allows (GraveyardReturnRiders.hostRestriction).
            Map<UUID, List<Card>> aurasByGraveyard = new LinkedHashMap<>();
            gameData.playerGraveyards.forEach((graveyardOwnerId, graveyard) -> {
                if (effect.source() != GraveyardSearchScope.ALL_GRAVEYARDS && !graveyardOwnerId.equals(controllerId)) {
                    return;
                }
                List<Card> auras = graveyard.stream().filter(Card::isAura)
                        .filter(card -> matchesReturnCardFilter(gameData, entry, effect, card, sourceCardId))
                        .toList();
                if (!auras.isEmpty()) {
                    aurasByGraveyard.put(graveyardOwnerId, auras);
                }
            });
            returnToBattlefieldTogether(gameData, effect, controllerId, aurasByGraveyard);
            return;
        }

        if (effect.source() == GraveyardSearchScope.ALL_GRAVEYARDS
                && effect.fromBattlefieldThisTurn()) {
            resolveTrackedReturnAllFromAllGraveyards(gameData, entry, effect, controllerId, sourceCardId);
            return;
        }

        List<Card> graveyard = gameData.playerGraveyards.get(controllerId);

        if (effect.thisTurnOnly() || effect.fromBattlefieldThisTurn()) {
            Set<UUID> trackedIds;
            String sourceLabel;
            if (effect.fromBattlefieldThisTurn()) {
                trackedIds = com.github.laxika.magicalvibes.model.rules.DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory());
                sourceLabel = "from the battlefield";
            } else {
                trackedIds = com.github.laxika.magicalvibes.model.rules.DepartureHistory.creatureCardIdsPutIntoGraveyardFromBattlefield(
                        gameData.turnHistory());
                sourceLabel = "from the battlefield";
            }

            if (graveyard == null || graveyard.isEmpty() || trackedIds.isEmpty()) {
                String logEntry = entry.getDescription() + " - no cards were put into your graveyard " + sourceLabel + " this turn.";
                gameLogService.append(gameData, GameLog.text(logEntry));
                return;
            }

            List<Card> toReturn = new ArrayList<>();
            for (Card card : graveyard) {
                if (!card.isToken()
                        && trackedIds.contains(card.getId())
                        && matchesReturnCardFilter(gameData, entry, effect, card, sourceCardId)) {
                    toReturn.add(card);
                }
            }

            if (toReturn.isEmpty()) {
                String logEntry = entry.getDescription() + " - no cards were put into your graveyard " + sourceLabel + " this turn.";
                gameLogService.append(gameData, GameLog.text(logEntry));
                return;
            }

            boolean toBattlefield = effect.destination() == GraveyardChoiceDestination.BATTLEFIELD;
            String destinationLabel = toBattlefield ? " from graveyard to the battlefield." : " from graveyard to hand.";
            String playerName = gameData.playerIdToName.get(controllerId);
            GameLog.Builder builder = GameLog.builder().text(playerName + " returns ");
            appendCardList(builder, toReturn);
            builder.text(destinationLabel);
            gameLogService.append(gameData, builder.build());
            log.info("Game {} - {} returns {} card(s) from graveyard to {}",
                    gameData.id, playerName, toReturn.size(), toBattlefield ? "battlefield" : "hand");
            if (toBattlefield) {
                returnToBattlefieldTogether(gameData, effect, controllerId, Map.of(controllerId, toReturn));
                return;
            }
            graveyardService.beginGraveyardLeaveBatch(gameData);
            try {
                for (Card card : toReturn) {
                    graveyard.remove(card);
                    graveyardService.notifyCardsLeftGraveyard(gameData, controllerId, card);
                    keepOwnAbilityBoundToMovedSource(gameData, entry, card);
                    permanentRemovalService.addCardToHandFromGraveyard(gameData, controllerId, controllerId, card);
                }
            } finally {
                graveyardService.endGraveyardLeaveBatch(gameData);
            }
            return;
        }

        // CR 400.7: a trigger that returns its own card refers to one stay in the graveyard; once the card has
        // left and re-entered it is a new object and the return does nothing.
        if (effect.filter() instanceof com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate
                && entry != null && entry.getCard() != null && entry.sourceCardGraveyardEntryVersion() >= 0
                && gameData.graveyardEntryVersion(entry.getSourceObjectCardId())
                != entry.sourceCardGraveyardEntryVersion()) {
            return;
        }

        // Return all matching — collect from either controller's graveyard or all graveyards. A card returning
        // itself is searched for wherever it landed: its owner's graveyard, which isn't the controller's
        // when another player controlled the permanent it came from (Eye of Nidhogg on a stolen creature).
        Map<UUID, List<Card>> graveyardsToSearch = new LinkedHashMap<>();
        if (effect.source() == GraveyardSearchScope.ALL_GRAVEYARDS
                || effect.filter() instanceof com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate) {
            for (Map.Entry<UUID, List<Card>> gyEntry : gameData.playerGraveyards.entrySet()) {
                if (gyEntry.getValue() != null && !gyEntry.getValue().isEmpty()) {
                    graveyardsToSearch.put(gyEntry.getKey(), gyEntry.getValue());
                }
            }
        } else {
            if (graveyard != null && !graveyard.isEmpty()) {
                graveyardsToSearch.put(controllerId, graveyard);
            }
        }

        Map<UUID, List<Card>> cardsByGraveyard = new LinkedHashMap<>();
        for (Map.Entry<UUID, List<Card>> gyEntry : graveyardsToSearch.entrySet()) {
            List<Card> matching = new ArrayList<>();
            for (Card card : gyEntry.getValue()) {
                if (matchesReturnCardFilter(gameData, entry, effect, card, sourceCardId)) {
                    matching.add(card);
                }
            }
            if (!matching.isEmpty()) {
                cardsByGraveyard.put(gyEntry.getKey(), matching);
            }
        }

        if (cardsByGraveyard.isEmpty()) {
            return;
        }

        String playerName = gameData.playerIdToName.get(controllerId);
        String destName = switch (effect.destination()) {
            case HAND -> "hand";
            case TOP_OF_OWNERS_LIBRARY -> "the top of the library";
            case BOTTOM_OF_OWNERS_LIBRARY -> "the bottom of the library";
            default -> "the battlefield" + (effect.enterTapped() && effect.enterAttacking() ? " tapped and attacking"
                    : effect.enterTapped() ? " tapped" : effect.enterAttacking() ? " attacking" : "");
        };
        List<Card> returnedCards = cardsByGraveyard.values().stream().flatMap(List::stream).toList();
        GameLog.Builder builder = GameLog.builder().text(playerName + " puts ");
        appendCardList(builder, returnedCards);
        builder.text(" onto " + destName + " from "
                + (effect.source() == GraveyardSearchScope.ALL_GRAVEYARDS ? "all graveyards" : "graveyard") + ".");
        gameLogService.append(gameData, builder.build());
        log.info("Game {} - {} puts {} onto {} from graveyards", gameData.id, playerName,
                returnedCards.stream().map(Card::getName).reduce((a, b) -> a + ", " + b).orElse(""), destName);

        if (effect.destination() != GraveyardChoiceDestination.HAND
                && effect.destination() != GraveyardChoiceDestination.TOP_OF_OWNERS_LIBRARY
                && effect.destination() != GraveyardChoiceDestination.BOTTOM_OF_OWNERS_LIBRARY) {
            returnToBattlefieldTogether(gameData, effect, controllerId, cardsByGraveyard);
            return;
        }

        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            for (Map.Entry<UUID, List<Card>> cardsEntry : cardsByGraveyard.entrySet()) {
                UUID graveyardOwnerId = cardsEntry.getKey();
                List<Card> gy = graveyardsToSearch.get(graveyardOwnerId);
                for (Card card : cardsEntry.getValue()) {
                    gy.remove(card);
                    graveyardService.notifyCardsLeftGraveyard(gameData, graveyardOwnerId, card);
                    keepOwnAbilityBoundToMovedSource(gameData, entry, card);
                    if (effect.destination() == GraveyardChoiceDestination.HAND) {
                        permanentRemovalService.addCardToHandFromGraveyard(
                                gameData, graveyardOwnerId, graveyardOwnerId, card);
                    } else if (effect.destination() == GraveyardChoiceDestination.TOP_OF_OWNERS_LIBRARY) {
                        gameData.playerDecks.get(graveyardOwnerId).addFirst(card);
                    } else {
                        gameData.playerDecks.get(graveyardOwnerId).addLast(card);
                    }
                }
            }
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }
    }

    private void resolveTrackedReturnAllFromAllGraveyards(
            GameData gameData, StackEntry entry, ReturnCardFromGraveyardEffect effect,
            UUID controllerId, UUID sourceCardId) {
        Map<UUID, Set<UUID>> trackedCardsByGraveyard = effect.fromBattlefieldThisTurn()
                ? cardIdsPutIntoEachGraveyardFromBattlefield(gameData)
                : ZoneMoveHistory.cardIdsInGraveyardsSinceArrival(gameData.turnHistory());
        returnTrackedCardsFromAllGraveyards(gameData, entry, effect, controllerId, sourceCardId,
                trackedCardsByGraveyard, entry.getDescription() + " - no cards were put into graveyards from anywhere this turn.");
    }

    /**
     * Returns the cards a {@link ReturnCardFromGraveyardEffect#cards()} subject named, those still in a graveyard and
     * matching the effect's filter, all at once ("return each card put into a graveyard this way to the battlefield
     * under your control"). {@code cardIdsByGraveyard} holds the subject's cards by the player whose graveyard each is
     * in; nothing is logged when none is left to return.
     */
    public void resolveReturnOfCards(GameData gameData, StackEntry entry, ReturnCardFromGraveyardEffect effect,
                                     UUID controllerId, UUID sourceCardId, Map<UUID, Set<UUID>> cardIdsByGraveyard) {
        Map<UUID, Set<UUID>> mutable = new LinkedHashMap<>();
        cardIdsByGraveyard.forEach((ownerId, ids) -> mutable.put(ownerId, new LinkedHashSet<>(ids)));
        returnTrackedCardsFromAllGraveyards(gameData, entry, effect, controllerId, sourceCardId, mutable, null);
    }

    /**
     * The cards put into a graveyard from the battlefield this turn ({@link com.github.laxika.magicalvibes.model.rules.DepartureHistory}), for every graveyard: a card
     * that qualifies is in the graveyard it was put into.
     */
    private static Map<UUID, Set<UUID>> cardIdsPutIntoEachGraveyardFromBattlefield(GameData gameData) {
        Set<UUID> cardIds = com.github.laxika.magicalvibes.model.rules.DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory());
        Map<UUID, Set<UUID>> byGraveyard = new LinkedHashMap<>();
        gameData.playerGraveyards.keySet().forEach(ownerId -> byGraveyard.put(ownerId, cardIds));
        return byGraveyard;
    }

    private void returnTrackedCardsFromAllGraveyards(
            GameData gameData, StackEntry entry, ReturnCardFromGraveyardEffect effect,
            UUID controllerId, UUID sourceCardId, Map<UUID, Set<UUID>> trackedCardsByGraveyard, String noneLog) {
        Map<UUID, List<Card>> cardsByGraveyard = new LinkedHashMap<>();
        for (Map.Entry<UUID, List<Card>> graveyardEntry : gameData.playerGraveyards.entrySet()) {
            Set<UUID> trackedIds = trackedCardsByGraveyard.get(graveyardEntry.getKey());
            if (trackedIds == null || trackedIds.isEmpty()) {
                continue;
            }
            List<Card> matchingCards = new ArrayList<>();
            for (Card card : graveyardEntry.getValue()) {
                if (!card.isToken()
                        && trackedIds.contains(card.getId())
                        && matchesReturnCardFilter(gameData, entry, effect, card, sourceCardId)) {
                    matchingCards.add(card);
                }
            }
            if (!matchingCards.isEmpty()) {
                cardsByGraveyard.put(graveyardEntry.getKey(), matchingCards);
            }
        }

        if (cardsByGraveyard.isEmpty()) {
            if (noneLog != null) {
                gameLogService.append(gameData, GameLog.text(noneLog));
            }
            return;
        }

        boolean toBattlefield = effect.destination() == GraveyardChoiceDestination.BATTLEFIELD;
        String playerName = gameData.playerIdToName.get(controllerId);
        GameLog.Builder builder = GameLog.builder().text(playerName + " puts ");
        appendCardList(builder, cardsByGraveyard.values().stream().flatMap(List::stream).toList());
        builder.text(" onto " + (toBattlefield ? "the battlefield" : "hand") + " from all graveyards.");
        gameLogService.append(gameData, builder.build());

        if (toBattlefield) {
            returnToBattlefieldTogether(gameData, effect, controllerId, cardsByGraveyard);
            return;
        }
        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            for (Map.Entry<UUID, List<Card>> cardsEntry : cardsByGraveyard.entrySet()) {
                UUID graveyardOwnerId = cardsEntry.getKey();
                List<Card> graveyard = gameData.playerGraveyards.get(graveyardOwnerId);
                UUID handOwnerId = effect.destination() == GraveyardChoiceDestination.HAND
                        || effect.underOwnersControl() ? graveyardOwnerId : controllerId;
                for (Card card : cardsEntry.getValue()) {
                    graveyard.remove(card);
                    graveyardService.notifyCardsLeftGraveyard(gameData, graveyardOwnerId, card);
                    keepOwnAbilityBoundToMovedSource(gameData, entry, card);
                    permanentRemovalService.addCardToHandFromGraveyard(gameData, graveyardOwnerId, handOwnerId, card);
                }
            }
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }
    }

    /**
     * Puts the cards a return-all found onto the battlefield as one batch ({@link BattlefieldEntryBatchSupport}): every
     * card's pre-entry choices are asked in turn while all of them are still in their graveyards, then they enter
     * together, so each one's entry triggers see the others (CR 614.12, 603.6a). Each carries the return's riders
     * ({@link GraveyardReturnRiders}), which the batch gives it as it enters ({@link #prepareReturnedEntry}) and once it
     * is on the battlefield ({@link #finishReturnedEntries}). A card returned under its owner's control enters under
     * that player's; any other under {@code controllerId}'s. A card that can't enter stays in its graveyard.
     */
    private void returnToBattlefieldTogether(GameData gameData, ReturnCardFromGraveyardEffect effect,
                                             UUID controllerId, Map<UUID, List<Card>> cardsByGraveyard) {
        GraveyardReturnRiders riders = GraveyardReturnRiders.of(effect);
        PutCardsOntoBattlefieldEffect.EnteringAs attacking = effect.enterAttacking()
                ? PutCardsOntoBattlefieldEffect.EnteringAs.ATTACKING : null;
        List<BattlefieldEntryCard> entering = new ArrayList<>();
        cardsByGraveyard.forEach((graveyardOwnerId, cards) -> {
            for (Card card : cards) {
                UUID recipientId = !effect.underOwnersControl() ? controllerId
                        : card.getOwnerId() == null ? graveyardOwnerId : card.getOwnerId();
                entering.add(new BattlefieldEntryCard(recipientId, graveyardOwnerId, card, Zone.GRAVEYARD, null)
                        .withTapped(effect.enterTapped())
                        .withEntering(attacking)
                        .withReturnRiders(riders)
                        .putBy(controllerId));
            }
        });
        battlefieldEntryBatchSupport.begin(gameData, entering);
    }

    /**
     * Gives the permanent of a card a graveyard return puts onto the battlefield what the return gives it as it enters,
     * before its own pre-entry choices are asked: the color and creature type it "is" and no abilities when the return
     * takes them (CR 611.2e), and the counters it returns with ({@link #instructReturnCounters}, CR 614.1c); its granted
     * haste is given here too. The entry batch calls this once for each member that carries
     * {@link BattlefieldEntryCard#returnRiders()}; it returns the riders marked as given. Another return's riders
     * are its handler's ({@link GraveyardReturnRidersHandler}).
     */
    public GraveyardReturnRiders prepareReturnedEntry(GameData gameData, BattlefieldEntryCard entering,
                                                      Permanent permanent) {
        if (!(entering.returnRiders().effect() instanceof ReturnCardFromGraveyardEffect effect)) {
            return ridersHandler(entering.returnRiders().effect()).prepareReturnedEntry(gameData, entering, permanent);
        }
        UUID controllerId = entering.controllerId();
        Card card = entering.card();
        applyPermanentGrants(gameData, controllerId, permanent, effect.grantColor(), effect.grantSubtype());
        if (losesAllAbilitiesBeforeEntering(effect)) {
            // It has no abilities as it enters, so its own entry abilities don't apply.
            gameData.addEffectOnPermanent(card.getName(), null, controllerId,
                    new LosesAllAbilitiesEffect(Subjects.target(), Duration.PERMANENT), permanent.getId(),
                    Duration.PERMANENT);
        }
        if (effect.grantHaste()) {
            gameData.addEffectOnPermanent(card.getName(), permanent.getId(), controllerId,
                    new GrantKeywordEffect(Keyword.HASTE, Subjects.target()), permanent.getId(),
                    effect.hasteUntilEndOfTurn() ? Duration.UNTIL_END_OF_TURN : Duration.PERMANENT);
        }
        applyGrantsAsEntering(gameData, resolvingEntry(gameData), effect, controllerId, permanent);
        instructReturnCounters(gameData, permanent, effect, resolvingEntry(gameData), controllerId);
        return entering.returnRiders().given();
    }

    /**
     * A member of an entry batch that a graveyard return put there: {@code permanent} is what it entered as, or
     * {@code null} when it was put but its entry was replaced.
     */
    public record ReturnedEntry(BattlefieldEntryCard entering, Permanent permanent) {}

    /**
     * What a graveyard return does to the cards of its batch once they are on the battlefield (CR 614.12): each
     * is exiled if it would leave, gets its delayed exile or sacrifice at end step and the riders of
     * {@link #applyBattlefieldReturnRiders}. Called by the entry batch
     * after its members are placed, before their entry abilities. The members of another return go to its handler ({@link GraveyardReturnRidersHandler}), each return's together.
     */
    public void finishReturnedEntries(GameData gameData, List<ReturnedEntry> returned) {
        Map<CardEffect, List<ReturnedEntry>> handledElsewhere = new LinkedHashMap<>();
        List<ReturnedEntry> returnedAll = new ArrayList<>();
        for (ReturnedEntry returnedEntry : returned) {
            CardEffect returnEffect = returnedEntry.entering().returnRiders().effect();
            if (returnEffect instanceof ReturnCardFromGraveyardEffect) {
                returnedAll.add(returnedEntry);
            } else {
                handledElsewhere.computeIfAbsent(returnEffect, ignored -> new ArrayList<>()).add(returnedEntry);
            }
        }
        handledElsewhere.forEach((returnEffect, entries) ->
                ridersHandler(returnEffect).finishReturnedEntries(gameData, returnEffect, entries));
        StackEntry entry = resolvingEntry(gameData);
        for (ReturnedEntry returnedEntry : returnedAll) {
            BattlefieldEntryCard entering = returnedEntry.entering();
            Permanent permanent = returnedEntry.permanent();
            ReturnCardFromGraveyardEffect effect = (ReturnCardFromGraveyardEffect) entering.returnRiders().effect();
            UUID controllerId = permanent == null ? null
                    : gameQueryService.findPermanentController(gameData, permanent.getId());
            if (controllerId == null) {
                continue;
            }
            keepOwnAbilityBoundToMovedSource(gameData, entry, entering.card());
            if (effect.exileIfLeavesBattlefield()) {
                // Unearth's second clause (CR 702.84a): if it would leave the battlefield for any other reason,
                // exile it instead.
                permanent.setExileIfLeavesBattlefield(true);
            }
            scheduleEndStepRemoval(gameData, effect, controllerId, permanent);
            applyBattlefieldReturnRiders(gameData, controllerId, entering.card(), effect, entry);
        }
    }

    /**
     * "Exile it (sacrifice it) at the beginning of the next end step" or "of your next end step": a delayed triggered
     * ability of the return (CR 603.7a, 603.7d).
     */
    private static void scheduleEndStepRemoval(GameData gameData, ReturnCardFromGraveyardEffect effect,
                                               UUID controllerId, Permanent permanent) {
        if (effect.exileAtEndStep() || effect.exileAtYourNextEndStep()) {
            DelayedPermanentActions.scheduleForResolution(gameData, controllerId, permanent,
                    new DelayedPermanentAction(permanent.getId(), DelayedPermanentActionKind.EXILE_AT_END_STEP),
                    effect.exileAtYourNextEndStep() ? ActivePlayer.YOU : ActivePlayer.ANY);
        }
        if (effect.sacrificeAtEndStep()) {
            DelayedPermanentActions.scheduleForResolution(gameData, controllerId, permanent,
                    new DelayedPermanentAction(permanent.getId(), DelayedPermanentActionKind.SACRIFICE_AT_END_STEP),
                    ActivePlayer.ANY);
        }
    }

    private GraveyardReturnRidersHandler ridersHandler(CardEffect effect) {
        return ridersHandlers.stream()
                .filter(handler -> handler.handledEffect() == effect.getClass())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No graveyard return riders handler for " + effect));
    }

    /** The spell or ability resolving now, or the one parked on a prompt mid-resolution. */
    static StackEntry resolvingEntry(GameData gameData) {
        return gameData.resolvingEntry != null ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
    }

    public void resolveReturnAtRandom(GameData gameData, StackEntry entry, ReturnCardFromGraveyardEffect effect,
                                        UUID controllerId, UUID sourceCardId) {
        List<Card> graveyard = gameData.playerGraveyards.get(controllerId);
        String filterLabel = CardPredicateUtils.describeFilter(effect.filter());

        if (graveyard == null || graveyard.isEmpty()) {
            String logEntry = entry.getDescription() + " — no " + filterLabel + "s in graveyard.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            return;
        }

        List<Card> matchingCards = new ArrayList<>();
        for (Card card : graveyard) {
            if (matchesReturnCardFilter(gameData, entry, effect, card, sourceCardId)) {
                matchingCards.add(card);
            }
        }

        if (matchingCards.isEmpty()) {
            String logEntry = entry.getDescription() + " — no " + filterLabel + "s in graveyard.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            return;
        }

        int count = Math.min(effect.randomCount(), matchingCards.size());
        List<Card> returnedCards = new ArrayList<>();
        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            for (int i = 0; i < count; i++) {
                Card randomCard = gameData.random.pick(matchingCards);
                matchingCards.remove(randomCard);
                graveyard.remove(randomCard);

                boolean toBattlefield = effect.destination() != GraveyardChoiceDestination.HAND;
                graveyardService.notifyCardLeftGraveyard(gameData, controllerId, randomCard);
                if (toBattlefield) {
                    Consumer<Permanent> instructCounters = permanent -> {
                        applyGrantsAsEntering(gameData, null, effect, controllerId, permanent);
                        instructReturnCounters(gameData, permanent, effect, entry, controllerId);
                    };
                    if (effect.grantHaste() || effect.exileAtEndStep() || effect.exileAtYourNextEndStep()
                            || effect.sacrificeAtEndStep()) {
                        putCardOntoBattlefieldWithHasteAndExile(gameData, controllerId, randomCard,
                                effect.grantHaste(), effect.exileAtEndStep(), effect.sacrificeAtEndStep(),
                                effect.exileIfLeavesBattlefield(), effect.enterTapped(), effect.enterAttacking(),
                                effect.exileAtYourNextEndStep(), losesAllAbilitiesBeforeEntering(effect), entry.getCard(),
                                instructCounters);
                    } else {
                        putCardOntoBattlefield(gameData, controllerId, randomCard,
                                effect.grantColor(), effect.grantSubtype(), effect.enterTapped(), effect.enterAttacking(),
                                null, losesAllAbilitiesBeforeEntering(effect), 0, instructCounters);
                    }
                    applyBattlefieldReturnRiders(gameData, controllerId, randomCard, effect, null);
                } else {
                    permanentRemovalService.addCardToHandFromGraveyard(
                            gameData, controllerId, controllerId, randomCard);
                }
                returnedCards.add(randomCard);
            }
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }

        String playerName = gameData.playerIdToName.get(controllerId);
        String destText = effect.destination() == GraveyardChoiceDestination.HAND ? "hand" : "the battlefield";
        GameLog.Builder builder = GameLog.builder().text(playerName + " returns ");
        appendCardList(builder, returnedCards);
        builder.text(" at random from graveyard to " + destText + ".");
        gameLogService.append(gameData, builder.build());
        log.info("Game {} - {} returns {} at random from graveyard to {}",
                gameData.id, playerName, returnedCards.stream().map(Card::getName).reduce((a, b) -> a + ", " + b).orElse(""), destText);
    }

    public void resolveFromControllersGraveyard(GameData gameData, StackEntry entry, ReturnCardFromGraveyardEffect effect,
                                                 UUID controllerId, UUID sourceCardId) {
        List<Card> graveyard = gameData.playerGraveyards.get(controllerId);
        String filterLabel = CardPredicateUtils.describeFilter(effect.filter());

        if (graveyard == null || graveyard.isEmpty()) {
            String logEntry = entry.getDescription() + " — no " + filterLabel + "s in graveyard.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            return;
        }

        List<Integer> matchingIndices = new ArrayList<>();
        for (int i = 0; i < graveyard.size(); i++) {
            if (matchesReturnCardFilter(gameData, entry, effect, graveyard.get(i), sourceCardId)) {
                matchingIndices.add(i);
            }
        }

        if (matchingIndices.isEmpty()) {
            String logEntry = entry.getDescription() + " — no " + filterLabel + "s in graveyard.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            return;
        }

        String destText = effect.destination() == GraveyardChoiceDestination.HAND ? "your hand" : "the battlefield";
        String prompt = "Return a " + filterLabel + " from your graveyard to " + destText + ".";

        PendingInteraction.GraveyardChoice.Builder choice = PendingInteraction.GraveyardChoice
                .builder(controllerId, matchingIndices, effect.destination(), prompt)
                .enterTapped(effect.enterTapped())
                .mandatory(effect.mandatory())
                .enterWithCounter(effect.enterWithCounter(), effect.enterWithCounterCount())
                .gainLifeEqualToManaValue(effect.gainLifeEqualToManaValue());
        if (effect.plusOneCounterCount() != null) {
            choice.enterWithCounter(CounterType.PLUS_ONE_PLUS_ONE,
                    plusOneCounterCount(gameData, controllerId, effect, entry));
        }
        if (effect.grantColor() != null) {
            choice.grantColor(effect.grantColor());
        }
        if (effect.grantSubtype() != null) {
            choice.grantSubtype(effect.grantSubtype());
        }
        Permanent attachHost = effect.attachTo() == null ? null
                : subjectResolutionService.permanent(gameData, entry, effect, effect.attachTo());
        if (attachHost != null) {
            choice.attachToSourcePermanentId(attachHost.getId());
        }

        interactionHandlerRegistry.begin(gameData, choice.build());
    }

    public void resolveFromAllGraveyards(GameData gameData, StackEntry entry, ReturnCardFromGraveyardEffect effect,
                                          UUID controllerId, UUID sourceCardId) {
        List<Card> cardPool = new ArrayList<>();
        // "Those cards" are the cards the resolving spell acted on, else the cards the trigger event was about.
        Set<UUID> eventCardIds = !effect.eventCardIdsOnly() ? Set.of()
                : !entry.getEventCardIds().isEmpty() ? new HashSet<>(entry.getEventCardIds())
                : new HashSet<>(entry.triggeringCardIds());

        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            for (Card card : graveyard) {
                if ((!effect.eventCardIdsOnly() || (eventCardIds.contains(card.getId())
                        && entry.getEventCardGraveyardEntryVersions().getOrDefault(card.getId(),
                                gameData.graveyardEntryVersion(card.getId()))
                        == gameData.graveyardEntryVersion(card.getId())))
                        && matchesReturnCardFilter(gameData, entry, effect, card, sourceCardId)) {
                    cardPool.add(card);
                }
            }
        }

        String filterLabel = CardPredicateUtils.describeFilter(effect.filter());

        if (cardPool.isEmpty()) {
            String logEntry = entry.getDescription() + " — no " + filterLabel + "s in any graveyard.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            return;
        }

        List<Integer> indices = IntStream.range(0, cardPool.size()).boxed().toList();

        String prompt = switch (effect.destination()) {
            case HAND -> "Choose a " + filterLabel + " from a graveyard to put into your hand.";
            case TOP_OF_OWNERS_LIBRARY ->
                    "Choose a " + filterLabel + " from a graveyard to put on top of its owner's library.";
            case BOTTOM_OF_OWNERS_LIBRARY ->
                    "Choose a " + filterLabel + " from a graveyard to put on the bottom of its owner's library.";
            default -> "Choose a " + filterLabel + " from a graveyard to put onto the battlefield under your control.";
        };

        PendingInteraction.GraveyardChoice.Builder choice = PendingInteraction.GraveyardChoice
                .builder(controllerId, indices, effect.destination(), prompt)
                .returnEffect(effect)
                .enterTapped(effect.enterTapped())
                .mandatory(effect.mandatory())
                .enterWithCounter(effect.enterWithCounter(), effect.enterWithCounterCount())
                .cardPool(cardPool);
        if (effect.grantColor() != null) {
            choice.grantColor(effect.grantColor());
        }
        if (effect.grantSubtype() != null) {
            choice.grantSubtype(effect.grantSubtype());
        }
        interactionHandlerRegistry.begin(gameData, choice.build());
    }

    public int processTargetedGraveyardCards(GameData gameData, StackEntry entry,
                                               BiConsumer<List<Card>, Card> cardConsumer,
                                               String logVerbPhrase, String logSuffix) {
        return processTargetedGraveyardTargets(gameData, entry, entry.getTargetCardIds(), cardConsumer,
                logVerbPhrase, logSuffix);
    }

    public int processTargetedGraveyardCards(GameData gameData, StackEntry entry, List<UUID> targetCardIds,
                                               BiConsumer<List<Card>, Card> cardConsumer,
                                               String logVerbPhrase, String logSuffix) {
        return processTargetedGraveyardTargets(gameData, entry, targetCardIds, cardConsumer,
                logVerbPhrase, logSuffix);
    }

    public int processTargetedGraveyardTargets(GameData gameData, StackEntry entry, List<UUID> targetIds,
                                                BiConsumer<List<Card>, Card> cardConsumer,
                                                String logVerbPhrase, String logSuffix) {
        return processTargetedGraveyardTargets(gameData, entry, targetIds, entry.getControllerId(), cardConsumer,
                logVerbPhrase, logSuffix);
    }

    /**
     * Moves each of {@code targetIds} still in a graveyard as the same object it was targeted as, handing it to
     * {@code cardConsumer}, and logs the moved cards as done by {@code actingPlayerId} ("target player shuffles ...":
     * the target player, not the controller). A card {@code cardConsumer} puts back, unable to enter the battlefield,
     * stays where and what it was. Returns how many cards moved.
     */
    public int processTargetedGraveyardTargets(GameData gameData, StackEntry entry, List<UUID> targetIds,
                                                UUID actingPlayerId,
                                                BiConsumer<List<Card>, Card> cardConsumer,
                                                String logVerbPhrase, String logSuffix) {
        if (targetIds == null || targetIds.isEmpty()) {
            return 0;
        }

        List<Card> movedCards = new ArrayList<>();

        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            for (UUID cardId : targetIds) {
                Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                if (card != null && !entry.isTargetCardSameGraveyardObject(
                        cardId, gameData.graveyardEntryVersion(cardId))) {
                    // The card left the graveyard and came back: a new object, no longer the target.
                    continue;
                }
                UUID graveyardOwnerId = card == null
                        ? null
                        : gameQueryService.findGraveyardOwnerById(gameData, cardId);
                if (card != null && graveyardOwnerId == null) {
                    graveyardOwnerId = gameData.playerGraveyards.entrySet().stream()
                            .filter(e -> e.getValue() != null && e.getValue().stream()
                                    .anyMatch(c -> c.getId().equals(cardId)))
                            .map(Map.Entry::getKey)
                            .findFirst()
                            .orElse(null);
                }
                List<Card> graveyard = graveyardOwnerId == null
                        ? null
                        : gameData.playerGraveyards.get(graveyardOwnerId);
                int index = card == null || graveyard == null ? -1 : graveyard.indexOf(card);
                if (index >= 0) {
                    long stay = gameData.graveyardEntryVersion(cardId);
                    graveyard.remove(index);
                    cardConsumer.accept(graveyard, card);
                    if (graveyard.contains(card) && gameData.graveyardEntryVersion(cardId) == stay) {
                        // It couldn't go where it was to (CR 101.3), so it never left: the same object, still a target.
                        graveyard.remove(card);
                        graveyard.add(Math.min(index, graveyard.size()), card);
                        continue;
                    }
                    movedCards.add(card);
                    graveyardService.notifyCardsLeftGraveyard(gameData, graveyardOwnerId, card);
                }
            }
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }

        if (!movedCards.isEmpty()) {
            String playerName = gameData.playerIdToName.get(actingPlayerId);
            GameLog.Builder builder = GameLog.builder().text(playerName + logVerbPhrase);
            appendCardList(builder, movedCards);
            builder.text(logSuffix);
            gameLogService.append(gameData, builder.build());
            log.info("Game {} - {} moved {} card(s) from graveyard", gameData.id, playerName, movedCards.size());
        }
        return movedCards.size();
    }

    public void moveCardToDestination(GameData gameData, UUID playerId, Card card,
                                       GraveyardChoiceDestination destination,
                                       CardColor grantColor, CardSubtype grantSubtype,
                                       boolean enterTapped) {
        String playerName = gameData.playerIdToName.get(playerId);
        if (destination == GraveyardChoiceDestination.HAND) {
            permanentRemovalService.addCardToHandFromGraveyard(gameData, playerId, playerId, card);

            gameLogService.append(gameData, GameLog.textCardText(playerName + " returns " , card, " from graveyard to hand."));
        } else if (destination == GraveyardChoiceDestination.TOP_OF_OWNERS_LIBRARY
                || destination == GraveyardChoiceDestination.TOP_OF_CONTROLLERS_LIBRARY) {
            gameData.playerDecks.get(playerId).addFirst(card);

            gameLogService.append(gameData, GameLog.textCardText(playerName + " puts " , card, " on top of their library from a graveyard."));
        } else if (destination == GraveyardChoiceDestination.BOTTOM_OF_OWNERS_LIBRARY) {
            gameData.playerDecks.get(playerId).addLast(card);
            gameLogService.append(gameData, GameLog.textCardText(playerName + " puts " , card, " on the bottom of their library from a graveyard."));
        } else {
            putCardOntoBattlefield(gameData, playerId, card, grantColor, grantSubtype, enterTapped);
        }
    }

    public void addCardToHandFromGraveyard(GameData gameData, UUID graveyardOwnerId,
                                           UUID handOwnerId, Card card) {
        permanentRemovalService.addCardToHandFromGraveyard(gameData, graveyardOwnerId, handOwnerId, card);
    }

    public void putCardOntoBattlefield(GameData gameData, UUID controllerId, Card card) {
        putCardOntoBattlefield(gameData, controllerId, card, null, null);
    }

    public void putCardOntoBattlefield(GameData gameData, UUID controllerId, Card card,
                                         CardColor grantColor, CardSubtype grantSubtype) {
        putCardOntoBattlefield(gameData, controllerId, card, grantColor, grantSubtype, false);
    }

    public void putCardOntoBattlefield(GameData gameData, UUID controllerId, Card card,
                                         CardColor grantColor, CardSubtype grantSubtype, boolean enterTapped) {
        putCardOntoBattlefield(gameData, controllerId, card, grantColor, grantSubtype, enterTapped, false);
    }

    public void putCardOntoBattlefield(GameData gameData, UUID controllerId, Card card,
                                         CardColor grantColor, CardSubtype grantSubtype,
                                         boolean enterTapped, boolean enterAttacking) {
        putCardOntoBattlefield(gameData, controllerId, card, grantColor, grantSubtype,
                enterTapped, enterAttacking, null);
    }

    /**
     * Puts a card from a graveyard onto the battlefield, optionally with one counter of
     * {@code enterWithCounter} on it as it enters (e.g. Pyrrhic Revival's -1/-1 counter).
     */
    public Permanent putCardOntoBattlefield(GameData gameData, UUID controllerId, Card card,
                                         CardColor grantColor, CardSubtype grantSubtype,
                                         boolean enterTapped, boolean enterAttacking,
                                         CounterType enterWithCounter) {
        return putCardOntoBattlefield(gameData, controllerId, card, grantColor, grantSubtype,
                enterTapped, enterAttacking, enterWithCounter,
                false, enterWithCounter == null ? 0 : 1, permanent -> { });
    }

    private Permanent putCardOntoBattlefield(GameData gameData, UUID controllerId, Card card,
                                         CardColor grantColor, CardSubtype grantSubtype,
                                         boolean enterTapped, boolean enterAttacking,
                                         CounterType enterWithCounter,
                                         boolean losesAllAbilities, int enterWithCounterAmount,
                                         Consumer<Permanent> beforeEntry) {
        // Grafdigger's Cage etc.: creature cards in graveyards can't enter the battlefield.
        // The card stays in the graveyard it was being returned from (the caller already removed it).
        if (isCardBlockedFromEnteringFromZone(gameData, card, Zone.GRAVEYARD)) {
            UUID ownerId = card.getOwnerId() != null ? card.getOwnerId() : controllerId;
            gameData.playerGraveyards.computeIfAbsent(ownerId, k -> new ArrayList<>()).add(card);
            gameLogService.append(gameData, GameLog.textCardText(
                    gameData.playerIdToName.get(controllerId) + " can't put ", card,
                    " onto the battlefield from a graveyard; it stays in the graveyard."));
            log.info("Game {} - {} blocked from entering the battlefield from a graveyard", gameData.id,
                    card.getName());
            return null;
        }

        Set<CardType> enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);
        Permanent permanent = new Permanent(card);
        applyPermanentGrants(gameData, controllerId, permanent, grantColor, grantSubtype);
        if (losesAllAbilities) {
            // It has no abilities as it enters, so its own entry abilities don't apply.
            gameData.addEffectOnPermanent(card.getName(), null, controllerId,
                    new LosesAllAbilitiesEffect(Subjects.target(), Duration.PERMANENT), permanent.getId(),
                    Duration.PERMANENT);
        }
        if (enterWithCounter != null && enterWithCounterAmount > 0) {
            permanent.enterWithCounters(enterWithCounter, enterWithCounterAmount);
        }
        if (enterTapped) {
            permanent.tap();
        }
        permanent.setEnteredFromZone(Zone.GRAVEYARD);
        if (enterAttacking) {
            // Its controller chooses what it attacks as it enters (CR 508.4).
            permanent.enterAttacking(true);
        }
        beforeEntry.accept(permanent);
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, permanent, enterTappedTypes,
                List.of());

        String playerName = gameData.playerIdToName.get(controllerId);
        String stateText = (enterTapped && enterAttacking) ? " tapped and attacking"
                : enterTapped ? " tapped"
                : enterAttacking ? " attacking"
                : "";
        gameLogService.append(gameData, GameLog.textCardText(playerName + " puts ", card,
                " onto the battlefield" + stateText + " from a graveyard."));

        handleCreatureEtbAndLegendRule(gameData, controllerId, permanent, card);
        return permanent;
    }

    /**
     * Reanimates a targeted graveyard {@code card} under {@code controllerId}: removes it from
     * whichever graveyard it is in and puts it onto the battlefield. Returns the created permanent,
     * or {@code null} if it was blocked from entering (e.g. Grafdigger's Cage). Used by reanimation
     * Auras (Animate Dead) that must attach themselves to the returned creature.
     */
    public Permanent reanimateTargetedCard(GameData gameData, UUID controllerId, Card card) {
        return reanimateTargetedCard(gameData, controllerId, card, false);
    }

    /**
     * Same as {@link #reanimateTargetedCard(GameData, UUID, Card)}, but the returned permanent
     * enters tapped when {@code enterTapped} is true (Dance of the Dead).
     */
    public Permanent reanimateTargetedCard(GameData gameData, UUID controllerId, Card card, boolean enterTapped) {
        return reanimateTargetedCard(gameData, controllerId, card, enterTapped, permanent -> { });
    }

    /**
     * Reanimates a targeted card after allowing linked objects to adopt the new permanent ID before
     * battlefield-entry processing begins. Reanimation Auras use this to remain continuously
     * attached while their enchanted card changes zones.
     */
    public Permanent reanimateTargetedCard(GameData gameData, UUID controllerId, Card card,
                                             boolean enterTapped, Consumer<Permanent> beforeEntry) {
        if (isCardBlockedFromEnteringFromZone(gameData, card, Zone.GRAVEYARD)) {
            return null;
        }
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        permanentRemovalService.removeCardFromGraveyardById(gameData, card.getId());
        return putCardOntoBattlefield(gameData, controllerId, card, null, null, enterTapped, false,
                null, false, 0, permanent -> {
                    permanent.setEnteredFromGraveyardOwnerId(graveyardOwnerId);
                    if (graveyardOwnerId != null && !controllerId.equals(graveyardOwnerId)) {
                        trackStolenCreature(gameData, permanent.getId(), controllerId, graveyardOwnerId);
                    }
                    beforeEntry.accept(permanent);
                });
    }

    /**
     * Destroys each targeted permanent and returns each card actually put into a graveyard this way
     * to the battlefield under the controller's control. Indestructible or regenerated permanents are
     * not returned.
     */

    /**
     * Returns {@code true} if the given card is currently barred from entering the battlefield from
     * {@code zone} (e.g. a creature card while Grafdigger's Cage is on the battlefield).
     */
    /** Whether the card can't be put onto the battlefield face up from {@code zone}. */
    public boolean isCardBlockedFromEnteringFromZone(GameData gameData, Card card, Zone zone) {
        return gameQueryService.cantEnterFaceUp(card)
                || gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, zone);
    }

    /**
     * The indefinite grants a return from a graveyard makes to the returning permanent: each is a continuous effect
     * on it with its own timestamp (CR 613.7b) that applies in the layered pass.
     */
    public void applyPermanentGrants(GameData gameData, UUID controllerId, Permanent permanent,
                                     CardColor grantColor, CardSubtype grantSubtype) {
        String cardName = FaceDownVisibility.ref(gameData, permanent).renderPublic();
        if (grantColor != null) {
            gameData.addEffectOnPermanent(cardName, permanent.getId(), controllerId,
                    new GrantColorEffect(grantColor, Subjects.target()), permanent.getId(), Duration.PERMANENT);
        }
        if (grantSubtype != null) {
            gameData.addEffectOnPermanent(cardName, permanent.getId(), controllerId,
                    new GrantSubtypeEffect(grantSubtype, Subjects.target()), permanent.getId(), Duration.PERMANENT);
        }
    }

    /**
     * Haste "until end of turn" granted on return lasts only until end of turn, so the indefinite haste grant is ended
     * and the until-end-of-turn keyword set takes its place.
     */
    private static void limitHasteToThisTurn(GameData gameData, ReturnCardFromGraveyardEffect effect,
                                             Permanent returnedPermanent) {
        if (returnedPermanent == null || !effect.grantHaste() || !effect.hasteUntilEndOfTurn()) {
            return;
        }
        FloatingContinuousEffect ended = null;
        for (FloatingContinuousEffect fe : gameData.floatingEffectsOnPermanent(returnedPermanent.getId(),
                GrantKeywordEffect.class)) {
            if (((GrantKeywordEffect) fe.effect()).keywords().equals(Set.of(Keyword.HASTE))
                    && Duration.PERMANENT.equals(fe.duration())) {
                gameData.endFloatingEffect(fe);
                ended = fe;
            }
        }
        if (ended != null) {
            gameData.addEffectOnPermanent(ended.sourceCardName(), ended.sourcePermanentId(), ended.controllerId(),
                    new GrantKeywordEffect(Keyword.HASTE, Subjects.target()), returnedPermanent.getId(),
                    Duration.UNTIL_END_OF_TURN);
        }
    }

    /**
     * {@code beforeEntry} prepares the permanent before it is put onto the battlefield, such as instructing it to
     * enter with a return's counters ({@link Permanent#enterWithCounters}).
     */
    private Permanent putCardOntoBattlefieldWithHasteAndExile(GameData gameData, UUID controllerId, Card card,
                                                              boolean grantHaste, boolean exileAtEndStep,
                                                              boolean sacrificeAtEndStep,
                                                              boolean exileIfLeavesBattlefield,
                                                              boolean enterTapped, boolean enterAttacking,
                                                              boolean exileAtYourNextEndStep,
                                                              boolean losesAllAbilities,
                                                              Card delayedTriggerSource,
                                                              Consumer<Permanent> beforeEntry) {
        // A card is only ever in its owner's graveyard (CR 400.3).
        UUID graveyardOwnerId = card.getOwnerId() != null ? card.getOwnerId() : controllerId;
        // Grafdigger's Cage etc.: creature cards in graveyards can't enter the battlefield.
        if (isCardBlockedFromEnteringFromZone(gameData, card, Zone.GRAVEYARD)) {
            gameData.playerGraveyards.computeIfAbsent(graveyardOwnerId, k -> new ArrayList<>()).add(card);
            gameLogService.append(gameData, GameLog.textCardText(
                    gameData.playerIdToName.get(controllerId) + " can't put ", card,
                    " onto the battlefield from a graveyard; it stays in the graveyard."));
            log.info("Game {} - {} blocked from entering the battlefield from a graveyard", gameData.id, card.getName());
            return null;
        }

        Set<CardType> enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);
        Permanent permanent = new Permanent(card);
        if (losesAllAbilities) {
            // It has no abilities as it enters, so its own entry abilities don't apply.
            gameData.addEffectOnPermanent(card.getName(), null, controllerId,
                    new LosesAllAbilitiesEffect(Subjects.target(), Duration.PERMANENT), permanent.getId(),
                    Duration.PERMANENT);
        }
        if (grantHaste) {
            gameData.addEffectOnPermanent(card.getName(), permanent.getId(), controllerId,
                    new GrantKeywordEffect(Keyword.HASTE, Subjects.target()), permanent.getId(), Duration.PERMANENT);
        }
        if (enterTapped) {
            permanent.tap();
        }
        permanent.setEnteredFromZone(Zone.GRAVEYARD);
        permanent.setEnteredFromGraveyardOwnerId(graveyardOwnerId);
        if (enterAttacking) {
            // Its controller chooses what it attacks as it enters (CR 508.4).
            permanent.enterAttacking(true);
        }
        beforeEntry.accept(permanent);
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, permanent, enterTappedTypes,
                List.of());
        if (enterTapped) {
            permanent.tap();
        }
        if (exileIfLeavesBattlefield) {
            // Unearth's second clause (CR 702.84a): if it would leave the battlefield for any other
            // reason, exile it instead.
            permanent.setExileIfLeavesBattlefield(true);
        }
        if (exileAtEndStep || exileAtYourNextEndStep) {
            DelayedPermanentActions.schedule(gameData, controllerId,
                    delayedTriggerSource != null ? delayedTriggerSource : permanent.getCard(),
                    delayedTriggerSource != null ? null : permanent.getId(),
                    new DelayedPermanentAction(permanent.getId(), DelayedPermanentActionKind.EXILE_AT_END_STEP),
                    exileAtYourNextEndStep ? ActivePlayer.YOU : ActivePlayer.ANY);
        }
        if (sacrificeAtEndStep) {
            DelayedPermanentActions.schedule(gameData, controllerId,
                    delayedTriggerSource != null ? delayedTriggerSource : permanent.getCard(),
                    delayedTriggerSource != null ? null : permanent.getId(),
                    new DelayedPermanentAction(permanent.getId(), DelayedPermanentActionKind.SACRIFICE_AT_END_STEP),
                    ActivePlayer.ANY);
        }

        String playerName = gameData.playerIdToName.get(controllerId);
        String hasteText = grantHaste ? " with haste" : "";
        gameLogService.append(gameData, GameLog.textCardText(playerName + " returns ", card,
                " to the battlefield" + hasteText + "."));

        handleCreatureEtbAndLegendRule(gameData, controllerId, permanent, card);
        return permanent;
    }

    public boolean exileCardFromAnyGraveyard(GameData gameData, UUID cardId, Card card) {
        return exileCardFromAnyGraveyard(gameData, cardId, card, null);
    }

    public boolean exileCardFromAnyGraveyard(GameData gameData, UUID cardId, Card card,
                                             UUID sourcePermanentId) {
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Card> graveyard = gameData.playerGraveyards.get(pid);
            if (graveyard != null && graveyard.removeIf(c -> c.getId().equals(cardId))) {
                graveyardService.notifyCardsExiledFromGraveyard(gameData, pid, card);
                if (sourcePermanentId == null) {
                    exileService.exileCard(gameData, pid, card);
                } else {
                    exileService.exileCard(gameData, pid, card, sourcePermanentId);
                }
                return true;
            }
        }
        return false;
    }

    public void handleCreatureEtbAndLegendRule(GameData gameData, UUID controllerId, Permanent permanent, Card card) {
        // Runs even when the creature lost its abilities: only its own enter abilities are suppressed
        // (by the ETB service), while other permanents still see a creature enter.
        // Its own entry replacement may have put it under another player's control.
        UUID holderId = gameQueryService.findPermanentController(gameData, permanent.getId());
        UUID enteredControllerId = holderId == null ? controllerId : holderId;
        battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, enteredControllerId, card, null, false);
        if (!gameData.interaction.isAwaitingInput()) {
            legendRuleService.checkLegendRule(gameData, enteredControllerId);
        }
    }

    public void applyLifeGainEqualToManaValue(GameData gameData, UUID controllerId, Card card) {
        int manaValue = gameData.manaValueOf(card);
        if (manaValue > 0) {
            lifeSupport.applyGainLife(gameData, controllerId, manaValue);
        }
    }

    /**
     * Records {@code originalOwnerId} as the owner of a permanent that enters under another player's control (stolen
     * from an opponent's graveyard). Before it enters only the owner is noted; the placement then keeps it with the
     * player it really enters under, which a replacement may change from {@code controllerId} (Gather Specimens). A
     * permanent already on the battlefield is kept with the player controlling it, unless its entry did so already.
     */
    public void trackStolenCreature(GameData gameData, UUID permanentId, UUID controllerId, UUID originalOwnerId) {
        UUID actualControllerId = gameQueryService.findPermanentController(gameData, permanentId);
        if (actualControllerId == null) {
            gameData.stolenCreatures.put(permanentId, originalOwnerId);
        } else if (!gameData.stolenCreatures.containsKey(permanentId)) {
            gameData.keepUnderNonOwnersControl(permanentId, actualControllerId, originalOwnerId);
        }
    }

    public record StolenCreatureResult(Permanent permanent, Card card, UUID originalOwnerId) {}

    public StolenCreatureResult stealFromOpponentGraveyard(GameData gameData, StackEntry entry, UUID controllerId) {
        return stealFromGraveyard(gameData, entry, controllerId, true);
    }

    /**
     * Takes the entry's targeted card out of a graveyard for {@code controllerId} to put onto the
     * battlefield. With {@code opponentOnly} the card must sit in an opponent's graveyard and the
     * entry fizzles otherwise; without it any graveyard qualifies, including the controller's own
     * (Lim-Dul the Necromancer returns "that card" whoever owned it).
     */
    public StolenCreatureResult stealFromGraveyard(GameData gameData, StackEntry entry, UUID controllerId,
                                                   boolean opponentOnly) {
        // SPELL-slot casts (Gruesome Encore) carry the target on targetId; ETB triggers
        // (Puppeteer Clique) choose it via a multi-graveyard choice, landing it on targetCardIds.
        UUID targetId = entry.getTargetId() != null ? entry.getTargetId()
                : (entry.getTargetCardIds().isEmpty() ? null : entry.getTargetCardIds().getFirst());
        Card targetCard = gameQueryService.findCardInGraveyardById(gameData, targetId);
        if (targetCard == null) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription() + " fizzles (target no longer in graveyard)."));
            return null;
        }

        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, targetCard.getId());
        if (graveyardOwnerId == null || (opponentOnly && graveyardOwnerId.equals(controllerId))) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription() + " fizzles (target not in "
                    + (opponentOnly ? "opponent's" : "any") + " graveyard)."));
            return null;
        }

        permanentRemovalService.removeCardFromGraveyardById(gameData, targetCard.getId());
        Permanent permanent = new Permanent(targetCard, Zone.GRAVEYARD);
        permanent.setEnteredFromGraveyardOwnerId(graveyardOwnerId);
        return new StolenCreatureResult(permanent, targetCard, graveyardOwnerId);
    }

    /**
     * Resolves a {@link PutCardFromOpponentGraveyardOntoBattlefieldEffect} by stealing a targeted
     * creature from an opponent's graveyard and putting it onto the battlefield under the controller's
     * control. Optionally enters tapped. If the stack entry has a positive X value, the opponent
     * also mills that many cards. Fizzles if the target is no longer in an opponent's graveyard.
     *
     * @param gameData the current game state
     * @param entry    the stack entry being resolved (X value determines mill count)
     * @param effect   the steal-from-opponent effect configuration
     */

    /**
     * Resolves an {@link ExileGraveyardCardWithConditionalBonusEffect} by exiling the targeted card
     * from a graveyard, then conditionally gaining life (if the exiled card is a creature) or
     * boosting the source permanent (if the exiled card is a noncreature).
     *
     * @param gameData the current game state
     * @param entry    the stack entry being resolved
     * @param effect   the effect configuration (life gain amount, power/toughness boost amounts)
     */

    /**
     * Resolves an {@link ExileCardsEffect} by exiling all cards in the target
     * player's graveyard. Does nothing beyond logging if the graveyard is already empty.
     *
     * @param gameData the current game state
     * @param entry    the stack entry being resolved (target player ID is in targetId)
     */

    /**
     * Resolves an {@link ExileCardsEffect} by exiling all cards from every
     * opponent's graveyard. Does not affect the controller's graveyard.
     */

    /**
     * Resolves an {@link ExileCardsEffect} by forcing the affected
     * player to exile cards from their own graveyard.
     * <ul>
     *   <li>0 cards in graveyard: nothing happens</li>
     *   <li>1 to count cards: all are auto-exiled</li>
     *   <li>More than count cards: the player chooses which to exile</li>
     * </ul>
     */

    /**
     * Sets up a graveyard choice interaction for the player to choose a card to exile.
     * If multiple exiles are needed, the remaining count is tracked so subsequent choices
     * are presented after each exile.
     */
    public void beginGraveyardExileChoice(GameData gameData, UUID playerId, int remainingCount) {
        beginGraveyardExileChoice(gameData, playerId, remainingCount, null);
    }

    /**
     * Variant of {@link #beginGraveyardExileChoice(GameData, UUID, int)} that excludes a specific
     * card from the choice (by identity). Used when a spell resolving with a "you may exile a card
     * from your graveyard" clause has already been placed into its owner's graveyard — that spell
     * card is not actually in the graveyard yet per the rules and must not be a valid choice.
     */
    public void beginGraveyardExileChoice(GameData gameData, UUID playerId, int remainingCount, Card excludedCard) {
        beginGraveyardExileChoice(gameData, playerId, remainingCount, excludedCard, List.of());
    }

    /**
     * Variant that queues {@code afterExileEffects} into the paused resolution once the card has
     * actually been exiled ("exile a card from your graveyard. If you do, ...").
     */
    public void beginGraveyardExileChoice(GameData gameData, UUID playerId, int remainingCount, Card excludedCard,
                                          List<CardEffect> afterExileEffects) {
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        List<Integer> validIndices = IntStream.range(0, graveyard.size())
                .filter(i -> excludedCard == null || graveyard.get(i) != excludedCard)
                .boxed().toList();

        PendingInteraction.GraveyardChoice.Builder choice = PendingInteraction.GraveyardChoice
                .builder(playerId, validIndices, GraveyardChoiceDestination.EXILE,
                        "Choose a card to exile from your graveyard.")
                .exileRemainingCount(remainingCount);
        if (!afterExileEffects.isEmpty()) {
            choice.mayAbilityContext(null, playerId, afterExileEffects, null);
        }
        interactionHandlerRegistry.begin(gameData, choice.build());
    }

    /**
     * Has {@code playerId} choose {@code remainingCount} of {@code candidates} (cards in their graveyard) to exile, one
     * at a time; each later choice offers only the candidates still there. With {@code trackWithSourcePermanentId} the
     * cards are exiled with that permanent ("exiled with this creature").
     */
    public void beginGraveyardExileChoice(GameData gameData, UUID playerId, List<Card> candidates, int remainingCount,
                                          UUID trackWithSourcePermanentId) {
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        Set<UUID> candidateIds = candidates.stream().map(Card::getId).collect(Collectors.toSet());
        List<Integer> validIndices = IntStream.range(0, graveyard.size())
                .filter(i -> candidateIds.contains(graveyard.get(i).getId()))
                .boxed().toList();
        interactionHandlerRegistry.begin(gameData, PendingInteraction.GraveyardChoice
                .builder(playerId, validIndices, GraveyardChoiceDestination.EXILE,
                        "Choose a card to exile from your graveyard.")
                .exileRemainingCount(remainingCount)
                .trackWithSourcePermanentId(trackWithSourcePermanentId)
                .mandatory(true)
                .build());
    }

    /**
     * Registers a delayed trigger that will return the specified card from its owner's graveyard
     * to their hand at the beginning of the next end step. The card must still be in the graveyard
     * when the end step arrives for the return to happen.
     *
     * <p>Used by Tiana, Ship's Caretaker.
     */

    /**
     * Registers a delayed trigger that will return the source card from its owner's graveyard
     * to the battlefield transformed at the beginning of the next end step.
     */

    /**
     * Step 1: the separator has assigned cards to Pile 1. Unselected cards form Pile 2.
     * Prompt the appropriate player to choose which pile receives the disposition.
     */
    public void completeCardPileSeparationStep1(GameData gameData, List<UUID> pile1CardIds) {
        PendingPileSeparation state = gameData.pollPendingInteraction(PendingPileSeparation.class);

        List<UUID> pile1 = new ArrayList<>(state.pile1Ids());
        pile1.addAll(pile1CardIds);
        // Pile 2 is everything not in Pile 1
        List<UUID> pile2 = new ArrayList<>(state.pile2Ids());
        for (Card card : state.cards()) {
            if (!pile1CardIds.contains(card.getId())) {
                pile2.add(card.getId());
            }
        }

        if (state.disposition() == CardPileDisposition.HAND_AND_EXILE_WITH_FACE_DOWN_PILE) {
            // Both piles are exiled before the chooser picks one (The Celestial Toymaker): the chosen pile
            // is then taken from exile into hand, and the other pile stays exiled.
            boolean pile1FaceDown = state.controllerChoosesPile();
            gameData.runAsSingleCardExileBatch(() -> {
                for (Card card : state.cards()) {
                    UUID ownerId = state.cardOwners().getOrDefault(card.getId(), state.controllerId());
                    boolean faceDown = pile1FaceDown == pile1.contains(card.getId());
                    gameData.addToExile(ownerId, card, null, faceDown);
                }
            });
        }

        // Re-queue with the piles filled — step 2 (the pile-choice may prompt) polls it. Preserve the
        // disposition so HAND (Unesh) and Fortune's Favor's face-down/face-up variant both survive the re-queue.
        gameData.queueInteraction(new PendingPileSeparation(state.controllerId(), state.targetPlayerId(),
                state.cards(), state.cardOwners(), pile1, pile2, state.disposition(),
                state.controllerChoosesPile()));

        // Phyrexian Portal's piles are both face down. For the shared one-face-down flow,
        // Fortune's Favor uses a face-down Pile 1 while Curator of Destinies uses a face-down Pile 2.
        boolean bothPilesFaceDown = state.disposition().bothPilesFaceDown();
        boolean onePileFaceDown = state.disposition() == CardPileDisposition.HAND_WITH_FACE_DOWN_PILE
                || state.disposition() == CardPileDisposition.HAND_AND_EXILE_WITH_FACE_DOWN_PILE
                || state.disposition() == CardPileDisposition.HAND_AND_BOTTOM_WITH_FACE_DOWN_PILE;
        boolean pile1FaceDown = bothPilesFaceDown || onePileFaceDown && state.controllerChoosesPile();
        boolean pile2FaceDown = bothPilesFaceDown || onePileFaceDown && !state.controllerChoosesPile();
        String pile1Desc = describePileSize(pile1);
        String pile2Desc = describePileSize(pile2);
        GameText pile1Text = pile1FaceDown ? GameText.plain(pile1Desc) : cardPileText(gameData, state.cards(), pile1);
        GameText pile2Text = pile2FaceDown ? GameText.plain(pile2Desc) : cardPileText(gameData, state.cards(), pile2);

        UUID separatorId = state.controllerChoosesPile() ? state.targetPlayerId() : state.controllerId();
        UUID chooserId = state.controllerChoosesPile() ? state.controllerId() : state.targetPlayerId();
        String separatorName = gameData.playerIdToName.get(separatorId);
        if (bothPilesFaceDown) {
            gameLogService.append(gameData, GameLog.text(separatorName
                    + " separates the cards into two face-down piles. Pile 1: " + pile1Desc
                    + ". Pile 2: " + pile2Desc + "."));
        } else if (onePileFaceDown) {
            GameLog.Builder pileLog = GameLog.builder().text(separatorName
                    + " separates the cards into a face-down pile and a face-up pile. ");
            if (pile1FaceDown) {
                pileLog.text("Face-down pile: ").text(pile1Desc).text(". Face-up pile: ");
                appendCardPile(pileLog, state.cards(), pile2);
            } else {
                pileLog.text("Face-up pile: ");
                appendCardPile(pileLog, state.cards(), pile1);
                pileLog.text(". Face-down pile: ").text(pile2Desc);
            }
            pileLog.text(".");
            gameLogService.append(gameData, pileLog.build());
        } else {
            GameLog.Builder pileLog = GameLog.builder().text(separatorName + " separates cards into two piles. Pile 1: ");
            appendCardPile(pileLog, state.cards(), pile1);
            pileLog.text(". Pile 2: ");
            appendCardPile(pileLog, state.cards(), pile2);
            pileLog.text(".");
            gameLogService.append(gameData, pileLog.build());
        }

        UUID controllerId = state.controllerId();
        String destText = switch (state.disposition()) {
            case HAND, HAND_AND_THOPTER, HAND_WITH_FACE_DOWN_PILE, HAND_AND_EXILE_WITH_FACE_DOWN_PILE,
                    HAND_AND_BOTTOM, HAND_AND_BOTTOM_WITH_FACE_DOWN_PILE -> "put into your hand";
            case ONE_FROM_CHOSEN_HAND_AND_BOTTOM -> "put one card into your hand";
            case SEARCH_ONE_TO_HAND -> "search (the other pile is exiled)";
            default -> "keep";
        };
        GameText prompt = onePileFaceDown
                ? GameText.builder().text("Choose a pile to " + destText + ". Yes = "
                        + (pile1FaceDown ? "face-down" : "face-up") + " pile (").append(pile1Text)
                .text("), No = " + (pile2FaceDown ? "face-down" : "face-up") + " pile (").append(pile2Text)
                .text(").").build()
                : GameText.builder().text("Choose a pile to " + destText + ". Yes = Pile 1 (").append(pile1Text)
                .text("), No = Pile 2 (").append(pile2Text).text(").").build();
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(null, chooserId, List.of(), prompt));
        playerInputService.processNextMayAbility(gameData);
    }

    /**
     * Step 2: the chooser has selected a pile. Apply the disposition to the chosen pile and send the
     * other pile to the appropriate destination.
     */
    public void completeCardPileSeparationStep2(GameData gameData, boolean accepted) {
        PendingPileSeparation state = gameData.pollPendingInteraction(PendingPileSeparation.class);
        List<UUID> chosenPileCardIds = accepted
                ? new ArrayList<>(state.pile1Ids())
                : new ArrayList<>(state.pile2Ids());
        List<UUID> otherPileCardIds = accepted
                ? new ArrayList<>(state.pile2Ids())
                : new ArrayList<>(state.pile1Ids());
        String chosenPileName = accepted ? "Pile 1" : "Pile 2";

        UUID controllerId = state.controllerId();
        String controllerName = gameData.playerIdToName.get(controllerId);

        List<Card> allCards = new ArrayList<>(state.cards());
        Map<UUID, UUID> cardOwners = new HashMap<>(state.cardOwners());




        UUID chooserId = state.controllerChoosesPile() ? controllerId : state.targetPlayerId();
        String chooserName = gameData.playerIdToName.get(chooserId);
        gameLogService.append(gameData, GameLog.text(chooserName + " chooses " + chosenPileName + "."));
        if (state.disposition() == CardPileDisposition.GRAVEYARD_AND_FREE_CAST_ONE_REST_TO_HAND) {
            completeAbstractPerformancePileChoice(gameData, state, chosenPileCardIds, otherPileCardIds, allCards);
            return;
        }

        gameLogService.append(gameData, GameLog.text(controllerName + " chooses " + chosenPileName + "."));

        if (state.disposition() == CardPileDisposition.HAND_AND_BOTTOM
                || state.disposition() == CardPileDisposition.HAND_AND_BOTTOM_WITH_FACE_DOWN_PILE) {
            // Jace, Architect of Thought −2: chosen pile → controller's hand; other pile → the bottom
            // of their library in an order they choose (an async LibraryReorder when two or more).
            boolean chosenPileHidden = state.disposition() == CardPileDisposition.HAND_AND_BOTTOM_WITH_FACE_DOWN_PILE
                    && accepted == state.controllerChoosesPile();
            for (UUID cardId : chosenPileCardIds) {
                Card card = allCards.stream().filter(c -> c.getId().equals(cardId)).findFirst().orElse(null);
                if (card != null) {
                    gameData.addCardToHand(controllerId, card);
                    gameLogService.append(gameData, chosenPileHidden
                            ? GameLog.text(controllerName + " puts a face-down card into their hand.")
                            : GameLog.textCardText(controllerName + " puts ", card, " into their hand."));
                }
            }
            List<Card> toBottom = otherPileCardIds.stream()
                    .map(cardId -> allCards.stream().filter(c -> c.getId().equals(cardId)).findFirst().orElse(null))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(ArrayList::new));
            if (toBottom.isEmpty()) {
                return;
            }
            if (toBottom.size() == 1) {
                gameData.playerDecks.get(controllerId).add(toBottom.getFirst());
                boolean bottomPileHidden = state.disposition() == CardPileDisposition.HAND_AND_BOTTOM_WITH_FACE_DOWN_PILE
                        && !chosenPileHidden;
                gameLogService.append(gameData, bottomPileHidden
                        ? GameLog.text(controllerName + " puts a face-down card on the bottom of their library.")
                        : GameLog.textCardText(controllerName + " puts ", toBottom.getFirst(),
                        " on the bottom of their library."));
                return;
            }
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(
                    controllerId, toBottom, true, controllerId,
                    "Put these cards on the bottom of your library in any order (first chosen will be closest to the top)."));
            return;
        }

        if (state.disposition() == CardPileDisposition.ONE_FROM_CHOSEN_HAND_AND_BOTTOM) {
            List<Card> chosenPile = chosenPileCardIds.stream()
                    .map(cardId -> allCards.stream().filter(c -> c.getId().equals(cardId)).findFirst().orElse(null))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(ArrayList::new));
            List<Card> otherCards = otherPileCardIds.stream()
                    .map(cardId -> allCards.stream().filter(c -> c.getId().equals(cardId)).findFirst().orElse(null))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(ArrayList::new));
            if (chosenPile.isEmpty()) {
                bottomTruthOrTaleCards(gameData, controllerId, otherCards);
                return;
            }
            gameData.queueInteraction(new PendingTruthOrTaleCardChoice(controllerId, chosenPile, otherCards));
            playerInputService.beginMultiGraveyardChoice(gameData, controllerId, chosenPile, 1, 1,
                    "Choose one card from the chosen pile to put into your hand.");
            return;
        }

        if (state.disposition() == CardPileDisposition.HAND_AND_EXILE_WITH_FACE_DOWN_PILE) {
            for (UUID cardId : chosenPileCardIds) {
                Card card = allCards.stream().filter(c -> c.getId().equals(cardId)).findFirst().orElse(null);
                if (card != null && gameData.removeFromExile(cardId)) {
                    gameData.addCardToHand(controllerId, card);
                }
            }
            gameLogService.append(gameData, GameLog.text(
                    controllerName + " puts " + chosenPileName + " into their hand and leaves the other pile exiled."));
            return;
        }

        if (state.disposition() == CardPileDisposition.HAND
                || state.disposition() == CardPileDisposition.HAND_AND_THOPTER
                || state.disposition() == CardPileDisposition.HAND_WITH_FACE_DOWN_PILE) {
            // Fact-or-Fiction (Unesh): chosen pile → controller's hand; other pile → controller's graveyard.
            boolean chosenPileIsFaceDown = state.disposition() == CardPileDisposition.HAND_WITH_FACE_DOWN_PILE
                    && accepted == state.controllerChoosesPile();
            if (chosenPileIsFaceDown) {
                gameLogService.append(gameData, GameLog.text(
                        controllerName + " puts the face-down pile into their hand."));
            }
            for (UUID cardId : chosenPileCardIds) {
                Card card = allCards.stream().filter(c -> c.getId().equals(cardId)).findFirst().orElse(null);
                if (card != null) {
                    gameData.addCardToHand(controllerId, card);
                    if (!chosenPileIsFaceDown) {
                        gameLogService.append(gameData, GameLog.textCardText(
                                controllerName + " puts ", card, " into their hand."));
                    }
                }
            }
            List<Card> graveyardPile = otherPileCardIds.stream()
                    .map(cardId -> allCards.stream().filter(card -> card.getId().equals(cardId))
                            .findFirst().orElse(null))
                    .filter(Objects::nonNull).toList();
            List<Card> enteredGraveyard = graveyardService.addCardsFromLibraryToGraveyard(
                    gameData, controllerId, graveyardPile);
            int cardsPutIntoGraveyard = enteredGraveyard.size();
            for (Card card : enteredGraveyard) {
                gameLogService.append(gameData, GameLog.textCardText(controllerName + " puts ", card,
                        " into their graveyard."));
            }
            if (state.disposition() == CardPileDisposition.HAND_AND_THOPTER
                    && gameData.pendingEffectResolutionEntry != null) {
                createIntrudeThopter(gameData, gameData.pendingEffectResolutionEntry, cardsPutIntoGraveyard);
            }
            return;
        }

        if (state.disposition() == CardPileDisposition.SEARCH_ONE_TO_HAND) {
            completePortalPileSearch(gameData, controllerId, allCards, chosenPileCardIds, otherPileCardIds,
                    cardOwners);
            return;
        }
        throw new IllegalStateException("No pile choice completes disposition " + state.disposition());
    }

    /**
     * Creates Intrude on the Mind's 0/0 Thopter, then puts a +1/+1 counter on it for each card put into
     * the graveyard. The counters arrive after the token has entered, so enter triggers see it as a 0/0.
     */
    public void createIntrudeThopter(GameData gameData, StackEntry entry, int counters) {
        List<UUID> before = new ArrayList<>(entry.getCreatedPermanentIds());
        createTokenEffectHandler.resolve(gameData, entry,
                new CreateTokenEffect(
                        CardType.CREATURE, 1, "Thopter", 0, 0, null, Set.of(),
                        List.of(CardSubtype.THOPTER), Set.of(Keyword.FLYING), Set.of(CardType.ARTIFACT),
                        false, false, List.of(), List.of(), false, false, false,
                        0, Set.of(), Set.of()));
        if (counters <= 0) {
            return;
        }
        for (UUID createdId : entry.getCreatedPermanentIds()) {
            if (before.contains(createdId)) {
                continue;
            }
            Permanent thopter = gameQueryService.findPermanentById(gameData, createdId);
            if (thopter != null) {
                simultaneousCounterSupport.putOn(
                        gameData, entry, thopter, CounterType.PLUS_ONE_PLUS_ONE, counters);
            }
        }
    }

    private void completeAbstractPerformancePileChoice(GameData gameData, PendingPileSeparation state,
                                                        List<UUID> chosenPileCardIds,
                                                        List<UUID> otherPileCardIds, List<Card> allCards) {
        UUID controllerId = state.controllerId();
        gameData.rulesEvents.together(() -> {
            for (UUID cardId : chosenPileCardIds) {
                Card card = allCards.stream().filter(c -> c.getId().equals(cardId)).findFirst().orElse(null);
                if (card == null) {
                    continue;
                }
                ExiledCardEntry exiled = gameData.findExiledCard(card.getId());
                if (exiled != null && gameData.removeFromExile(card.getId())) {
                    graveyardService.addCardToGraveyard(gameData, exiled.ownerId(), exiled.card(), Zone.EXILE);
                }
            }
        });

        // "Look at the other pile": its owner sees a face-down pile from here on (CR 406.3).
        otherPileCardIds.stream().filter(gameData::isExiledFaceDown)
                .forEach(cardId -> gameData.grantExileLookPermission(cardId, controllerId));
        CardSubject otherPile = Subjects.exiledCardsAsYouSeeThem(Subjects.you(),
                new CardIdSetPredicate(Set.copyOf(otherPileCardIds)));
        gameData.pendingEffectResolutionEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(
                CastCardsWithoutPayingManaCostEffect.upTo(1, otherPile).askedInSearchWindow(
                        "You may cast a spell from the other pile without paying its mana cost."),
                new PutCardsIntoHandEffect(otherPile)));
    }

    /** Completes Truth or Tale's one-card choice and starts the ordered bottoming step if needed. */
    public void completeTruthOrTaleCardChoice(GameData gameData, List<UUID> selectedCardIds) {
        PendingTruthOrTaleCardChoice state = gameData.pollPendingInteraction(PendingTruthOrTaleCardChoice.class);
        if (state == null || selectedCardIds.size() != 1) {
            throw new IllegalStateException("Truth or Tale requires exactly one card");
        }

        UUID selectedCardId = selectedCardIds.getFirst();
        Card selectedCard = state.chosenPileCards().stream()
                .filter(card -> card.getId().equals(selectedCardId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Invalid Truth or Tale card"));
        gameData.interaction.clearAwaitingInput();
        UUID controllerId = state.controllerId();
        String controllerName = gameData.playerIdToName.get(controllerId);
        gameData.addCardToHand(controllerId, selectedCard);
        gameLogService.append(gameData, GameLog.textCardText(
                controllerName + " puts ", selectedCard, " into their hand."));

        List<Card> toBottom = new ArrayList<>(state.otherCards());
        state.chosenPileCards().stream()
                .filter(card -> !card.getId().equals(selectedCardId))
                .forEach(toBottom::add);
        bottomTruthOrTaleCards(gameData, controllerId, toBottom);
    }

    private void bottomTruthOrTaleCards(GameData gameData, UUID controllerId, List<Card> toBottom) {
        if (toBottom.isEmpty()) {
            return;
        }
        String controllerName = gameData.playerIdToName.get(controllerId);
        if (toBottom.size() == 1) {
            gameData.playerDecks.get(controllerId).add(toBottom.getFirst());
            gameLogService.append(gameData, GameLog.textCardText(
                    controllerName + " puts ", toBottom.getFirst(), " on the bottom of their library."));
            return;
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(
                controllerId, toBottom, true, controllerId,
                "Put these cards on the bottom of your library in any order (first chosen will be closest to the top)."));
    }

    public Permanent putCardOntoBattlefieldFromExile(GameData gameData, UUID controllerId, Card card) {
        Set<CardType> enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);
        Permanent permanent = new Permanent(card);
        permanent.setEnteredFromExile(true);
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, permanent, enterTappedTypes);

        String playerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, GameLog.textCardText(playerName + " puts " , card, " onto the battlefield."));

        handleCreatureEtbAndLegendRule(gameData, controllerId, permanent, card);
        return permanent;
    }

    /**
     * Phyrexian Portal step 2: the unchosen pile is exiled, then the resolution goes on with the search of the other: its
     * cards are back on top of the library, one is chosen from them and put into the hand, and the library is shuffled.
     */
    private void completePortalPileSearch(GameData gameData, UUID controllerId, List<Card> allCards,
                                          List<UUID> chosenPileCardIds, List<UUID> otherPileCardIds,
                                          Map<UUID, UUID> cardOwners) {
        gameData.runAsSingleCardExileBatch(() -> {
            for (UUID cardId : otherPileCardIds) {
                Card card = allCards.stream().filter(c -> c.getId().equals(cardId)).findFirst().orElse(null);
                if (card != null) {
                    exileService.exileCard(gameData, cardOwners.get(cardId), card);
                    gameLogService.append(gameData, GameLog.cardThen(card, " is exiled."));
                }
            }
        });

        List<Card> pile = allCards.stream().filter(card -> chosenPileCardIds.contains(card.getId())).toList();
        gameData.playerDecks.get(controllerId).addAll(0, pile);
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        entry.recordStep(StepKind.LOOK, StepOutcome.ofObjects(chosenPileCardIds, List.of(controllerId), pile.stream()
                .map(card -> new MovedCard(card.getId(), card.getId(), Zone.LIBRARY, controllerId)).toList()));
        String prompt = "Search this pile for a card to put into your hand. "
                + "The rest of the pile is shuffled into your library.";
        entry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(
                ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.LOOK), "a card")
                        .pickingInWholeList(prompt, prompt),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new ShuffleLibraryEffect(false)));
    }

    private String describePileSize(List<UUID> cardIds) {
        return cardIds.size() == 1 ? "1 card" : cardIds.size() + " cards";
    }

    /** The cards of a face-up pile, each as a reference, for the pile-choice question; "empty" when it has none. */
    private GameText cardPileText(GameData gameData, List<Card> allCards, List<UUID> cardIds) {
        if (cardIds.isEmpty()) {
            return GameText.plain("empty");
        }
        List<GameText.ObjectRef> refs = new ArrayList<>();
        for (UUID cardId : cardIds) {
            allCards.stream()
                    .filter(c -> c.getId().equals(cardId))
                    .findFirst()
                    .ifPresent(c -> refs.add(FaceDownVisibility.ref(gameData, c)));
        }
        return GameText.join(refs, ", ", "");
    }

    private void appendCardPile(GameLog.Builder builder, List<Card> allCards, List<UUID> cardIds) {
        if (cardIds.isEmpty()) {
            builder.text("empty");
            return;
        }
        List<Card> pileCards = new ArrayList<>();
        for (UUID cardId : cardIds) {
            allCards.stream()
                    .filter(c -> c.getId().equals(cardId))
                    .findFirst()
                    .ifPresent(pileCards::add);
        }
        appendCardList(builder, pileCards);
    }

    /**
     * A graveyard-activated ability that moves its own source out of the graveyard keeps referring to
     * that card: later effects of the same ability must not treat the exit it caused as the card
     * becoming a different object.
     */
    private static void keepOwnAbilityBoundToMovedSource(GameData gameData, StackEntry entry, Card movedCard) {
        if (entry == null || entry.getCard() == null || !entry.getSourceObjectCardId().equals(movedCard.getId())
                || entry.sourceCardGraveyardEntryVersion() < 0) {
            return;
        }
        long movedVersion = gameData.graveyardEntryVersion(movedCard.getId());
        if (movedCard.getId().equals(entry.getTriggeringCardId())
                && entry.getTriggeringCardGraveyardEntryVersion() >= 0) {
            entry.setTriggeringCardGraveyardEntryVersion(movedVersion);
        }
        entry.setSourceGraveyardEntryVersion(movedVersion);
    }

    /**
     * Captures the targeted graveyard card's power and toughness before it moves, so a following
     * effect reads the values it had as it last existed in the graveyard (CR 608.2h) rather than
     * those it has in its new zone (a characteristic-defining value such as Maro's counts the hand).
     */
    public void recordTargetPowerToughnessBeforeReturn(GameData gameData, StackEntry entry, CardEffect effect) {
        List<UUID> candidates = new java.util.ArrayList<>();
        List<UUID> bound = entry.targetsForBoundEffectGroup(effect);
        if (bound != null) {
            candidates.addAll(bound);
        }
        if (entry.getTargetCardIds() != null) {
            candidates.addAll(entry.getTargetCardIds());
        }
        if (entry.getTargetId() != null) {
            candidates.add(entry.getTargetId());
        }
        for (UUID candidateId : candidates) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, candidateId);
            if (card != null) {
                entry.setReturnedGraveyardCardId(candidateId);
                entry.setReturnedGraveyardCardPowerAtLastKnown(gameQueryService.getEffectiveCardPower(gameData, card));
                entry.setReturnedGraveyardCardToughnessAtLastKnown(
                        gameQueryService.getEffectiveCardToughness(gameData, card));
                return;
            }
        }
    }
}
