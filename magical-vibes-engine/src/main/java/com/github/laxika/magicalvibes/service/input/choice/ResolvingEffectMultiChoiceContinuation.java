package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.CulturalExchangeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipoiseSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutMatchingPermanentsOnTopOfOwnersLibrariesEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.VoteEffectHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Permanents chosen, one player or one pass at a time, for a resolving effect that goes on asking until every choice is
 * made:
 * <ul>
 *   <li>the order of an owner's matching permanents on top of their library (every one offered);</li>
 *   <li>a voter's permanent in a vote among objects (one, or none when the vote allows it);</li>
 *   <li>Cultural Exchange's creatures of each player (the second as many as the first);</li>
 *   <li>Equipoise's permanents of one kind to phase out (exactly as many as asked).</li>
 * </ul>
 * Each hands the answer to its effect, which asks the next choice or finishes and ends itself ({@link Epilogue#NONE}),
 * except a vote whose last vote is cast ({@link Epilogue#FINISH}).
 */
@Component
@RequiredArgsConstructor
public class ResolvingEffectMultiChoiceContinuation
        implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final PutMatchingPermanentsOnTopOfOwnersLibrariesEffectHandler putOnTopOfLibrariesHandler;
    private final VoteEffectHandler voteEffectHandler;
    private final CulturalExchangeSupport culturalExchangeSupport;
    private final EquipoiseSupport equipoiseSupport;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.PutPermanentsOnTopOfOwnersLibraries.class,
                MultiPermanentChoiceContext.ObjectVoteChoice.class,
                MultiPermanentChoiceContext.CulturalExchange.class,
                MultiPermanentChoiceContext.EquipoisePhaseOut.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        return switch (context) {
            case MultiPermanentChoiceContext.PutPermanentsOnTopOfOwnersLibraries ctx -> {
                putOnTopOfLibrariesHandler.completeChoice(gameData, permanentIds, ctx);
                yield Epilogue.NONE;
            }
            case MultiPermanentChoiceContext.ObjectVoteChoice ctx -> {
                voteEffectHandler.completeObjectVote(gameData, player.getId(), permanentIds, ctx);
                yield gameData.interaction.isAwaitingInput()
                        ? Epilogue.NONE : Epilogue.FINISH;
            }
            case MultiPermanentChoiceContext.CulturalExchange ctx -> {
                culturalExchangeSupport.completeChoice(gameData, permanentIds, ctx);
                yield Epilogue.NONE;
            }
            case MultiPermanentChoiceContext.EquipoisePhaseOut ctx -> {
                equipoiseSupport.handleChosen(gameData, permanentIds, ctx);
                yield Epilogue.NONE;
            }
            default -> throw new IllegalStateException("Not a resolving effect's multi-permanent choice: " + context);
        };
    }
}
