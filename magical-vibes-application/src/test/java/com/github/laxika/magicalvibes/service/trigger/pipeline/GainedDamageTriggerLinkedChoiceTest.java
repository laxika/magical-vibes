package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.DamagedPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A damage triggered ability its source gained from another object judges "a source of the chosen color" by the color
 * chosen under its gain only ({@code DamageTriggers}, CR 607.5a): never by the source's own chosen color.
 */
@CardUsed(ProdigalPyromancer.class)
class GainedDamageTriggerLinkedChoiceTest extends BaseCardTest {

    private static final String GAIN_LINK = LinkedScope.gainLink(UUID.randomUUID());

    private Permanent watcher;

    @BeforeEach
    void setUpWatcher() {
        Card card = new Card();
        card.setName("Gained Damage Watcher");
        card.setType(CardType.ENCHANTMENT);
        card.setManaCost("{1}");
        card.addTriggeredAbility(new TriggeredAbility(
                Triggers.sourceDealsDamage(ObjectRelation.ANY)
                        .to(Recipient.player(DamagedPlayer.YOU)).withFilter(new PermanentHasSourceChosenColorPredicate()),
                new GainLifeEffect(1)).withGainLink(GAIN_LINK));
        watcher = harness.addToBattlefieldAndReturn(player2, card);
        addCreatureReady(player1, new ProdigalPyromancer());
    }

    @Test
    @DisplayName("A source of the color chosen under the gain triggers the gained ability")
    void colorChosenUnderTheGainTriggers() {
        watcher.setChosenColor(CardColor.GREEN);
        watcher.updateChoices(GAIN_LINK, choices -> choices.withColor(CardColor.RED));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).anyMatch(entry -> watcher.getId().equals(entry.getSourcePermanentId())
                && GAIN_LINK.equals(entry.getGainLink()));
    }

    @Test
    @DisplayName("A source of the source's own chosen color doesn't trigger the gained ability")
    void ownChosenColorDoesNotTrigger() {
        watcher.setChosenColor(CardColor.RED);
        watcher.updateChoices(GAIN_LINK, choices -> choices.withColor(CardColor.GREEN));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).noneMatch(entry -> watcher.getId().equals(entry.getSourcePermanentId()));
    }
}
