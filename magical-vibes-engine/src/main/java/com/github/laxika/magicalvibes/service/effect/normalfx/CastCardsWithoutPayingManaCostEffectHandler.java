package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.service.cast.ResolutionPlayFaces;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.IfNotCast;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.mayfx.MayEffectHandlerBean;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.spell.FreeCastChecks;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayPlayExiledCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link CastCardsWithoutPayingManaCostEffect}, once per round: each round names the cards again, works out
 * which of them could be cast now ({@link FreeCastChecks#castableFaces}, within what the spells cast so far left of
 * the limits), asks the caster for one of them in a {@link PendingInteraction.CardPick} and casts it through the cast
 * session, the next round put behind it in the resolution first (CR 608.2g). Choosing none, or nothing left to offer,
 * ends the casts. One spell from among one card ("you may cast that card", rebound's delayed ability, CR 702.88a) is
 * asked as a may instead. A card whose cast wasn't completed stays in exile and may be chosen again. A land
 * may be played in a round too when the effect says so ({@code playLandOrCast}); copies made to be cast go through the
 * same rounds, those never cast ceasing to exist after the last (CR 707.10a). When the subject
 * names spell cards in a graveyard or a hand, those and any it names in exile beside them (milled cards a replacement
 * exiled, CR 701.17c) are each offered with a may in a round ({@code offerFromGraveyardsAndHands}). The one spell cast
 * from among cards in a library, or by cascade and the like, is chosen in the search window
 * ({@link SearchWindowCastSupport}).
 */
@Component
@RequiredArgsConstructor
public class CastCardsWithoutPayingManaCostEffectHandler implements ChosenCardsEffectHandlerBean, MayEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final AmountEvaluationService amountEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final HandFreeCastOfferSupport handFreeCastOfferSupport;
    private final GameLogService gameLogService;
    private final SearchWindowCastSupport searchWindowCastSupport;
    // @Lazy: a cast ends through the input services, which the answers of its choices come from.
    @Autowired @Lazy private FreeCastChecks freeCastChecks;
    @Autowired @Lazy private CastSessionService castSessionService;
    @Autowired @Lazy private SpellCastingService spellCastingService;
    @Autowired @Lazy private ResolutionPlayFaces resolutionPlayFaces;
    @Autowired @Lazy private InputCompletionService inputCompletionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CastCardsWithoutPayingManaCostEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        Round round = round(gameData, entry, (CastCardsWithoutPayingManaCostEffect) effect);
        CastCardsWithoutPayingManaCostEffect cast = round.cast();
        UUID casterId = casterId(entry, cast);
        if (cast.chosenCardIds().isEmpty()) {
            // The cast step's result: each spell cast while this resolution waits on a round adds to it (SpellEvents).
            entry.recordStep(StepKind.CAST, StepOutcome.NONE);
        }
        List<SubjectResolutionService.LocatedCard> named =
                subjectResolutionService.locatedCards(gameData, entry, cast, cast.cards());
        if (cast.windowPrompt() != null || named.stream().anyMatch(located -> located.zone() == Zone.LIBRARY)) {
            offerInSearchWindow(gameData, entry, round, named);
            return;
        }
        List<Card> inExile = new ArrayList<>();
        List<Card> inGraveyards = new ArrayList<>();
        List<Card> inHands = new ArrayList<>();
        for (SubjectResolutionService.LocatedCard located : named) {
            ExiledCardEntry exiled = located.zone() == Zone.EXILE
                    ? gameData.findExiledCard(located.card().getId()) : null;
            if (exiled != null && (!exiled.faceDown() || FaceDownVisibility.mayLookAtExiledCard(gameData,
                    located.card().getId(), casterId))) {
                inExile.add(located.card());
            } else if (located.zone() == Zone.GRAVEYARD && FreeCastChecks.isSpell(located.card())) {
                inGraveyards.add(located.card());
            } else if (located.zone() == Zone.HAND && !located.card().isCastOnlyFromGraveyard()) {
                inHands.add(located.card());
            }
        }
        if (cast.exileInsteadOfGraveyard() && !inExile.isEmpty()) {
            throw new IllegalStateException("\"Exile it instead\" is read for spells cast from a graveyard or a hand");
        }
        if (round.remaining() <= 0 || round.manaValueLimit() != null && round.manaValueLimit() < 0) {
            // "Mana value less than the number of artifacts you control" with none: no spell's mana value fits.
            removeUncastCopies(gameData, entry, cast);
            return;
        }
        if (!inGraveyards.isEmpty() || !inHands.isEmpty()) {
            offerFromGraveyardsAndHands(gameData, entry, round, inGraveyards, inHands, inExile);
            return;
        }
        List<Card> castable = inExile.stream()
                .filter(card -> !castableFaces(gameData, entry, round, card).isEmpty()
                        || !landFaces(gameData, entry, cast, card).isEmpty())
                .toList();
        if (castable.isEmpty()) {
            removeUncastCopies(gameData, entry, cast);
            return;
        }
        if (cast.maxCount() == 1 && castable.size() == 1 && cast.chosenCardIds().isEmpty() && !cast.landsPlayable()) {
            Card card = castable.getFirst();
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(card, casterId, List.of(cast),
                    offerText(gameData, entry, card), card.getId()));
            return;
        }
        if (ifAble(cast)) {
            if (castable.stream().map(Card::getName).distinct().count() == 1) {
                cast(gameData, entry, new Player(casterId, gameData.playerIdToName.get(casterId)), cast,
                        castable.getFirst(), true);
                return;
            }
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.CardPick(casterId, castable,
                    SelectionCount.exactly(1),
                    GameText.plain("Choose the copy to cast next without paying its mana cost."),
                    new CardChoiceContext.ForEffect(cast)));
            return;
        }
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(1, casterId,
                castable, GameText.plain(prompt(round)), new CardChoiceContext.ForEffect(cast)));
    }

    /**
     * The one spell cast from among cards in a library, or exiled from one by cascade and the like, chosen in the search
     * window: it shows every card of the step the cards come from, whatever may be cast (CR 701.20e).
     */
    private void offerInSearchWindow(GameData gameData, StackEntry entry, Round round,
                                     List<SubjectResolutionService.LocatedCard> named) {
        CastCardsWithoutPayingManaCostEffect cast = round.cast();
        if (cast.maxCount() != 1) {
            throw new IllegalStateException("One spell is cast from among cards in a library: " + cast);
        }
        List<Card> shown = (cast.cards() instanceof CardSubject.CardsThisWay thisWay && thisWay.filter() != null
                ? subjectResolutionService.locatedCards(gameData, entry, cast, Subjects.cardsThisWay(thisWay.kind()))
                : named).stream().map(SubjectResolutionService.LocatedCard::card).toList();
        List<SearchWindowCastSupport.Offer> offers = named.stream()
                .filter(located -> located.zone() == Zone.LIBRARY || located.zone() == Zone.EXILE)
                .map(located -> new SearchWindowCastSupport.Offer(located,
                        castableFaces(gameData, entry, round, located.card(), located.zone())))
                .filter(offer -> !offer.faces().isEmpty())
                .toList();
        if (offers.isEmpty() && cast.windowPrompt() != null && named.size() == 1) {
            Card card = named.getFirst().card();
            // A card exiled face down is never named in the log (CR 406.3).
            gameLogService.append(gameData, GameLog.cardThenUnlessHidden(gameData.isExiledFaceDown(card.getId()), card,
                    " can't be cast now."));
        }
        String prompt = cast.windowPrompt() == null ? lookPrompt(round, shown.size()) : cast.windowPrompt()
                .replace("{card}", offers.isEmpty() ? "" : offers.getFirst().located().card().getName());
        searchWindowCastSupport.offer(gameData, entry, casterId(entry, cast), offers, shown, prompt, 0);
    }

    private static String lookPrompt(Round round, int count) {
        return "You may cast " + (round.cast().spellFilter() == null ? "a spell" : "one of these spells")
                + (round.manaValueLimit() == null ? "" : " with mana value " + round.manaValueLimit() + " or less")
                + " from among the top " + LibraryRevealSupport.pluralCards(count)
                + " without paying its mana cost.";
    }

    /** The one card a round offered with a may is cast, or no spell is. */
    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        CastCardsWithoutPayingManaCostEffect cast = ability.effects().stream()
                .filter(CastCardsWithoutPayingManaCostEffect.class::isInstance)
                .map(CastCardsWithoutPayingManaCostEffect.class::cast)
                .findFirst().orElseThrow();
        if (accepted) {
            cast(gameData, gameData.pendingEffectResolutionEntry, player, cast, ability.sourceCard(), false);
            return;
        }
        removeUncastCopies(gameData, gameData.pendingEffectResolutionEntry, cast);
        castsNoSpells(gameData, player);
        inputCompletionService.finish(gameData);
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        var cast = (CastCardsWithoutPayingManaCostEffect) effect;
        if (cards.isEmpty()) {
            if (cast.chosenCardIds().isEmpty()) {
                castsNoSpells(gameData, player);
            }
            removeUncastCopies(gameData, entry, cast);
            return Epilogue.FINISH;
        }
        Card card = cards.getFirst();
        Map<String, SpellFace> landFaces = landFaces(gameData, entry, cast, card);
        Set<SpellFace> spellFaces = landFaces.isEmpty() ? Set.of()
                : castableFaces(gameData, entry, round(gameData, entry, cast), card);
        if (landFaces.size() + (spellFaces.isEmpty() ? 0 : 1) > 1) {
            List<String> options = new ArrayList<>(landFaces.keySet());
            if (!spellFaces.isEmpty()) {
                options.add("Cast " + CastAnnouncer.characteristics(card, spellFaces.iterator().next()).getName());
            }
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(player.getId(), null, null,
                    new ChoiceContext.PlayLandOrCastChoice(cast, card.getId(), landFaces), options,
                    "Choose how to play " + card.getName() + "."));
            return Epilogue.NONE;
        }
        playLandOrCast(gameData, player, cast, card.getId(),
                landFaces.isEmpty() ? null : landFaces.values().iterator().next());
        return Epilogue.NONE;
    }

    /**
     * Plays the exiled card {@code cardId}, chosen in a round of {@code cast}, with its land face {@code landFace} up
     * (CR 712.9), or casts it when that is {@code null}; the next round follows.
     */
    public void playLandOrCast(GameData gameData, Player player, CastCardsWithoutPayingManaCostEffect cast,
                               UUID cardId, SpellFace landFace) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        Card card = gameData.findExiledCard(cardId).card();
        if (landFace == null) {
            cast(gameData, entry, player, cast, card, false);
            return;
        }
        CastCardsWithoutPayingManaCostEffect nextRound = cast.afterPlayingLand(cardId);
        if (nextRound != null) {
            entry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(nextRound));
        }
        spellCastingService.playLandFromExileDuringResolution(gameData, player, cardId,
                landFace == SpellFace.BACK_FACE ? card.getBackFaceCard() : card, false);
        if (!gameData.interaction.isAwaitingInput()) {
            inputCompletionService.finish(gameData);
        }
    }

    /** The land faces {@code cast} lets {@code card} be played with now, by their option keys. */
    private Map<String, SpellFace> landFaces(GameData gameData, StackEntry entry,
                                             CastCardsWithoutPayingManaCostEffect cast, Card card) {
        return cast.landsPlayable()
                ? resolutionPlayFaces.landFaces(gameData, casterId(entry, cast), card, Zone.EXILE) : Map.of();
    }

    private void castsNoSpells(GameData gameData, Player player) {
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " casts no spells for free."));
    }

    /**
     * Casts {@code card}, chosen from exile, as one of the faces it could be cast as now; the next round goes behind it
     * in the resolution first, so it follows whether or not the cast is completed. {@code inline}: the round is still
     * resolving, no choice having paused it.
     */
    private void cast(GameData gameData, StackEntry entry, Player player, CastCardsWithoutPayingManaCostEffect cast,
                      Card card, boolean inline) {
        Set<SpellFace> faces = castableFaces(gameData, entry, round(gameData, entry, cast), card);
        entry.insertEffectsToResolve(
                inline ? entry.getResolvingEffectIndex() + 1 : gameData.pendingEffectResolutionIndex,
                List.of(cast.afterChoosing(List.of(card.getId()))));
        GameData.ResolutionCastFollowUp followUp = ifAble(cast) ? GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST
                : GameData.ResolutionCastFollowUp.notCastTo(IfNotCast.STAYS_EXILED, player.getId());
        castSessionService.castDuringResolution(gameData, player, card.getId(),
                new CastSource.ResolutionCast(cast.copies() != null, false, followUp, faces).forGeneric(0), inline);
    }

    /** Who casts the spells: the resolving object's controller, or the player who made the copies. */
    private static UUID casterId(StackEntry entry, CastCardsWithoutPayingManaCostEffect cast) {
        return cast.copies() == null ? entry.getControllerId() : cast.copies().casterId();
    }

    private static boolean ifAble(CastCardsWithoutPayingManaCostEffect cast) {
        return cast.copies() != null && cast.copies().ifAble();
    }

    /** No round follows: the copies still in exile cease to exist (CR 707.10a). */
    private void removeUncastCopies(GameData gameData, StackEntry entry, CastCardsWithoutPayingManaCostEffect cast) {
        if (cast.copies() == null) {
            return;
        }
        for (SubjectResolutionService.LocatedCard copy
                : subjectResolutionService.locatedCards(gameData, entry, cast, cast.cards())) {
            gameData.removeFromExile(copy.card().getId());
            if (ifAble(cast)) {
                gameLogService.append(gameData,
                        GameLog.cardThen(copy.card(), " can't be cast and ceases to exist."));
            }
        }
    }

    private Set<SpellFace> castableFaces(GameData gameData, StackEntry entry, Round round, Card card) {
        return castableFaces(gameData, entry, round, card, Zone.EXILE);
    }

    private Set<SpellFace> castableFaces(GameData gameData, StackEntry entry, Round round, Card card, Zone zone) {
        return freeCastChecks.castableFaces(gameData, casterId(entry, round.cast()), card,
                zone == Zone.EXILE ? gameData.exileCastZone(card.getId()) : zone, 0,
                face -> spellFits(gameData, entry, round.cast(), face)
                        && (round.manaValueLimit() == null || gameData.manaValueOf(face) <= round.manaValueLimit()));
    }

    /** Whether {@code face} is a spell of the kind {@code cast} lets be cast, its mana value aside. */
    private boolean spellFits(GameData gameData, StackEntry entry, CastCardsWithoutPayingManaCostEffect cast,
                              Card face) {
        return FreeCastChecks.isSpell(face) && (cast.spellFilter() == null || predicateEvaluationService.matchesCardPredicate(
                face, cast.spellFilter(), entry.getCard().getId(), gameData));
    }

    /**
     * One round: {@code cast} with its limits as the first round evaluated them (CR 608.2h), how many more spells may
     * be cast, what is left of the total mana value limit, and the most a spell cast now may have ({@code null} for no
     * limit).
     */
    private record Round(CastCardsWithoutPayingManaCostEffect cast, int remaining, Integer totalLeft,
                         Integer manaValueLimit) {
    }

    private Round round(GameData gameData, StackEntry entry, CastCardsWithoutPayingManaCostEffect cast) {
        // The source as it is now, else as it last existed (CR 608.2h): "Ryan's power".
        Permanent source = entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        Integer total = evaluate(gameData, entry, source, cast.totalManaValue());
        Integer each = evaluate(gameData, entry, source, cast.eachManaValue());
        List<StackEntry> castSpells = castSpells(gameData, cast);
        Integer totalLeft = total == null ? null
                : total - castSpells.stream().mapToInt(gameData::spellManaValueOf).sum();
        return new Round(cast.withLimits(total, each),
                cast.maxCount() == Integer.MAX_VALUE ? Integer.MAX_VALUE : cast.maxCount() - castSpells.size(),
                totalLeft, totalLeft == null ? each : each == null ? totalLeft : Integer.valueOf(Math.min(totalLeft, each)));
    }

    private Integer evaluate(GameData gameData, StackEntry entry, Permanent source, DynamicAmount limit) {
        return limit == null ? null : amountEvaluationService.evaluate(gameData, limit,
                AmountContext.forStackEntry(entry, source));
    }

    /**
     * The spells earlier rounds of {@code cast} cast: each is still on the stack, as nothing resolves while this effect
     * does (CR 608.2g).
     */
    private static List<StackEntry> castSpells(GameData gameData, CastCardsWithoutPayingManaCostEffect cast) {
        return gameData.stack.stream()
                .filter(spell -> (!spell.isCopy() || spell.isCastCopy()) && spell.getPhysicalCard() != null
                        && cast.chosenCardIds().contains(spell.getPhysicalCard().getId()))
                .toList();
    }

    /**
     * One round of spell cards in a graveyard or a hand, with any in exile beside them (milled cards a replacement
     * exiled, CR 701.17c): each is offered with a "may", all in one choice group, of which accepting one withdraws the
     * others; a mana value limit is judged by the face or half cast, each split card by its cheapest half here and by
     * the half cast as it is cast (CR 709.3a). Once a spell is cast, the next round offers the cards still there (and any
     * put there since, such as a card discarded to pay the spell's cost), so a card declined in one round is offered
     * again in the next (CR 608.2g). A cast that fails leaves the round's other offers, and makes no next round.
     */
    private void offerFromGraveyardsAndHands(GameData gameData, StackEntry entry, Round round,
                                             List<Card> inGraveyards, List<Card> inHands, List<Card> inExile) {
        CastCardsWithoutPayingManaCostEffect cast = round.cast();
        Integer manaValueLimit = round.manaValueLimit();
        Predicate<Card> spellFits = face -> spellFits(gameData, entry, cast, face);
        Predicate<Card> fitsLimit = face -> manaValueLimit == null || gameData.manaValueOf(face) <= manaValueLimit;
        List<Card> graveyardOffers = inGraveyards.stream()
                .filter(card -> spellFits.test(card)
                        && (manaValueLimit == null || gameData.smallestSpellManaValueOf(card) <= manaValueLimit))
                .toList();
        List<Card> graveyardAdventureOffers = inGraveyards.stream()
                .filter(card -> !graveyardOffers.contains(card))
                .filter(card -> card.hasInsetSpell()
                        && card.getBackFaceCard() != null
                        && spellFits.test(card.getBackFaceCard()) && fitsLimit.test(card.getBackFaceCard()))
                .toList();
        // A modal double-faced card is also offered as its back face, judged by that face (CR 712.8c).
        List<Card> graveyardBackFaceOffers = inGraveyards.stream()
                .map(card -> HandFreeCastOfferSupport.modalBackFaceOffer(card,
                        face -> spellFits.test(face) && fitsLimit.test(face)))
                .filter(Objects::nonNull)
                .toList();
        List<HandFreeCastOfferSupport.HandOffer> handOffers = handFreeCastOfferSupport.offers(gameData,
                casterId(entry, cast), inHands, face -> spellFits.test(face) && fitsLimit.test(face));
        List<Card> exileOffers = inExile.stream()
                .filter(card -> castableFromExileWithin(gameData, card, manaValueLimit, spellFits))
                .toList();
        UUID choiceGroupId = UUID.randomUUID();
        CardEffect nextRound = round.remaining() == 1 ? null : cast.afterChoosing(Stream.concat(
                Stream.of(graveyardOffers, graveyardBackFaceOffers, graveyardAdventureOffers, exileOffers)
                        .flatMap(List::stream),
                handOffers.stream().map(HandFreeCastOfferSupport.HandOffer::card)).map(Card::getId).toList());
        CastCardEffect graveyardOffer = new CastCardEffect(new CardTruePredicate(),
                GraveyardSearchScope.ALL_GRAVEYARDS, new CardAnyOfPredicate(List.of()), false, true, null)
                .inChoiceGroup(choiceGroupId)
                .thenOffering(nextRound);
        if (manaValueLimit != null) {
            graveyardOffer = graveyardOffer.castingSpellWithManaValueAtMost(manaValueLimit);
        }
        if (cast.exileInsteadOfGraveyard()) {
            graveyardOffer = graveyardOffer.exilingInsteadOfGraveyard();
        }
        // An adventurer card whose card doesn't fit is judged by the spell filter, so it is cast as its Adventure.
        CastCardEffect graveyardAdventureOffer = graveyardOffer.allowingAdventure()
                .withFilter(cast.spellFilter() == null ? new CardTruePredicate() : cast.spellFilter());
        for (Card card : exileOffers) {
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(card, casterId(entry, cast),
                    List.of(MayPlayExiledCardWithoutPayingManaCostEffect.inChoiceGroup(
                            choiceGroupId, manaValueLimit, nextRound)),
                    offerText(gameData, entry, card),
                    card.getId()));
        }
        for (int i = handOffers.size() - 1; i >= 0; i--) {
            HandFreeCastOfferSupport.HandOffer offer = handOffers.get(i);
            MayCastFromHandWithoutPayingManaCostEffect handOffer = new MayCastFromHandWithoutPayingManaCostEffect(
                    false, choiceGroupId, null, cast.exileInsteadOfGraveyard(), null);
            handOffer = offer.asAdventure() ? handOffer.asAdventure()
                    : handOffer.withCastableSplitModes(offer.splitModes());
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(offer.card(), casterId(entry, cast),
                    List.of(handOffer.thenOffering(nextRound)),
                    offerText(gameData, entry, offer.asAdventure() ? offer.card().getBackFaceCard() : offer.card()),
                    entry.getSourcePermanentId(), (Integer) null));
        }
        for (Card card : graveyardAdventureOffers) {
            addGraveyardOffer(gameData, entry, card, card.getBackFaceCard(), graveyardAdventureOffer);
        }
        for (Card backFace : graveyardBackFaceOffers) {
            addGraveyardOffer(gameData, entry, backFace, backFace, graveyardOffer);
        }
        for (Card card : graveyardOffers) {
            addGraveyardOffer(gameData, entry, card, card, graveyardOffer);
        }
    }

    private static void addGraveyardOffer(GameData gameData, StackEntry entry, Card card, Card named,
                                          CastCardEffect offer) {
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(card, entry.getControllerId(), List.of(offer),
                offerText(gameData, entry, named),
                entry.getSourcePermanentId(), entry.getTriggeringPermanentPowerAtTrigger(), entry.getXValue()));
    }

    private static GameText offerText(GameData gameData, StackEntry entry, Card card) {
        return GameText.builder()
                .ref(FaceDownVisibility.ref(gameData, entry))
                .text(" — Cast ")
                .ref(FaceDownVisibility.ref(gameData, card))
                .text(" without paying its mana cost?")
                .build();
    }

    /** A face-up exiled spell card, or adventurer card, with a face that fits castable within {@code limit}. */
    private static boolean castableFromExileWithin(GameData gameData, Card card, Integer limit,
                                                   Predicate<Card> spellFits) {
        Card adventure = card.hasInsetSpell() ? card.getBackFaceCard() : null;
        boolean cardFits = spellFits.test(card)
                && (limit == null || gameData.smallestSpellManaValueOf(card) <= limit);
        boolean adventureFits = adventure != null && spellFits.test(adventure)
                && (limit == null || gameData.manaValueOf(adventure) <= limit);
        return cardFits || adventureFits;
    }

    private static String prompt(Round round) {
        int remaining = round.remaining();
        boolean one = remaining == 1;
        String count = remaining == Integer.MAX_VALUE ? "any number of " : "up to " + remaining + " ";
        String cards = round.cast().copies() == null ? "these cards" : "the copies";
        String what = round.cast().landsPlayable()
                ? one ? "play one of these cards" : remaining == Integer.MAX_VALUE
                ? "play lands and cast any number of spells from among these cards" : "play " + count + "of these cards"
                : "cast " + (one ? "a spell" : count + "spells") + " from among " + cards;
        return "You may " + what + " without paying " + (one ? "its mana cost." : "their mana costs.")
                + (round.totalLeft() == null ? "" : (one ? " Its" : " Their total") + " mana value can't exceed "
                + round.totalLeft() + ".")
                + (one ? "" : " Choose the one to " + (round.cast().landsPlayable() ? "play" : "cast")
                + " next, or none to stop.");
    }
}
