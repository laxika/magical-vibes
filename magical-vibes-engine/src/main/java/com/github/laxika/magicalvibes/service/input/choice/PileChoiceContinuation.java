package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.service.effect.normalfx.BrilliantUltimatumSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.HostileNegotiationsSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/** One of two piles is chosen, pile 1 with "yes": to play cards from, to turn face up, or to go to a hand. */
@Component
@RequiredArgsConstructor
public class PileChoiceContinuation implements YesNoChoiceContinuation<YesNoContext> {

    private final BrilliantUltimatumSupport brilliantUltimatumSupport;
    private final HostileNegotiationsSupport hostileNegotiationsSupport;

    @Override
    public Set<Class<? extends YesNoContext>> contextTypes() {
        return Set.of(YesNoContext.PlayFromPile.class, YesNoContext.TurnPileFaceUp.class,
                YesNoContext.PileToHand.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, YesNoContext context, Boolean pile1) {
        return switch (context) {
            case YesNoContext.PlayFromPile ignored -> {
                brilliantUltimatumSupport.completePileSeparationStep2(gameData, pile1);
                yield Epilogue.FINISH;
            }
            case YesNoContext.TurnPileFaceUp ignored -> {
                hostileNegotiationsSupport.revealPileAndPromptOpponent(gameData, pile1);
                yield Epilogue.NONE;
            }
            case YesNoContext.PileToHand ignored -> {
                hostileNegotiationsSupport.completeOpponentChoice(gameData, pile1);
                yield Epilogue.FINISH;
            }
            default -> throw new IllegalStateException("Not a pile choice: " + context);
        };
    }
}
