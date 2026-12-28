package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardPicks;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.IfNotCast;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * "You may cast one of these" of cards looked at or revealed in a library, or exiled from one: the player chooses the
 * card in the search window ({@link LibrarySearchParams#choosing}), the step is resolved again with the answer and casts
 * it then and there, from where the card is (CR 608.2g). A card that isn't cast stays where it is, for the effect's next
 * steps to put away.
 */
@Component
@RequiredArgsConstructor
public class SearchWindowCastSupport {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;
    // @Lazy: a cast ends through the input services, which the answers of its choices come from.
    @Autowired @Lazy private CastSessionService castSessionService;

    /** A card that may be cast now, and the faces it may be cast as. */
    public record Offer(LocatedCard located, Set<SpellFace> faces) {
    }

    /**
     * Asks {@code casterId} which of {@code offers} to cast, if any, or, when the resolving effect is resolved again with
     * the answer, casts the one chosen, without paying its mana cost or for {@code genericCost} generic mana instead
     * (CR 118.9). Nothing is asked without an offer.
     *
     * @param shown the cards the window shows, those that can't be cast after the others (CR 701.20e)
     */
    public void offer(GameData gameData, StackEntry entry, UUID casterId, List<Offer> offers, List<Card> shown,
                      String prompt, int genericCost) {
        String casterName = gameData.playerIdToName.get(casterId);
        CardPicks answered = entry.takeCardPicks(entry.getResolvingEffectIndex());
        if (answered == null) {
            if (!offers.isEmpty()) {
                entry.setProgress(CardPicks.asking(entry.getResolvingEffectIndex(), 0, List.of()));
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                        LibrarySearchParams.choosing(casterId, offers.getFirst().located().ownerId(),
                                offers.stream().map(offer -> offer.located().card()).toList(), shown, true, prompt),
                        prompt, true));
            }
            return;
        }
        if (answered.answer().isEmpty()) {
            gameLogService.append(gameData, GameLog.text(casterName + " declines to cast a spell."));
            return;
        }
        Offer chosen = offers.stream()
                .filter(offer -> answered.answer().contains(offer.located().card().getId()))
                .findFirst().orElseThrow();
        // "Do this only once each turn" (CR 603.2h): choosing to cast takes the action.
        TriggeredAbilityStackService.markActionTaken(gameData, entry);
        cast(gameData, new Player(casterId, casterName), chosen, genericCost);
    }

    /** Casts {@code offer}'s card from the library or the exile it is in, while the effect casting it is resolving. */
    public void cast(GameData gameData, Player caster, Offer offer, int genericCost) {
        LocatedCard located = offer.located();
        UUID cardId = located.card().getId();
        CastSource.ResolutionCast resolution = new CastSource.ResolutionCast(false, false,
                GameData.ResolutionCastFollowUp.notCastTo(
                        located.zone() == Zone.LIBRARY ? IfNotCast.STAYS_IN_LIBRARY : IfNotCast.STAYS_EXILED,
                        located.ownerId()), offer.faces()).forGeneric(genericCost);
        if (located.zone() == Zone.LIBRARY) {
            castSessionService.castFromLibrary(gameData, caster, located.ownerId(), cardId, resolution, true);
        } else {
            castSessionService.castDuringResolution(gameData, caster, cardId, resolution, true);
        }
    }
}
