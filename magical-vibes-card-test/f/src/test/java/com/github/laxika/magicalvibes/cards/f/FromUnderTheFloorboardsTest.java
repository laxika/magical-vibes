package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.r.RavensCrime;
import com.github.laxika.magicalvibes.cards.s.SphereOfResistance;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FromUnderTheFloorboards.class, RavensCrime.class, SphereOfResistance.class, Swamp.class})
class FromUnderTheFloorboardsTest extends BaseCardTest {

    private FromUnderTheFloorboards discardViaRavensCrime() {
        FromUnderTheFloorboards card = new FromUnderTheFloorboards();
        harness.setHand(player1, List.of(card));
        harness.setHand(player2, List.of(new RavensCrime()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.handleCardChosen(player1, 0);
        return card;
    }

    @Test
    @DisplayName("A normal cast creates three tapped 2/2 black Zombies and gains 3 life")
    void normalCastCreatesThreeTappedZombiesAndGainsThreeLife() {
        harness.setHand(player1, List.of(new FromUnderTheFloorboards()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(23);
        assertThat(zombies(player1)).hasSize(3).allMatch(Permanent::isTapped);
        assertThat(zombies(player1)).allSatisfy(token -> {
            assertThat(token.getCard().getType()).isEqualTo(CardType.CREATURE);
            assertThat(token.getCard().getColor()).isEqualTo(CardColor.BLACK);
            assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.ZOMBIE);
            assertThat(token.getCard().getPower()).isEqualTo(2);
            assertThat(token.getCard().getToughness()).isEqualTo(2);
        });
    }

    @Test
    @DisplayName("A madness cast creates X Zombies and gains X life")
    void madnessCastUsesXForTokensAndLife() {
        discardViaRavensCrime();
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.AlternateCastXValueChoice.class);
        harness.handleXValueChosen(player1, 4);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(24);
        assertThat(zombies(player1)).hasSize(4).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("A madness cast with X=0 creates no Zombies and gains no life")
    void madnessWithZeroXCreatesNoTokensAndGainsNoLife() {
        FromUnderTheFloorboards card = discardViaRavensCrime();
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(zombies(player1)).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.findExiledCard(card.getId())).isNull();
    }

    @Test
    @DisplayName("Declining the madness cast puts the card into its owner's graveyard")
    void decliningMadnessPutsDiscardedCardIntoGraveyard() {
        FromUnderTheFloorboards card = discardViaRavensCrime();
        assertThat(gd.findExiledCard(card.getId())).isNotNull();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.findExiledCard(card.getId())).isNull();
        harness.assertLife(player1, 20);
        assertThat(zombies(player1)).isEmpty();
    }

    @Test
    @DisplayName("Accepting the madness cast without enough mana puts the card into its owner's graveyard")
    void acceptingMadnessWithoutEnoughManaPutsCardIntoGraveyard() {
        FromUnderTheFloorboards card = discardViaRavensCrime();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.findExiledCard(card.getId())).isNull();
        harness.assertLife(player1, 20);
        assertThat(zombies(player1)).isEmpty();
    }

    @Test
    @DisplayName("A madness cast for {X}{B}{B} can be paid with lands tapped after X is asked for")
    void madnessCastPaidWithLandsTappedAtXPrompt() {
        givePlayer1Swamps(4);
        FromUnderTheFloorboards card = discardViaRavensCrime();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AlternateCastXValueChoice.class).maxValue())
                .isEqualTo(2);
        tapPlayer1Lands(4);
        harness.handleXValueChosen(player1, 2);
        harness.passBothPriorities();

        harness.assertLife(player1, 22);
        assertThat(zombies(player1)).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
    }

    @Test
    @DisplayName("Under Sphere of Resistance a madness cast for {X}{B}{B} costs {1} more")
    void madnessCastUnderSphereCostsOneMore() {
        givePlayer1Swamps(4);
        discardViaRavensCrime();
        harness.addToBattlefield(player2, new SphereOfResistance());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AlternateCastXValueChoice.class).maxValue())
                .isEqualTo(1);
        tapPlayer1Lands(4);
        harness.handleXValueChosen(player1, 1);
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
        assertThat(zombies(player1)).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Under Sphere of Resistance, {B}{B} can't pay a madness cast and the card goes to its owner's graveyard")
    void madnessCastUnderSphereWithoutIncreasePutsCardIntoGraveyard() {
        FromUnderTheFloorboards card = discardViaRavensCrime();
        harness.addToBattlefield(player2, new SphereOfResistance());
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.AlternateCastXValueChoice.class)).isNull();
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(2);
        assertThat(zombies(player1)).isEmpty();
    }

    private void givePlayer1Swamps(int count) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, new Swamp());
        }
    }

    /** Taps player1's first {@code count} permanents for mana while the X prompt is open (CR 601.2g). */
    private void tapPlayer1Lands(int count) {
        for (int i = 0; i < count; i++) {
            int index = i;
            harness.getGameService().tapPermanent(gd, player1, index);
        }
    }

    private List<Permanent> zombies(com.github.laxika.magicalvibes.model.Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
    }
}
