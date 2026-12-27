package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.n.Naturalize;
import com.github.laxika.magicalvibes.cards.a.ArmoredSkaab;
import com.github.laxika.magicalvibes.cards.h.HeartlessSummoning;
import com.github.laxika.magicalvibes.cards.m.MikaeusTheLunarch;
import com.github.laxika.magicalvibes.cards.p.PullFromEternity;
import com.github.laxika.magicalvibes.cards.r.RingsOfBrighthearth;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.v.VillageIronsmith;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BackFromTheBrink.class, GrizzlyBears.class, LlanowarElves.class, Shock.class,
        DryadArbor.class, Naturalize.class, PullFromEternity.class, MikaeusTheLunarch.class,
        HeartlessSummoning.class, ArmoredSkaab.class, VillageIronsmith.class, RingsOfBrighthearth.class})
class BackFromTheBrinkTest extends BaseCardTest {

    @Test
    @DisplayName("Prompts for graveyard exile cost choice when creature in graveyard")
    void promptsForGraveyardExileCost() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.GraveyardExileCostChoice.class);
    }

    @Test
    @DisplayName("Creates token copy of exiled creature after paying its mana cost")
    void createsTokenCopyOfExiledCreature() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        // Llanowar Elves costs {G}
        harness.setGraveyard(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);

        // Creature card should be exiled from graveyard
        harness.assertNotInGraveyard(player1, "Llanowar Elves");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Llanowar Elves"));

        // Resolve the ability
        harness.passBothPriorities();

        // Token copy of Llanowar Elves should be on the battlefield
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Llanowar Elves") && p.getCard().isToken());
    }

    @Test
    @DisplayName("A copy of the ability still knows the card exiled for the original's cost")
    void copyOfTheAbilityKnowsTheExiledCard() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.addToBattlefield(player1, new RingsOfBrighthearth());
        harness.setGraveyard(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Llanowar Elves")).hasSize(2);
    }

    @Test
    @DisplayName("Pays the exiled creature's mana cost — not free")
    void paysExiledCreatureManaCost() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        // Grizzly Bears costs {1}{G}
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();

        // Mana should be fully consumed
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
        // Token copy should be on battlefield
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Grizzly Bears") && p.getCard().isToken());
    }

    @Test
    @DisplayName("Fails without enough mana to pay exiled creature's cost")
    void failsWithoutEnoughMana() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        // Grizzly Bears costs {1}{G}, only provide 1 colorless
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("mana");
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Refuses a creature whose mana cost the player can't pay while another's could be paid")
    void refusesTheCreatureItCannotPayFor() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new ArmoredSkaab(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, null, null);

        assertThatThrownBy(() -> harness.handleGraveyardCardChosen(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("mana");
    }

    @Test
    @DisplayName("Fails without creature card in graveyard")
    void failsWithoutCreatureInGraveyard() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature");
    }

    @Test
    @DisplayName("Only creature cards qualify — non-creature cards are ignored")
    void onlyCreatureCardsQualify() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        // Only non-creature cards in graveyard
        harness.setGraveyard(player1, List.of(new Shock()));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature");
    }

    @Test
    @DisplayName("Can only be activated at sorcery speed")
    void sorcerySpeedOnly() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        // Move to opponent's turn — can't activate at sorcery speed
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Token copy has correct characteristics — name, power/toughness, types")
    void tokenCopyHasCorrectCharacteristics() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();

        var token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Grizzly Bears") && p.getCard().isToken())
                .findFirst().orElseThrow();

        assertThat(token.getCard().getPower()).isEqualTo(2);
        assertThat(token.getCard().getToughness()).isEqualTo(2);
        assertThat(token.getCard().getType()).isEqualTo(CardType.CREATURE);
    }

    @Test
    @DisplayName("Can activate multiple times with different creatures")
    void canActivateMultipleTimes() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new LlanowarElves(), new GrizzlyBears()));

        // First activation — exile Llanowar Elves ({G})
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Llanowar Elves") && p.getCard().isToken());

        // Second activation — exile Grizzly Bears ({1}{G}), now at index 0 since Elves was removed
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Grizzly Bears") && p.getCard().isToken());
    }
    @Test
    @DisplayName("A creature with no mana cost has an unpayable activation cost")
    void cannotPayAbsentManaCost() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new DryadArbor()));

        assertThatThrownBy(() -> {
            harness.activateAbility(player1, 0, null, null);
            harness.handleGraveyardCardChosen(player1, 0);
        }).isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Dryad Arbor");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot activate during combat on your own turn")
    void cannotActivateDuringCombat() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Llanowar Elves");
    }

    @Test
    @DisplayName("Cannot activate again while an ability is on the stack")
    void cannotActivateWithNonemptyStack() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new LlanowarElves(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The ability creates its token even if the enchantment is destroyed in response")
    void resolvesAfterSourceIsDestroyed() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);

        harness.setHand(player1, List.of(new Naturalize()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0,
                harness.getPermanentId(player1, "Back from the Brink"));
        harness.assertNotOnBattlefield(player1, "Back from the Brink");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Llanowar Elves") && p.getCard().isToken());
    }

    @Test
    @DisplayName("The token retains the copied creature's activated ability")
    void tokenCanUseCopiedManaAbility() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();

        var token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken()).findFirst().orElseThrow();
        token.setSummoningSick(false);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(token));

        assertThat(token.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("The token is created even if the exiled card leaves exile in response")
    void createsTokenAfterExiledCardLeavesExile() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        LlanowarElves elves = new LlanowarElves();
        harness.setGraveyard(player1, List.of(elves));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);

        harness.setHand(player1, List.of(new PullFromEternity()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, elves.getId());
        harness.assertInGraveyard(player1, "Llanowar Elves");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Llanowar Elves") && p.getCard().isToken());
    }

    @Test
    @DisplayName("X in the exiled card's mana cost is zero")
    void xInManaCostIsZero() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new MikaeusTheLunarch()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
        harness.passBothPriorities();

        // The token enters as a 0/0 with no counters and dies.
        harness.assertNotOnBattlefield(player1, "Mikaeus, the Lunarch");
    }

    @Test
    @DisplayName("Cost reductions for creature spells don't reduce the mana cost paid")
    void creatureSpellReductionDoesNotApply() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.addToBattlefield(player1, new HeartlessSummoning());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> {
            harness.activateAbility(player1, 0, null, null);
            harness.handleGraveyardCardChosen(player1, 0);
        }).isInstanceOf(IllegalStateException.class).hasMessageContaining("mana");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The copied creature's enters ability triggers for the token")
    void tokenEntersAbilityTriggers() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new ArmoredSkaab()));
        harness.setLibrary(player1, List.of(new Shock(), new Shock(), new Shock(), new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A double-faced card costs its front face's mana cost and its token can transform")
    void doubleFacedTokenEntersFrontFaceUpAndTransforms() {
        harness.addToBattlefield(player1, new BackFromTheBrink());
        harness.setGraveyard(player1, List.of(new VillageIronsmith()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Village Ironsmith");
        assertThat(token.getCard().isToken()).isTrue();
        assertThat(token.isTransformed()).isFalse();

        LastTurnFixtures.noSpellsCast(gd);
        advanceToUpkeep(player1);
        harness.passBothPriorities();

        // A token copy of a double-faced card has both faces (CR 707.8a).
        assertThat(token.isTransformed()).isTrue();
        assertThat(token.getCard().getName()).isEqualTo("Ironfang");
    }
}
