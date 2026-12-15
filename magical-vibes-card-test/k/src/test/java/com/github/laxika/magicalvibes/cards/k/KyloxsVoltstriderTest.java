package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.m.MemorysJourney;
import com.github.laxika.magicalvibes.cards.m.MorbidPlunder;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KyloxsVoltstrider.class, GrizzlyBears.class, DarkRitual.class, BonecrusherGiant.class})
class KyloxsVoltstriderTest extends BaseCardTest {

    @Test
    void crewAnimatesVoltstrider() {
        Permanent voltstrider = addVoltstriderReady();
        addCreatureReady(player1, new GrizzlyBears());

        crewVoltstrider();

        assertThat(gqs.isCreature(gd, voltstrider)).isTrue();
        assertThat(gd.animatedByFloatingEffect(voltstrider.getId())).isTrue();
    }

    @Test
    void collectingEvidenceActivatesWithoutCrewAndPaysBeforeResolution() {
        Permanent voltstrider = addVoltstriderReady();
        List<Card> evidence = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        harness.setGraveyard(player1, evidence);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleMultipleCardsChosen(player1, evidence.stream().map(Card::getId).toList());

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getCardsExiledByPermanent(voltstrider.getId())).containsExactlyInAnyOrderElementsOf(evidence);
        assertThat(gqs.isCreature(gd, voltstrider)).isFalse();
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, voltstrider)).isTrue();
    }

    @Test
    void attackingDoesNotOfferToCollectEvidence() {
        addVoltstriderReady();
        addCreatureReady(player1, new GrizzlyBears());
        List<Card> evidence = List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        harness.setGraveyard(player1, evidence);
        crewVoltstrider();

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(evidence);
    }

    @Test
    void attackingOffersOneExiledInstantOrSorceryForItsNormalCostAndBottomsIt() {
        Permanent voltstrider = addVoltstriderReady();
        addCreatureReady(player1, new GrizzlyBears());
        DarkRitual ritual = new DarkRitual();
        GrizzlyBears exiledCreature = new GrizzlyBears();
        GrizzlyBears libraryCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(libraryCard));
        gd.addToExile(player1.getId(), ritual, voltstrider.getId());
        gd.addToExile(player1.getId(), exiledCreature, voltstrider.getId());
        harness.addMana(player1, ManaColor.BLACK, 1);
        crewVoltstrider();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.findExiledCard(ritual.getId())).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == ritual);

        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard, ritual);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(ritual);
        assertThat(gd.findExiledCard(exiledCreature.getId())).isNotNull();
    }

    @Test
    void acceptingOneCastDoesNotOfferTheOtherLinkedSpell() {
        Permanent voltstrider = addVoltstriderReady();
        addCreatureReady(player1, new GrizzlyBears());
        DarkRitual first = new DarkRitual();
        DarkRitual second = new DarkRitual();
        gd.addToExile(player1.getId(), first, voltstrider.getId());
        gd.addToExile(player1.getId(), second, voltstrider.getId());
        harness.addMana(player1, ManaColor.BLACK, 2);
        crewVoltstrider();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.getCardsExiledByPermanent(voltstrider.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).containsAnyOf(first, second);
    }

    @Test
    void decliningCastLeavesTheSpellExiled() {
        Permanent voltstrider = addVoltstriderReady();
        addCreatureReady(player1, new GrizzlyBears());
        DarkRitual ritual = new DarkRitual();
        gd.addToExile(player1.getId(), ritual, voltstrider.getId());
        crewVoltstrider();

        declareAttackers(List.of(0));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> harness.handleMayAbilityChosen(player1, false));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getCardsExiledByPermanent(voltstrider.getId())).containsExactly(ritual);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
    }

    @Test
    @DisplayName("An exiled creature card with an instant Adventure is offered and cast only as that Adventure")
    void creatureCardWithInstantAdventureIsCastOnlyAsItsAdventure() {
        Permanent voltstrider = addVoltstriderReady();
        addCreatureReady(player1, new GrizzlyBears());
        BonecrusherGiant giant = new BonecrusherGiant();
        gd.addToExile(player1.getId(), giant, voltstrider.getId());
        crewVoltstrider();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 3);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getName()).isEqualTo("Stomp");
            assertThat(entry.getPhysicalCard()).isSameAs(giant);
            assertThat(entry.isCastWithAdventure()).isTrue();
        });
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
    }

    @Test
    @CardUsed(MorbidPlunder.class)
    @DisplayName("An exiled spell with graveyard targets has them chosen before its mana is paid")
    void exiledSpellChoosesGraveyardTargetsBeforePaying() {
        Permanent voltstrider = addVoltstriderReady();
        addCreatureReady(player1, new GrizzlyBears());
        MorbidPlunder plunder = new MorbidPlunder();
        GrizzlyBears graveyardBears = new GrizzlyBears();
        gd.addToExile(player1.getId(), plunder, voltstrider.getId());
        harness.setGraveyard(player1, List.of(graveyardBears));
        harness.addMana(player1, ManaColor.BLACK, 3);
        crewVoltstrider();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        // Its targets are chosen before its mana cost is paid (CR 601.2c, 601.2h).
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds())
                .containsExactly(graveyardBears.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(3);

        harness.handleMultipleCardsChosen(player1, List.of(graveyardBears.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == plunder);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(graveyardBears);
        assertThat(gd.playerDecks.get(player1.getId())).contains(plunder);
    }

    @Test
    @CardUsed(MorbidPlunder.class)
    @DisplayName("An exiled spell with graveyard targets that can't be paid once they are chosen stays exiled")
    void exiledSpellWithGraveyardTargetsThatCannotBePaidStaysExiled() {
        Permanent voltstrider = addVoltstriderReady();
        addCreatureReady(player1, new GrizzlyBears());
        MorbidPlunder plunder = new MorbidPlunder();
        GrizzlyBears graveyardBears = new GrizzlyBears();
        gd.addToExile(player1.getId(), plunder, voltstrider.getId());
        harness.setGraveyard(player1, List.of(graveyardBears));
        crewVoltstrider();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(graveyardBears.getId()));

        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == plunder);
        assertThat(gd.getCardsExiledByPermanent(voltstrider.getId())).containsExactly(plunder);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(graveyardBears);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed(MemorysJourney.class)
    @DisplayName("An exiled spell targeting a player and graveyard cards has them all chosen before its mana is paid")
    void exiledSpellChoosesPlayerAndGraveyardTargetsBeforePaying() {
        Permanent voltstrider = addVoltstriderReady();
        addCreatureReady(player1, new GrizzlyBears());
        MemorysJourney journey = new MemorysJourney();
        GrizzlyBears graveyardBears = new GrizzlyBears();
        gd.addToExile(player1.getId(), journey, voltstrider.getId());
        harness.setGraveyard(player1, List.of(graveyardBears));
        harness.addMana(player1, ManaColor.BLUE, 2);
        crewVoltstrider();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());

        // Its targets are chosen before its mana cost is paid (CR 601.2c, 601.2h).
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds())
                .containsExactly(graveyardBears.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(2);

        harness.handleMultipleCardsChosen(player1, List.of(graveyardBears.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == journey);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(graveyardBears);
        assertThat(gd.playerDecks.get(player1.getId())).contains(graveyardBears, journey);
    }

    private Permanent addVoltstriderReady() {
        return addCreatureReady(player1, new KyloxsVoltstrider());
    }

    private void crewVoltstrider() {
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
    }
}
