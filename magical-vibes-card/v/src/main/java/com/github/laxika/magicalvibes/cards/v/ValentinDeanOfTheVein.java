package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.l.LisetteDeanOfTheRoot;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileOpponentCreaturesInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "161")
public class ValentinDeanOfTheVein extends Card {

    public ValentinDeanOfTheVein() {
        LisetteDeanOfTheRoot backFace = new LisetteDeanOfTheRoot();
        setBackFaceCard(backFace);
        setModalDoubleFaced(true);

        addStaticEffect(new ExileOpponentCreaturesInsteadOfDyingEffect(
                true,
                UnlessPaysEffect.youMayPay("{2}", pestToken()).withPrompt("Pay {2} to create a Pest token?")));
    }

    private static CreateTokenEffect pestToken() {
        return CreateTokenEffect.creature("Pest", 1, 1, List.of(CardColor.BLACK, CardColor.GREEN), CardSubtype.PEST)
                .withAbilities(List.of(new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), new GainLifeEffect(1))));
    }

    @Override
    public String getBackFaceClassName() {
        return "LisetteDeanOfTheRoot";
    }
}
