package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.b.Brainspoil;
import com.github.laxika.magicalvibes.cards.b.BorosGuildmage;
import com.github.laxika.magicalvibes.cards.b.BorosSignet;
import com.github.laxika.magicalvibes.cards.f.FiremaneAngel;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.e.Entomb;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningStorm;
import com.github.laxika.magicalvibes.cards.n.NinjaOfTheDeepHours;
import com.github.laxika.magicalvibes.cards.p.PanglacialShinobi;
import com.github.laxika.magicalvibes.cards.t.TorrentElemental;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SuppressionField.class, BorosGuildmage.class, BorosSignet.class, Brainspoil.class,
        FiremaneAngel.class, Forest.class, LightningStorm.class, TorrentElemental.class, Entomb.class,
        GrizzlyBears.class, PanglacialShinobi.class, NinjaOfTheDeepHours.class})
class SuppressionFieldTest extends BaseCardTest {

    @Test
    void multipleFieldsAddTheirTaxes() {
        Permanent guildmage = harness.addToBattlefieldAndReturn(player1, new BorosGuildmage());
        harness.addToBattlefield(player1, new SuppressionField());
        harness.addToBattlefield(player2, new SuppressionField());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, guildmage.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 0, null, guildmage.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void transmuteSucceedsWhenTheTaxIsPaid() {
        harness.addToBattlefield(player2, new SuppressionField());
        harness.setHand(player1, List.of(new Brainspoil()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateHandAbility(player1, 0, null);

        assertThat(gd.stack).hasSize(1);
        harness.assertInGraveyard(player1, "Brainspoil");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void graveyardAbilitySucceedsWhenTheTaxIsPaid() {
        harness.addToBattlefield(player2, new SuppressionField());
        harness.setGraveyard(player1, List.of(new FiremaneAngel()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 8);

        harness.activateGraveyardAbility(player1, 0);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Firemane Angel");
        harness.assertNotInGraveyard(player1, "Firemane Angel");
    }

    @Test
    void taxesAnAbilityOfASpellOnTheStack() {
        harness.addToBattlefield(player1, new SuppressionField());
        LightningStorm storm = new LightningStorm();
        harness.setHand(player1, List.of(storm));
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.activateStackAbility(player2, storm.getId(), 0, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        harness.assertInHand(player2, "Forest");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A stack ability refused for its discard leaves the tax's mana in the pool")
    void refusedStackAbilityKeepsTheTaxMana() {
        harness.addToBattlefield(player1, new SuppressionField());
        LightningStorm storm = new LightningStorm();
        harness.setHand(player1, List.of(storm));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateStackAbility(player2, storm.getId(), 0, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must discard a land card");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(2);
        harness.assertInHand(player2, "Grizzly Bears");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Taxes library ninjutsu")
    void taxesLibraryNinjutsu() {
        PanglacialShinobi shinobi = searchForShinobiWhileAttacking(2);

        harness.handlePermanentChosen(player1, findPermanent(player1, "Grizzly Bears").getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(shinobi.getId()));
    }

    @Test
    @DisplayName("Library ninjutsu without the tax's mana is refused and keeps its attacker")
    void libraryNinjutsuWithoutTheTaxIsRefused() {
        searchForShinobiWhileAttacking(1);
        Permanent attacker = findPermanent(player1, "Grizzly Bears");

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, attacker.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Panglacial Shinobi"));
    }

    @Test
    @DisplayName("Taxes ninjutsu from the hand")
    void taxesNinjutsu() {
        Permanent attacker = attackUnblockedUnderSuppressionField();
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateHandAbility(player1, 0, attacker.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Ninja of the Deep Hours"));
    }

    @Test
    @DisplayName("Ninjutsu without the tax's mana is refused and keeps its attacker")
    void ninjutsuWithoutTheTaxIsRefused() {
        Permanent attacker = attackUnblockedUnderSuppressionField();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, attacker.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    /**
     * Attacks with a Grizzly Bears that isn't blocked, under an opponent's Suppression Field, with Ninja of the Deep
     * Hours (ninjutsu {1}{U}) in hand and {U} to pay with.
     */
    private Permanent attackUnblockedUnderSuppressionField() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        declareAttackers(List.of(0));
        harness.addToBattlefield(player2, new SuppressionField());
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new NinjaOfTheDeepHours()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        return attacker;
    }

    /**
     * Attacks with a Grizzly Bears, then searches with Entomb for a Panglacial Shinobi under a Suppression Field,
     * choosing it for library ninjutsu with {1}{U} and {@code extraMana} more to pay with.
     */
    private PanglacialShinobi searchForShinobiWhileAttacking(int extraMana) {
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        declareAttackers(List.of(0));
        harness.addToBattlefield(player2, new SuppressionField());
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        PanglacialShinobi shinobi = new PanglacialShinobi();
        harness.setHand(player1, List.of(new Entomb()));
        harness.setLibrary(player1, List.of(shinobi, new Forest()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1 + extraMana);
        harness.castAndResolveInstant(player1, 0);

        List<Card> found = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards();
        harness.handleCardChosen(player1, found.stream().map(Card::getId).toList().indexOf(shinobi.getId()));
        return shinobi;
    }

    @Test
    void taxesAnAbilityFromExile() {
        harness.addToBattlefield(player2, new SuppressionField());
        TorrentElemental elemental = new TorrentElemental();
        harness.setExile(player1, List.of(elemental));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateExileAbility(player1, elemental.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(elemental);
    }

    @Test
    @DisplayName("Taxes non-mana activated abilities by two generic mana")
    void taxesNonManaActivatedAbilities() {
        Permanent guildmage = harness.addToBattlefieldAndReturn(player1, new BorosGuildmage());
        harness.addToBattlefield(player2, new SuppressionField());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, guildmage.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 0, null, guildmage.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Does not tax mana abilities")
    void doesNotTaxManaAbilities() {
        harness.addToBattlefield(player1, new BorosSignet());
        harness.addToBattlefield(player2, new SuppressionField());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Taxes the controller's own non-mana activated abilities")
    void taxesControllersOwnNonManaActivatedAbilities() {
        Permanent guildmage = harness.addToBattlefieldAndReturn(player1, new BorosGuildmage());
        harness.addToBattlefield(player1, new SuppressionField());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, guildmage.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 0, null, guildmage.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Taxes non-mana activated abilities from hand")
    void taxesNonManaHandAbilities() {
        harness.addToBattlefield(player1, new SuppressionField());
        harness.setHand(player1, List.of(new Brainspoil()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Taxes non-mana activated abilities from the graveyard")
    void taxesNonManaGraveyardAbilities() {
        harness.addToBattlefield(player1, new SuppressionField());
        harness.setGraveyard(player1, List.of(new FiremaneAngel()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }
}
