package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseOptionEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.EachPlayerChoosesPlanarModeEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PrisonersDilemmaEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.VoteEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ZndrsplatsJudgmentEffectHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * One player's answer in a choice every player makes in turn (a vote, a "choose one of these" each player answers,
 * Prisoner's Dilemma, Zndrsplt's Judgment, a planar mode each player picks): the effect's handler records it and asks
 * the next player, or carries out the outcome once everyone has answered. Ends with {@link Epilogue#MAY_THEN_AUTO_PASS}
 * once nothing more is asked. A vote answer may first be held for an additional vote; the registry asks that before
 * this continuation runs.
 */
@Component
@RequiredArgsConstructor
public class OutcomeChoiceContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final VoteEffectHandler voteEffectHandler;
    private final ChooseOptionEffectHandler chooseOptionEffectHandler;
    private final PrisonersDilemmaEffectHandler prisonersDilemmaEffectHandler;
    private final ZndrsplatsJudgmentEffectHandler zndrsplatsJudgmentEffectHandler;
    private final EachPlayerChoosesPlanarModeEffectHandler eachPlayerChoosesPlanarModeEffectHandler;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.VoteChoice.class, ChoiceContext.OptionChoice.class,
                ChoiceContext.PrisonersDilemmaChoice.class, ChoiceContext.ZndrsplatsJudgmentChoice.class,
                ChoiceContext.EachPlayerChoosesPlanarModeChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String key = answer.key();
        switch (context) {
            case ChoiceContext.VoteChoice vote -> voteEffectHandler.completeVote(gameData, player.getId(), key, vote);
            case ChoiceContext.OptionChoice option ->
                    chooseOptionEffectHandler.completeChoice(gameData, player.getId(), key, option);
            case ChoiceContext.PrisonersDilemmaChoice dilemma ->
                    prisonersDilemmaEffectHandler.completeChoice(gameData, key, dilemma);
            case ChoiceContext.ZndrsplatsJudgmentChoice judgment ->
                    zndrsplatsJudgmentEffectHandler.completeModeChoice(gameData, key, judgment);
            case ChoiceContext.EachPlayerChoosesPlanarModeChoice planar ->
                    eachPlayerChoosesPlanarModeEffectHandler.completeChoice(gameData, key, planar, player.getId());
            default -> throw new IllegalStateException("Not a choice every player makes in turn: " + context);
        }
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS;
    }
}
