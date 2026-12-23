package com.github.laxika.magicalvibes.service.effect.staticfx;

import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.stereotype.Component;

/** The source's own half of the exiled cards' abilities grant, for a subject that names it too. */
@Component
public class GrantActivatedAbilitiesOfCardsExiledWithSourceSelfEffectHandler
        extends GrantActivatedAbilitiesOfCardsExiledWithSourceEffectHandler {

    public GrantActivatedAbilitiesOfCardsExiledWithSourceSelfEffectHandler(StaticEffectSupport support,
                                                                        GameQueryService gameQueryService) {
        super(support, gameQueryService);
    }

    @Override
    public boolean selfOnly() {
        return true;
    }
}
