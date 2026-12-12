package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SourceKeyedRedirectShield;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectNextDamageFromChosenSourceToSelfEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Resolves {@link RedirectNextDamageFromChosenSourceToSelfEffect}: one {@link SourceKeyedRedirectShield} until end of
 * turn for each source the effect names, with the recipients and the destination fixed as it resolves. A spell source
 * keeps its card's graveyard stay, so a later cast of that card is not covered (CR 400.7). With its destination or
 * recipient permanent gone, or no source, nothing happens. A redirection of the next spell of a quality is one shield
 * keyed by that quality.
 */
@Component
@RequiredArgsConstructor
public class RedirectNextDamageFromChosenSourceToSelfEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
    private final DamageSourceChoiceSupport damageSourceChoiceSupport;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RedirectNextDamageFromChosenSourceToSelfEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (RedirectNextDamageFromChosenSourceToSelfEffect) effect;
        UUID destinationId = null;
        GameText destinationName = null;
        if (e.toPermanent() != null) {
            Permanent destination = subjectResolutionService.permanent(gameData, entry, effect, e.toPermanent());
            if (destination == null) {
                return;
            }
            destinationId = destination.getId();
            destinationName = GameText.of(FaceDownVisibility.ref(gameData, destination));
        } else if (e.toPlayer() != null) {
            List<UUID> players = subjectResolutionService.players(gameData, entry, effect, e.toPlayer());
            if (players.isEmpty()) {
                return;
            }
            destinationId = players.getFirst();
            destinationName = GameText.plain(gameData.playerIdToName.get(destinationId));
        }
        UUID protectedPermanentId = null;
        GameText protectedPermanentName = null;
        if (e.recipientPermanent() != null) {
            Permanent recipient = subjectResolutionService.permanent(gameData, entry, effect, e.recipientPermanent());
            if (recipient == null) {
                return;
            }
            protectedPermanentId = recipient.getId();
            protectedPermanentName = GameText.of(FaceDownVisibility.ref(gameData, recipient));
        }
        Set<UUID> protectedPlayers = e.recipients() == null ? null
                : Set.copyOf(new LinkedHashSet<>(subjectResolutionService.players(gameData, entry, effect,
                        e.recipients())));
        if (e.spellFilter() != null) {
            gameData.addShield(new SourceKeyedRedirectShield(null, -1, protectedPlayers, protectedPermanentId,
                    destinationId, e.wholeTurn(), e.combatOnly(), e.spellFilter(), false));
            String spell = CardPredicateUtils.describeFilter(e.spellFilter()).replaceFirst("card$", "spell");
            gameLogService.append(gameData, logLine(gameData, e,
                    GameText.plain((spell.matches("^[aeiou].*") ? "an " : "a ") + spell), protectedPlayers,
                    protectedPermanentName,
                    destinationName != null ? destinationName : GameText.plain("that spell's controller")));
            return;
        }
        for (UUID sourceId : subjectResolutionService.damageSourceIds(gameData, entry, effect, e.source())) {
            boolean spell = gameQueryService.findPermanentById(gameData, sourceId) == null
                    && gameData.stack.stream().anyMatch(onStack -> onStack.isIdentifiedBy(sourceId));
            gameData.addShield(new SourceKeyedRedirectShield(sourceId,
                    spell ? gameData.graveyardEntryVersion(sourceId) : -1, protectedPlayers, protectedPermanentId,
                    destinationId, e.wholeTurn(), e.combatOnly()));
            Card sourceCard = damageSourceChoiceSupport.sourceCard(gameData, sourceId);
            if (sourceCard == null) {
                continue;
            }
            gameData.addWaitingDamageSource(sourceId, sourceCard);
            Permanent permanent = gameQueryService.findPermanentById(gameData, sourceId);
            GameText sourceName = GameText.of(permanent != null ? FaceDownVisibility.ref(gameData, permanent)
                    : FaceDownVisibility.ref(gameData, sourceCard));
            gameLogService.append(gameData, logLine(gameData, e, sourceName, protectedPlayers,
                    protectedPermanentName, destinationName));
        }
    }

    /** The log line for the redirection, naming a face-down source, recipient or destination by reference. */
    private static GameLogEntry logLine(GameData gameData, RedirectNextDamageFromChosenSourceToSelfEffect e,
                                        GameText sourceName, Set<UUID> protectedPlayers,
                                        GameText protectedPermanentName, GameText destinationName) {
        String damage = e.combatOnly() ? "combat damage" : "damage";
        GameText recipients = protectedPermanentName != null
                ? GameText.builder().text(" to ").append(protectedPermanentName).build()
                : protectedPlayers == null ? GameText.empty()
                : GameText.plain(" to " + String.join(" or ",
                        protectedPlayers.stream().map(gameData.playerIdToName::get).toList()));
        GameText destination = destinationName != null ? destinationName
                : GameText.builder().append(sourceName).text("'s controller").build();
        GameLog.Builder line = e.wholeTurn()
                ? GameLog.builder().text("All " + damage + " ").text(sourceName).text(" would deal").text(recipients)
                        .text(" this turn is dealt to ")
                : GameLog.builder().text("The next time ").text(sourceName).text(" would deal " + damage)
                        .text(recipients).text(" this turn, that damage is dealt to ");
        return line.text(destination).text(" instead.").build();
    }
}
