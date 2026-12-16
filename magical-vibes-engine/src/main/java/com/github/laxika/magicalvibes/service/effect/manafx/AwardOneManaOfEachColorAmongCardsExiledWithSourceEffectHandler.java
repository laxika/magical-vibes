package com.github.laxika.magicalvibes.service.effect.manafx;

import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.AwardOneManaOfEachColorAmongCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.UUID;

@Component
public class AwardOneManaOfEachColorAmongCardsExiledWithSourceEffectHandler
        implements ManaAbilityEffectHandler {

    private final GameQueryService gameQueryService;
    private final ManaAbilityManaSupport manaAbilityManaSupport;

    public AwardOneManaOfEachColorAmongCardsExiledWithSourceEffectHandler(GameQueryService gameQueryService,
                                                                       ManaAbilityManaSupport manaAbilityManaSupport) {
        this.gameQueryService = gameQueryService;
        this.manaAbilityManaSupport = manaAbilityManaSupport;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AwardOneManaOfEachColorAmongCardsExiledWithSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, UUID playerId, Player player, Permanent permanent,
                        CardEffect effect, int manaMultiplier, ManaProvenance sourceProvenance) {
        EnumSet<CardColor> colors = EnumSet.noneOf(CardColor.class);
        gameData.getCardsExiledWith(permanent.getId(), permanent.getCard()).forEach(card -> colors.addAll(gameQueryService.getEffectiveCardColors(gameData, card)));

        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaProvenance provenance = manaAbilityManaSupport.provenanceOf(gameData, permanent);
        for (CardColor color : colors) {
            ManaColor manaColor = ManaProductionSupport.effectiveColor(
                    gameData, playerId, ManaColor.valueOf(color.name()));
            pool.add(manaColor, manaMultiplier, provenance);
        }
    }
}
