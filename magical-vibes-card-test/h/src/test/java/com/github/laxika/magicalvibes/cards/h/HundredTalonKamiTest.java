package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.k.KamiOfOldStone;
import com.github.laxika.magicalvibes.cards.k.KamiOfThePalaceFields;
import com.github.laxika.magicalvibes.cards.l.LanternKami;
import com.github.laxika.magicalvibes.cards.r.RendSpirit;
import com.github.laxika.magicalvibes.cards.s.SakuraTribeElder;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HundredTalonKami.class, RendSpirit.class, LanternKami.class, SakuraTribeElder.class,
        KamiOfOldStone.class, KamiOfThePalaceFields.class})
class HundredTalonKamiTest extends BaseCardTest {

    private void killKami() {
        harness.setHand(player1, List.of(new RendSpirit()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Hundred-Talon Kami"));
    }

    @Test
    @DisplayName("Soulshift targets a Spirit card with mana value 4 or less from its controller's graveyard")
    void soulshiftReturnsEligibleSpirit() {
        harness.addToBattlefield(player1, new HundredTalonKami());
        Card eligible = new LanternKami();
        Card boundary = new KamiOfOldStone();
        Card nonSpirit = new SakuraTribeElder();
        Card tooExpensive = new KamiOfThePalaceFields();
        Card opponentSpirit = new LanternKami();
        harness.setGraveyard(player1, List.of(eligible, boundary, nonSpirit, tooExpensive));
        harness.setGraveyard(player2, List.of(opponentSpirit));

        killKami();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(eligible.getId(), boundary.getId());

        harness.handleMultipleCardsChosen(player1, List.of(eligible.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInHand(player1, "Lantern Kami");
        harness.assertInGraveyard(player1, "Kami of Old Stone");
        harness.assertInGraveyard(player1, "Sakura-Tribe Elder");
        harness.assertInGraveyard(player1, "Kami of the Palace Fields");
        harness.assertInGraveyard(player2, "Lantern Kami");
    }

    @Test
    @DisplayName("Soulshift may be declined")
    void soulshiftCanBeDeclined() {
        harness.addToBattlefield(player1, new HundredTalonKami());
        Card eligible = new LanternKami();
        harness.setGraveyard(player1, List.of(eligible));

        killKami();

        harness.handleMultipleCardsChosen(player1, List.of(eligible.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Lantern Kami");
        harness.assertNotInHand(player1, "Lantern Kami");
    }

    @Test
    @DisplayName("Soulshift does not trigger a graveyard choice without a legal target")
    void noEligibleTargetMeansNoChoice() {
        harness.addToBattlefield(player1, new HundredTalonKami());
        harness.setGraveyard(player1, List.of(new SakuraTribeElder(), new KamiOfThePalaceFields()));

        killKami();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
    }
    @Test
    @DisplayName("Soulshift returns a Spirit at the mana value four boundary")
    void soulshiftReturnsManaValueFourSpirit() {
        harness.addToBattlefield(player1, new HundredTalonKami());
        Card boundary = new KamiOfOldStone();
        harness.setGraveyard(player1, List.of(boundary));

        killKami();

        harness.handleMultipleCardsChosen(player1, List.of(boundary.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInHand(player1, "Kami of Old Stone");
        harness.assertNotInGraveyard(player1, "Kami of Old Stone");
        harness.assertInGraveyard(player1, "Hundred-Talon Kami");
        harness.assertNotInHand(player1, "Hundred-Talon Kami");
    }

    @Test
    @DisplayName("An opponent's Kami returns a Spirit to that opponent's hand")
    void opponentsSoulshiftUsesOpponentsGraveyardAndHand() {
        harness.addToBattlefield(player2, new HundredTalonKami());
        Card eligible = new LanternKami();
        Card otherPlayersSpirit = new KamiOfOldStone();
        harness.setGraveyard(player2, List.of(eligible));
        harness.setGraveyard(player1, List.of(otherPlayersSpirit));
        harness.setHand(player1, List.of(new RendSpirit()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player1, 0,
                harness.getPermanentId(player2, "Hundred-Talon Kami"));

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(eligible.getId());

        harness.handleMultipleCardsChosen(player2, List.of(eligible.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        harness.assertInHand(player2, "Lantern Kami");
        harness.assertNotInHand(player1, "Lantern Kami");
        harness.assertNotInGraveyard(player2, "Lantern Kami");
        harness.assertInGraveyard(player1, "Kami of Old Stone");
        harness.assertInGraveyard(player2, "Hundred-Talon Kami");
    }

    @Test
    @DisplayName("The target has to be chosen though the return is optional")
    void targetHasToBeChosen() {
        harness.addToBattlefield(player1, new HundredTalonKami());
        harness.setGraveyard(player1, List.of(new LanternKami()));

        killKami();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }
}
