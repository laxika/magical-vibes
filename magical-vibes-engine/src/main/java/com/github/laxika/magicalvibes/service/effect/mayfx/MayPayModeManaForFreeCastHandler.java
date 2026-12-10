package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayPayModeManaForFreeCastEffect;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Pays (or doesn't) the mana a free-cast modal spell's chosen modes cost, then the cast goes on or the card isn't cast
 * ({@link ExileFreeCastQueueSupport#completeModeManaOffer}, {@link LibraryChoiceHandlerService#completeModeManaOffer}).
 */
@Component
@RequiredArgsConstructor
public class MayPayModeManaForFreeCastHandler implements MayEffectHandlerBean {

    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private LibraryChoiceHandlerService libraryChoiceHandlerService;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.input.MayCastHandlerService mayCastHandlerService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayPayModeManaForFreeCastEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        MayPayModeManaForFreeCastEffect offer = ability.effects().stream()
                .filter(MayPayModeManaForFreeCastEffect.class::isInstance)
                .map(MayPayModeManaForFreeCastEffect.class::cast)
                .findFirst().orElseThrow();
        switch (offer.modeChoice()) {
            case ChoiceContext.ExileFreeCastModeChoice ignored ->
                    exileFreeCastQueueSupport.completeModeManaOffer(gameData, player, ability, offer, accepted);
            case ChoiceContext.LibraryCastModeChoice choice ->
                    libraryChoiceHandlerService.completeModeManaOffer(gameData, player, ability, choice,
                            offer.chosenLabel(), accepted);
            case ChoiceContext.LibraryFreeCastModeChoice choice ->
                    mayCastHandlerService.completeLibraryTopModeManaOffer(gameData, player, ability, choice,
                            offer.chosenLabel(), accepted);
            default -> throw new IllegalStateException("Not a free-cast mode choice: " + offer.modeChoice());
        }
    }
}
