package com.github.laxika.magicalvibes.service.effect.replacement.move;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.SpellExileReplacement;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.replacement.MoveRider;
import com.github.laxika.magicalvibes.model.replacement.ZoneMoveEvent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * What the way a spell was cast, its own abilities and the triggers that marked it make of its card leaving the stack
 * for a graveyard: flashback, rebound, "exile it instead of putting it into a graveyard as it resolves".
 */
@Component
@Order(1)
class SpellMoveReplacements extends ZoneMoveCandidateSource {

    private final GameQueryService gameQueryService;

    SpellMoveReplacements(GameQueryService gameQueryService) {
        this.gameQueryService = gameQueryService;
    }

    @Override
    protected void collect(GameData gameData, ZoneMoveEvent event, List<MoveReplacement> into) {
        StackEntry spell = event.spell();
        if (spell == null) {
            return;
        }
        // Flashback exiles the card "instead of putting it anywhere else" (CR 702.34a), so another replacement can't
        // take it to a library.
        if (spell.isCastWithFlashback() && !(event.destination() instanceof Destination.Exile)) {
            into.add(MoveReplacement.exile("Spell:flashback"));
        }
        if (!toGraveyard(event)) {
            return;
        }
        if (spell.isCastWithDisturb() || spell.isExileInsteadOfGraveyard()) {
            into.add(MoveReplacement.exile("Spell:exile"));
        }
        if (spell.isPutOnBottomOfOwnersLibraryInsteadOfGraveyard()) {
            into.add(new MoveReplacement("Spell:bottom", "Put it on the bottom of its owner's library",
                    Destination.libraryBottom()));
        }
        if (!event.resolving()) {
            return;
        }
        if (hasRebound(gameData, spell)) {
            into.add(new MoveReplacement("Spell:rebound", "Exile it with rebound", Destination.exile(),
                    new MoveRider.Rebound(spell.getControllerId())));
        }
        int index = 0;
        for (SpellExileReplacement replacement : spell.getTriggeredExileReplacements()) {
            into.add(triggered(gameData, spell, replacement, "Spell:triggered:" + index++));
        }
    }

    private boolean hasRebound(GameData gameData, StackEntry spell) {
        return spell.wasCastFrom(Zone.HAND)
                && (spell.getCard().getKeywords().contains(Keyword.REBOUND)
                || spell.hasKeywordOnEntry(Keyword.REBOUND)
                || gameQueryService.castGrants().hasSpellCastingAbilityGrant(
                gameData, spell.getControllerId(), spell.getCard(), Keyword.REBOUND));
    }

    private MoveReplacement triggered(GameData gameData, StackEntry spell, SpellExileReplacement replacement,
                                      String key) {
        return switch (replacement.exile()) {
            // Exiled with a permanent that has left the battlefield: nothing can use the card through it.
            case TRACKED_BY_SOURCE -> gameQueryService.findPermanentById(gameData, replacement.sourcePermanentId())
                    == null ? MoveReplacement.exile(key)
                    : new MoveReplacement(key, trackedLabel(gameData, spell, replacement),
                    Destination.exiledWith(replacement.sourcePermanentId()));
            case DREAM_COUNTER -> new MoveReplacement(key, "Exile it with a dream counter", Destination.exile(),
                    new MoveRider.Counters(CounterType.DREAM, 1));
            case PLOTTED -> new MoveReplacement(key, "Exile it and it becomes plotted", Destination.exile(),
                    new MoveRider.Plotted());
            case SUSPENDED -> new MoveReplacement(key,
                    "Exile it with " + replacement.suspendTimeCounters() + " time counters", Destination.exile(),
                    new MoveRider.Counters(CounterType.TIME, replacement.suspendTimeCounters()));
            case RETURN_TO_HAND_AT_NEXT_END_STEP -> new MoveReplacement(key,
                    "Exile it and return it to hand at the next end step", Destination.exile(),
                    new MoveRider.ReturnToHandAtNextEndStep(spell.getControllerId(), replacement.sourceCard()));
        };
    }

    /** "Exile it with Rod of Absorption", naming the Rod's controller when it isn't the spell's controller. */
    private String trackedLabel(GameData gameData, StackEntry spell, SpellExileReplacement replacement) {
        String label = "Exile it with " + replacement.sourceCard().getName();
        UUID sourceControllerId = gameQueryService.findPermanentController(gameData, replacement.sourcePermanentId());
        if (sourceControllerId == null || sourceControllerId.equals(spell.getControllerId())) {
            return label;
        }
        return label + " controlled by " + gameData.playerIdToName.get(sourceControllerId);
    }
}
