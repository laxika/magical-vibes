package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.e.EsikasChariot;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FynnTheFangbearer;
import com.github.laxika.magicalvibes.cards.j.JasperaSentinel;
import com.github.laxika.magicalvibes.cards.m.MagdaBrazenOutlaw;
import com.github.laxika.magicalvibes.cards.t.TheRinghartCrest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CountAsCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({KolvoriGodOfKinship.class, TheRinghartCrest.class, Forest.class,
        FynnTheFangbearer.class, JasperaSentinel.class, MagdaBrazenOutlaw.class, EsikasChariot.class, KasminasTransmutation.class})
class KolvoriGodOfKinshipTest extends BaseCardTest {

    @Test
    void getsTheBonusWhenYouControlThreeLegendaryCreatures() {
        harness.addToBattlefield(player1, creature("Legendary Human One", CardSubtype.HUMAN, true));
        harness.addToBattlefield(player1, creature("Legendary Human Two", CardSubtype.HUMAN, true));
        harness.setHand(player1, List.of(new KolvoriGodOfKinship()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent kolvori = gd.playerBattlefields.get(player1.getId()).getLast();
        assertThat(gqs.getEffectivePower(gd, kolvori)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, kolvori)).isEqualTo(6);
        assertThat(gqs.hasKeyword(gd, kolvori, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    void topSixAbilityFindsOnlyAQualifiedLegendaryCreature() {
        addCreatureReady(player1, new KolvoriGodOfKinship());
        Card legendaryCreature = creature("Legendary Human", CardSubtype.HUMAN, true);
        harness.setLibrary(player1, List.of(
                new Forest(), legendaryCreature, new Forest(), new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.handleMultipleCardsChosen(player1, List.of(legendaryCreature.getId()));
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).contains(legendaryCreature);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(5);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(legendaryCreature);
    }

    @Test
    void backFacePromptsForItsCreatureType() {
        harness.setHand(player1, List.of(new KolvoriGodOfKinship()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0, 1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, CardSubtype.ELF.name());

        assertThat(findPermanent(player1, "The Ringhart Crest").getChosenSubtype())
                .isEqualTo(CardSubtype.ELF);
    }

    @Test
    void backFaceManaCastsChosenTypeAndAnyLegendaryCreature() {
        addChosenCrest();
        harness.activateAbility(player1, 0, null, null);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.GREEN)).isZero();
        assertThat(pool.getRestrictedMana(new ManaRestriction.SubtypeOrLegendaryCreatureSpells(CardSubtype.ELF)::equals, ManaColor.GREEN)).isEqualTo(1);

        Card elf = creature("Test Elf", CardSubtype.ELF, false);
        harness.setHand(player1, List.of(elf));
        harness.castCreature(player1, 0);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        new ManaRestriction.SubtypeOrLegendaryCreatureSpells(CardSubtype.ELF).applyTo(pool, ManaColor.GREEN, 1);
        Card legendaryHuman = creature("Test Legendary Human", CardSubtype.HUMAN, true);
        harness.setHand(player1, List.of(legendaryHuman));
        harness.castCreature(player1, 0);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    void backFaceManaCannotCastAnUnqualifiedCreature() {
        addChosenCrest();
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.SubtypeOrLegendaryCreatureSpells(CardSubtype.ELF).applyTo(pool, ManaColor.GREEN, 1);

        harness.setHand(player1, List.of(creature("Test Human", CardSubtype.HUMAN, false)));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void thresholdCountsOnlyYourLegendaryCreaturesAndUpdatesImmediately() {
        Permanent kolvori = harness.addToBattlefieldAndReturn(player1, new KolvoriGodOfKinship());
        harness.addToBattlefield(player1, new FynnTheFangbearer());
        harness.addToBattlefield(player1, new JasperaSentinel());
        harness.addToBattlefield(player1, new TheRinghartCrest());
        harness.addToBattlefield(player2, new MagdaBrazenOutlaw());

        assertThat(gqs.getEffectivePower(gd, kolvori)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, kolvori)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, kolvori, Keyword.VIGILANCE)).isFalse();

        Permanent magda = harness.addToBattlefieldAndReturn(player1, new MagdaBrazenOutlaw());
        assertThat(gqs.getEffectivePower(gd, kolvori)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, kolvori)).isEqualTo(6);
        assertThat(gqs.hasKeyword(gd, kolvori, Keyword.VIGILANCE)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(magda);
        assertThat(gqs.getEffectivePower(gd, kolvori)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, kolvori)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, kolvori, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    void choosingOneOfMultipleLegendaryCreaturesLeavesTheSeventhCardOnTop() {
        Permanent kolvori = addCreatureReady(player1, new KolvoriGodOfKinship());
        Card fynn = new FynnTheFangbearer();
        Card magda = new MagdaBrazenOutlaw();
        Card sentinel = new JasperaSentinel();
        Card crest = new EsikasChariot();
        Card forestOne = new Forest();
        Card forestTwo = new Forest();
        Card seventh = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(fynn, sentinel, crest, forestOne, magda, forestTwo, seventh));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(magda.getId()));

        assertThat(kolvori.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(magda);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(seventh);
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactlyInAnyOrder(seventh, fynn, sentinel, crest, forestOne, forestTwo);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void mayDeclineTheOnlyLegendaryCreatureInAShortLibrary() {
        addCreatureReady(player1, new KolvoriGodOfKinship());
        Card fynn = new FynnTheFangbearer();
        Card forest = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(fynn, forest));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(fynn, forest);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void nonlegendaryCreaturesAndLegendaryArtifactsCannotBeSelected() {
        addCreatureReady(player1, new KolvoriGodOfKinship());
        Card sentinel = new JasperaSentinel();
        Card crest = new EsikasChariot();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(sentinel, crest));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(sentinel, crest);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void abilityResolvesWithAnEmptyLibrary() {
        addCreatureReady(player1, new KolvoriGodOfKinship());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void summoningSicknessPreventsActivatingKolvori() {
        harness.addToBattlefield(player1, new KolvoriGodOfKinship());
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void crestManaPaysForARealCreatureOfTheChosenType() {
        addChosenCrest();
        harness.activateAbility(player1, 0, null, null);
        harness.setHand(player1, List.of(new JasperaSentinel()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Jaspera Sentinel");
    }

    @Test
    void crestManaPaysForALegendaryCreatureOfAnotherType() {
        addChosenCrest();
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player1, List.of(new FynnTheFangbearer()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Fynn, the Fangbearer");
    }

    @Test
    void crestManaCannotCastALegendaryArtifactBackFace() {
        addChosenCrest();
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player1, List.of(new KolvoriGodOfKinship()));

        assertThatThrownBy(() -> harness.castCreature(player1, 0, 1))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent addChosenCrest() {
        Permanent crest = harness.addToBattlefieldAndReturn(player1, new TheRinghartCrest());
        crest.setChosenSubtype(CardSubtype.ELF);
        return crest;
    }

    private static Card creature(String name, CardSubtype subtype, boolean legendary) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{G}");
        card.setColor(CardColor.GREEN);
        card.setPower(1);
        card.setToughness(1);
        card.setSubtypes(List.of(subtype));
        card.setSupertypes(legendary ? Set.of(CardSupertype.LEGENDARY) : Set.of());
        return card;
    }

    @Test
    @DisplayName("A creature counting as five until a later Aura takes its abilities is one legendary creature")
    void countsCreaturesAfterTheirAbilitiesAreLost() {
        Card kidsCard = creature("Legendary Kids", CardSubtype.HUMAN, true);
        kidsCard.addStaticEffect(new CountAsCreaturesEffect(5));
        Permanent kids = harness.addToBattlefieldAndReturn(player1, kidsCard);
        Permanent kolvori = harness.addToBattlefieldAndReturn(player1, new KolvoriGodOfKinship());
        assertThat(gqs.hasKeyword(gd, kolvori, Keyword.VIGILANCE)).isTrue();

        harness.addToBattlefieldAndReturn(player2, new KasminasTransmutation()).setAttachedTo(kids.getId());

        assertThat(gqs.hasKeyword(gd, kolvori, Keyword.VIGILANCE)).isFalse();
    }
}
