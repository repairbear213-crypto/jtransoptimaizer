package com.repair.jtransoptimizer;

import com.repair.jtransoptimizer.core.LiveControl;
import java.util.Set;
import net.minecraft.client.Minecraft;

/** client_side 専用。 */
public final class ClientReload {
    /** 反映して、設定画面に出す文章を返す。 */
    public static String apply(Set<String> disabled) {
        LiveControl.Result result = LiveControl.apply(disabled);
        if (result == LiveControl.Result.NEEDS_RESTART) {
            return "保存しました。再起動後に反映されます";
        }
        Minecraft minecraft = Minecraft.getInstance();
        // ボタンの処理が終わってから再読み込みする
        minecraft.tell(() -> minecraft.reloadResourcePacks());
        return result == LiveControl.Result.APPLIED
                ? "保存して反映しました"
                : "反映しました。一部は再起動後に反映されます";
    }

    private ClientReload() {
    }
}
