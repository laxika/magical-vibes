package com.github.laxika.magicalvibes.service.turn;

import com.github.laxika.magicalvibes.model.rules.CastHistory;
import com.github.laxika.magicalvibes.model.rules.DayNightEvent;
import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.effect.normalfx.AnimationSupport;
import com.github.laxika.magicalvibes.service.GameLogService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class DayNightService {

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.battlefield.GameQueryService gameQueryService;

    private final GameLogService gameLogService;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final AnimationSupport animationSupport;

    public DayNightService(GameLogService gameLogService,
                           TriggeredAbilityQueueService triggeredAbilityQueueService,
                           AnimationSupport animationSupport) {
        this.gameLogService = gameLogService;
        this.triggeredAbilityQueueService = triggeredAbilityQueueService;
        this.animationSupport = animationSupport;
    }

    public void becomeDay(GameData gameData) {
        if (gameData.dayNight == DayNight.DAY) return;
        changeDesignation(gameData, DayNight.DAY);
    }

    public void becomeNight(GameData gameData) {
        if (gameData.dayNight == DayNight.NIGHT) return;
        changeDesignation(gameData, DayNight.NIGHT);
    }

    public void toggle(GameData gameData) {
        if (gameData.dayNight == DayNight.NIGHT) {
            becomeDay(gameData);
        } else {
            becomeNight(gameData);
        }
    }

    public void checkAtUntap(GameData gameData, UUID activePlayerId) {
        UUID previousPlayerId = gameData.previousTurnActivePlayerId != null
                ? gameData.previousTurnActivePlayerId : activePlayerId;
        int spellsCast = CastHistory.countCastBy(gameData.pastTurns.lastTurn(), previousPlayerId);
        DayNight next = switch (gameData.dayNight) {
            case NEITHER -> DayNight.NEITHER;
            case DAY -> spellsCast == 0
                    ? DayNight.NIGHT : DayNight.DAY;
            case NIGHT -> spellsCast >= 2
                    ? DayNight.DAY : DayNight.NIGHT;
        };
        if (next != gameData.dayNight) {
            changeDesignation(gameData, next);
        }
    }

    public void applyDayboundEntryRules(GameData gameData, Permanent enteringPermanent) {
        if (!enteringPermanent.getCard().getKeywords().contains(Keyword.DAYBOUND)) {
            return;
        }

        if (gameData.dayNight == DayNight.NEITHER) {
            becomeDay(gameData);
        } else if (gameData.dayNight == DayNight.NIGHT
                && enteringPermanent.getOriginalCard().getBackFaceCard() != null
                && !enteringPermanent.isTransformed()) {
            enteringPermanent.setCard(enteringPermanent.getOriginalCard().getBackFaceCard());
            enteringPermanent.setTransformed(true);
            enteringPermanent.setAttachedTo(null);
        }
    }

    private void changeDesignation(GameData gameData, DayNight next) {
        if (next == DayNight.NIGHT) {
            boolean[] prevented = {false};
            gameData.forEachPermanent((controllerId, permanent) -> {
                if (gameQueryService.hasActiveStaticEffect(gameData, permanent,
                        com.github.laxika.magicalvibes.model.effect.CantBecomeNightEffect.class)) {
                    prevented[0] = true;
                }
            });
            if (prevented[0]) return;
        }
        DayNight previous = gameData.dayNight;
        gameData.dayNight = next;
        gameLogService.append(gameData, GameLog.text("It becomes " + next.name().toLowerCase() + "."));
        transformDayNightPermanents(gameData, next);
        if (previous != DayNight.NEITHER && previous != next) {
            gameData.rulesEvents.occur(new DayNightEvent(previous, next));
        }
        // "As this transforms into [an Aura that enchants a player], attach it to a player" is chosen as it transforms
        // (Curse of Leeches), not by a later choice pump.
        if (!gameData.interaction.isAwaitingInput()) {
            triggeredAbilityQueueService.processNextDayNightTriggerTarget(gameData);
        }
    }

    /**
     * What the game does any time a player controls a permanent with daybound or nightbound: if it's neither day nor
     * night it becomes day, or night when only nightbound permanents are there (CR 702.145d, 702.145g), and one that
     * is on the wrong face for the designation is transformed (CR 702.145c, 702.145f), such as one that regained
     * daybound during the night. Asked with the state-based actions, which it isn't one of.
     */
    public void applyDayNightRules(GameData gameData) {
        if (gameData.dayNight == DayNight.NEITHER) {
            boolean[] bound = new boolean[2];
            gameData.forEachPermanent((controllerId, permanent) -> {
                bound[0] |= hasAbility(gameData, permanent, Keyword.DAYBOUND);
                bound[1] |= hasAbility(gameData, permanent, Keyword.NIGHTBOUND);
            });
            if (bound[0]) {
                becomeDay(gameData);
            } else if (bound[1]) {
                becomeNight(gameData);
            }
            return;
        }
        if (transformDayNightPermanents(gameData, gameData.dayNight) && !gameData.interaction.isAwaitingInput()) {
            triggeredAbilityQueueService.processNextDayNightTriggerTarget(gameData);
        }
    }

    /**
     * Whether {@code permanent} has the daybound or nightbound ability its current face prints: none once it is face
     * down or lost its abilities (CR 613.1f).
     */
    private boolean hasAbility(GameData gameData, Permanent permanent, Keyword keyword) {
        return permanent.getCard().getKeywords().contains(keyword)
                && gameQueryService.hasKeyword(gameData, permanent, keyword);
    }

    /** Returns whether a permanent transformed. */
    private boolean transformDayNightPermanents(GameData gameData, DayNight designation) {
        List<Permanent> toBack = new ArrayList<>();
        List<Permanent> toFront = new ArrayList<>();
        List<UUID> toBackControllers = new ArrayList<>();
        List<UUID> toFrontControllers = new ArrayList<>();

        gameData.forEachPermanent((controllerId, permanent) -> {
            if (designation == DayNight.NIGHT
                && permanent.getOriginalCard().getBackFaceCard() != null
                && hasAbility(gameData, permanent, Keyword.DAYBOUND)) {
                toBack.add(permanent);
                toBackControllers.add(controllerId);
            } else if (designation == DayNight.DAY
                    && hasAbility(gameData, permanent, Keyword.NIGHTBOUND)) {
                toFront.add(permanent);
                toFrontControllers.add(controllerId);
            }
        });

        boolean anyTransformed = false;
        for (int i = 0; i < toBack.size(); i++) {
            anyTransformed |= animationSupport.transformToBackFaceForDayNight(gameData, toBack.get(i));
        }
        for (int i = 0; i < toFront.size(); i++) {
            Permanent permanent = toFront.get(i);
            if (!animationSupport.transformToFrontFaceForDayNight(gameData, permanent)) {
                continue;
            }
            anyTransformed = true;
            if (permanent.getCard().isAura()
                    && permanent.getCard().isEnchantPlayer()) {
                gameData.queueInteraction(new PermanentChoiceContext.DayNightTransformAttachment(
                        permanent.getId(), toFrontControllers.get(i)));
            }
        }
        return anyTransformed;
    }
}
