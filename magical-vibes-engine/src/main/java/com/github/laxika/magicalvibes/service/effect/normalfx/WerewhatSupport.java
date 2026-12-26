package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.WerewhatOnEnterEffect;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/** Rules support for Werewhat's dynamic back face, the card it exiled as it entered. */
@Component
public class WerewhatSupport {

    private final GameQueryService gameQueryService;
    private final PermanentRemovalService permanentRemovalService;
    private final ExileService exileService;
    private final AnimationSupport animationSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final BattlefieldEntryService battlefieldEntryService;
    private final DrawService drawService;

    public WerewhatSupport(GameQueryService gameQueryService,
                           @Lazy PermanentRemovalService permanentRemovalService,
                           ExileService exileService,
                           AnimationSupport animationSupport,
                           @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                           @Lazy BattlefieldEntryService battlefieldEntryService,
                           @Lazy DrawService drawService) {
        this.gameQueryService = gameQueryService;
        this.permanentRemovalService = permanentRemovalService;
        this.exileService = exileService;
        this.animationSupport = animationSupport;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.battlefieldEntryService = battlefieldEntryService;
        this.drawService = drawService;
    }

    /** Starts the optional hand-or-graveyard choice, if a legal creature card exists. */
    public boolean beginChoice(GameData gameData, UUID controllerId, Card card, UUID targetId,
                               boolean wasCastFromHand, int etbMode, int xValue, boolean kicked,
                               List<UUID> targetIds) {
        Permanent entering = lastEnteredPermanent(gameData, controllerId);
        if (entering == null || card.getStaticEffects()
                .stream().noneMatch(WerewhatOnEnterEffect.class::isInstance)) {
            return false;
        }

        List<Card> choices = Stream.concat(
                gameData.playerHands.getOrDefault(controllerId, List.of()).stream(),
                gameData.playerGraveyards.getOrDefault(controllerId, List.of()).stream())
                .filter(candidate -> isCreatureCard(gameData, candidate))
                .toList();
        if (choices.isEmpty()) {
            return false;
        }

        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(1, controllerId, choices,
                GameText.plain("Choose up to one creature card from your hand or graveyard to exile."),
                new CardChoiceContext.ExileAsBackFace(entering.getId(), controllerId, card, targetId,
                        wasCastFromHand, etbMode, xValue, kicked, targetIds)));
        return true;
    }

    /**
     * Exiles the chosen card, if any, as the back face and goes on entering, asking first which face an already
     * double-faced card gives.
     */
    public Epilogue continueEntering(GameData gameData, Player player, CardChoiceContext.ExileAsBackFace entering,
                                     List<Card> cards) {
        if (cards.isEmpty()) {
            finishEntering(gameData, entering);
            return Epilogue.FINISH;
        }
        Card chosen = cards.getFirst();
        if (chosen.getBackFaceCard() != null) {
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(player.getId(), null, null,
                    new ChoiceContext.EnteringBackFaceChoice(entering, chosen.getId()),
                    List.of(new ChoiceOption("0", GameText.plain(chosen.getName())),
                            new ChoiceOption("1", GameText.plain(chosen.getBackFaceCard().getName()))),
                    GameText.plain("Choose which face becomes " + entering.card().getName() + "'s back face.")));
            return Epilogue.NEXT_PROMPT;
        }
        exileAsBackFace(gameData, entering, chosen.getId(), false);
        return Epilogue.FINISH;
    }

    /**
     * Exiles the chosen card, links it as the back face, draws a card when it came from the hand and goes on entering.
     * With {@code useOtherFace}, an already double-faced card gives its own back face; the face that isn't used is
     * treated as nonexistent.
     */
    public void exileAsBackFace(GameData gameData, CardChoiceContext.ExileAsBackFace entering, UUID selectedCardId,
                                boolean useOtherFace) {
        if (linkBackFace(gameData, entering, selectedCardId, useOtherFace)) {
            drawService.resolveDrawCard(gameData, entering.controllerId());
        }
        finishEntering(gameData, entering);
    }

    /** Runs the entering permanent's enters abilities, using whichever face it entered with. */
    private void finishEntering(GameData gameData, CardChoiceContext.ExileAsBackFace entering) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, entering.enteringPermanentId());
        Card enteringCard = permanent != null && permanent.isTransformed() ? permanent.getCard() : entering.card();
        battlefieldEntryService.processCreatureETBEffects(gameData, entering.controllerId(),
                enteringCard, entering.targetId(), entering.wasCastFromHand(),
                entering.etbMode(), entering.kicked(), entering.targetIds());
    }

    /**
     * Exiles the card and makes it the back face; one a replacement kept from exile becomes no back face.
     *
     * @return whether the card was exiled from the hand
     */
    private boolean linkBackFace(GameData gameData, CardChoiceContext.ExileAsBackFace interaction,
                                 UUID selectedCardId, boolean useOtherFace) {
        Permanent permanent = gameQueryService.findPermanentById(gameData,
                interaction.enteringPermanentId());
        if (permanent == null) {
            return false;
        }

        List<Card> hand = gameData.playerHands.getOrDefault(interaction.controllerId(), List.of());
        Card selected = hand.stream().filter(card -> card.getId().equals(selectedCardId)).findFirst().orElse(null);
        boolean fromHand = selected != null;
        if (selected == null) {
            selected = gameQueryService.findCardInGraveyardById(gameData, selectedCardId);
        }
        if (selected == null || !isCreatureCard(gameData, selected)) {
            throw new IllegalStateException("Werewhat choice is no longer available");
        }

        if (fromHand) {
            hand.removeIf(card -> card.getId().equals(selectedCardId));
        } else {
            permanentRemovalService.removeCardFromGraveyardByIdForExile(gameData, selectedCardId);
        }
        exileService.exileCard(gameData, interaction.controllerId(), selected, permanent.getId());
        // The exiled card becomes part of the permanent, so it doesn't stay in exile.
        if (!gameData.removeFromExile(selectedCardId)) {
            return false;
        }

        Card dynamicBackFace = (useOtherFace && selected.getBackFaceCard() != null
                ? selected.getBackFaceCard() : selected).createRuntimeCopy();
        Set<Keyword> backKeywords = dynamicBackFace.getKeywords().isEmpty()
                ? EnumSet.noneOf(Keyword.class)
                : EnumSet.copyOf(dynamicBackFace.getKeywords());
        backKeywords.add(Keyword.NIGHTBOUND);
        dynamicBackFace.setKeywords(backKeywords);
        dynamicBackFace.setBackFaceCard(null);
        dynamicBackFace.freeze();

        permanent.attachBackFaceCompanion(selected, dynamicBackFace);

        if (gameData.dayNight == DayNight.NIGHT) {
            animationSupport.transformToBackFaceForDayNight(gameData, permanent);
        }
        return fromHand;
    }

    private Permanent lastEnteredPermanent(GameData gameData, UUID controllerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        return battlefield == null || battlefield.isEmpty() ? null : battlefield.getLast();
    }

    private boolean isCreatureCard(GameData gameData, Card card) {
        return card != null && gameQueryService.cardHasType(card, CardType.CREATURE, gameData);
    }
}
