package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ECL", collectorNumber = "105")
@CardRegistration(set = "ECL", collectorNumber = "289")
public class GrubStoriedMatriarch extends Card {

    public GrubStoriedMatriarch() {
        setBackFaceCard(new GrubNotoriousAuntie());

        PutCardsIntoHandEffect returnGoblin = new PutCardsIntoHandEffect(Subjects.upToOneTargetCard(
                new CardSubtypePredicate(CardSubtype.GOBLIN),
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
        addTrigger(Triggers.enters(ObjectRelation.THIS), returnGoblin);
        addTrigger(Triggers.transformsToFrontFace(ObjectRelation.THIS), returnGoblin);

        addTrigger(Triggers.precombatMainPhase(ActivePlayer.YOU),
                UnlessPaysEffect.youMayPay("{R}", new TransformSelfEffect()).withPrompt("Pay {R} to transform Grub?"));
    }

    @Override
    public String getBackFaceClassName() {
        return "GrubNotoriousAuntie";
    }
}
