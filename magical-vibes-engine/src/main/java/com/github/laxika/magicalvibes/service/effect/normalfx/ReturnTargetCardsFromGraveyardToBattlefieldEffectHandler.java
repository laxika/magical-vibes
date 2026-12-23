package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardReturnRiders;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
@RequiredArgsConstructor
public class ReturnTargetCardsFromGraveyardToBattlefieldEffectHandler
        implements NormalEffectHandlerBean, GraveyardReturnRidersHandler {

    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final GraveyardReturnSupport graveyardReturnSupport;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    @org.springframework.beans.factory.annotation.Autowired
    private AnimationSupport animationSupport;
    @org.springframework.beans.factory.annotation.Autowired
    private com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnTargetCardsFromGraveyardToBattlefieldEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        entry.clearReturnedPermanentIds();
        var returnEffect = (ReturnTargetCardsFromGraveyardToBattlefieldEffect) effect;
        // A cap that reads the triggering event's value (Vhal's "mana value up to the number of study
        // counters removed") needs it intact while the cap is evaluated; the value is then replaced by
        // the number of cards returned, as for every other form of this effect.
        boolean capReadsEventValue = returnEffect.dynamicMaxTotalManaValue() != null
                && amountEvaluationService.referencesEventValue(returnEffect.dynamicMaxTotalManaValue());
        if (!capReadsEventValue) {
            entry.setEventValue(0);
        }
        if (returnEffect.source() == GraveyardSearchScope.ALL_GRAVEYARDS
                || returnEffect.source() == GraveyardSearchScope.OPPONENT_GRAVEYARD) {
            // The targets were chosen from the graveyards the scope names ("from that player's graveyard" narrowed to
            // the event's player at the stack door); each returns from its owner's graveyard.
            resolveFromAllGraveyards(gameData, entry, returnEffect);
        } else {
            resolveForController(gameData, entry, effect, entry.getControllerId());
        }
        if (capReadsEventValue && entry.getReturnedPermanentIds().isEmpty()) {
            entry.setEventValue(0);
        }
    }

    private void resolveFromAllGraveyards(GameData gameData, StackEntry entry,
                                          ReturnTargetCardsFromGraveyardToBattlefieldEffect effect) {
        List<GraveyardCard> cardsToReturn = new ArrayList<>();
        int totalManaValue = 0;
        int maxTotalManaValue = effect.maxTotalManaValue();
        if (effect.dynamicMaxTotalManaValue() != null) {
            maxTotalManaValue = Math.max(0, amountEvaluationService.evaluate(
                    gameData, effect.dynamicMaxTotalManaValue(), AmountContext.forStackEntry(entry, null)));
        }
        for (UUID targetCardId : targets(entry, effect)) {
            UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, targetCardId);
            if (graveyardOwnerId == null) {
                continue;
            }
            Card card = gameData.playerGraveyards.getOrDefault(graveyardOwnerId, List.of()).stream()
                    .filter(graveyardCard -> graveyardCard.getId().equals(targetCardId))
                    .findFirst().orElse(null);
            if (card != null && predicateEvaluationService.matchesCardPredicate(
                    card, effect.filter(), entry.getSourceObjectCardId(), gameData, graveyardOwnerId,
                    null, null, entry.getXValue())
                    && (!effect.hasTotalManaValueCap()
                    || totalManaValue + gameData.manaValueOf(card) <= maxTotalManaValue)) {
                cardsToReturn.add(new GraveyardCard(graveyardOwnerId, card));
                totalManaValue += gameData.manaValueOf(card);
            }
        }

        if (cardsToReturn.isEmpty()) {
            return;
        }

        UUID controllerId = entry.getControllerId();
        enterTogether(gameData, effect, cardsToReturn.stream()
                .map(graveyardCard -> new BattlefieldEntryCard(
                        effect.underOwnersControl() ? graveyardCard.ownerId() : controllerId,
                        graveyardCard.ownerId(), graveyardCard.card(), Zone.GRAVEYARD, null).putBy(controllerId))
                .toList());
    }

    public void resolveForController(GameData gameData, StackEntry entry, CardEffect effect,
                                     UUID graveyardOwnerId) {
        resolveForController(gameData, entry, effect, graveyardOwnerId, targets(entry, effect));
    }

    private List<UUID> targets(StackEntry entry, CardEffect effect) {
        List<UUID> graveyardTargets = entry.getTargetCardIdsForEffect(effect);
        if (!graveyardTargets.isEmpty() || entry.getTargetCardIdsByEffect().containsKey(effect)) {
            return graveyardTargets;
        }
        List<UUID> bound = entry.targetsForBoundEffectGroup(effect);
        if (bound != null) return bound;
        Integer group = entry.getResolvingEffectTargetGroup();
        return group != null ? entry.targetsForGroup(group) : entry.targetsForEffect(effect);
    }

    public void resolveForController(GameData gameData, StackEntry entry, CardEffect effect,
                                     UUID graveyardOwnerId, List<UUID> targetCardIds) {
        var e = (ReturnTargetCardsFromGraveyardToBattlefieldEffect) effect;
        if (e.randomlyReturnTwoAndPutRestOnBottom()) {
            resolveRandomTwoAndPutRestOnBottom(gameData, entry, e, graveyardOwnerId, targetCardIds);
            return;
        }
        List<Card> graveyard = gameData.playerGraveyards.get(graveyardOwnerId);
        if (graveyard == null || graveyard.isEmpty() || targetCardIds == null || targetCardIds.isEmpty()) {
            return;
        }

        Set<UUID> trackedIds = e.fromBattlefieldThisTurn()
                ? com.github.laxika.magicalvibes.model.rules.DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory())
                : null;
        List<Card> cardsToReturn = new ArrayList<>();
        int totalManaValue = 0;
        int maxTotalManaValue = e.maxTotalManaValue();
        if (e.dynamicMaxTotalManaValue() != null) {
            maxTotalManaValue = Math.max(0, amountEvaluationService.evaluate(
                    gameData, e.dynamicMaxTotalManaValue(), AmountContext.forStackEntry(entry, null)));
        }
        for (UUID targetCardId : targetCardIds) {
            Card card = graveyard.stream()
                    .filter(graveyardCard -> graveyardCard.getId().equals(targetCardId))
                    .findFirst().orElse(null);
            if (card != null
                    && (trackedIds == null || trackedIds.contains(card.getId()))
                    && predicateEvaluationService.matchesCardPredicate(card, e.filter(), entry.getSourceObjectCardId(),
                    gameData, graveyardOwnerId, null, null, entry.getXValue())
                    && (!e.hasTotalManaValueCap()
                    || totalManaValue + gameData.manaValueOf(card) <= maxTotalManaValue)) {
                cardsToReturn.add(card);
                totalManaValue += gameData.manaValueOf(card);
            }
        }

        if (cardsToReturn.isEmpty()) {
            return;
        }

        // "Attached to it": an Aura enters attached to the source's host or stays where it is; an Equipment enters
        // attached to it, and stays where it is when that host is gone or isn't a creature.
        Permanent sourceHost = e.attachToSourceHost() ? sourceHost(gameData, entry) : null;
        List<BattlefieldEntryCard> entering = new ArrayList<>();
        for (Card card : cardsToReturn) {
            BattlefieldEntryCard entryCard = new BattlefieldEntryCard(
                    graveyardOwnerId, graveyardOwnerId, card, Zone.GRAVEYARD, null);
            if (e.attachToSourceHost()) {
                if (card.isAura()) {
                    entryCard = entryCard.withHosts(sourceHost == null ? List.of() : List.of(sourceHost.getId()));
                } else if (sourceHost != null && gameQueryService.isCreature(gameData, sourceHost)) {
                    entryCard = entryCard.withAttachment(sourceHost.getId());
                } else {
                    continue;
                }
            }
            entering.add(entryCard);
        }
        enterTogether(gameData, e, entering);
    }

    /**
     * Puts the cards a return chose onto the battlefield as one event through the entry batch, each one carrying the
     * return's riders: what it gives them as they enter ({@link #prepareReturnedEntry}) and once they have entered
     * ({@link #finishReturnedEntries}). Every member's pre-entry choices (devour, tribute) and Aura host are chosen
     * while all of them are still in their graveyards, and then they enter as one event (CR 603.6a); an Aura's host is
     * the rule's choice (CR 303.4f).
     */
    private void enterTogether(GameData gameData, ReturnTargetCardsFromGraveyardToBattlefieldEffect effect,
                               List<BattlefieldEntryCard> cards) {
        if (cards.isEmpty()) {
            return;
        }
        battlefieldEntryBatchSupport.begin(gameData, cards.stream()
                .map(card -> card.withTapped(effect.enterTapped()).withReturnRiders(GraveyardReturnRiders.of(effect)))
                .toList());
    }

    /**
     * Gives the permanent of a card this return puts onto the battlefield what the return gives it as it enters: the
     * color and creature type it "is", the creature it becomes and the counters it enters with (CR 614.1c). The entry
     * batch calls this, through {@link GraveyardReturnSupport#prepareReturnedEntry}, once for each member before its
     * own pre-entry choices are asked; it returns the riders marked as given.
     */
    @Override
    public GraveyardReturnRiders prepareReturnedEntry(GameData gameData, BattlefieldEntryCard entering,
                                                      Permanent permanent) {
        var effect = (ReturnTargetCardsFromGraveyardToBattlefieldEffect) entering.returnRiders().effect();
        StackEntry entry = GraveyardReturnSupport.resolvingEntry(gameData);
        UUID grantingPlayerId = entry != null ? entry.getControllerId() : entering.controllerId();
        graveyardReturnSupport.applyPermanentGrants(gameData, grantingPlayerId, permanent,
                effect.grantColor(), effect.grantSubtype());
        if (entry != null) {
            applyEntryAnimation(gameData, entry, permanent, effect);
        }
        if (effect.counterType() != null && effect.counterCount() > 0) {
            permanent.enterWithCounters(effect.counterType(), effect.counterCount());
        }
        return entering.returnRiders().preparedWith(false);
    }

    /**
     * What this return does with the permanents it put onto the battlefield once they have entered: remembers each one
     * for the resolution's later steps ("put a +1/+1 counter on each creature returned this way"), gives it haste and
     * schedules its sacrifice when the return says so, and records how many it returned as the event value. Called by
     * the entry batch, through {@link GraveyardReturnSupport#finishReturnedEntries}, with this return's members.
     */
    @Override
    public void finishReturnedEntries(GameData gameData, CardEffect returnEffect,
                                      List<GraveyardReturnSupport.ReturnedEntry> returned) {
        var effect = (ReturnTargetCardsFromGraveyardToBattlefieldEffect) returnEffect;
        StackEntry entry = GraveyardReturnSupport.resolvingEntry(gameData);
        if (entry == null) {
            return;
        }
        List<Permanent> entered = returned.stream()
                .map(GraveyardReturnSupport.ReturnedEntry::permanent)
                .filter(java.util.Objects::nonNull)
                .toList();
        for (Permanent permanent : entered) {
            entry.rememberReturnedPermanent(permanent.getId());
            applyReturnRiders(gameData, entry, permanent, effect);
        }
        if (!entered.isEmpty()) {
            entry.setEventValue(entered.size());
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(entry.getControllerId()) + " returns " + entered.size()
                            + " card(s) from graveyards to the battlefield."));
        }
    }

    private void applyEntryAnimation(GameData gameData, StackEntry entry, Permanent permanent,
                                     ReturnTargetCardsFromGraveyardToBattlefieldEffect effect) {
        var animation = effect.entryAnimation();
        if (animation == null || (effect.entryAnimationCondition() != null
                && !conditionEvaluationService.isMet(gameData, effect.entryAnimationCondition(),
                com.github.laxika.magicalvibes.service.effect.ConditionContext.forStackEntry(entry)))) return;
        AmountContext context = AmountContext.forStackEntry(entry, permanent);
        int power = animation.power() == null ? permanent.getBasePower()
                : amountEvaluationService.evaluate(gameData, animation.power(), context);
        int toughness = animation.toughness() == null ? permanent.getBaseToughness()
                : amountEvaluationService.evaluate(gameData, animation.toughness(), context);
        animationSupport.animatePermanently(gameData, permanent, animation, power, toughness,
                FaceDownVisibility.ref(gameData, entry).renderPublic(), entry.getSourcePermanentId(),
                entry.getControllerId());
    }

    private void resolveRandomTwoAndPutRestOnBottom(
            GameData gameData, StackEntry entry,
            ReturnTargetCardsFromGraveyardToBattlefieldEffect effect,
            UUID graveyardOwnerId, List<UUID> targetCardIds) {
        List<Card> graveyard = gameData.playerGraveyards.get(graveyardOwnerId);
        if (graveyard == null || graveyard.isEmpty() || targetCardIds == null || targetCardIds.isEmpty()) {
            return;
        }

        List<Card> legalTargets = targetCardIds.stream()
                .map(targetId -> graveyard.stream()
                        .filter(card -> card.getId().equals(targetId))
                        .findFirst().orElse(null))
                .filter(card -> card != null
                        && predicateEvaluationService.matchesCardPredicate(
                        card, effect.filter(), entry.getSourceObjectCardId(), gameData,
                        graveyardOwnerId, null, null, entry.getXValue()))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        if (legalTargets.isEmpty()) {
            return;
        }

        Collections.shuffle(legalTargets, ThreadLocalRandom.current());
        int battlefieldCount = Math.min(2, legalTargets.size());
        List<Card> battlefieldCards = new ArrayList<>(legalTargets.subList(0, battlefieldCount));
        List<Card> bottomCards = legalTargets.size() > 2
                ? new ArrayList<>(legalTargets.subList(2, legalTargets.size()))
                : List.of();

        if (!bottomCards.isEmpty()) {
            graveyardReturnSupport.processTargetedGraveyardTargets(
                    gameData, entry, bottomCards.stream().map(Card::getId).toList(),
                    (ignoredGraveyard, card) -> graveyardReturnSupport.moveCardToDestination(
                            gameData, graveyardOwnerId, card,
                            GraveyardChoiceDestination.BOTTOM_OF_OWNERS_LIBRARY,
                            effect.grantColor(), effect.grantSubtype(), effect.enterTapped()),
                    " puts ", " on the bottom of their library from graveyard.");
        }

        UUID battlefieldControllerId = effect.underOwnersControl() ? graveyardOwnerId : entry.getControllerId();
        enterTogether(gameData, effect, battlefieldCards.stream()
                .map(card -> new BattlefieldEntryCard(
                        battlefieldControllerId, graveyardOwnerId, card, Zone.GRAVEYARD, null)
                        .putBy(entry.getControllerId()))
                .toList());
    }

    private Permanent sourceHost(GameData gameData, StackEntry entry) {
        Permanent snapshot = entry.getAttachedPermanentSnapshot();
        if (snapshot != null) {
            return gameQueryService.findPermanentById(gameData, snapshot.getId());
        }
        if (entry.getSourcePermanentId() == null) {
            return null;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        return source != null && source.isAttached()
                ? gameQueryService.findPermanentById(gameData, source.getAttachedTo())
                : null;
    }

    private record GraveyardCard(UUID ownerId, Card card) {
    }

    private void applyReturnRiders(GameData gameData, StackEntry entry, Permanent permanent,
                                   ReturnTargetCardsFromGraveyardToBattlefieldEffect effect) {
        if (effect.grantHaste()) {
            if (effect.permanentHaste()) {
                gameData.addEffectOnPermanent(entry, new GrantKeywordEffect(Keyword.HASTE, Subjects.target()),
                        permanent.getId(), Duration.PERMANENT);
            } else {
                gameData.addEffectOnPermanent(entry, new GrantKeywordEffect(Keyword.HASTE, Subjects.target()),
                        permanent.getId(), Duration.UNTIL_END_OF_TURN);
            }
        }
        if (effect.sacrificeAtEndStep()) {
            // One delayed trigger of the spell or ability sacrifices everything it returned, and only the
            // player who controls that trigger can sacrifice a permanent (CR 701.21a).
            DelayedPermanentActions.schedule(gameData, entry,
                    new DelayedPermanentAction(permanent.getId(), DelayedPermanentActionKind.SACRIFICE_AT_END_STEP),
                    ActivePlayer.ANY);
        }
        if (effect.sacrificeAtEndStepIfManaValueAtLeast() > 0
                && gameQueryService.getPermanentManaValue(gameData, permanent)
                >= effect.sacrificeAtEndStepIfManaValueAtLeast()) {
            // "If its mana value is 4 or greater, sacrifice it at the beginning of your next end step": the mana value
            // is judged as it returns, and the delayed ability is made only then.
            gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.atNextStep(
                    Triggers.endStep(ActivePlayer.YOU), entry.getControllerId(), entry.getCard(),
                    entry.getSourcePermanentId(), permanent.getId(), SacrificeSelfEffect.ofTriggeringPermanent()));
        }
    }
}
