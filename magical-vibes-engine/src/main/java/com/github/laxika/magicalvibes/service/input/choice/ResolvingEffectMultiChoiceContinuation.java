package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.normalfx.CulturalExchangeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipoiseSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutMatchingPermanentsOnTopOfOwnersLibrariesEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RaidingPartyEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.VoteEffectHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Permanents chosen, one player or one pass at a time, for a resolving effect that goes on asking until every choice is
 * made:
 * <ul>
 *   <li>the order of an owner's matching permanents on top of their library (every one offered);</li>
 *   <li>a voter's permanent in a vote among objects (one, or none when the vote allows it);</li>
 *   <li>Cultural Exchange's creatures of each player (the second as many as the first);</li>
 *   <li>Equipoise's permanents of one kind to phase out (exactly as many as asked);</li>
 *   <li>Raiding Party's untapped white creatures a player taps (each still one they control) and the Plains they
 *       save (each still a Plains).</li>
 * </ul>
 * Each hands the answer to its effect, which asks the next choice or finishes and ends itself ({@link Epilogue#NONE}),
 * except: a vote whose last vote is cast ends keeping the priority passes, and Raiding Party, once nothing more is
 * asked, removes Auras left unattached and ends with {@link Epilogue#SBA_MAY_THEN_AUTO_PASS}.
 */
@Component
@RequiredArgsConstructor
public class ResolvingEffectMultiChoiceContinuation
        implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final PermanentRemovalService permanentRemovalService;
    private final PutMatchingPermanentsOnTopOfOwnersLibrariesEffectHandler putOnTopOfLibrariesHandler;
    private final VoteEffectHandler voteEffectHandler;
    private final CulturalExchangeSupport culturalExchangeSupport;
    private final EquipoiseSupport equipoiseSupport;
    private final RaidingPartyEffectHandler raidingPartyEffectHandler;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.PutPermanentsOnTopOfOwnersLibraries.class,
                MultiPermanentChoiceContext.ObjectVoteChoice.class,
                MultiPermanentChoiceContext.CulturalExchange.class,
                MultiPermanentChoiceContext.EquipoisePhaseOut.class,
                MultiPermanentChoiceContext.RaidingPartyTapChoice.class,
                MultiPermanentChoiceContext.RaidingPartyPlainsChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        switch (context) {
            case MultiPermanentChoiceContext.RaidingPartyTapChoice ignored -> requireEach(gameData, permanentIds,
                    permanent -> permanent.isTapped()
                            || !gameQueryService.isCreature(gameData, permanent)
                            || !gameQueryService.hasColor(gameData, permanent, CardColor.WHITE)
                            || !player.getId().equals(
                            gameQueryService.findPermanentController(gameData, permanent.getId())),
                    "A selected permanent is no longer an untapped white creature you control");
            case MultiPermanentChoiceContext.RaidingPartyPlainsChoice ignored -> requireEach(gameData, permanentIds,
                    permanent -> !gameQueryService.isLand(gameData, permanent)
                            || !gameQueryService.cardHasSubtype(permanent.getCard(), CardSubtype.PLAINS,
                            gameData, permanent.getCard().getOwnerId()),
                    "A selected permanent is no longer a Plains");
            default -> {
            }
        }
    }

    /** Refuses the answer with {@code message} when a chosen permanent is gone or {@code fails}. */
    private void requireEach(GameData gameData, List<UUID> permanentIds, Predicate<Permanent> fails,
                             String message) {
        if (permanentIds.stream().anyMatch(id -> {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            return permanent == null || fails.test(permanent);
        })) {
            throw new IllegalStateException(message);
        }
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
                        ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.CulturalExchange ctx -> {
                culturalExchangeSupport.completeChoice(gameData, permanentIds, ctx);
                yield Epilogue.NONE;
            }
            case MultiPermanentChoiceContext.EquipoisePhaseOut ctx -> {
                equipoiseSupport.handleChosen(gameData, permanentIds, ctx);
                yield Epilogue.NONE;
            }
            case MultiPermanentChoiceContext.RaidingPartyTapChoice ctx -> {
                raidingPartyEffectHandler.completeTapChoice(gameData, permanentIds, ctx);
                yield endRaidingParty(gameData);
            }
            case MultiPermanentChoiceContext.RaidingPartyPlainsChoice ctx -> {
                raidingPartyEffectHandler.completePlainsChoice(gameData, permanentIds, ctx);
                yield endRaidingParty(gameData);
            }
            default -> throw new IllegalStateException("Not a resolving effect's multi-permanent choice: " + context);
        };
    }

    private Epilogue endRaidingParty(GameData gameData) {
        if (gameData.interaction.isAwaitingInput()) {
            return Epilogue.NONE;
        }
        permanentRemovalService.removeOrphanedAuras(gameData);
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }
}
