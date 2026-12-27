package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExilePlayGrantBySource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIdSetPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Resolves {@link AllowPlayCardsFromExileEffect}: each card its subject names in exile may be played by the effect's
 * controller (or by the card's owner, on the owner's clock or the controller's) for the effect's duration, a land card
 * none when only casting is allowed, with its riders (free, any type of mana, exile instead of a graveyard, a
 * condition that must hold as the card is played). A permission for as long as the controller controls the source is
 * granted only while they control it, and one for as long as the source remains only while it is on the battlefield,
 * each linked to that source. A permission that also covers the cards exiled with the
 * source later this turn leaves an {@link ExilePlayGrantBySource} on the source, which the exile service applies to each
 * card as it is exiled with it (CR 611.2c). An amount in a filter on a step's cards ("each other card exiled this way with
 * lesser mana value than it", Triple Triad) is fixed as the effect applies (CR 608.2h). A play limit ("you may play one of
 * those cards") makes the granted permissions one quota group; a permission that also reaches a graveyard lets each
 * card found there be played this turn, or grants a cast permission sharing that quota (CR 701.17c). It never prompts.
 */
@Component
@RequiredArgsConstructor
public class AllowPlayCardsFromExileEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AllowPlayCardsFromExileEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var permission = (AllowPlayCardsFromExileEffect) effect;
        UUID controllerId = entry.getControllerId();
        UUID sourcePermanentId = entry.getSourcePermanentId();
        boolean sourceBound = AllowPlayCardsFromExileEffect.sourceBound(permission.duration());
        if (sourceBound) {
            // A duration that ends with its source never begins once the source is gone (CR 611.2b).
            Permanent source = sourcePermanentId == null
                    ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
            if (source == null || Duration.WHILE_SOURCE_CONTROLLED.equals(permission.duration())
                    && !controllerId.equals(gameQueryService.findPermanentController(gameData, sourcePermanentId))) {
                return;
            }
        }
        CardSubject cards = permission.cards();
        if (cards instanceof CardSubject.CardsThisWay thisWay && thisWay.filter() != null) {
            // "Each other card exiled this way with lesser mana value than it": the amount is fixed now (CR 608.2h).
            cards = Subjects.cardsThisWay(thisWay.kind(), amountEvaluationService.bindAmounts(gameData,
                    thisWay.filter(), AmountContext.forStackEntry(entry, null)));
        }
        List<UUID> permittedIds = new ArrayList<>();
        Set<UUID> graveyardIds = new LinkedHashSet<>();
        for (SubjectResolutionService.LocatedCard located
                : subjectResolutionService.locatedCards(gameData, entry, permission, cards)) {
            if (permission.castOnly() && !CastingPermissionService.castPermissionReaches(
                    located.card(), !permission.freeCast())) {
                continue;
            }
            if (located.zone() == Zone.GRAVEYARD && permission.graveyardToo()) {
                if (!permission.castOnly()) {
                    gameData.addCardEffect(entry, new GameData.GraveyardCardPlayGrant(controllerId, false),
                            located.card().getId(), Zone.GRAVEYARD, permission.duration());
                } else if (!located.card().hasType(CardType.LAND)) {
                    graveyardIds.add(located.card().getId());
                }
                continue;
            }
            if (located.zone() != Zone.EXILE) {
                continue;
            }
            UUID cardId = located.card().getId();
            permittedIds.add(cardId);
            if (permission.warped()) {
                gameData.warpExileEntryVersions.put(cardId, gameData.exileEntryVersions.getOrDefault(cardId, 0L));
            }
            UUID holderId = permission.ownerPlays() && located.ownerId() != null ? located.ownerId() : controllerId;
            // Whose turns and end steps the duration counts: the holder's, unless it stays the controller's.
            UUID clockId = permission.ownersOnYourClock() ? controllerId : holderId;
            if (sourceBound) {
                // The permission held while the source remains carries its own mana spending: a floating any-mana
                // effect has no source permanent to end with.
                gameData.grantExilePlayPermission(cardId, new ExilePlayPermissionEffect(controllerId)
                                .withManaSpending(permission.freeCast() ? AnyManaSpending.NONE
                                        : permission.manaSpending()),
                        sourcePermanentId, controllerId, permission.duration());
            } else {
                gameData.grantExilePlayPermission(cardId, holderId, clockId, permission.duration());
            }
            if (permission.freeCast()) {
                gameData.setExilePlayWithoutPayingManaCost(cardId, true);
            } else if (permission.anyManaType() && !sourceBound) {
                // On a land card too: it may have a spell to cast (an Adventure, a face-down one), and playing a land costs
                // no mana.
                gameData.grantExileManaSpending(cardId, clockId, permission.duration(), permission.manaSpending());
            }
            if (permission.exileInsteadOfGraveyard()) {
                gameData.exileInsteadOfGraveyard(entry, cardId);
            }
            if (permission.playCondition() != null) {
                gameData.updateExilePlayPermission(cardId,
                        granted -> granted.withCondition(permission.playCondition()));
            }
            if (permission.castOnly()) {
                // A land card's Adventure may be cast, or the card face down; the land isn't played (CR 305.9, 601.3e).
                gameData.updateExilePlayPermission(cardId,
                        granted -> CastingPermissionService.castOnly(located.card(),
                                granted.withSpellFilter(permission.spellFilter())));
            }
        }
        UUID groupId = null;
        if (permission.playLimit() > 0 && !permittedIds.isEmpty()) {
            // "You may play one of those cards": the permissions share the plays.
            groupId = UUID.randomUUID();
            gameData.registerExilePlayPermissionGroup(groupId, permission.playLimit(), permittedIds);
        }
        if (!graveyardIds.isEmpty()) {
            // "A spell from among those cards" of milled cards, wherever each went (CR 701.17c): those in a graveyard
            // may be cast from there, one spell in all when the exiled ones share a limit of one.
            var graveyardPermission = new GameData.GraveyardCastFilterPermission(controllerId,
                    new CardIdSetPredicate(Set.copyOf(graveyardIds)), permission.playLimit() == 1, null, null, true,
                    false, null, null, 0);
            gameData.addPlayerEffect(entry, graveyardPermission, controllerId, Duration.UNTIL_END_OF_TURN);
            if (groupId != null) {
                gameData.shareExilePlayPermissionGroup(groupId, graveyardPermission);
            }
        }
        if (permission.laterExiles() && sourcePermanentId != null) {
            // A rule-of-the-game permission also covers the cards exiled with the source later this turn (CR 611.2c).
            gameData.grantExilePlayUntilEndOfTurnBySource(sourcePermanentId, new ExilePlayGrantBySource(
                    permission.cards(), new ExilePlayPermissionEffect(controllerId)
                    .withCondition(permission.playCondition())
                    .withSpellFilter(permission.castOnly()
                            ? new CardNotPredicate(new CardTypePredicate(CardType.LAND)) : null)
                    .withWithoutPayingManaCost(permission.freeCast())
                    .withManaSpending(permission.freeCast() ? AnyManaSpending.NONE : permission.manaSpending()),
                    entry.getCard() == null ? null : entry.getCard().getCopyScopeId()));
        }
    }
}
