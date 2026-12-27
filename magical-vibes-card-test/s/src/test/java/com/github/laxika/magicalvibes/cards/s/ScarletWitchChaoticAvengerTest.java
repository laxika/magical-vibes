package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HeroInTraining;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ScarletWitchChaoticAvenger.class, HeroInTraining.class, Divination.class,
        Forest.class, GrizzlyBears.class})
class ScarletWitchChaoticAvengerTest extends BaseCardTest {

    @Test
    void exilesTwoCardsFaceDownWithScarletWitchAndOffersHero() {
        Permanent scarletWitch = addAttackingScarletWitch();
        HeroInTraining hero = new HeroInTraining();
        GrizzlyBears creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(hero, creature));

        resolveCombatAndTrigger();

        assertThat(gd.getCardsExiledByPermanent(scarletWitch.getId()))
                .extracting(Card::getId)
                .containsExactly(hero.getId(), creature.getId());
        assertThat(gd.findExiledCard(hero.getId()).faceDown()).isTrue();
        assertThat(gd.findExiledCard(creature.getId()).faceDown()).isTrue();
        assertOffers(hero);
    }

    @Test
    void offersNoncreatureSpellButNotNonHeroCreature() {
        addAttackingScarletWitch();
        Divination divination = new Divination();
        GrizzlyBears creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(divination, creature, new Forest(), new Forest()));

        resolveCombatAndTrigger();

        assertOffers(divination);

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(divination);
        assertThat(gd.findExiledCard(creature.getId())).isNotNull();
    }

    @Test
    void canCastHeroWithoutManaAndLeavesOtherCardExiled() {
        addAttackingScarletWitch();
        HeroInTraining hero = new HeroInTraining();
        Forest land = new Forest();
        harness.setLibrary(player1, List.of(hero, land, new Forest()));

        resolveCombatAndTrigger();

        assertOffers(hero);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(p -> p.getCard().getId()).contains(hero.getId());
        assertThat(gd.findExiledCard(hero.getId())).isNull();
        assertThat(gd.findExiledCard(land.getId()).faceDown()).isTrue();
    }

    @Test
    void laterTriggerOffersPreviouslyExiledSpellAlongsideNewSpell() {
        Permanent scarletWitch = addAttackingScarletWitch();
        HeroInTraining earlierHero = new HeroInTraining();
        HeroInTraining laterHero = new HeroInTraining();
        harness.setLibrary(player1, List.of(earlierHero, new Forest(), laterHero, new Forest()));

        resolveCombatAndTrigger();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.findExiledCard(earlierHero.getId()).faceDown()).isTrue();

        scarletWitch.setAttacking(true);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        resolveCombatAndTrigger();

        PendingInteraction.CardPick interaction =
                (PendingInteraction.CardPick) gd.interaction.activeInteraction();
        assertThat(interaction.validCardIds())
                .containsExactlyInAnyOrder(earlierHero.getId(), laterHero.getId());
        assertThat(interaction.count().max()).isEqualTo(1);
    }

    @Test
    void emptyLibraryStillAllowsCastingPreviouslyExiledSpell() {
        Permanent scarletWitch = addAttackingScarletWitch();
        HeroInTraining hero = new HeroInTraining();
        harness.setLibrary(player1, List.of(hero));

        resolveCombatAndTrigger();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();

        scarletWitch.setAttacking(true);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        resolveCombatAndTrigger();

        assertOffers(hero);
    }

    /** The offer names the face-down card to its caster, who may look at it, only. */
    private void assertOffers(Card card) {
        GameText offer = gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).description();
        assertThat(offer.renderFor(player1.getId())).contains(card.getName());
        assertThat(offer.renderFor(player2.getId())).doesNotContain(card.getName());
    }

    private Permanent addAttackingScarletWitch() {
        Permanent scarletWitch = addCreatureReady(player1, new ScarletWitchChaoticAvenger());
        scarletWitch.setAttacking(true);
        return scarletWitch;
    }

    private void resolveCombatAndTrigger() {
        resolveCombat();
        harness.passBothPriorities();
    }
}
