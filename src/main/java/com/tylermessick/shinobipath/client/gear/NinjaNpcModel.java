package com.tylermessick.shinobipath.client.gear;

import com.tylermessick.shinobipath.village.HasRole;
import com.tylermessick.shinobipath.village.NinjaFoe;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/**
 * The shinobi NPC model's own poses on top of walking: hands together forming signs while a foe casts, a recoil when
 * hit, and bosses waiting with folded arms until they turn on someone.
 */
public class NinjaNpcModel<T extends Mob & HasRole> extends PlayerModel<T> {
    public NinjaNpcModel(ModelPart root) { super(root, false); }

    @Override
    public void setupAnim(T e, float swing, float swingAmt, float age, float yaw, float pitch) {
        super.setupAnim(e, swing, swingAmt, age, yaw, pitch);
        if (!(e instanceof NinjaFoe f)) return;
        if (f.signing()) {
            float j = Mth.sin(age * 1.6f) * 0.08f;
            rightArm.xRot = -1.15f + j; rightArm.yRot = -0.55f; rightArm.zRot = 0;
            leftArm.xRot = -1.15f - j; leftArm.yRot = 0.55f; leftArm.zRot = 0;
            head.xRot = Math.max(head.xRot, 0.1f);
        } else if (f.hurtTime > 0) {
            float k = f.hurtTime / 10f;
            body.xRot = -0.22f * k;
            head.xRot -= 0.3f * k;
            rightArm.zRot += 0.6f * k; leftArm.zRot -= 0.6f * k;
        } else if (f.role().boss() && !f.isAggressive() && swingAmt < 0.05f && attackTime <= 0) {
            rightArm.xRot = -0.95f; rightArm.yRot = 0.62f; rightArm.zRot = 0;
            leftArm.xRot = -0.95f; leftArm.yRot = -0.62f; leftArm.zRot = 0;
        }
        hat.copyFrom(head);
        leftSleeve.copyFrom(leftArm);
        rightSleeve.copyFrom(rightArm);
        jacket.copyFrom(body);
    }
}
