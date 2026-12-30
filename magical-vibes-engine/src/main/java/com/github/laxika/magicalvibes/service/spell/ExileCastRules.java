package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastingOption;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ExileCast;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.FlashforwardCast;
import com.github.laxika.magicalvibes.model.ForetellCost;
import com.github.laxika.magicalvibes.model.ForetoldCard;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaSpendPermissions;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cost.ChosenCost;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A cast from exile, or of a copy made there from where it was created (CR 707.12): through a permission to play the
 * card, the card's own option or an effect that has it cast while it resolves. The card leaves exile as the cast
 * begins.
 */
@Component
@RequiredArgsConstructor
class ExileCastRules implements CastSourceRules<CastSource.Exile, ExileCastRules.Use> {

    private final GameQueryService gameQueryService;
    private final CastingPermissionService castingPermissionService;
    private final ManaSpendRules manaSpendRules;
    private final CastCosts castCosts;
    private final PermissionCosts permissionCosts;
    private final CostHandlerRegistry costHandlerRegistry;
    private final PlayPermissionUse playPermissionUse;
    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final GameLogService gameLogService;

    /**
     * How a spell cast from exile through the hand's cast pipeline uses the permissions that let it be cast from there:
     * {@code entry} is the card's exile entry, {@code face} the characteristics the permissions judge the cast by,
     * {@code zone} the zone it is cast from (exile, or a copy's creation zone, CR 707.12); the permissions it uses up
     * as the cast completes ({@code directPermission}, a free cast from a source, a collection counter's), none of them
     * when its plot casts it for free ({@code plotCast}); whether it is a copy (Discord's) or a prepared permanent's
     * spell copy; its free play; its counter-removal cost; the foretell, flashforward or waterbend cost it pays, with
     * the permanents waterbending taps; the counter it enters with from its source; and where the spell goes instead of
     * its owner's graveyard.
     */
    record Use(UUID cardId, ExiledCardEntry entry, Card face, Zone zone, boolean directPermission,
               boolean sourceFreeCast, boolean collectionCounterPermission, boolean plotCast, boolean copy,
               boolean preparedSpellCopy, boolean freePlay, List<ChosenCost> costs, boolean foretell,
               Map<UUID, Integer> foretellTurnsTaken, boolean flashforward, boolean waterbend,
               List<UUID> waterbendPermanentIds, CounterType entryCounterType, boolean exileInsteadOfGraveyard,
               boolean putOnBottomOfOwnersLibrary, String priceManaCost)
            implements SourceCastUse {
        Use {
            costs = List.copyOf(costs);
            foretellTurnsTaken = Map.copyOf(foretellTurnsTaken);
            waterbendPermanentIds = List.copyOf(waterbendPermanentIds);
        }

        @Override
        public String replacementManaCost() {
            return priceManaCost != null ? priceManaCost : SourceCastUse.super.replacementManaCost();
        }

        /**
         * For waterbend {X}, X less one for each artifact or creature it taps, which pay only the waterbend's generic
         * mana, never a kicker's or a cost increase's (CR 701.67a, 701.67b).
         */
        @Override
        public String alternativeManaCost(HandAlternativeCost cost) {
            if (cost.source() != HandAlternativeCost.Source.EXILE_WATERBEND) {
                return cost.exileManaCost();
            }
            int amount = Integer.parseInt(cost.exileManaCost().replaceAll("[^0-9]", ""));
            return "{" + Math.max(0, amount - waterbendPermanentIds.size()) + "}";
        }
    }

    @Override
    public Card card(GameData gameData, UUID casterId, CastSource.Exile source) {
        ExiledCardEntry entry = gameData.findExiledCard(source.cardId());
        return entry == null ? null : entry.card();
    }

    /** Takes the card out of exile; what it had there stays until the cast completes. */
    @Override
    public List<Card> takeOut(GameData gameData, UUID casterId, CastSource.Exile source) {
        ExiledCardEntry entry = gameData.findExiledCard(source.cardId());
        if (entry == null) {
            return CastSources.slotOf(null);
        }
        gameData.takeOutCardBeingCast(entry);
        return CastSources.slotOf(entry.card());
    }

    /**
     * Checks that {@code cast} may be made from exile now, and says how it uses its permissions ({@link Use}): the card
     * can be cast from exile, a permission covers it (a play or cast permission, its own exile cast or flashforward,
     * its foretell by its owner after the turn it was foretold, its plot at sorcery speed on a later turn, CR 601.3)
     * for the alternative cost the cast names, and the spell-casting restrictions allow it. A card cast face down needs
     * a permission that lets its costs be paid ({@link CastingPermissionService#exileFaceDownCastPermitted}). A free
     * play or life paid rather than its mana cost has X = 0 (CR 107.3b). A permission that casts the card only without
     * paying its mana cost lets no other cost be paid (CR 118.9a,
     * {@link CastingPermissionService#exileCastPaysItsCosts}). A permission with a limited number of uses must still
     * have one.
     */
    @Override
    public Use check(SourceCastCheck cast, CastSource.Exile source) {
        GameData gameData = cast.gameData();
        UUID playerId = cast.playerId();
        Player player = cast.player();
        CastRequest request = cast.request();
        HandAlternativeCost chosenAlternativeCost = cast.alternativeCost();
        UUID cardId = source.cardId();
        ExiledCardEntry entry = gameData.findExiledCard(cardId);
        if (entry == null) {
            throw new IllegalStateException("Card not found in exile");
        }
        Card card = entry.card();
        // A split card is judged by the half the cast chooses (CR 709.3a).
        SourceCastCheck half = cast.ofChosenHalf();
        Card face = half.face();
        HandAlternativeCost.Source alternative = chosenAlternativeCost == null ? null : chosenAlternativeCost.source();
        boolean foretell = alternative == HandAlternativeCost.Source.FORETELL;
        boolean flashforward = alternative == HandAlternativeCost.Source.FLASHFORWARD;
        boolean waterbend = alternative == HandAlternativeCost.Source.EXILE_WATERBEND;
        boolean payingLife = alternative == HandAlternativeCost.Source.PERMISSION_LIFE;
        CastSource.ResolutionCast resolution = source.resolution();
        if (resolution == null
                && !gameQueryService.canCastSpellFromZone(gameData, face, Zone.EXILE, playerId)) {
            throw new IllegalStateException("Card can't be cast from exile");
        }
        boolean adventure = request.adventure();
        // An effect that instructs or allows the cast as it resolves is its permission (CR 608.2g): no other that covers
        // the card is used, neither its uses nor its costs nor its free play.
        boolean usesPermission = resolution == null;
        boolean directPermission = usesPermission && castingPermissionService.exilePlayPermissionAdmits(
                gameData, playerId, cardId, face, adventure);
        boolean sourceCounterCost = usesPermission && castingPermissionService.findAdditionalCounterCostFromSource(
                gameData, playerId, cardId, face).isPresent();
        boolean sourceFreeCast = usesPermission && castingPermissionService.hasFreeCastFromExiledWithSource(
                gameData, playerId, cardId, face);
        boolean sourceCastPermission = usesPermission
                && castingPermissionService.hasCastFromExiledWithSourcePermission(gameData, playerId, cardId, face);
        boolean collectionCounterPermission = usesPermission
                && castingPermissionService.hasCollectionCounterPermission(gameData, playerId, cardId, face);
        if (waterbend && !castingPermissionService.hasWaterbendCastFromExiledWithSourcePermission(
                gameData, playerId, cardId, face)) {
            throw new IllegalStateException("No permission to waterbend for this exiled card");
        }
        if (flashforward && card.getCastingOption(FlashforwardCast.class).isEmpty()) {
            throw new IllegalStateException("Card has no flashforward cost");
        }
        if (foretell && !foretellCastable(gameData, playerId, entry)) {
            throw new IllegalStateException("The foretold card can't be cast now");
        }
        if (payingLife && !lifePermission(gameData, playerId, cardId, face)) {
            throw new IllegalStateException("No permission to pay life for this exiled card");
        }
        // Plot lets the card be cast for free with a timing of its own (CR 702.170d); its other permissions keep
        // theirs.
        boolean plotCast = resolution == null
                && castingPermissionService.plotCastAvailable(gameData, playerId, cardId, face);
        // The card's own "you may cast this card from exile" belongs to its owner, and a card exiled face down has no
        // characteristics, so no abilities of its own (CR 406.3a).
        boolean ownExileCast = card.getCastingOption(ExileCast.class)
                .filter(option -> playerId.equals(entry.ownerId()) && !entry.faceDown()
                        && (!option.onlyIfExiledByOwnHandAbility()
                        || ExileCast.OWN_HAND_ABILITY_LINK.equals(entry.abilityLink())))
                .isPresent();
        boolean hasPermission = !usesPermission || ownExileCast || (cast.castingFaceDown()
                ? castingPermissionService.exileFaceDownCastPermitted(gameData, playerId, cardId, face)
                : directPermission || sourceCounterCost || sourceCastPermission
                || collectionCounterPermission || waterbend || foretell || flashforward || plotCast);
        if (!hasPermission) {
            if (gameData.plottedCardIds.contains(cardId) && playerId.equals(entry.ownerId())) {
                throw new IllegalStateException(gameData.turnNumber <= entry.exiledTurnNumber()
                        ? "A plotted card cannot be cast on the turn it became plotted"
                        : "A plotted card can be cast only at sorcery speed");
            }
            throw new IllegalStateException("No permission to play this exiled card");
        }
        // Checked before a counter-removal cost asks which counters it removes.
        cast.castLegality().run();
        String priceManaCost = resolution == null ? null : resolution.replacementManaCost();
        boolean directFree = usesPermission && gameData.exilePlayWithoutPayingManaCost(cardId)
                && (directPermission || gameData.exilePlayPermission(cardId).isEmpty());
        boolean freePlay = chosenAlternativeCost == null && !gameData.castAnnouncesManaCost()
                && (directFree || sourceFreeCast || plotCast || priceManaCost != null);
        // A free cast plot allows uses up no other permission.
        boolean plotUsed = freePlay && plotCast && !directFree;
        if (freePlay || payingLife || waterbend) {
            half.requireNoX(freePlay ? priceManaCost : null);
        }
        if (resolution == null && !ownExileCast && !cast.castingFaceDown() && !freePlay && !payingLife && !waterbend
                && !foretell && !flashforward
                && !castingPermissionService.exileCastPaysItsCosts(gameData, playerId, cardId, face, adventure)) {
            throw new IllegalStateException("The exiled card may only be cast without paying its mana cost");
        }
        boolean copy = gameData.discordCopySourcePermanents.containsKey(cardId)
                || resolution != null && resolution.copy();
        if (directPermission && !copy) {
            if (!gameData.hasExilePlayPermissionRemaining(cardId)) {
                throw new IllegalStateException("Exile play limit has been reached");
            }
        }
        List<ChosenCost> costs = directPermission || !usesPermission ? List.of()
                : permissionCosts.check(gameData, player, face, face, source, cast.xValue(), request);
        List<UUID> waterbendIds = waterbend
                ? CastCosts.objectsFor(CastCosts.alternativeCostParts(chosenAlternativeCost), request.costPayments(),
                CostKey.Group.ALTERNATIVE, CostAction.TAP).permanents() : List.of();
        if (waterbend) {
            GameActionException.throwIfPresent(costHandlerRegistry.handlerFor(WaterbendCost.x()).check(
                    CostContext.spellCast(gameData, player, face), WaterbendCost.x(), gameData.manaValueOf(face),
                    CostObjects.permanents(waterbendIds)));
        }
        applyManaSpending(gameData, playerId, cardId, face);
        boolean preparedSpellCopy = gameData.playerBattlefields.values().stream().flatMap(List::stream)
                .anyMatch(permanent -> cardId.equals(permanent.getPreparedSpellCardId()));
        ForetoldCard foretoldCard = gameData.foretoldCards.get(cardId);
        return new Use(cardId, entry, face, source.zone(), directPermission && !plotUsed,
                sourceFreeCast && !waterbend && !plotUsed, collectionCounterPermission && !plotUsed, plotUsed,
                copy, preparedSpellCopy, freePlay, costs, foretell,
                foretoldCard == null ? Map.of() : foretoldCard.turnsTaken(), flashforward, waterbend, waterbendIds,
                castingPermissionService.findEntryCounterTypeFromExiledWithSource(gameData, playerId, cardId, face)
                        .orElse(null),
                gameData.exilesInsteadOfGraveyard(cardId),
                resolution != null && resolution.putOnBottomOfOwnersLibrary()
                        || castingPermissionService.putsExileCastOnBottomOfOwnersLibrary(gameData, playerId, cardId,
                        face),
                freePlay ? priceManaCost : null);
    }

    @Override
    public List<HandAlternativeCost> alternativeCosts(GameData gameData, UUID casterId, CastSource.Exile source,
                                                      Card card, int xValue) {
        List<HandAlternativeCost> costs = new ArrayList<>(
                gameQueryService.castGrants().handAlternativeCosts(gameData, casterId, card, xValue, source.zone()));
        if (card != null) {
            if (lifePermission(gameData, casterId, source.cardId(), card)) {
                costs.add(CastSources.lifePermission(gameData, card));
            }
            costs.addAll(permissionAlternativeCosts(gameData, casterId, source.cardId(), card, xValue));
        }
        return costs;
    }

    @Override
    public AnyManaSpending manaSpending(GameData gameData, UUID casterId, CastSource.Exile source, Card face) {
        return castingPermissionService.anyManaSpending(gameData, casterId, source.cardId(), face);
    }

    @Override
    public void payTaps(CostContext context, Use use) {
        if (use.waterbend()) {
            List<UUID> taps = use.waterbendPermanentIds();
            costHandlerRegistry.handlerFor(WaterbendCost.x()).pay(context, WaterbendCost.x(), taps.size(),
                    CostObjects.permanents(taps));
        }
    }

    /**
     * Stamps {@code spell}, just put on the stack from exile, with what that cast took from there, and completes the
     * cast's move out of exile: the card leaves exile and the permissions it used are used up ({@link
     * PlayPermissionUse}); its zone of origin, its owner (CR 108.3), whether it is a copy, the foretell or flashforward
     * cost it paid, the counter it enters with from its source, and where it goes instead of its owner's graveyard.
     * Discord's copy ability is put on the stack, and a prepared permanent whose spell copy it is unprepares.
     */
    @Override
    public void stamp(GameData gameData, UUID playerId, StackEntry spell, Card card, CastSource.Exile source, Use use) {
        if (use.plotCast() || source.resolution() != null) {
            gameData.removeFromExile(use.cardId());
        } else {
            playPermissionUse.leaveExile(gameData, playerId, use.cardId(), use.sourceFreeCast(),
                    use.collectionCounterPermission(), use.copy(), use.directPermission(), use.face());
        }
        if (spell.getPhysicalCard() == null) {
            spell.setPhysicalCard(use.entry().card());
        }
        if (!use.copy()) {
            gameData.castFromExileEntries.put(use.cardId(), use.entry());
        }
        spell.setSourceZone(use.zone());
        if (!playerId.equals(use.entry().ownerId())) {
            spell.setOwnerIdOverride(use.entry().ownerId());
        }
        if (use.entryCounterType() != null && gameQueryService.cardHasType(card, CardType.CREATURE, gameData)) {
            spell.addEnteringCounters(use.entryCounterType(), 1);
        }
        boolean copy = use.copy() || use.preparedSpellCopy();
        spell.setCopy(copy);
        spell.setCastCopy(copy);
        spell.setCastAsPrepareSpell(use.preparedSpellCopy());
        spell.setCastForForetell(use.foretell());
        if (use.foretell()) {
            spell.setForetellControllerTurnsAtExile(use.entry().controllerTurnsTakenAtExile());
            spell.setForetellTurnsTakenAtExile(use.foretellTurnsTaken());
        }
        spell.setCastWithFlashforward(use.flashforward());
        spell.setExileInsteadOfGraveyard(use.exileInsteadOfGraveyard());
        spell.setPutOnBottomOfOwnersLibraryInsteadOfGraveyard(use.putOnBottomOfOwnersLibrary() || use.flashforward());
        queueDiscordCopyAbility(gameData, playerId, use.cardId());
        unprepareSourceOfCastSpell(gameData, use.cardId());
    }

    /**
     * Discord, Lord of Disharmony: "If you cast a spell this way, copy this ability if Discord is on the battlefield."
     * The copy is put onto the stack under the casting player's control as part of casting, so it depends only on
     * Discord still being on the battlefield, not on who controls it or whether it has lost its abilities.
     */
    private void queueDiscordCopyAbility(GameData gameData, UUID casterId, UUID castCardId) {
        UUID discordId = gameData.discordCopySourcePermanents.remove(castCardId);
        if (discordId == null) {
            return;
        }
        Permanent discord = gameQueryService.findPermanentById(gameData, discordId);
        if (discord == null) {
            return;
        }
        // The copy (CR 707.10) is made by Discord's ability as the spell is cast, with Discord as its source: it goes
        // on the stack through the door as an ability an earlier resolution made, choosing nothing.
        StackEntry abilityCopy = TriggeredAbilityStackService.madeAbility(discord.getCard(), casterId,
                FaceDownVisibility.ref(gameData, discord).renderPublic() + "'s ability",
                List.of(new com.github.laxika.magicalvibes.model.effect.DiscordRandomCardCopyEffect()), 0,
                discord.getId());
        abilityCopy.setNonTargeting(true);
        triggeredAbilityStackService.putDelayed(gameData, abilityCopy);
        gameLogService.append(gameData, GameLog.abilityTriggers(discord.getCard()));
    }

    /**
     * If the just-cast exiled card was a prepared permanent's prepare-spell copy, unprepares that permanent (clearing
     * its prepared designation and link). No-op when no permanent is linked.
     */
    private void unprepareSourceOfCastSpell(GameData gameData, UUID exileCardId) {
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent perm : battlefield) {
                if (perm.isPrepared() && exileCardId.equals(perm.getPreparedSpellCardId())) {
                    perm.setPrepared(false);
                    perm.setPreparedSpellCardId(null);
                    return;
                }
            }
        }
    }

    /**
     * The characteristics {@code card}, in exile, is cast or played with as {@code request} names them: its face-down
     * ones (CR 708.4), its Adventure's (CR 716.3a), its prototype ones (CR 719.3a), its modal double-faced back face's
     * when X = 1 selects it (CR 712.8c, 712.9) or its own.
     */
    static Card face(Card card, CastRequest request) {
        if (request.castFaceDown()) {
            return CastingPermissionService.faceDownSpellCharacteristics(card);
        }
        if (request.adventure()) {
            Card adventureFace = CastingPermissionService.adventureSpellCharacteristics(card);
            return adventureFace != null ? adventureFace : card;
        }
        if (request.prototyped()) {
            return SpellCastingService.prototypedCharacteristics(card, false);
        }
        if (request.xValue() == 1) {
            Card backFace = CastingPermissionService.modalBackFaceSpellCharacteristics(card);
            if (backFace == null) {
                backFace = CastingPermissionService.modalBackLandCharacteristics(card);
            }
            if (backFace != null) {
                return backFace;
            }
        }
        return card;
    }

    /** {@link #face}, a split card's the half {@code request} casts (CR 709.3a). */
    private static Card characteristics(Card card, CastRequest request) {
        return CastModes.selectedSplitModeCharacteristics(face(card, request), request.xValue());
    }

    /**
     * The alternative cost a cast from exile that names none pays because a permission or a waterbend answer forces it
     * (CR 601.2b, 118.9a): waterbend {X} when the request answers waterbending and a permission offers it, a foretold
     * card's foretell cost (CR 702.143a), life equal to its mana value a permission takes rather than its mana cost;
     * else none.
     */
    String forcedCostId(GameData gameData, UUID playerId, ExiledCardEntry entry, CastRequest request) {
        UUID cardId = entry.card().getId();
        Card face = characteristics(entry.card(), request);
        if (castCosts.paysWaterbend(gameData, playerId, entry.card(), request)
                && castingPermissionService.hasWaterbendCastFromExiledWithSourcePermission(gameData, playerId, cardId,
                face)) {
            return HandAlternativeCost.Source.EXILE_WATERBEND.id();
        }
        boolean freeCast = castingPermissionService.exileCastIsFree(gameData, playerId, cardId, face);
        if (!request.adventure() && !freeCast && foretellCastable(gameData, playerId, entry)) {
            return HandAlternativeCost.Source.FORETELL.id();
        }
        if (!request.adventure() && !freeCast && lifePermission(gameData, playerId, cardId, face)) {
            return HandAlternativeCost.Source.PERMISSION_LIFE.id();
        }
        return null;
    }

    /**
     * {@code request} as the hand's cast pipeline reads it for a cast of the exiled card {@code card}: the card at
     * index 0 of the cast's slot ({@link GameData#castSourceSlot}, {@link SpellCastingService#sourceHandRequest}), and
     * a waterbend answer that pays a permission's waterbend {X} (whose taps the request keys to that alternative cost's
     * part) no longer read as paying the spell's own optional waterbend.
     */
    CastRequest handRequest(GameData gameData, UUID playerId, Card card, CastRequest request) {
        boolean permissionWaterbend = castCosts.paysWaterbend(gameData, playerId, card, request)
                && castingPermissionService
                .hasWaterbendCastFromExiledWithSourcePermission(gameData, playerId, card.getId(),
                        characteristics(card, request));
        CastRequest named = request;
        if (request.targetId() != null && request.targetIds().isEmpty() && card.getMaxTargets() > 1) {
            // A spell with several targets names them in targetIds, where their number is checked against its X.
            named = named.toBuilder().targetId(null).targetIds(List.of(request.targetId())).build();
        }
        if (permissionWaterbend) {
            named = named.toBuilder().waterbendPaid(false).build();
        }
        return SpellCastingService.sourceHandRequest(named);
    }

    /**
     * The costs a permission or the card itself lets {@code playerId} pay rather than the mana cost of the exiled card
     * {@code cardId}, cast as {@code face}: its foretell cost when its owner casts it after the turn it was foretold
     * (CR 702.143a, {@link ForetellCost#forFace}), its flashforward cost, and waterbending {X}, X its mana value, when
     * a permission offers it.
     */
    private List<HandAlternativeCost> permissionAlternativeCosts(GameData gameData, UUID playerId, UUID cardId,
                                                                 Card face, int xValue) {
        ExiledCardEntry entry = gameData.findExiledCard(cardId);
        if (entry == null) {
            return List.of();
        }
        Card card = entry.card();
        List<HandAlternativeCost> costs = new ArrayList<>();
        if (foretellCastable(gameData, playerId, entry) && face.getCastingOption(AdventureCast.class).isEmpty()
                && !isAdventureFace(card, face)) {
            ForetellCost cardForetellCost = gameData.foretellCostOf(cardId);
            ManaCost foretellCost = cardForetellCost == null ? null
                    : cardForetellCost.forFace(gameData, splitHalfOrFace(face, xValue));
            if (foretellCost != null) {
                costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.FORETELL,
                        foretellCost.toManaCostString()));
            }
        }
        card.getCastingOption(FlashforwardCast.class)
                .map(CastingOption::manaCostString)
                .ifPresent(mana -> costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.FLASHFORWARD,
                        mana)));
        if (castingPermissionService.hasWaterbendCastFromExiledWithSourcePermission(gameData, playerId, cardId, face)) {
            costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.EXILE_WATERBEND,
                    "{" + gameData.manaValueOf(face) + "}"));
        }
        return costs;
    }

    /** Whether {@code playerId} may cast the foretold card of {@code entry} for its foretell cost now (CR 702.143a). */
    private static boolean foretellCastable(GameData gameData, UUID playerId, ExiledCardEntry entry) {
        return gameData.isForetold(entry.card().getId()) && playerId.equals(entry.ownerId())
                && gameData.turnNumber > entry.exiledTurnNumber();
    }

    /**
     * Whether a permission lets {@code playerId} cast the exiled card {@code cardId} as {@code face} by paying life
     * equal to its mana value rather than its mana cost (Bismuth Mindrender, Eye of Duskmantle).
     */
    boolean lifePermission(GameData gameData, UUID playerId, UUID cardId, Card face) {
        return castingPermissionService.hasManaValueLifeAlternativeFromExile(gameData, playerId, cardId, face)
                || castingPermissionService.hasManaValueLifeAlternativeFromExiledWithSource(gameData, playerId, cardId,
                face)
                || castingPermissionService.hasExilePlayForLifeEqualToManaValuePermission(gameData, playerId, cardId);
    }

    /**
     * Lets the cast in progress spend mana as the permission to cast the exiled card {@code cardId} allows: as though
     * it were mana of any color or of any type (CR 118.14), snow mana as mana of any color. Mana of any type that pays
     * a {C} symbol, which spending mana as any color leaves to colorless mana, is applied in the spell's mana payment
     * ({@link #manaSpending}).
     */
    private void applyManaSpending(GameData gameData, UUID playerId, UUID cardId, Card face) {
        if (castingPermissionService.hasSnowManaAsAnyColorPermission(gameData, playerId, cardId)) {
            manaSpendRules.allowForCast(gameData, playerId, ManaSpendPermissions.snowManaAsAnyColor());
        }
        if (castingPermissionService.anyManaSpending(gameData, playerId, cardId, face).isAny()) {
            manaSpendRules.allowForCast(gameData, playerId,
                    ManaSpendPermissions.of(AnyManaSpending.AS_THOUGH_ANY_COLOR));
        }
    }

    /**
     * {@code face}, or, for a split card with both halves (a Room among them), the half the mode {@code xValue} casts.
     */
    private static Card splitHalfOrFace(Card face, int xValue) {
        if (!face.isWholeSplitCard()) {
            return face;
        }
        List<Card> halves = SplitCards.castableHalves(face);
        return xValue >= 0 && xValue < halves.size() ? halves.get(xValue) : face;
    }

    /** Whether {@code face} is the Adventure of the adventurer card {@code card} (CR 716.3a). */
    private static boolean isAdventureFace(Card card, Card face) {
        return face != card && card.hasInsetSpell()
                && card.getBackFaceCard() != null && face.getName().equals(card.getBackFaceCard().getName());
    }
}
