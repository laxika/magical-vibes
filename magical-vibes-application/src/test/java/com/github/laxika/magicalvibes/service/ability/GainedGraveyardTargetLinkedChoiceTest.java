package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A graveyard-target activated ability its source gained from another object judges "target card of the chosen type"
 * by the type chosen under its gain only (CR 607.5a): never by the source's own chosen type. Ability 0 names the type
 * by a card filter, ability 1 as Dawn-Blessed Pennant's return does.
 */
@CardUsed({RagingGoblin.class, GrizzlyBears.class})
class GainedGraveyardTargetLinkedChoiceTest extends BaseCardTest {

    private static final String GAIN_LINK = LinkedScope.gainLink(UUID.randomUUID());
    private static final int FILTER_ABILITY = 0;
    private static final int PENNANT_ABILITY = 1;

    private Permanent source;
    private Card goblin;
    private Card bears;

    @BeforeEach
    void setUpSource() {
        Card card = new Card();
        card.setName("Gained Graveyard Returner");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{1}");
        card.addActivatedAbility(new ActivatedAbility(false, null,
                List.of(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                        new CardHasSourceChosenSubtypePredicate(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly())),
                "Return target card of the chosen type from your graveyard to your hand.")
                .withGainLink(GAIN_LINK));
        card.addActivatedAbility(new ActivatedAbility(false, null,
                List.of(ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.HAND)
                        .sourceChosenSubtype(true)
                        .targetGraveyard(true)
                        .build()),
                "Return target card of the chosen type from your graveyard to your hand.")
                .withGainLink(GAIN_LINK));
        source = harness.addToBattlefieldAndReturn(player1, card);
        source.setChosenSubtype(CardSubtype.BEAR);
        source.updateChoices(GAIN_LINK, choices -> choices.withSubtype(CardSubtype.GOBLIN));
        goblin = new RagingGoblin();
        bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(goblin, bears));
    }

    private void activateTargeting(int abilityIndex, Card target) {
        harness.activateAbilityWithGraveyardTargets(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(source), abilityIndex, List.of(target.getId()));
    }

    @Test
    @DisplayName("A card filter can target a card of the type chosen under the gain")
    void filterTargetsCardOfTypeChosenUnderTheGain() {
        activateTargeting(FILTER_ABILITY, goblin);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(goblin);
    }

    @Test
    @DisplayName("A card filter can't target a card of the source's own chosen type")
    void filterCannotTargetCardOfOwnChosenType() {
        assertThatThrownBy(() -> activateTargeting(FILTER_ABILITY, bears))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears);
    }

    @Test
    @DisplayName("A chosen-type return offers only the cards of the type chosen under the gain")
    void returnOffersOnlyCardsOfTypeChosenUnderTheGain() {
        var targets = harness.getValidTargetService().computeValidTargetsForAbility(gd, source.getCard(), source.getCard().getActivatedAbilities(Zone.BATTLEFIELD).get(PENNANT_ABILITY), player1.getId(), gd.playerBattlefields.get(player1.getId()).indexOf(source), List.of(), null);

        assertThat(targets.validGraveyardCardIds()).containsExactly(goblin.getId());
    }

    @Test
    @DisplayName("A chosen-type return can target a card of the type chosen under the gain")
    void returnTargetsCardOfTypeChosenUnderTheGain() {
        activateTargeting(PENNANT_ABILITY, goblin);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(goblin);
    }

    @Test
    @DisplayName("A chosen-type return can't target a card of the source's own chosen type")
    void returnCannotTargetCardOfOwnChosenType() {
        assertThatThrownBy(() -> activateTargeting(PENNANT_ABILITY, bears))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears);
    }
}
