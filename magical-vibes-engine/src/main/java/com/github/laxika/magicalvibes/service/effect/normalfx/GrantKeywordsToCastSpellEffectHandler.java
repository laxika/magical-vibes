package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordsToCastSpellEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class GrantKeywordsToCastSpellEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final CastSpellGrantSupport castSpellGrantSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantKeywordsToCastSpellEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        GrantKeywordsToCastSpellEffect grant = (GrantKeywordsToCastSpellEffect) effect;
        castSpellGrantSupport.spell(gameData, entry, grant.castThisWay()).ifPresent(spell -> {
            Duration duration = grant.duration() == null ? Duration.UNTIL_END_OF_TURN : grant.duration();
            spell.grantKeywordsOnEntry(grant.keywords(), duration);
            if (grant.keywords().contains(Keyword.SUNBURST)) {
                spell.setGrantedSunburst(spell.getGrantedSunburst() + 1);
            }
            gameLogService.append(gameData, GameLog.cardThen(spell.getCard(), " gains " + grant.keywords()
                    + (Duration.PERMANENT.equals(duration) ? "."
                    : Duration.UNTIL_YOUR_NEXT_TURN.equals(duration) ? " until your next turn." : " until end of turn.")));
            log.info("Game {} - {} gains {} ({})",
                    gameData.id, spell.getCard().getName(), grant.keywords(), duration);
        });
    }
}
