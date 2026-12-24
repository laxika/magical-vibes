package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.DelayedReferents;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.RegisterGlobalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsCardExiledWithSourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.CombatTrigger;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger;
import com.github.laxika.magicalvibes.model.trigger.LandPlayTrigger;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.SpellTrigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Stores a global trigger registered by a resolving spell or ability until turn cleanup, until the beginning of its
 * controller's next turn, until the end of its controller's or watched player's next turn, or, of a "when you next ..." one, until it first triggers. The trigger remains active if the registering spell has already moved to its owner's
 * graveyard.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RegisterGlobalTriggeredAbilityEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RegisterGlobalTriggeredAbilityEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var registration = (RegisterGlobalTriggeredAbilityEffect) effect;
        TriggeredAbility ability = (TriggeredAbility) registration.grantedAbility();
        // The registration records the registering source permanent, the player the resolving ability targets and
        // the card its source exiled with its linked ability, whatever the ability's effects are; the ability's
        // filters and effects read them (CR 603.7c, 603.7e).
        UUID watchedPlayerId = registration.watched() != null
                ? subjectResolutionService.player(gameData, entry, registration, registration.watched())
                : entry.getTargetId() != null && gameData.playerIds.contains(entry.getTargetId())
                ? entry.getTargetId() : null;
        // "Whenever a creature attacks you or <this permanent>" (Tasha, Unholy Archmage) watches the registering
        // permanent, so attacks on other planeswalkers the player controls don't count. "Until end of turn, whenever
        // <this creature> deals combat damage to a player" (Lyra, Tolarian Archangel) is about the registering
        // permanent too: it is the delayed ability's "this creature" (CR 603.7c).
        UUID watchedPermanentId = ability.hasWatchedTrigger(Triggers.creatureAttacksYouOrYourPlaneswalker())
                || aboutThisCreature(ability) ? entry.getSourcePermanentId() : null;
        boolean untilNextTurn = Duration.UNTIL_YOUR_NEXT_TURN.equals(registration.duration());
        boolean untilEndOfNextTurn = Duration.UNTIL_END_OF_YOUR_NEXT_TURN.equals(registration.duration());
        // "Until the end of defending player's next turn" ends with the watched player's turn, else the controller's.
        UUID expirationPlayerId = untilEndOfNextTurn && registration.watched() != null && watchedPlayerId != null
                ? watchedPlayerId : null;
        // "Whenever you play a land or cast a spell this way" is about the cards this resolution exiled, each in that stay
        // in exile, so a copy of the ability makes one about its own cards (CR 603.7c, 707.10).
        ResolutionResults made = entry.getResolutionResults();
        DelayedReferents referents = aboutCardsExiledWithSource(ability) && made.outcomes().containsKey(StepKind.EXILE)
                ? DelayedReferents.NONE.withStepResults(ResolutionResults.EMPTY.withOutcome(StepKind.EXILE,
                RegisterDelayedStepTriggerEffectHandler.exiled(gameData, made.outcome(StepKind.EXILE))))
                : DelayedReferents.NONE;
        // A "when you next ..." one is used up the first time it triggers (CR 603.7b); each keeps the number the
        // resolution noted ("copy that spell X times").
        gameData.addDelayedAbility(new TemporaryGlobalTriggeredAbility(
                entry.getControllerId(), entry.getCard(), ability, null, untilEndOfNextTurn, untilNextTurn,
                untilNextTurn || untilEndOfNextTurn ? gameData.turnNumber : -1, expirationPlayerId,
                watchedPermanentId, entry.getSourcePermanentId(), watchedPlayerId,
                linkedExiledCardId(gameData, entry), false, registration.next())
                .withReferents(referents).keepingNotedAmount(made));
        String until = untilEndOfNextTurn ? "until the end of " + (expirationPlayerId != null
                ? gameData.playerIdToName.get(expirationPlayerId) + "'s" : "their") + " next turn"
                : untilNextTurn ? "until their next turn" : "until end of turn";
        gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                " registers a global triggered ability " + until + "."));
        log.info("Game {} - {} registers a global triggered ability {}", gameData.id, entry.getCard().getName(), until);
    }

    /** Whether {@code ability} triggers on a card "exiled with this" being cast or played. */
    private static boolean aboutCardsExiledWithSource(TriggeredAbility ability) {
        return ability.conditions().stream().anyMatch(condition -> switch (condition.trigger()) {
            case SpellTrigger spell -> spell.filter() != null
                    && spell.filter().stackEntry() instanceof StackEntryIsCardExiledWithSourcePredicate;
            case LandPlayTrigger land -> land.exiledWithSource();
            default -> false;
        });
    }

    /** Whether {@code ability} has a combat trigger on its own creature ("whenever this creature ..."). */
    private static boolean aboutThisCreature(TriggeredAbility ability) {
        return ability.conditions().stream().anyMatch(condition -> switch (condition.trigger()) {
            case CombatTrigger combat -> combat.relation() == ObjectRelation.THIS;
            case DamageDealtTrigger damage -> damage.source().relation() == ObjectRelation.THIS;
            default -> false;
        });
    }

    /**
     * The card the resolving ability's source exiled with its linked ability (a resolving spell's own exiled card,
     * Surge to Victory), as it is now, or {@code null}.
     */
    static UUID linkedExiledCardId(GameData gameData, StackEntry entry) {
        Card exiled = gameData.getImprintedCard(entry.getCard());
        return exiled == null ? null : exiled.getId();
    }
}
