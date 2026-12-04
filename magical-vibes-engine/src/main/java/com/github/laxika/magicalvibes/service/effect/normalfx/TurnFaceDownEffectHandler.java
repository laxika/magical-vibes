package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.OmenCast;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.TurnFaceDownEffect;
import com.github.laxika.magicalvibes.model.effect.TurnFaceUpCopyEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Turns the permanents a {@link TurnFaceDownEffect}'s subject names face down. */
@Component
@RequiredArgsConstructor
public class TurnFaceDownEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return TurnFaceDownEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (TurnFaceDownEffect) effect;
        for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, effect, e.subject())) {
            turnFaceDown(permanent, e.faceDownCardTypes(), e.faceDownSubtypes());
        }
    }

    /**
     * Turns {@code permanent} face down as a 2/2 with {@code cardTypes} and {@code subtypes} (CR 708.2a). A face-down
     * permanent (CR 708.2b), a double-faced permanent (CR 712.13) or a meld card (CR 713.7) is left as it is. A copy
     * effect keeps applying under the face-down status (CR 708.10), save the copy of a permanent whose card has
     * {@link TurnFaceUpCopyEffect} (Vesuvan Shapeshifter), which lasts only until it is turned face down.
     *
     * @return whether {@code permanent} was turned face down
     */
    public static boolean turnFaceDown(Permanent permanent, Set<CardType> cardTypes, Set<CardSubtype> subtypes) {
        Card card = permanent.getOriginalCard();
        if (permanent.isFaceDown() || card.isMeldCard() || isDoubleFaced(card)) {
            return false;
        }
        if (card.getStaticEffects().stream().anyMatch(TurnFaceUpCopyEffect.class::isInstance)) {
            permanent.setCard(card);
        }
        permanent.setFaceDown(2, 2, cardTypes, subtypes);
        return true;
    }

    /**
     * Whether {@code card} has a back face it can be on the battlefield as: an adventurer or omen card keeps its other
     * half there, which is no face of a double-faced card (CR 712.1).
     */
    private static boolean isDoubleFaced(Card card) {
        return card.getBackFaceCard() != null && card.getCastingOption(AdventureCast.class).isEmpty()
                && card.getCastingOption(OmenCast.class).isEmpty();
    }
}
