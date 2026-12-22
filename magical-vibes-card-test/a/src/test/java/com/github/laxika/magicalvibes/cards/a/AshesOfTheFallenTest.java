package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Conspiracy;
import com.github.laxika.magicalvibes.cards.e.ElvishEulogist;
import com.github.laxika.magicalvibes.cards.g.GristTheHungerTide;
import com.github.laxika.magicalvibes.cards.k.KamiOfEmptyGraves;
import com.github.laxika.magicalvibes.cards.k.KikusShadow;
import com.github.laxika.magicalvibes.cards.l.LysAlanaScarblade;
import com.github.laxika.magicalvibes.cards.r.RendingVines;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AshesOfTheFallen.class, ArabaMothrider.class, ElvishEulogist.class, LysAlanaScarblade.class,
        RendingVines.class, Conspiracy.class, GristTheHungerTide.class, KamiOfEmptyGraves.class, KikusShadow.class})
class AshesOfTheFallenTest extends BaseCardTest {

    @Test
    @DisplayName("Creature cards in your graveyard have the chosen creature type")
    void chosenTypeAppliesToCreatureCardsInYourGraveyard() {
        harness.addToBattlefield(player1, new ElvishEulogist());
        harness.setGraveyard(player1, List.of(new ArabaMothrider()));
        castAndChooseElf();

        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 2);
    }

    @Test
    @DisplayName("Creature cards in your hand don't have the chosen creature type")
    void chosenTypeDoesNotApplyToCreatureCardsInHand() {
        Permanent scarblade = addCreatureReady(player1, new LysAlanaScarblade());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ElvishEulogist());
        harness.setHand(player1, List.of(new AshesOfTheFallen(), new ArabaMothrider()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.ELF.name());

        int scarbladeIndex = gd.playerBattlefields.get(player1.getId()).indexOf(scarblade);
        assertThatThrownBy(() -> harness.activateAbility(player1, scarbladeIndex, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Creature cards in an opponent's graveyard don't have the chosen creature type")
    void chosenTypeDoesNotApplyToAnOpponentsGraveyard() {
        harness.addToBattlefield(player1, new ElvishEulogist());
        harness.setGraveyard(player2, List.of(new ArabaMothrider()));
        castAndChooseElf();

        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 1);
    }

    @Test
    @DisplayName("Noncreature cards in your graveyard don't have the chosen creature type")
    void chosenTypeDoesNotApplyToNoncreatureCardsInYourGraveyard() {
        harness.addToBattlefield(player1, new ElvishEulogist());
        harness.setGraveyard(player1, List.of(new AshesOfTheFallen()));
        castAndChooseElf();

        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 1);
    }

    @Test
    @DisplayName("Creature cards keep their other creature types")
    void choosingAnotherTypePreservesExistingCreatureTypes() {
        harness.addToBattlefield(player1, new ElvishEulogist());
        harness.setGraveyard(player1, List.of(new ElvishEulogist(), new ArabaMothrider()));
        harness.castFromHand(player1, new AshesOfTheFallen(), "{2}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.SAMURAI.name());

        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 2);
    }

    @Test
    @DisplayName("A second copy adds its chosen type without replacing the first copy's")
    void multipleCopiesAddTheirTypesWithoutReplacingEachOther() {
        harness.addToBattlefield(player1, new ElvishEulogist());
        harness.setGraveyard(player1, List.of(new ArabaMothrider()));
        castAndChooseElf();
        harness.castFromHand(player1, new AshesOfTheFallen(), "{2}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.SAMURAI.name());

        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 2);
    }

    @Test
    @DisplayName("The chosen type is lost as soon as Ashes of the Fallen is destroyed")
    void destroyingAshesBeforeResolutionRemovesTheGrantedType() {
        harness.addToBattlefield(player1, new ElvishEulogist());
        harness.setGraveyard(player1, List.of(new ArabaMothrider()));
        castAndChooseElf();
        Permanent ashes = findPermanent(player1, "Ashes of the Fallen");
        harness.setHand(player2, List.of(new RendingVines(), new ArabaMothrider(), new ArabaMothrider()));
        harness.setLibrary(player2, List.of(new ArabaMothrider()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.castInstant(player2, 0, ashes.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ashes);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 1);
    }

    @Test
    @DisplayName("With Spirit chosen, soulshift can return a creature card that isn't printed as a Spirit")
    void soulshiftCanTargetCreatureCardGivenSpiritType() {
        harness.addToBattlefield(player1, new KamiOfEmptyGraves());
        Card mothrider = new ArabaMothrider();
        harness.setGraveyard(player1, List.of(mothrider));
        harness.castFromHand(player1, new AshesOfTheFallen(), "{2}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.SPIRIT.name());

        harness.setHand(player1, List.of(new KikusShadow()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castAndResolveSorcery(player1, 0, 0, harness.getPermanentId(player1, "Kami of Empty Graves"));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(mothrider.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInHand(player1, "Araba Mothrider");
        harness.assertNotInGraveyard(player1, "Araba Mothrider");
    }

    @Test
    @DisplayName("Grist in your graveyard is a creature card, so it has the chosen creature type")
    void chosenTypeAppliesToCardThatIsACreatureOnlyOutsideTheBattlefield() {
        harness.addToBattlefield(player1, new ElvishEulogist());
        harness.setGraveyard(player1, List.of(new GristTheHungerTide()));
        castAndChooseElf();

        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 2);
    }

    @Test
    @DisplayName("A Conspiracy that entered later replaces the type given by Ashes of the Fallen")
    void laterConspiracyReplacesTheGrantedType() {
        harness.addToBattlefield(player1, new ElvishEulogist());
        harness.setGraveyard(player1, List.of(new ArabaMothrider()));
        castAndChooseElf();
        castConspiracyAndChooseSamurai();

        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Ashes of the Fallen adds its type after a Conspiracy that entered earlier")
    void ashesAddsItsTypeAfterAnEarlierConspiracy() {
        harness.addToBattlefield(player1, new ElvishEulogist());
        harness.setGraveyard(player1, List.of(new ArabaMothrider()));
        castConspiracyAndChooseSamurai();
        castAndChooseElf();

        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 2);
    }

    @Test
    @DisplayName("A face-down Ashes of the Fallen has no abilities, so it gives no creature type")
    void faceDownAshesGrantsNothing() {
        harness.addToBattlefield(player1, new ElvishEulogist());
        harness.setGraveyard(player1, List.of(new ArabaMothrider()));
        castAndChooseElf();
        findPermanent(player1, "Ashes of the Fallen").setFaceDown(2, 2, Set.of(CardType.CREATURE));

        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 1);
    }

    private void castAndChooseElf() {
        harness.castFromHand(player1, new AshesOfTheFallen(), "{2}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.ELF.name());
    }

    private void castConspiracyAndChooseSamurai() {
        harness.castFromHand(player1, new Conspiracy(), "{3}{B}{B}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.SAMURAI.name());
    }
}
