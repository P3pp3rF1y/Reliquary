package reliquary.init;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import reliquary.Reliquary;
import reliquary.client.gui.AlkahestryTomeScreen;
import reliquary.client.gui.MobCharmBeltScreen;

public class ModItemsClient {

	public static void init(IEventBus modBus) {
		DependentDeferredRegister.MenuScreen screens = DependentDeferredRegister.createMenuScreens(Reliquary.MOD_ID);
		screens.registerScreen(ModItems.ALKAHESTRY_TOME_MENU_TYPE, AlkahestryTomeScreen::new);
		screens.registerScreen(ModItems.MOB_CHAR_BELT_MENU_TYPE, MobCharmBeltScreen::new);
		screens.register(modBus);
	}
}
