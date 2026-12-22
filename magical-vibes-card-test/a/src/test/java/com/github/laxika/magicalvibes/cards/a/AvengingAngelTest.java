package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DuskmantleHouseOfShadow;
import com.github.laxika.magicalvibes.cards.e.Extinction;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.Reclaim;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AvengingAngel.class, DuskmantleHouseOfShadow.class, Extinction.class, Plains.class, Reclaim.class})
class AvengingAngelTest extends BaseCardTest {

    @Test
    @DisplayName("When it dies, its controller may put it on top of its owner's library")
    void diesAndMayBePutOnTopOfItsOwnersLibrary() {
        Card topCard = new Plains();
        harness.setLibrary(player1, List.of(topCard));
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new AvengingAngel());
        Card angelCard = angel.getCard();

        destroyAngelWithExtinction(player1);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(angelCard.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(angelCard.getId()));
    }

    @Test
    @DisplayName("Stays in its owner's graveyard if its controller declines")
    void diesAndMayRemainInItsOwnersGraveyard() {
        Card topCard = new Plains();
        harness.setLibrary(player1, List.of(topCard));
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new AvengingAngel());
        Card angelCard = angel.getCard();

        destroyAngelWithExtinction(player1);

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(topCard.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(angelCard.getId()));
    }

    @Test
    @DisplayName("Its controller makes the choice, but it goes to its owner's library")
    void controlledByOpponentStillReturnsToOwnersLibrary() {
        Card topCard = new Plains();
        harness.setLibrary(player1, List.of(topCard));
        Card angelCard = new AvengingAngel();
        angelCard.setOwnerId(player1.getId());
        harness.addToBattlefieldAndReturn(player2, angelCard);

        destroyAngelWithExtinction(player1);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(angelCard, topCard);
        assertThat(gd.playerDecks.get(player2.getId()))
                .noneMatch(card -> card.getId().equals(angelCard.getId()));
    }

    @Test
    @DisplayName("Can be put on top of an empty library")
    void diesAndReturnsToAnEmptyLibrary() {
        harness.setLibrary(player1, List.of());
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new AvengingAngel());
        Card angelCard = angel.getCard();

        destroyAngelWithExtinction(player1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(angelCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(angelCard);
        harness.assertNotOnBattlefield(player1, "Avenging Angel");
    }

    @Test
    @DisplayName("Stays in the graveyard if it left and returned there before its death ability resolved")
    void doesNotMoveIfItLeftTheGraveyardAndCameBack() {
        Card libraryCard = new Plains();
        harness.setLibrary(player1, List.of(libraryCard));
        Card angelCard = harness.addToBattlefieldAndReturn(player1, new AvengingAngel()).getCard();
        harness.addToBattlefield(player1, new DuskmantleHouseOfShadow());

        castExtinctionOnAngels(player1);
        harness.assertInGraveyard(player1, "Avenging Angel");
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new Reclaim()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, angelCard.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(angelCard, libraryCard);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, 0, null, player1.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Avenging Angel");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        harness.assertInGraveyard(player1, "Avenging Angel");
    }

    private void destroyAngelWithExtinction(Player caster) {
        castExtinctionOnAngels(caster);
        harness.passBothPriorities();
    }

    private void castExtinctionOnAngels(Player caster) {
        harness.castFromHand(caster, new Extinction(), "{4}{B}");
        harness.passBothPriorities();
        harness.handleListChoice(caster, "ANGEL");
    }
}
