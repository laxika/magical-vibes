package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutOnLibraryEndsEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.state.StateTriggerService;
import com.github.laxika.magicalvibes.service.effect.normalfx.NormalEffectHandlerBean;
import com.github.laxika.magicalvibes.service.library.LibraryArrivalOrderService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Puts the chosen spells and permanents on the chosen ends of their owners' libraries: the permanents leave as one
 * event, and an owner of several cards at the same end arranges them there (CR 401.4).
 */
@Component
@RequiredArgsConstructor
public class PutOnLibraryEndsEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final DepartureService departureService;
    private final PermanentRemovalService permanentRemovalService;
    private final StateTriggerService stateTriggerService;
    private final LibraryArrivalOrderService libraryArrivalOrderService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutOnLibraryEndsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var put = (PutOnLibraryEndsEffect) effect;
        List<DepartureIntent> intents = new ArrayList<>();
        // Each goes on top of the one before, so the first chosen for the top is moved last.
        List<Card> onTop = move(gameData, put.topIds().reversed(), Destination.libraryTop(), intents);
        List<Card> onBottom = move(gameData, put.bottomIds(), Destination.libraryBottom(), intents);
        departureService.departNow(gameData, DepartureBatch.of(intents),
                DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) -> {
                    if (leftFor == Zone.LIBRARY) {
                        log(gameData, permanent.getCard(), intent.destination());
                    }
                }));
        permanentRemovalService.removeOrphanedAuras(gameData);
        libraryArrivalOrderService.arrange(gameData, onTop, false);
        libraryArrivalOrderService.arrange(gameData, onBottom, true);
    }

    /**
     * Takes the spells among {@code objectIds} off the stack and into {@code end} of their owners' libraries, which
     * doesn't counter them, and adds the departures of the permanents to {@code intents}. Returns every card going
     * there.
     */
    private List<Card> move(GameData gameData, List<UUID> objectIds, Destination end, List<DepartureIntent> intents) {
        List<Card> cards = new ArrayList<>();
        for (UUID objectId : objectIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, objectId);
            if (permanent != null) {
                cards.addAll(permanent.cardsLeavingBattlefield());
                intents.addAll(DepartureBatch.moving(List.of(permanent), end).intents());
                continue;
            }
            StackEntry spell = gameQueryService.findStackEntryByCardId(gameData, objectId);
            if (spell == null) {
                continue;
            }
            gameData.stack.remove(spell);
            stateTriggerService.cleanupResolvedStateTrigger(gameData, spell);
            boolean arrived = SpellDeparture.intoLibrary(gameData, gameLogService, spell,
                    end.equals(Destination.libraryTop()) ? 0 : SpellDeparture.BOTTOM);
            if (arrived && !spell.isCopy()) {
                cards.add(spell.getPhysicalCard());
                log(gameData, spell.getPhysicalCard(), end);
            }
        }
        return cards;
    }

    private void log(GameData gameData, Card card, Destination end) {
        gameLogService.append(gameData, GameLog.cardThen(card, end.equals(Destination.libraryTop())
                ? " is put on the top of its owner's library." : " is put on the bottom of its owner's library."));
    }
}
