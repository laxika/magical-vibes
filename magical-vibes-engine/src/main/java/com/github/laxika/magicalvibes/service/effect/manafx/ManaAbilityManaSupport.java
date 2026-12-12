package com.github.laxika.magicalvibes.service.effect.manafx;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.effect.ManaSourceColorSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Adds the mana of a mana ability's {@link AwardManaEffect} as that ability's own: the mana a snow source makes is
 * snow mana, and the pool notes what kind of source made it (a creature, a Cave, a Desert, a basic land, an artifact,
 * a source that could make more than one colour) for the spells and abilities that ask how their mana was produced.
 * Shared by the mana ability resolving at once in {@code ActivatedAbilityExecutionService} and by the
 * {@code AwardManaEffectHandler} of a mana ability resolving through steps ({@code StackEntry.isManaAbility()}), so
 * both add the same mana.
 */
@Component
@RequiredArgsConstructor
public class ManaAbilityManaSupport {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ManaSourceColorSupport manaSourceColorSupport;
    private final GameLogService gameLogService;

    /**
     * What a mana ability's source is as the ability resolves, read once for every mana it adds.
     *
     * @param creature  the source is a creature
     * @param snow      the source is snow
     * @param cave      the source is a Cave
     * @param desert    the source is a Desert
     * @param basicLand the source is a basic land
     */
    public record Source(boolean creature, boolean snow, boolean cave, boolean desert, boolean basicLand) {
    }

    /** What {@code permanent}, a mana ability's source, is now. */
    public Source sourceOf(GameData gameData, Permanent permanent) {
        return new Source(
                gameQueryService.isCreature(gameData, permanent),
                gameQueryService.hasEffectiveSupertype(gameData, permanent, CardSupertype.SNOW),
                predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, new PermanentHasSubtypePredicate(CardSubtype.CAVE)),
                predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, new PermanentHasSubtypePredicate(CardSubtype.DESERT)),
                permanent.getCard().hasType(CardType.LAND)
                        && gameQueryService.hasEffectiveSupertype(gameData, permanent, CardSupertype.BASIC));
    }

    /**
     * Adds {@code amount} mana of {@code award}'s colour (as an effect changing mana types makes it) to
     * {@code playerId}'s pool from {@code permanent}; nothing when {@code amount} isn't positive. A counted amount is
     * logged with the number it came to.
     */
    public void addAwardedMana(GameData gameData, UUID playerId, Permanent permanent, Source source,
                               AwardManaEffect award, int amount) {
        if (amount <= 0) {
            return;
        }
        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaColor effectiveColor = ManaProductionSupport.effectiveColor(gameData, playerId, permanent, award.color());
        if (source.snow()) {
            pool.addSnowMana(effectiveColor, amount);
        } else {
            pool.add(effectiveColor, amount);
        }
        if (manaSourceColorSupport.canProduceMultipleColors(gameData, permanent)) {
            pool.addMulticoloredSourceManaTag(effectiveColor, amount);
        }
        if (source.cave()) {
            pool.addCaveManaTag(effectiveColor, amount);
        }
        if (source.desert()) {
            pool.addDesertManaTag(effectiveColor, amount);
        }
        if (source.basicLand()) {
            pool.addBasicLandManaTag(effectiveColor, amount);
        }
        if (award.tracksProducingSourceForSpellCastTriggers() || gameQueryService.isArtifact(gameData, permanent)) {
            pool.addSpellCastTriggerMana(permanent.getId(), effectiveColor, amount);
        }
        if (source.creature()) {
            pool.addCreatureMana(effectiveColor, amount);
        }
        if (!(award.amount() instanceof Fixed)) {
            gameLogService.append(gameData, GameLog.builder()
                    .text(gameData.playerIdToName.get(playerId) + " adds " + amount + " " + award.color().getCode()
                            + " from ")
                    .card(permanent.getCard()).text(".").build());
        }
    }
}
