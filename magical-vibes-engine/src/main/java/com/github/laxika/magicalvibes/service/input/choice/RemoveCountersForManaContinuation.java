package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import com.github.laxika.magicalvibes.service.effect.replacement.mana.LandManaReplacementService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * A storage land's controller picks how many of its counters to remove: that many are removed (at most what it has)
 * and that much mana is added, through the land-mana replacements for a land of one colour, or by asking for each
 * mana's colour from the land's colours.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RemoveCountersForManaContinuation
        implements ListChoiceContinuation<ChoiceContext.RemoveCountersForManaChoice> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ManaAbilityManaSupport manaAbilityManaSupport;
    private final LandManaReplacementService landManaReplacementService;
    private final ManaChoiceSupport manaChoiceSupport;

    @Override
    public Set<Class<? extends ChoiceContext.RemoveCountersForManaChoice>> contextTypes() {
        return Set.of(ChoiceContext.RemoveCountersForManaChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.RemoveCountersForManaChoice ctx,
                         ListAnswer answer) {
        Integer.parseInt(answer.key());
    }

    /** Ends with the prompt published when a replacement or the colour picks asked something, else resumes. */
    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.RemoveCountersForManaChoice ctx,
                          ListAnswer answer) {
        return manaChoiceSupport.addingProducedMana(gameData, () -> removeCounters(gameData, player, ctx, answer));
    }

    private Epilogue removeCounters(GameData gameData, Player player, ChoiceContext.RemoveCountersForManaChoice ctx,
                                    ListAnswer answer) {
        int chosen = Integer.parseInt(answer.key());

        Permanent perm = gameQueryService.findPermanentById(gameData, ctx.permanentId());
        if (perm != null && chosen > 0) {
            // Storage land: remove the chosen counters (the ability's cost) and add that much mana
            // of the given color (times the static mana replacement multiplier).
            int available = perm.getCounterCount(ctx.counterType());
            int removed = Math.min(chosen, available);
            perm.setCounterCount(ctx.counterType(), available - removed);
            gameData.reportCountersRemoved(perm);

            int mana = removed * ctx.manaMultiplier();
            LandManaReplacementService.Resolution landResolution = ctx.colors().size() == 1
                    && removed > 0 && gameQueryService.isLand(gameData, perm)
                    ? landManaReplacementService.produce(gameData, ctx.playerId(), perm,
                            Set.of(ctx.colors().getFirst()), removed,
                            ChoiceContext.ManaColorChoice.builder().playerId(ctx.playerId())
                                    .provenance(manaAbilityManaSupport.provenanceOf(gameData, perm)).build())
                    : new LandManaReplacementService.Resolution.Unchanged();
            if (!(landResolution instanceof LandManaReplacementService.Resolution.Unchanged)) {
                gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " removes " + removed + " "
                        + ctx.counterType().name().toLowerCase() + " counter(s) from ", perm.getCard(), "."));
                if (gameData.interaction.isAwaitingInput()) {
                    return Epilogue.PUBLISH_STATE;
                }
            } else if (ctx.colors().size() == 1) {
                ManaColor color = ManaProductionSupport.effectiveColor(
                        gameData, ctx.playerId(), ctx.colors().getFirst());
                ManaPool pool = gameData.playerManaPools.get(ctx.playerId());
                pool.add(color, mana, manaAbilityManaSupport.provenanceOf(gameData, perm));

                gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " removes " + removed + " "
                        + ctx.counterType().name().toLowerCase() + " counter(s) from ", perm.getCard(),
                        " and adds " + mana + " " + color.getCode() + "."));
                log.info("Game {} - {} removes {} {} counters and adds {} {} mana", gameData.id,
                        player.getUsername(), removed, ctx.counterType(), mana, color);
            } else {
                // No source id: the storage land is tapped, and the fixed-color picks would apply its mana
                // multiplier a second time; the amount already includes it.
                ChoiceContext.ManaColorChoice colorChoice = ChoiceContext.ManaColorChoice.builder()
                        .playerId(ctx.playerId()).amount(mana).fixedColorOptions(ctx.colors())
                        .provenance(manaAbilityManaSupport.provenanceOf(gameData, perm)).build();
                List<String> colors = ctx.colors().stream().map(Enum::name).toList();
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        ctx.playerId(), null, null, colorChoice, colors, "Choose a color of mana to add."));
                return Epilogue.PUBLISH_STATE;
            }
        }

        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
