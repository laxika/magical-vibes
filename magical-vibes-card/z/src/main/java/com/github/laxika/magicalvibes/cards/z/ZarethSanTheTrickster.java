package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.NinjutsuEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ZNR", collectorNumber = "242")
public class ZarethSanTheTrickster extends Card {

    public ZarethSanTheTrickster() {
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, "{2}{U}{B}",
                List.of(new NinjutsuEffect()),
                "{2}{U}{B}, Return an unblocked attacking Rogue you control to its owner's hand: "
                        + "Put this card from your hand onto the battlefield tapped and attacking.")
                .withNinjutsu(new PermanentAllOfPredicate(List.of(
                        new PermanentIsUnblockedAttackingPredicate(),
                        new PermanentHasSubtypePredicate(CardSubtype.ROGUE)))));

        // "Whenever Zareth San deals combat damage to a player, you may put target permanent card from that
        // player's graveyard onto the battlefield under your control." The target is chosen as the trigger
        // goes on the stack; the "you may" is decided on resolution.
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new MayEffect(new PutCardsOntoBattlefieldEffect(Subjects.targetCard(
                        new CardIsPermanentPredicate(),
                        GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD)).underControlOf(Subjects.you()),
                        "Put the chosen card from that player's graveyard onto the battlefield under your control?"));
    }
}
