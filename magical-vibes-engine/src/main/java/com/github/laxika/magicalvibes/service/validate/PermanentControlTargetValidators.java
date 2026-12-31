package com.github.laxika.magicalvibes.service.validate;

import com.github.laxika.magicalvibes.model.effect.PutTargetOnTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerGainsControlOfSourceCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.effect.ValidatesTarget;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Escape-hatch validators for the control-change / library-tuck family. The structural
 * single-target effects now carry a benign {@code TargetSpec} interpreted by
 * {@code TargetValidationService} (PERMANENT / CREATURE); only the two effects below retain a
 * validator: "put target on top of library" reads
 * its own {@code canTargetPermanent()} (derived from its spec until step 10 rewrites the reader),
 * and the player-gains-control effect needs the {@code requireTargetPlayer} guard the no-op PLAYER
 * category cannot reproduce.
 */
@Service
@RequiredArgsConstructor
public class PermanentControlTargetValidators {

    private final TargetValidationService tvs;

    @ValidatesTarget(PutTargetOnTopOfLibraryEffect.class)
    public Optional<GameText> validatePutTargetOnTopOfLibrary(TargetValidationContext ctx, PutTargetOnTopOfLibraryEffect effect) {
        if (effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)) {
            return tvs.checkBattlefieldTarget(ctx);
        }
        return Optional.empty();
    }

    @ValidatesTarget(TargetPlayerGainsControlOfSourceCreatureEffect.class)
    public Optional<GameText> validateTargetPlayerGainsControlOfSourceCreature(TargetValidationContext ctx,
                          TargetPlayerGainsControlOfSourceCreatureEffect effect) {
        // A player named without targeting ("that permanent's controller") shares the ability's permanent target.
        if (effect.player().declaresTarget()) {
            return tvs.checkTargetPlayer(ctx);
        }
        return Optional.empty();
    }
}
