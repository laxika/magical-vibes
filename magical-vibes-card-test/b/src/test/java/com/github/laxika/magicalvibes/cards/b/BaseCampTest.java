package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.a.AnointerPriest;
import com.github.laxika.magicalvibes.cards.j.JwariDisruption;
import com.github.laxika.magicalvibes.cards.s.SeaGateBanneret;
import com.github.laxika.magicalvibes.cards.s.SeaGateColossus;
import com.github.laxika.magicalvibes.cards.u.UniversalAutomaton;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnointerPriest.class, BaseCamp.class, JwariDisruption.class, SeaGateBanneret.class, SeaGateColossus.class,
        UniversalAutomaton.class})
class BaseCampTest extends BaseCardTest {

    @Test
    @DisplayName("Its party mana records that a source able to make more than one color produced it")
    void partyManaRecordsAMulticoloredSource() {
        harness.addToBattlefield(player1, new BaseCamp());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "WHITE");

        assertThat(gd.playerManaPools.get(player1.getId()).getSourceMana(ManaSourceTrait.MULTICOLORED, ManaColor.WHITE))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("Its party mana can't activate an ability of a Cleric card in a graveyard")
    void partyManaCannotActivateAbilityOfClericCardInGraveyard() {
        harness.addToBattlefield(player1, new BaseCamp());
        harness.setGraveyard(player1, List.of(new AnointerPriest()));
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "WHITE");
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Anointer Priest");

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateGraveyardAbility(player1, 0);

        harness.assertNotInGraveyard(player1, "Anointer Priest");
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedManaTotal(
                r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities)).isEqualTo(1);
    }

    @Test
    @DisplayName("Its party mana can't pay a cost asked for while a spell resolves, even to save a Warrior spell")
    void partyManaCannotPayResolutionCost() {
        harness.forceActivePlayer(player2);
        harness.addToBattlefield(player2, new BaseCamp());
        SeaGateBanneret banneret = new SeaGateBanneret();
        harness.castFromHand(player2, banneret, "{W}");
        harness.activateAbility(player2, 0, 1, null, null);
        harness.handleListChoice(player2, "WHITE");

        harness.setHand(player1, List.of(new JwariDisruption()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.passPriority(player2);
        harness.castInstant(player1, 0, 0, banneret.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        harness.assertInGraveyard(player2, "Sea Gate Banneret");
        harness.assertNotOnBattlefield(player2, "Sea Gate Banneret");
    }

    @Test
    @DisplayName("Its party mana casts a creature spell with changeling")
    void partyManaCastsChangelingSpell() {
        harness.addToBattlefield(player1, new BaseCamp());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "RED");
        harness.setHand(player1, List.of(new UniversalAutomaton()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Universal Automaton");
    }

    @Test
    @DisplayName("Its party mana casts a Warrior spell")
    void producedRestrictedManaCastsRealWarrior() {
        harness.addToBattlefield(player1, new BaseCamp());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "WHITE");
        harness.setHand(player1, List.of(new SeaGateBanneret()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Sea Gate Banneret");
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedManaTotal(r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities m && m.subtypes().contains(CardSubtype.WARRIOR))).isZero();
    }

    @Test
    @DisplayName("Its party mana pays part of the generic cost of a colorless Warrior spell")
    void producedRestrictedManaPaysGenericCostOfColorlessWarrior() {
        harness.addToBattlefield(player1, new BaseCamp());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "BLUE");
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.setHand(player1, List.of(new SeaGateColossus()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Sea Gate Colossus");
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedManaTotal(r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities m && m.subtypes().contains(CardSubtype.WARRIOR))).isZero();
    }

    @Test
    @DisplayName("Its party mana activates an ability of a Warrior on the battlefield")
    void producedRestrictedManaActivatesRealWarriorAbility() {
        harness.addToBattlefield(player1, new BaseCamp());
        harness.addToBattlefield(player1, new SeaGateBanneret());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "WHITE");
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        Permanent warrior = findPermanent(player1, "Sea Gate Banneret");
        int powerBefore = gqs.getEffectivePower(gd, warrior);
        int toughnessBefore = gqs.getEffectiveToughness(gd, warrior);

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, warrior)).isEqualTo(powerBefore + 1);
        assertThat(gqs.getEffectiveToughness(gd, warrior)).isEqualTo(toughnessBefore + 1);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedManaTotal(r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities m && m.subtypes().contains(CardSubtype.WARRIOR))).isZero();
    }

    private static Card createCreature(String name, String manaCost, CardColor color, CardSubtype subtype) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost(manaCost);
        card.setColor(color);
        card.setPower(2);
        card.setToughness(2);
        card.setSubtypes(List.of(subtype));
        return card;
    }

    private static Card createCreatureWithRedAbility(String name, CardSubtype subtype) {
        Card card = createCreature(name, "{2}", CardColor.RED, subtype);
        card.addActivatedAbility(new ActivatedAbility(
                false, "{R}", List.of(new GainLifeEffect(3)), "{R}: You gain 3 life."));
        return card;
    }

    @Test
    @DisplayName("Base Camp enters tapped and adds colorless mana")
    void entersTappedAndAddsColorlessMana() {
        harness.setHand(player1, List.of(new BaseCamp()));
        harness.playLand(player1, 0);
        Permanent land = findPermanent(player1, "Base Camp");

        assertThat(land.isTapped()).isTrue();

        land.untap();
        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Restricted mana is limited to the four party subtypes")
    void restrictedManaSupportsPartySubtypes() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new BaseCamp());
        land.untap();

        harness.activateAbility(player1, 0, 1, null, null);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "GREEN");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.GREEN)).isZero();
        assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities m && m.subtypes().stream().anyMatch(Set.of(CardSubtype.CLERIC, CardSubtype.ROGUE, CardSubtype.WARRIOR, CardSubtype.WIZARD)::contains), ManaColor.GREEN)).isEqualTo(1);

        harness.setHand(player1, List.of(createCreature("Test Wizard", "{G}", CardColor.GREEN, CardSubtype.WIZARD)));
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(pool.getRestrictedManaTotal(r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities m && m.subtypes().stream().anyMatch(Set.of(CardSubtype.CLERIC, CardSubtype.ROGUE, CardSubtype.WARRIOR, CardSubtype.WIZARD)::contains))).isZero();
    }

    @Test
    @DisplayName("Restricted mana cannot cast a non-party creature")
    void restrictedManaCannotCastNonPartyCreature() {
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.SubtypeSpellsOrAbilities(Set.of(CardSubtype.CLERIC, CardSubtype.ROGUE, CardSubtype.WARRIOR, CardSubtype.WIZARD), false).applyTo(pool, ManaColor.GREEN, 1);

        harness.setHand(player1, List.of(createCreature("Test Elf", "{G}", CardColor.GREEN, CardSubtype.ELF)));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Restricted mana can pay for a party creature's activated ability")
    void restrictedManaCanPayPartyAbility() {
        harness.addToBattlefield(player1, createCreatureWithRedAbility("Ability Rogue", CardSubtype.ROGUE));
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.SubtypeSpellsOrAbilities(Set.of(CardSubtype.CLERIC, CardSubtype.ROGUE, CardSubtype.WARRIOR, CardSubtype.WIZARD), false).applyTo(pool, ManaColor.RED, 1);

        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 3);
        assertThat(pool.getRestrictedManaTotal(r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities m && m.subtypes().stream().anyMatch(Set.of(CardSubtype.CLERIC, CardSubtype.ROGUE, CardSubtype.WARRIOR, CardSubtype.WIZARD)::contains))).isZero();
    }

    @Test
    @DisplayName("Restricted mana cannot pay for a non-party ability")
    void restrictedManaCannotPayNonPartyAbility() {
        harness.addToBattlefield(player1, createCreatureWithRedAbility("Ability Elf", CardSubtype.ELF));
        new ManaRestriction.SubtypeSpellsOrAbilities(Set.of(CardSubtype.CLERIC, CardSubtype.ROGUE, CardSubtype.WARRIOR, CardSubtype.WIZARD), false).applyTo(gd.playerManaPools.get(player1.getId()), ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }
}
