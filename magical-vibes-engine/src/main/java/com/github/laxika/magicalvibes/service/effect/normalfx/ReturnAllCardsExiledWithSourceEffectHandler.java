package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.GraveyardReturnRiders;
import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnAllCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnAllCardsExiledWithSourceEffectHandler implements NormalEffectHandlerBean, GraveyardReturnRidersHandler {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnAllCardsExiledWithSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var returnEffect = (ReturnAllCardsExiledWithSourceEffect) effect;
        List<ExiledCardEntry> toReturn = returnEffect.cards() != null
                ? namedCardsInExile(gameData, entry, returnEffect)
                : cardsExiledWithSource(gameData, entry, returnEffect);
        if (toReturn != null) {
            returnCards(gameData, entry, returnEffect, toReturn);
        }
    }

    /** The cards the effect's card subject names that are in exile, each once. */
    private List<ExiledCardEntry> namedCardsInExile(GameData gameData, StackEntry entry,
                                                    ReturnAllCardsExiledWithSourceEffect returnEffect) {
        List<ExiledCardEntry> named = new ArrayList<>();
        for (SubjectResolutionService.LocatedCard located
                : subjectResolutionService.locatedCards(gameData, entry, returnEffect, returnEffect.cards())) {
            ExiledCardEntry exiled = located.zone() == Zone.EXILE
                    ? gameData.findExiledCard(located.card().getId()) : null;
            if (exiled != null && !named.contains(exiled)) {
                named.add(exiled);
            }
        }
        return named;
    }

    /**
     * The cards exiled with the source the effect returns, by an ability of the resolving ability's copy effect
     * (CR 607.1, 707.7); {@code null} with no source.
     */
    private List<ExiledCardEntry> cardsExiledWithSource(GameData gameData, StackEntry entry,
                                                        ReturnAllCardsExiledWithSourceEffect returnEffect) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (sourcePermanentId == null && entry.getCard() != null) {
            sourcePermanentId = entry.getCard().getId();
        }
        if (sourcePermanentId == null) {
            return null;
        }
        UUID sourceId = sourcePermanentId;

        if (returnEffect.turnFaceUp()) {
            for (int i = 0; i < gameData.exiledCards.size(); i++) {
                ExiledCardEntry exiledEntry = gameData.exiledCards.get(i);
                if (exiledEntry.exiledWith(sourcePermanentId, entry.getCard())
                        && exiledEntry.faceDown()) {
                    gameData.exiledCards.set(i, exiledEntry.withFaceDown(false));
                }
            }
        }

        return gameData.exiledCards.stream()
                .filter(e -> e.exiledWith(sourceId, entry.getCard()))
                .filter(e -> returnEffect.filter() == null
                        || predicateEvaluationService.matchesCardPredicate(
                        e.card(), returnEffect.filter(), entry.getCard().getId(), gameData))
                .toList();
    }

    /**
     * Returns the cards as one entry batch: each Aura among them enters attached to what its entering controller
     * chooses, or stays in exile with nothing to enchant (CR 303.4f, 303.4g), and every enters ability sees the whole
     * batch (CR 603.6a). What the effect gives each card travels with it as the batch member's riders.
     */
    private void returnCards(GameData gameData, StackEntry entry, ReturnAllCardsExiledWithSourceEffect returnEffect,
                             List<ExiledCardEntry> toReturn) {
        entry.clearReturnedPermanentIds();
        List<BattlefieldEntryCard> entering = new ArrayList<>();
        for (ExiledCardEntry exiledEntry : toReturn) {
            Card card = exiledEntry.card();
            UUID controllerId = returnEffect.underControllerControl() ? entry.getControllerId() : exiledEntry.ownerId();
            UUID ownerId = exiledEntry.ownerId() == null ? controllerId : exiledEntry.ownerId();
            BattlefieldEntryCard member = new BattlefieldEntryCard(controllerId, ownerId, card, Zone.EXILE, null)
                    .withTapped(returnEffect.enterTapped())
                    .withEntering(PutCardsOntoBattlefieldEffect.EnteringAs.NOTHING_ELSE)
                    .withReturnRiders(GraveyardReturnRiders.of(returnEffect))
                    .recordingReturn()
                    .putBy(entry.getControllerId());
            if (returnEffect.enterFaceDown()) {
                // Turned face down before it enters, so nothing its card says about entering applies (CR 708.3).
                Permanent faceDown = new Permanent(card, Zone.EXILE);
                faceDown.setFaceDown(2, 2, Set.of(CardType.ARTIFACT, CardType.CREATURE),
                        returnEffect.grantedSubtype() == null ? Set.of() : Set.of(returnEffect.grantedSubtype()));
                member = member.withPreparedPermanent(faceDown, List.of());
            }
            entering.add(member);
        }
        if (!entering.isEmpty()) {
            battlefieldEntryBatchSupport.begin(gameData, entering);
        }
    }

    @Override
    public GraveyardReturnRiders prepareReturnedEntry(GameData gameData, BattlefieldEntryCard entering,
                                                      Permanent permanent) {
        var effect = (ReturnAllCardsExiledWithSourceEffect) entering.returnRiders().effect();
        StackEntry entry = GraveyardReturnSupport.resolvingEntry(gameData);
        Set<Keyword> gainedKeywords = GainableAbilities.keywordsAsEntering(gameQueryService, gameData, permanent,
                entering.controllerId(), effect.grantedKeywords());
        if (!gainedKeywords.isEmpty()) {
            gameData.addEffectOnPermanent(entry, new GrantKeywordEffect(gainedKeywords, Subjects.target()),
                    permanent.getId(), Duration.PERMANENT);
        }
        if (!permanent.isFaceDown()) {
            applyPermanentCharacteristics(gameData, entry, permanent, effect);
        }
        return entering.returnRiders().preparedWith(false);
    }

    @Override
    public void finishReturnedEntries(GameData gameData, CardEffect effect,
                                      List<GraveyardReturnSupport.ReturnedEntry> returned) {
        var returnEffect = (ReturnAllCardsExiledWithSourceEffect) effect;
        StackEntry entry = GraveyardReturnSupport.resolvingEntry(gameData);
        for (GraveyardReturnSupport.ReturnedEntry returnedEntry : returned) {
            Permanent permanent = returnedEntry.permanent();
            if (permanent == null) {
                continue;
            }
            Card card = returnedEntry.entering().card();
            String controllerName = gameData.playerIdToName.get(returnedEntry.entering().controllerId());
            gameLogService.append(gameData, returnEffect.cards() != null
                    ? GameLog.textCardText(controllerName + " puts ", card, " onto the battlefield.")
                    : GameLog.builder().card(card).text(" returns to the battlefield under " + controllerName
                    + "'s control.").build());
            log.info("Game {} - {} returns from exile via {}", gameData.id, card.getName(), entry.getCard().getName());
            if (returnEffect.sacrificeAtEndStep()) {
                DelayedPermanentActions.schedule(gameData, entry,
                        new DelayedPermanentAction(permanent.getId(), DelayedPermanentActionKind.SACRIFICE_AT_END_STEP),
                        ActivePlayer.ANY);
            }
        }
    }

    private void applyPermanentCharacteristics(GameData gameData, StackEntry entry, Permanent permanent,
                                               ReturnAllCardsExiledWithSourceEffect effect) {
        if (effect.basePower() != null || effect.baseToughness() != null) {
            gameData.addEffectOnPermanent(entry, new SetBasePowerToughnessEffect(effect.basePower(),
                    effect.baseToughness(), Subjects.target(), Duration.PERMANENT), permanent.getId(), Duration.PERMANENT);
        }
        if (effect.grantedSubtype() != null) {
            gameData.addEffectOnPermanent(entry, new GrantSubtypeEffect(effect.grantedSubtype(), Subjects.target()),
                    permanent.getId(), Duration.PERMANENT);
        }
        if (effect.enteringCounterType() != null) {
            permanent.enterWithCounters(effect.enteringCounterType(), 1);
        }
    }
}
