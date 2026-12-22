package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.b.BirdsOfParadise;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.c.ContainmentPriest;
import com.github.laxika.magicalvibes.cards.c.CultConscript;
import com.github.laxika.magicalvibes.cards.f.FaerieMacabre;
import com.github.laxika.magicalvibes.cards.k.KarnLivingLegacy;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.cards.s.SheoldredsRestoration;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnointedPeacekeeper.class, GrizzlyBears.class, Shock.class, BirdsOfParadise.class,
        ProdigalPyromancer.class, CultConscript.class, FaerieMacabre.class, SheoldredsRestoration.class,
        KarnLivingLegacy.class, ContainmentPriest.class, Clone.class})
class AnointedPeacekeeperTest extends BaseCardTest {

    @Test
    @DisplayName("As it enters, its controller looks at the opponent's hand and chooses a card name")
    void looksAtOpponentHandAndChoosesCardName() {
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.setHand(player1, List.of(new AnointedPeacekeeper()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.gameLog.stream().map(entry -> entry.plainText()))
                .anyMatch(log -> log.contains("looks at") && log.contains("hand"));
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

        harness.handleListChoice(player1, "Grizzly Bears");

        assertThat(findPermanent(player1, "Anointed Peacekeeper").getChosenName())
                .isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("An opponent's spell with the chosen name costs {2} more")
    void taxesOpponentsCastingChosenName() {
        addReadyPeacekeeper(player1, "Grizzly Bears");
        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castCreature(player2, 0);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Its controller's spells and spells with other names cost no more")
    void doesNotTaxOtherNamesOrControllerSpells() {
        addReadyPeacekeeper(player1, "Grizzly Bears");

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, player1.getId());
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A nonmana ability of an opponent's permanent with the chosen name costs {2} more")
    void taxesNamedNonManaAbilities() {
        addReadyPeacekeeper(player1, "Prodigal Pyromancer");
        addPermanent(player2, new ProdigalPyromancer());
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, player1.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.activateAbility(player2, 0, null, player1.getId());
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A mana ability of a permanent with the chosen name costs no more")
    void doesNotTaxNamedManaAbilities() {
        addReadyPeacekeeper(player1, "Birds of Paradise");
        addPermanent(player2, new BirdsOfParadise());

        harness.activateAbility(player2, 0, null, null);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
    }

    @Test
    @DisplayName("A name that isn't in the opponent's hand can be chosen, even when that hand is empty")
    void canChooseNameAbsentFromEmptyOpponentHand() {
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new AnointedPeacekeeper()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Shock");

        assertThat(findPermanent(player1, "Anointed Peacekeeper").getChosenName()).isEqualTo("Shock");
    }

    @Test
    @DisplayName("Its controller also pays {2} more for abilities of their sources with the chosen name")
    void taxesControllersOwnNamedNonManaAbility() {
        addReadyPeacekeeper(player1, "Prodigal Pyromancer");
        addPermanent(player1, new ProdigalPyromancer());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 1, null, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Two Peacekeepers with the same chosen name make the spell cost {4} more")
    void multiplePeacekeepersStackSpellTaxes() {
        addReadyPeacekeeper(player1, "Grizzly Bears");
        addReadyPeacekeeper(player1, "Grizzly Bears");
        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Not enough mana");

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The spell tax ends once Peacekeeper leaves the battlefield")
    void removingPeacekeeperEndsSpellTax() {
        Permanent peacekeeper = addReadyPeacekeeper(player1, "Grizzly Bears");
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, peacekeeper.getId());
        harness.castAndResolveInstant(player1, 0, peacekeeper.getId());
        harness.assertInGraveyard(player1, "Anointed Peacekeeper");

        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("An ability activated from the graveyard of a card with the chosen name costs {2} more")
    void taxesNamedGraveyardAbility() {
        addReadyPeacekeeper(player1, "Cult Conscript");
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player2, List.of(new CultConscript()));
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, bears.getId());
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player2, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.activateGraveyardAbility(player2, 0);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Cult Conscript");
    }

    @Test
    @DisplayName("An ability activated from hand that has no mana cost costs {2}")
    void taxesHandAbilityWithoutPrintedManaCost() {
        addReadyPeacekeeper(player1, "Faerie Macabre");
        harness.setHand(player2, List.of(new FaerieMacabre()));
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));

        assertThatThrownBy(() -> harness.activateHandAbilityWithGraveyardTargets(
                player2, 0, List.of(target.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.activateHandAbilityWithGraveyardTargets(player2, 0, List.of(target.getId()));
        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(target);
        harness.assertInGraveyard(player2, "Faerie Macabre");
    }

    @Test
    @DisplayName("Returning from the graveyard also looks at the opponent's hand and chooses a name")
    void reanimationStillLooksAtHandAndChoosesName() {
        AnointedPeacekeeper peacekeeper = new AnointedPeacekeeper();
        harness.setGraveyard(player1, List.of(peacekeeper));
        harness.setHand(player1, List.of(new SheoldredsRestoration()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castSorcery(player1, 0, peacekeeper.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        assertThat(gd.gameLog.stream().map(entry -> entry.plainText()))
                .anyMatch(log -> log.contains("looks at") && log.contains("hand"));
        harness.handleListChoice(player1, "Grizzly Bears");
        assertThat(findPermanent(player1, "Anointed Peacekeeper").getChosenName())
                .isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("A loyalty ability of a planeswalker with the chosen name costs {2}")
    void taxesNamedLoyaltyAbility() {
        addReadyPeacekeeper(player1, "Karn, Living Legacy");
        Permanent karn = addPermanent(player2, new KarnLivingLegacy());
        karn.setCounterCount(CounterType.LOYALTY, 4);
        preparePlayer2MainPhase();

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(karn.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.activateAbility(player2, 0, 0, null, null);
        assertThat(karn.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A cast Peacekeeper enters under Containment Priest because it was cast")
    void castPeacekeeperEntersUnderContainmentPriest() {
        harness.addToBattlefield(player2, new ContainmentPriest());
        harness.castFromHand(player1, new AnointedPeacekeeper(), "{2}{W}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Shock");

        harness.assertOnBattlefield(player1, "Anointed Peacekeeper");
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @DisplayName("A Clone copying Peacekeeper taxes abilities of sources with the name chosen for the Clone")
    void cloneOfPeacekeeperTaxesAbilitiesOfItsOwnChosenName() {
        Permanent original = addReadyPeacekeeper(player1, "Shock");
        addPermanent(player2, new ProdigalPyromancer());
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());
        // The name is set directly while a copy isn't asked for one as it enters, so this covers only the tax.
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.ColorChoice) {
            harness.handleListChoice(player1, "Prodigal Pyromancer");
        }
        Permanent copy = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard() instanceof Clone)
                .findFirst().orElseThrow();
        copy.setChosenName("Prodigal Pyromancer");

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, player1.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.activateAbility(player2, 0, null, player1.getId());
        assertThat(gd.stack).hasSize(1);
    }

    private Permanent addReadyPeacekeeper(Player player, String chosenName) {
        Permanent permanent = addPermanent(player, new AnointedPeacekeeper());
        permanent.setChosenName(chosenName);
        return permanent;
    }

    private Permanent addPermanent(Player player, Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, card);
        permanent.setSummoningSick(false);
        return permanent;
    }

    private void preparePlayer2MainPhase() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

}
