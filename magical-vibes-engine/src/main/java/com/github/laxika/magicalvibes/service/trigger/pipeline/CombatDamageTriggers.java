package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.rules.CombatDamageStepEvent;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent.Hit;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent.ToPlayer;
import com.github.laxika.magicalvibes.service.trigger.pipeline.DamageDealtTriggers.Match;
import com.github.laxika.magicalvibes.service.trigger.pipeline.DamageDealtTriggers.Watch;
import java.util.List;
import java.util.Set;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Triggers the abilities a combat damage step triggers (CR 510.2, 603.2): {@link DamageDealtTriggers} matches the
 * step's damage, one event, against every ability that sees it, and this puts them on the stack around the state-based
 * actions the damage causes.
 */
@Service
public class CombatDamageTriggers {

    /**
     * What is watched by the abilities the step puts on the stack below those its state-based actions trigger, in the
     * order they go there.
     */
    private static final List<Set<Watch>> BELOW_DEATHS = List.of(
            Set.of(Watch.ENCHANTED_PLAYER, Watch.OPPONENT, Watch.YOU_OR_YOUR_PERMANENT, Watch.PERMANENT_YOU_CONTROL,
                    Watch.WATCHED_BY_SOURCE, Watch.ATTACHED, Watch.EXCESS),
            Set.of(Watch.TO_PLANESWALKER), Set.of(Watch.OPPONENTS_TO_YOU_OR_YOURS), Set.of(Watch.ATTACHED_DEALS),
            Set.of(Watch.ATTACHED_TO_CREATURE));

    /** What is watched by the abilities that go above them, in the order they go there. */
    private static final List<Set<Watch>> ABOVE_DEATHS = List.of(
            Set.of(Watch.OPPONENTS_PERMANENT, Watch.ANY_PERMANENT),
            Set.of(Watch.COMBAT_OWN_DEALS, Watch.COMBAT_YOURS_DEALS, Watch.COMBAT_ATTACHED_DEALS),
            Set.of(Watch.COMBAT_OWN_TO_EITHER, Watch.COMBAT_ATTACHED_TO_EITHER), Set.of(Watch.COMBAT_TO_BATTLE),
            Set.of(Watch.COMBAT_OWN_TO_CREATURE), Set.of(Watch.TO_CREATURE), Set.of(Watch.CREATURE_TO_YOU_OR_YOURS),
            Set.of(Watch.OWN_TO_CREATURE), Set.of(Watch.THIS), Set.of(Watch.ONE_OR_MORE),
            Set.of(Watch.COMBAT_OWN_TO_PLAYER, Watch.COMBAT_ATTACHED_TO_PLAYER, Watch.COMBAT_TO_ENCHANTED_PLAYER,
                    Watch.COMBAT_YOURS_TO_PLAYER, Watch.COMBAT_ANY_TO_PLAYER, Watch.COMBAT_TO_OWNER),
            Set.of(Watch.COMBAT_TO_YOU), Set.of(Watch.OWN_TO_PLAYER), Set.of(Watch.ATTACHED_TO_PLAYER),
            Set.of(Watch.TO_YOU), Set.of(Watch.YOUR_SOURCES_TO_PLAYER), Set.of(Watch.SPELL_DEALS),
            Set.of(Watch.SOURCE_DEALS), Set.of(Watch.OWN_DEALS), Set.of(Watch.YOU, Watch.PLAYER));

    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final DamageDealtTriggers damageDealtTriggers;

    public CombatDamageTriggers(@Lazy TriggeredAbilityStackService triggeredAbilityStackService,
                                @Lazy DamageDealtTriggers damageDealtTriggers) {
        this.triggeredAbilityStackService = triggeredAbilityStackService;
        this.damageDealtTriggers = damageDealtTriggers;
    }

    /**
     * Triggers what {@code event}, a stage of a combat damage step, triggers: as the step's damage is dealt (CR 510.2),
     * before the state-based actions, the abilities that see it, most of them held
     * ({@link GameData#triggersHeldForCombatDamage}); after those actions, the held ones go on the stack, above the abilities
     * the actions triggered.
     */
    public void trigger(GameData gameData, CombatDamageStepEvent event) {
        switch (event.stage()) {
            case DEALT -> dealt(gameData, event.damage());
            case AFTER_STATE_BASED_ACTIONS -> afterStateBasedActions(gameData);
        }
    }

    /**
     * Every ability triggers as the damage is dealt (CR 603.2, 603.10): its filter, its event condition and its
     * intervening "if" are judged now, while everything that dealt, was dealt or saw the damage is still where and as
     * it was, and no card the state-based actions put into a graveyard is there yet.
     */
    private void dealt(GameData gameData, List<Hit> damage) {
        if (damage.isEmpty()) {
            return;
        }
        recordDamageToPlayers(gameData, damage);
        List<Match> matches = damageDealtTriggers.matches(gameData, damage, true);
        BELOW_DEATHS.forEach(watches -> damageDealtTriggers.put(gameData, matches, watches));
        triggeredAbilityStackService.holding(gameData, gameData.triggersHeldForCombatDamage,
                () -> ABOVE_DEATHS.forEach(watches -> damageDealtTriggers.put(gameData, matches, watches)));
    }

    /** Records who was dealt combat damage by what, which the abilities the damage triggers may ask about. */
    private static void recordDamageToPlayers(GameData gameData, List<Hit> damage) {
        for (Hit hit : damage) {
            if (hit instanceof ToPlayer toPlayer) {
                gameData.recordCombatDamageByCreatureNameToPlayer(hit.sourceCard().getName(), toPlayer.playerId());
                gameData.recordDamageRecipientBySource(hit.sourceId(), toPlayer.playerId());
            }
        }
    }

    /**
     * Puts the held abilities on the stack, their modes and targets chosen now (CR 603.3c, 603.3d).
     */
    private void afterStateBasedActions(GameData gameData) {
        List<StackEntry> held = List.copyOf(gameData.triggersHeldForCombatDamage);
        gameData.triggersHeldForCombatDamage.clear();
        held.forEach(entry -> triggeredAbilityStackService.putHeld(gameData, entry));
    }
}
