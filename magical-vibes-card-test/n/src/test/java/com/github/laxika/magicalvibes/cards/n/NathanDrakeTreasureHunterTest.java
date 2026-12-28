package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HalvarGodOfBattle;
import com.github.laxika.magicalvibes.cards.l.LindblumIndustrialRegency;
import com.github.laxika.magicalvibes.cards.m.MageSiege;
import com.github.laxika.magicalvibes.cards.p.PyriteSpellbomb;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Stomp;
import com.github.laxika.magicalvibes.cards.t.ThoughtKnotSeer;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.cards.z.ZofShade;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({NathanDrakeTreasureHunter.class, Divination.class, GrizzlyBears.class, ZofShade.class,
        TurnToFrog.class, ThoughtKnotSeer.class, PyriteSpellbomb.class, LindblumIndustrialRegency.class,
        MageSiege.class, BonecrusherGiant.class, Stomp.class, Shock.class, HalvarGodOfBattle.class})
class NathanDrakeTreasureHunterTest extends BaseCardTest {

    @Test
    @DisplayName("losing all abilities removes the permission to spend any color on opposing spells")
    void losingAbilitiesRemovesSpellManaPermission() {
        Permanent nathan = addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card opposingSpell = new ZofShade();
        opposingSpell.setOwnerId(player2.getId());
        harness.setHand(player1, List.of(new TurnToFrog(), opposingSpell));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, nathan.getId());
        harness.addMana(player1, ManaColor.WHITE, 4);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
    }

    @Test
    @DisplayName("the attack trigger permits only one spell to be cast")
    void cannotChooseBothExiledSpells() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card ownSpell = new Divination();
        Card opposingSpell = new ZofShade();
        harness.setLibrary(player1, List.of(ownSpell));
        harness.setLibrary(player2, List.of(opposingSpell));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.addMana(player1, ManaColor.BLACK, 4);

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(ownSpell.getId(), opposingSpell.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(ownSpell);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(opposingSpell);
    }

    @Test
    @DisplayName("casting an opposing spell from the attack trigger pays its mana cost")
    void attackTriggerRequiresManaPayment() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card opposingSpell = new ZofShade();
        opposingSpell.setOwnerId(player2.getId());
        harness.setLibrary(player1, List.of());
        harness.setLibrary(player2, List.of(opposingSpell));
        harness.addMana(player1, ManaColor.WHITE, 4);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(opposingSpell.getId()));

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.stack).anySatisfy(entry ->
                assertThat(entry.getCard().getId()).isEqualTo(opposingSpell.getId()));
    }

    @Test
    @DisplayName("a sorcery cast from the attack trigger goes to its owner's graveyard as it resolves")
    void castSorceryGoesToGraveyard() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card ownSpell = new Divination();
        harness.setLibrary(player1, List.of(ownSpell, new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.setLibrary(player2, List.of());
        harness.addMana(player1, ManaColor.BLUE, 3);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(ownSpell.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ownSpell);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(ownSpell);
    }

    @Test
    @DisplayName("a targeted spell whose mana can't be paid after its target is chosen stays in exile")
    void unpaidTargetedSpellStaysExiled() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card opposingSpell = new Shock();
        opposingSpell.setOwnerId(player2.getId());
        harness.setLibrary(player1, List.of());
        harness.setLibrary(player2, List.of(opposingSpell));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(opposingSpell.getId()));
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(opposingSpell);
        assertThat(gd.stack).noneSatisfy(entry ->
                assertThat(entry.getCard().getId()).isEqualTo(opposingSpell.getId()));
    }

    @Test
    @DisplayName("an exiled town is offered and cast as its Adventure")
    void castsExiledTownAsItsAdventure() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card town = new LindblumIndustrialRegency();
        town.setOwnerId(player2.getId());
        harness.setLibrary(player1, List.of());
        harness.setLibrary(player2, List.of(town));
        harness.addMana(player1, ManaColor.RED, 3);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(town.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(findPermanents(player1, "Wizard")).hasSize(1);
        assertThat(gd.findExiledCard(town.getId())).isNotNull();
        harness.assertNotOnBattlefield(player1, "Lindblum, Industrial Regency");
    }

    @Test
    @DisplayName("an exiled modal double-faced card may be cast as its back face for that face's cost")
    void castsExiledModalDoubleFacedCardAsItsBackFace() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card halvar = new HalvarGodOfBattle();
        halvar.setOwnerId(player2.getId());
        harness.setLibrary(player1, List.of());
        harness.setLibrary(player2, List.of(halvar));
        harness.addMana(player1, ManaColor.WHITE, 2);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(halvar.getId()));
        assertThat(harness.optionLabels(player1))
                .containsExactly("Cast Halvar, God of Battle", "Cast Sword of the Realms");
        harness.handleListChoice(player1, "Cast Sword of the Realms");
        assertThat(gd.stack).singleElement().satisfies(entry ->
                assertThat(entry.getCard().getName()).isEqualTo("Sword of the Realms"));
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.assertOnBattlefield(player1, "Sword of the Realms");
        harness.assertNotOnBattlefield(player1, "Halvar, God of Battle");
        assertThat(gd.findExiledCard(halvar.getId())).isNull();
    }

    @Test
    @DisplayName("an exiled adventurer creature card may be cast as its Adventure")
    void castsExiledAdventurerCardAsItsAdventure() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card giant = new BonecrusherGiant();
        giant.setOwnerId(player2.getId());
        harness.setLibrary(player1, List.of());
        harness.setLibrary(player2, List.of(giant));
        harness.addMana(player1, ManaColor.RED, 2);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(giant.getId()));
        assertThat(harness.optionLabels(player1)).containsExactly("Cast Bonecrusher Giant", "Cast Stomp");
        harness.handleListChoice(player1, "Cast Stomp");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        // Stomp's 2 damage, then Nathan Drake's 3 combat damage.
        harness.assertLife(player2, 15);
        assertThat(gd.findExiledCard(giant.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, giant.getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("declining to cast leaves both cards in exile")
    void mayDeclineToCast() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card ownSpell = new Divination();
        Card opposingSpell = new ZofShade();
        harness.setLibrary(player1, List.of(ownSpell));
        harness.setLibrary(player2, List.of(opposingSpell));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(ownSpell);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(opposingSpell);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("attacking exiles the top card of each library and offers every exiled spell")
    void attackingExilesTopCardsAndOffersSpells() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card ownSpell = new Divination();
        Card opposingSpell = new GrizzlyBears();
        harness.setLibrary(player1, List.of(ownSpell));
        harness.setLibrary(player2, List.of(opposingSpell));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(ownSpell);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(opposingSpell);
        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(ownSpell.getId(), opposingSpell.getId());
    }

    @Test
    @DisplayName("lets its controller use any mana for spells they do not own")
    void castsNonOwnedSpellWithAnyMana() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card opposingSpell = new GrizzlyBears();
        opposingSpell.setOwnerId(player2.getId());
        harness.setHand(player1, List.of(opposingSpell));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("lets its controller use any mana for abilities of non-owned permanents")
    void activatesNonOwnedPermanentAbilityWithAnyMana() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        ZofShade opposingPermanent = new ZofShade();
        opposingPermanent.setOwnerId(player2.getId());
        Permanent zofShade = harness.addToBattlefieldAndReturn(player1, opposingPermanent);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gqs.getEffectivePower(gd, zofShade)).isEqualTo(4);
    }

    @Test
    @DisplayName("colored mana can't pay the {C} of a spell they do not own")
    void coloredManaCannotPayColorlessSymbolOfNonOwnedSpell() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card opposingSpell = new ThoughtKnotSeer();
        opposingSpell.setOwnerId(player2.getId());
        harness.setHand(player1, List.of(opposingSpell));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 4);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
    }

    @Test
    @DisplayName("colorless mana pays the {C} of a spell they do not own, other mana the rest")
    void colorlessManaPaysColorlessSymbolOfNonOwnedSpell() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        Card opposingSpell = new ThoughtKnotSeer();
        opposingSpell.setOwnerId(player2.getId());
        harness.setHand(player1, List.of(opposingSpell));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.stack).anySatisfy(entry ->
                assertThat(entry.getCard().getId()).isEqualTo(opposingSpell.getId()));
    }

    @Test
    @DisplayName("lets its controller use any mana for abilities of a noncreature permanent they do not own")
    void activatesNonOwnedNoncreatureAbilityWithAnyMana() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        PyriteSpellbomb spellbomb = new PyriteSpellbomb();
        spellbomb.setOwnerId(player2.getId());
        harness.addToBattlefield(player1, spellbomb);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("does not let any mana pay abilities of a permanent they own")
    void doesNotCoverOwnedPermanentAbilities() {
        addCreatureReady(player1, new NathanDrakeTreasureHunter());
        harness.addToBattlefield(player1, new PyriteSpellbomb());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
    }
}
