package com.github.laxika.magicalvibes.service.effect.replacement.move;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileAndTakeExtraTurnReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ExileIfLeavesBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ExileInsteadOfGraveyardReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ExileWithEggCountersInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.PutOnTopOfLibraryInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleIntoLibraryReplacementEffect;
import com.github.laxika.magicalvibes.model.replacement.MoveRider;
import com.github.laxika.magicalvibes.model.replacement.ZoneMoveEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * What the moving object itself carries: its own "if this would die ... instead" abilities, one another permanent
 * granted it, a finality counter, and what a resolved effect made of it ("if it would leave the battlefield, exile
 * it instead of putting it anywhere else", "if it would die this turn, exile it instead").
 */
@Component
@Order(1)
class OwnMoveReplacements extends ZoneMoveCandidateSource {

    private static final String MAY_LIBRARY = "Own:mayLibrary";
    private static final String MAY_LIBRARY_DECLINED = "Own:mayLibrary:declined";

    private final GameQueryService gameQueryService;

    OwnMoveReplacements(GameQueryService gameQueryService) {
        this.gameQueryService = gameQueryService;
    }

    @Override
    protected void collect(GameData gameData, ZoneMoveEvent event, List<MoveReplacement> into) {
        Permanent permanent = event.permanent();
        if (permanent == null) {
            if (toGraveyard(event)) {
                for (CardEffect effect : event.card().getStaticEffects()) {
                    collectFromAnywhere(effect, into);
                }
            }
            return;
        }
        if (event.destination() instanceof Destination.Exile) {
            return;
        }
        // An effect that can't move the permanent to exile can't replace its move with one either.
        boolean exilable = PermanentRemovalService.canBeSacrificedOrExiled(gameQueryService, gameData, permanent);
        if (exilable && exileIfLeavesBattlefieldApplies(gameData, permanent)) {
            into.add(MoveReplacement.exile("Own:leaves"));
        }
        if (!toGraveyard(event)) {
            return;
        }
        if (exilable) {
            collectMarks(gameData, permanent, into);
            // Printed or gained ("it gains 'If this creature would die, exile it instead.'"), as the layers leave it.
            if (!gameQueryService.currentStaticEffectsOfType(gameData, permanent,
                    ExileInsteadOfGraveyardReplacementEffect.class).isEmpty()) {
                into.add(MoveReplacement.exile("Own:exile"));
            }
        }
        if (!gameQueryService.hasLostPrintedAbilities(gameData, permanent)) {
            for (CardEffect effect : permanent.getCard().getStaticEffects()) {
                if (effect instanceof ExileInsteadOfGraveyardReplacementEffect) {
                    continue;
                }
                collectFromAnywhere(effect, into);
                collectDying(effect, into);
            }
        }
        collectMayLibrary(gameData, event, into);
    }

    /**
     * "If this would leave the battlefield, exile it instead of putting it anywhere else": the replacement a resolving
     * spell or ability created (Whip of Erebos, unearth), which isn't an ability of the permanent and so survives it
     * losing its abilities, or the permanent's own {@link ExileIfLeavesBattlefieldEffect} ability as the layer system
     * leaves it: a printed one (Personal Decoy) is gone while it has lost its abilities, a gained one (Geth, Thane of
     * Contracts) only to a removal newer than the grant (CR 613.1f, 613.7).
     */
    private boolean exileIfLeavesBattlefieldApplies(GameData gameData, Permanent permanent) {
        return permanent.isExileIfLeavesBattlefield() || !gameQueryService.currentStaticEffectsOfType(
                gameData, permanent, ExileIfLeavesBattlefieldEffect.class).isEmpty();
    }

    /** What a counter or an effect made of the permanent, none of it an ability of its card. */
    private void collectMarks(GameData gameData, Permanent permanent, List<MoveReplacement> into) {
        if (permanent.getCounterCount(CounterType.FINALITY) > 0) {
            into.add(MoveReplacement.exile("Own:finality"));
        }
        // A perpetual change is made to the card; a face-down permanent has none of its card's text (CR 708.2a).
        Card original = permanent.getOriginalCard();
        if (original != null && gameData.perpetualExileInsteadOfDyingCardIds.contains(original.getId())
                && !permanent.isFaceDown() && !gameQueryService.hasLostAllAbilities(gameData, permanent)) {
            into.add(MoveReplacement.exile("Own:granted"));
        }
        if (gameData.exilesInsteadOfDying(permanent.getId())) {
            UUID linkedSourceId = gameData.exileInsteadOfDyingLinkedSource(permanent.getId());
            if (linkedSourceId == null) {
                into.add(MoveReplacement.exile("Own:marked"));
            } else {
                Permanent source = gameQueryService.findPermanentById(gameData, linkedSourceId);
                into.add(new MoveReplacement("Own:marked", source == null
                        ? GameText.plain("Exile it with its source")
                        : GameText.builder().text("Exile it with ").ref(FaceDownVisibility.ref(gameData, source)).build(),
                        Destination.exiledWith(linkedSourceId), List.of()));
            }
        }
    }

    /** "If this would be put into a graveyard from anywhere, ... instead." */
    private static void collectFromAnywhere(CardEffect effect, List<MoveReplacement> into) {
        if (effect instanceof ExileInsteadOfGraveyardReplacementEffect exile && !exile.dyingOnly()) {
            into.add(MoveReplacement.exile("Own:exile"));
        } else if (effect instanceof ShuffleIntoLibraryReplacementEffect) {
            into.add(new MoveReplacement("Own:shuffle", "Shuffle it into its owner's library",
                    Destination.libraryToShuffle(), new MoveRider.Revealed()));
        }
    }

    /** "If this would die, ... instead", other than exiling it. */
    private static void collectDying(CardEffect effect, List<MoveReplacement> into) {
        switch (effect) {
            case ExileAndTakeExtraTurnReplacementEffect ignored -> into.add(new MoveReplacement("Own:extraTurn",
                    "Exile it and take an extra turn", Destination.exile(), new MoveRider.ExtraTurn()));
            case ExileWithEggCountersInsteadOfDyingEffect eggs -> into.add(new MoveReplacement("Own:eggs",
                    "Exile it with egg counters", Destination.exile(),
                    new MoveRider.Counters(CounterType.EGG, eggs.count())));
            case PutOnTopOfLibraryInsteadOfDyingEffect library when !library.mayChoose() ->
                    into.add(new MoveReplacement("Own:library", "Put it into its owner's library",
                            switch (library.position()) {
                                case TOP -> Destination.libraryTop();
                                case BOTTOM -> Destination.libraryBottom();
                                case SHUFFLED -> Destination.libraryToShuffle();
                            }));
            default -> { }
        }
    }

    /**
     * "You may put it on top of its owner's library instead" (Pulmonic Sliver), printed or granted: applying it and
     * declining to are two outcomes, and a declined one isn't offered again.
     */
    private void collectMayLibrary(GameData gameData, ZoneMoveEvent event, List<MoveReplacement> into) {
        if (event.appliedKeys().contains(MAY_LIBRARY_DECLINED)) {
            return;
        }
        Permanent permanent = event.permanent();
        boolean applies = event.card().getStaticEffects().stream().anyMatch(OwnMoveReplacements::isMayLibrary);
        if (!applies) {
            var bonus = gameQueryService.computeStaticBonus(gameData, permanent);
            applies = bonus != null && bonus.grantedEffects().stream().anyMatch(OwnMoveReplacements::isMayLibrary);
        }
        if (applies) {
            into.add(new MoveReplacement(MAY_LIBRARY, "Put it into its owner's library", Destination.libraryTop()));
            into.add(new MoveReplacement(MAY_LIBRARY_DECLINED, "Put it into its owner's graveyard",
                    event.destination()));
        }
    }

    private static boolean isMayLibrary(CardEffect effect) {
        return effect instanceof PutOnTopOfLibraryInsteadOfDyingEffect library && library.mayChoose();
    }
}
