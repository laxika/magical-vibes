package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsChosenPermanentPredicate;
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
 * A triggered ability its source gained from another object judges "the chosen creature" of its trigger condition
 * by the choice made under its gain only ({@code TriggerMatcher}, CR 607.5, 607.5a): never by the source's own
 * choice of that pair.
 */
@CardUsed(GrizzlyBears.class)
class GainedTriggerLinkedChoiceTest extends BaseCardTest {

    private static final String GAIN_LINK = LinkedScope.gainLink(UUID.randomUUID());

    private Permanent watcher;
    private Permanent ownChoice;
    private Permanent gainedChoice;

    @BeforeEach
    void setUpWatcher() {
        Card card = new Card();
        card.setName("Gained Watcher");
        card.setType(CardType.ENCHANTMENT);
        card.setManaCost("{1}");
        card.addTriggeredAbility(new TriggeredAbility(
                Triggers.creatureDies(new PermanentIsChosenPermanentPredicate(), ObjectRelation.ANY),
                new GainLifeEffect(1)).withGainLink(GAIN_LINK));
        watcher = harness.addToBattlefieldAndReturn(player1, card);
        ownChoice = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        gainedChoice = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        watcher.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, ownChoice.getId());
        watcher.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, gainedChoice.getId(), GAIN_LINK);
    }

    @Test
    @DisplayName("The creature chosen under the gain dying triggers the gained ability")
    void choiceUnderTheGainTriggers() {
        harness.sacrifice(gainedChoice);

        assertThat(gd.stack).anyMatch(entry -> watcher.getId().equals(entry.getSourcePermanentId())
                && GAIN_LINK.equals(entry.getGainLink()));
    }

    @Test
    @DisplayName("The source's own chosen creature dying doesn't trigger the gained ability")
    void ownChoiceDoesNotTrigger() {
        harness.sacrifice(ownChoice);

        assertThat(gd.stack).noneMatch(entry -> watcher.getId().equals(entry.getSourcePermanentId()));
    }
}
