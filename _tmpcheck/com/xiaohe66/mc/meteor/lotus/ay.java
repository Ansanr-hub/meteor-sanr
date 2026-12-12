/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.phys.Vec3;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.Settings;
import baritone.api.event.events.PathEvent;
import baritone.api.event.listener.AbstractGameEventListener;
import baritone.api.event.listener.IGameEventListener;
import baritone.api.pathing.goals.Goal;
import baritone.api.pathing.goals.GoalNear;
import baritone.api.process.ICustomGoalProcess;
import com.xiaohe66.mc.meteor.lotus.au;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.ba;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.m;
import net.minecraft.core.BlockPos;

public class ay
extends au
implements AbstractGameEventListener {
    protected static final IBaritone c = BaritoneAPI.getProvider().getPrimaryBaritone();
    protected static final ICustomGoalProcess d = c.getCustomGoalProcess();
    protected static final Settings e = BaritoneAPI.getSettings();

    public ay(String string, String string2) {
        super(string, string2);
        this.w();
    }

    public ay(String string, String string2, int n2) {
        super(string, string2, n2);
        this.w();
    }

    public ay(String string, String string2, int n2, int n3) {
        super(string, string2, n2, n3);
        this.w();
    }

    private void w() {
        c.getGameEventHandler().registerEventListener((IGameEventListener)this);
        this.a(bb.g, this::z);
    }

    public void onActivate() {
        super.onActivate();
        ay.e.allowBreak.value = false;
        ay.e.allowPlace.value = false;
    }

    public void onPathEvent(PathEvent pathEvent) {
        if (pathEvent == PathEvent.CANCELED && this.n != null) {
            this.m = this.n;
            this.n = null;
        }
    }

    protected void a(BlockPos class_23382, int n2, ba ba2, String string) {
        double d2 = this.mc.player.position().distanceTo(Vec3.atCenterOf(class_23382));
        if (d2 > 1000.0) {
            this.warning(b_0.a("\u7948\u521b\u8d6e\u7908\u8d36\u8f74\u0082\u0083\u0083\u0083\u688f\u009f\u0093\u522c\u804e\u51c0\u955e", 179), new Object[0]);
            this.toggle();
            return;
        }
        if (d2 > (double)n2) {
            if (string != null) {
                this.info(string, new Object[0]);
            }
            this.n = ba2;
            this.a(class_23382, n2);
        } else {
            this.m = ba2;
        }
    }

    protected void a(BlockPos class_23382, int n2) {
        d.setGoalAndPath((Goal)new GoalNear(class_23382, n2));
        this.m = bb.g;
    }

    protected void a(BlockPos class_23382, int n2, ba ba2) {
        this.n = ba2;
        this.a(class_23382, n2);
    }

    protected void a(m m2, String string, ba ba2) {
        this.info(string, new Object[0]);
        this.a(m2.f(), 0);
        this.n = ba2;
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        c.getCommandManager().execute(b_0.a(")+$)/&", 74));
        ay.e.allowBreak.value = true;
        ay.e.allowPlace.value = true;
    }
}

