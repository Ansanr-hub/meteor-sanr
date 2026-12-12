/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ay_0;
import com.xiaohe66.mc.meteor.lotus.b_0;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aZ
 */
public class az_0
extends WindowScreen {
    public final ay_0 a;

    public az_0(GuiTheme guiTheme, ay_0 ay_02) {
        super(guiTheme, b_0.a("\u74ec\u4fbc\u91a2\u7f81", 239));
        this.a = ay_02;
    }

    public void initWidgets() {
        this.add(this.theme.settings(this.a.a)).expandX();
    }
}

