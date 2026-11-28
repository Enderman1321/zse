package pl.visualsy;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import pl.visualsy.gui.VisualsyScreen;

public class VisualsyClient implements ClientModInitializer {
    private static KeyBinding openMenu;
    private static KeyBinding toggleHud;

    @Override
    public void onInitializeClient() {
        Config.load();
        Modules.init();
        Features.init();
        WorldFx.init();
        registerKnivesPack();

        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualsy.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                "key.categories.visualsy"));
        toggleHud = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualsy.hud", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H,
                "key.categories.visualsy"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Tracker.tick(client);
            WorldFx.tick(client);
            Keybinds.tick(client);
            while (toggleHud.wasPressed()) {
                Config.hudEnabled = !Config.hudEnabled;
                Config.save();
            }
            while (openMenu.wasPressed()) {
                if (client.currentScreen == null && client.player != null) {
                    client.setScreen(new VisualsyScreen());
                }
            }
        });

        HudRenderCallback.EVENT.register(HudRenderer::render);
    }

    /** Noze zamiast mieczy: wbudowany pakiet zasobow (wlaczony domyslnie, wylaczysz w Opcje > Pakiety zasobow). */
    private static void registerKnivesPack() {
        FabricLoader.getInstance().getModContainer("visualsy").ifPresent(container ->
                ResourceManagerHelper.registerBuiltinResourcePack(
                        Identifier.of("visualsy", "knives"), container,
                        Text.literal("Visualsy Knives"), ResourcePackActivationType.DEFAULT_ENABLED));
    }
}
